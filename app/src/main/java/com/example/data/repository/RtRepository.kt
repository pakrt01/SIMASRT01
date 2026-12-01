package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AduanWarga
import com.example.data.model.IuranWarga
import com.example.data.model.KETUA_RT_BOOTSTRAP_EMAIL
import com.example.data.model.KETUA_RT_DEFAULT_NAME
import com.example.data.model.KartuKeluarga
import com.example.data.model.KasRt
import com.example.data.model.Pengumuman
import com.example.data.model.RT_CODE_DEFAULT
import com.example.data.model.SuratPengantar
import com.example.data.model.UserProfile
import com.example.data.model.Warga
import com.example.util.todayIsoDate
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import java.util.Calendar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class RtRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
  }

  private inline fun <reified T> observeCollection(
    query: Query,
    uid: String,
    path: String,
  ): Flow<List<T>> = flow {
    emitAll(
      query
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  // --- USER PROFILE ---

  fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
    val path = "users/$uid"
    emitAll(
      db.collection("users")
        .document(uid)
        .snapshots()
        .map { snap ->
          snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  suspend fun ensureUserProfile(
    uid: String,
    displayName: String,
    email: String?,
  ): Result<Unit> {
    val docPath = "users/$uid"
    return try {
      require(uid == requireUserId()) { "UID tidak sesuai dengan sesi aktif." }
      val docRef = db.collection("users").document(uid)
      val existing = docRef.get().await()
      if (!existing.exists()) {
        val isBootstrapRt = email.equals(KETUA_RT_BOOTSTRAP_EMAIL, ignoreCase = true)
        val safeName =
          if (isBootstrapRt) KETUA_RT_DEFAULT_NAME
          else displayName.trim().ifBlank { "Warga RT 01" }.take(100)
        val payload =
          mapOf<String, Any?>(
              "userId" to uid,
              "displayName" to safeName,
              "email" to email?.take(120)?.takeIf { it.isNotBlank() },
              "role" to if (isBootstrapRt) "ketua_rt" else "warga",
              "rtCode" to RT_CODE_DEFAULT,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
            .filterValues { it != null }
        docRef.set(payload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateUserIdentity(
    uid: String,
    displayName: String,
    nik: String?,
    noHp: String?,
  ): Result<Unit> {
    val docPath = "users/$uid"
    return try {
      require(uid == requireUserId()) { "UID tidak sesuai." }
      val cleanName = displayName.trim()
      require(cleanName.length in 1..100) { "Nama lengkap wajib diisi (maks 100 karakter)." }
      val updates = mutableMapOf<String, Any>(
        "displayName" to cleanName,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      nik?.trim()?.takeIf { it.isNotEmpty() }?.let { updates["nik"] = it.take(20) }
      noHp?.trim()?.takeIf { it.isNotEmpty() }?.let { updates["noHp"] = it.take(20) }
      db.collection("users").document(uid).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  // --- KARTU KELUARGA & WARGA ---

  fun observeKartuKeluarga(uid: String, isKetuaRtScope: Boolean): Flow<List<KartuKeluarga>> {
    val query =
      if (isKetuaRtScope) {
        db.collection("kartu_keluarga").whereEqualTo("rtCode", RT_CODE_DEFAULT)
      } else {
        db.collection("kartu_keluarga").whereArrayContains("memberUids", uid)
      }
    return observeCollection<KartuKeluarga>(query, uid, "kartu_keluarga").map { list ->
      list.sortedBy { it.blokNomor ?: it.kepalaKeluarga }
    }
  }

  fun observeWarga(uid: String, isKetuaRtScope: Boolean): Flow<List<Warga>> {
    val query =
      if (isKetuaRtScope) {
        db.collection("warga").whereEqualTo("rtCode", RT_CODE_DEFAULT)
      } else {
        db.collection("warga").whereArrayContains("memberUids", uid)
      }
    return observeCollection<Warga>(query, uid, "warga").map { list ->
      list.sortedBy { it.namaLengkap }
    }
  }

  suspend fun createKartuKeluargaWithKepala(
    noKk: String,
    kepalaKeluarga: String,
    nikKepala: String,
    jenisKelamin: String,
    tanggalLahir: String,
    alamatRumah: String,
    blokNomor: String?,
    statusHunian: String,
    noHp: String?,
  ): Result<String> {
    var docPath = "kartu_keluarga"
    return try {
      val uid = requireUserId()
      val cleanKk = noKk.trim()
      val cleanKepala = kepalaKeluarga.trim()
      val cleanNik = nikKepala.trim()
      val cleanAlamat = alamatRumah.trim()
      val cleanTgl = tanggalLahir.trim()
      require(cleanKk.length in 5..20) { "Nomor KK harus 5–20 karakter (16 digit)." }
      require(cleanKepala.length in 2..100) { "Nama Kepala Keluarga minimal 2 karakter." }
      require(cleanNik.length in 5..20) { "NIK Kepala Keluarga harus 5–20 karakter (16 digit)." }
      require(cleanAlamat.length in 3..250) { "Alamat rumah minimal 3 karakter." }
      require(cleanTgl.length in 4..20) { "Tanggal lahir wajib diisi." }
      require(jenisKelamin in listOf("L", "P")) { "Jenis kelamin tidak valid." }
      require(statusHunian in listOf("Tetap", "Kontrak", "Kos")) { "Status hunian tidak valid." }

      val kkRef = db.collection("kartu_keluarga").document()
      val wargaRef = db.collection("warga").document()
      docPath = kkRef.path

      val batch = db.batch()
      val kkPayload =
        mapOf<String, Any?>(
            "noKk" to cleanKk,
            "kepalaKeluarga" to cleanKepala,
            "alamatRumah" to cleanAlamat,
            "blokNomor" to blokNomor?.trim()?.takeIf { it.isNotEmpty() }?.take(30),
            "statusHunian" to statusHunian,
            "aktif" to true,
            "ownerUid" to uid,
            "memberUids" to listOf(uid),
            "rtCode" to RT_CODE_DEFAULT,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
          .filterValues { it != null }

      val wargaPayload =
        mapOf<String, Any?>(
            "kkId" to kkRef.id,
            "nik" to cleanNik,
            "namaLengkap" to cleanKepala,
            "jenisKelamin" to jenisKelamin,
            "tanggalLahir" to cleanTgl,
            "hubunganKeluarga" to "Kepala Keluarga",
            "noHp" to noHp?.trim()?.takeIf { it.isNotEmpty() }?.take(20),
            "ownerUid" to uid,
            "memberUids" to listOf(uid),
            "rtCode" to RT_CODE_DEFAULT,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
          .filterValues { it != null }

      batch.set(kkRef, kkPayload)
      batch.set(wargaRef, wargaPayload)
      batch.commit().await()
      Result.success(kkRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun addAnggotaKeluarga(
    kk: KartuKeluarga,
    nik: String,
    namaLengkap: String,
    jenisKelamin: String,
    tanggalLahir: String,
    hubunganKeluarga: String,
    noHp: String?,
  ): Result<Unit> {
    var docPath = "warga"
    return try {
      val uid = requireUserId()
      require(kk.id.isNotBlank()) { "ID Kartu Keluarga tidak valid." }
      val cleanNik = nik.trim()
      val cleanNama = namaLengkap.trim()
      val cleanTgl = tanggalLahir.trim()
      val cleanHub = hubunganKeluarga.trim()
      require(cleanNik.length in 5..20) { "NIK harus 5–20 karakter." }
      require(cleanNama.length in 2..100) { "Nama lengkap minimal 2 karakter." }
      require(cleanTgl.length in 4..20) { "Tanggal lahir wajib diisi." }
      require(cleanHub.length in 2..40) { "Hubungan keluarga wajib diisi." }
      require(jenisKelamin in listOf("L", "P")) { "Jenis kelamin tidak valid." }

      val members = (kk.memberUids + uid).distinct().take(10)
      val wargaRef = db.collection("warga").document()
      docPath = wargaRef.path
      val payload =
        mapOf<String, Any?>(
            "kkId" to kk.id,
            "nik" to cleanNik,
            "namaLengkap" to cleanNama,
            "jenisKelamin" to jenisKelamin,
            "tanggalLahir" to cleanTgl,
            "hubunganKeluarga" to cleanHub,
            "noHp" to noHp?.trim()?.takeIf { it.isNotEmpty() }?.take(20),
            "ownerUid" to uid,
            "memberUids" to members,
            "rtCode" to RT_CODE_DEFAULT,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
          .filterValues { it != null }
      wargaRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun toggleKkAktif(kkId: String, aktifBaru: Boolean): Result<Unit> {
    val docPath = "kartu_keluarga/$kkId"
    return try {
      requireUserId()
      require(kkId.isNotBlank()) { "ID KK tidak boleh kosong." }
      db.collection("kartu_keluarga")
        .document(kkId)
        .update(mapOf("aktif" to aktifBaru, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteWarga(wargaId: String): Result<Unit> {
    val docPath = "warga/$wargaId"
    return try {
      requireUserId()
      require(wargaId.isNotBlank()) { "ID Warga tidak valid." }
      db.collection("warga").document(wargaId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  // --- SURAT PENGANTAR ---

  fun observeSurat(uid: String, isKetuaRtScope: Boolean): Flow<List<SuratPengantar>> {
    val query =
      if (isKetuaRtScope) {
        db.collection("surat_pengantar").whereEqualTo("rtCode", RT_CODE_DEFAULT)
      } else {
        db.collection("surat_pengantar").whereEqualTo("userId", uid)
      }
    return observeCollection<SuratPengantar>(query, uid, "surat_pengantar").map { list ->
      list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }
  }

  suspend fun submitSuratPengantar(
    namaPemohon: String,
    nikPemohon: String,
    noKkPemohon: String?,
    kkId: String?,
    alamatPemohon: String,
    jenisSurat: String,
    keperluan: String,
    lampiranBase64: String?,
  ): Result<Unit> {
    var docPath = "surat_pengantar"
    return try {
      val uid = requireUserId()
      val cleanNama = namaPemohon.trim()
      val cleanNik = nikPemohon.trim()
      val cleanAlamat = alamatPemohon.trim()
      val cleanJenis = jenisSurat.trim()
      val cleanKeperluan = keperluan.trim()
      require(cleanNama.length in 2..100) { "Nama pemohon minimal 2 karakter." }
      require(cleanNik.length in 5..20) { "NIK pemohon harus 5–20 karakter." }
      require(cleanAlamat.length in 2..250) { "Alamat pemohon wajib diisi." }
      require(cleanJenis.length in 2..80) { "Jenis surat wajib dipilih." }
      require(cleanKeperluan.length in 3..500) { "Keperluan surat minimal 3 karakter." }
      if (lampiranBase64 != null) {
        require(lampiranBase64.length <= 250_000) { "Ukuran lampiran foto terlalu besar." }
      }

      val docRef = db.collection("surat_pengantar").document()
      docPath = docRef.path
      val payload =
        mapOf<String, Any?>(
            "userId" to uid,
            "kkId" to kkId?.takeIf { it.isNotBlank() }?.take(128),
            "namaPemohon" to cleanNama,
            "nikPemohon" to cleanNik,
            "noKkPemohon" to noKkPemohon?.trim()?.takeIf { it.isNotEmpty() }?.take(20),
            "alamatPemohon" to cleanAlamat,
            "jenisSurat" to cleanJenis,
            "keperluan" to cleanKeperluan,
            "lampiranBase64" to lampiranBase64?.takeIf { it.isNotBlank() },
            "status" to "Menunggu",
            "rtCode" to RT_CODE_DEFAULT,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
          .filterValues { it != null }
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun verifikasiSurat(
    suratId: String,
    disetujui: Boolean,
    catatanRt: String?,
    urutanBerikutnya: Int,
  ): Result<Unit> {
    val docPath = "surat_pengantar/$suratId"
    return try {
      requireUserId()
      require(suratId.isNotBlank()) { "ID surat tidak valid." }
      val cal = Calendar.getInstance()
      val bulan = cal.get(Calendar.MONTH) + 1
      val tahun = cal.get(Calendar.YEAR)

      val updates = mutableMapOf<String, Any>(
        "status" to if (disetujui) "Disetujui" else "Ditolak",
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (disetujui) {
        val nomor = String.format("%03d/SP-RT01/%02d/%d", urutanBerikutnya.coerceAtLeast(1), bulan, tahun)
        updates["nomorSurat"] = nomor
        updates["tanggalDisetujui"] = FieldValue.serverTimestamp()
      }
      catatanRt?.trim()?.takeIf { it.isNotEmpty() }?.let { updates["catatanRt"] = it.take(300) }

      db.collection("surat_pengantar").document(suratId).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  // --- KEUANGAN & IURAN ---

  fun observeKasRt(uid: String): Flow<List<KasRt>> {
    val query = db.collection("kas_rt").whereEqualTo("rtCode", RT_CODE_DEFAULT)
    return observeCollection<KasRt>(query, uid, "kas_rt").map { list ->
      list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }
  }

  suspend fun addKasRt(
    jenisTransaksi: String,
    kategori: String,
    nominal: Long,
    keterangan: String,
    tanggalTransaksi: String,
    pencatatNama: String,
  ): Result<Unit> {
    var docPath = "kas_rt"
    return try {
      val uid = requireUserId()
      require(jenisTransaksi in listOf("Masuk", "Keluar")) { "Jenis transaksi tidak valid." }
      val cleanKat = kategori.trim()
      val cleanKet = keterangan.trim()
      require(cleanKat.length in 2..80) { "Kategori minimal 2 karakter." }
      require(nominal in 1..1_000_000_000) { "Nominal harus lebih dari 0." }
      require(cleanKet.length in 2..300) { "Keterangan minimal 2 karakter." }

      val docRef = db.collection("kas_rt").document()
      docPath = docRef.path
      val payload =
        mapOf(
          "jenisTransaksi" to jenisTransaksi,
          "kategori" to cleanKat,
          "nominal" to nominal,
          "keterangan" to cleanKet,
          "tanggalTransaksi" to tanggalTransaksi.ifBlank { todayIsoDate() },
          "dicatatOlehUid" to uid,
          "dicatatOlehNama" to pencatatNama.trim().ifBlank { KETUA_RT_DEFAULT_NAME }.take(100),
          "rtCode" to RT_CODE_DEFAULT,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  fun observeIuran(uid: String, isKetuaRtScope: Boolean): Flow<List<IuranWarga>> {
    val query =
      if (isKetuaRtScope) {
        db.collection("iuran_warga").whereEqualTo("rtCode", RT_CODE_DEFAULT)
      } else {
        db.collection("iuran_warga").whereArrayContains("memberUids", uid)
      }
    return observeCollection<IuranWarga>(query, uid, "iuran_warga").map { list ->
      list.sortedWith(compareByDescending<IuranWarga> { it.tahun }.thenByDescending { it.bulan })
    }
  }

  suspend fun generateTagihanBulanan(
    daftarKk: List<KartuKeluarga>,
    existingIuran: List<IuranWarga>,
    bulan: Int,
    tahun: Int,
    nominalStandar: Long,
  ): Result<Int> {
    val docPath = "iuran_warga"
    return try {
      requireUserId()
      require(bulan in 1..12) { "Bulan tidak valid." }
      require(tahun in 2020..2100) { "Tahun tidak valid." }
      require(nominalStandar in 1000..100_000_000) { "Nominal iuran minimal Rp 1.000." }

      val aktifKks = daftarKk.filter { it.aktif }
      val batch = db.batch()
      var createdCount = 0

      for (kk in aktifKks) {
        val sudahAda =
          existingIuran.any { it.kkId == kk.id && it.bulan.toInt() == bulan && it.tahun.toInt() == tahun }
        if (!sudahAda && kk.memberUids.isNotEmpty()) {
          val nominalKk = if (kk.statusHunian == "Kos") (nominalStandar * 6 / 10).coerceAtLeast(1000L) else nominalStandar
          val docRef = db.collection("iuran_warga").document()
          val payload =
            mapOf<String, Any?>(
                "kkId" to kk.id,
                "kepalaKeluarga" to kk.kepalaKeluarga.take(100),
                "blokNomor" to kk.blokNomor?.takeIf { it.isNotBlank() }?.take(30),
                "bulan" to bulan.toLong(),
                "tahun" to tahun.toLong(),
                "nominal" to nominalKk,
                "statusBayar" to "Belum Bayar",
                "memberUids" to kk.memberUids.take(10),
                "rtCode" to RT_CODE_DEFAULT,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              )
              .filterValues { it != null }
          batch.set(docRef, payload)
          createdCount++
        }
      }

      if (createdCount > 0) {
        batch.commit().await()
      }
      Result.success(createdCount)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun uploadBuktiBayarIuran(iuranId: String, buktiBase64: String): Result<Unit> {
    val docPath = "iuran_warga/$iuranId"
    return try {
      requireUserId()
      require(iuranId.isNotBlank()) { "ID tagihan tidak valid." }
      require(buktiBase64.length in 10..250_000) { "Gambar bukti pembayaran tidak valid atau terlalu besar." }
      db.collection("iuran_warga")
        .document(iuranId)
        .update(
          mapOf(
            "statusBayar" to "Menunggu Verifikasi",
            "buktiBayarBase64" to buktiBase64,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun konfirmasiLunasAtomic(iuran: IuranWarga, pencatatNama: String): Result<Unit> {
    val docPath = "iuran_warga/${iuran.id}"
    return try {
      val uid = requireUserId()
      require(iuran.id.isNotBlank()) { "ID iuran tidak valid." }
      require(iuran.statusBayar != "Lunas") { "Iuran sudah berstatus Lunas." }

      val batch = db.batch()
      val kasRef = db.collection("kas_rt").document()
      val iuranRef = db.collection("iuran_warga").document(iuran.id)

      val kasPayload =
        mapOf(
          "jenisTransaksi" to "Masuk",
          "kategori" to "Iuran Bulanan",
          "nominal" to iuran.nominal,
          "keterangan" to "Iuran ${iuran.bulan}/${iuran.tahun} - KK ${iuran.kepalaKeluarga}".take(300),
          "tanggalTransaksi" to todayIsoDate(),
          "dicatatOlehUid" to uid,
          "dicatatOlehNama" to pencatatNama.trim().ifBlank { KETUA_RT_DEFAULT_NAME }.take(100),
          "rtCode" to RT_CODE_DEFAULT,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      batch.set(kasRef, kasPayload)
      batch.update(
        iuranRef,
        mapOf(
          "statusBayar" to "Lunas",
          "kasId" to kasRef.id,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  // --- PENGUMUMAN & ADUAN WARGA ---

  fun observePengumuman(uid: String): Flow<List<Pengumuman>> {
    val query = db.collection("pengumuman").whereEqualTo("rtCode", RT_CODE_DEFAULT)
    return observeCollection<Pengumuman>(query, uid, "pengumuman").map { list ->
      list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }
  }

  suspend fun publishPengumuman(
    judul: String,
    isi: String,
    kategori: String,
    pembuatNama: String,
  ): Result<Unit> {
    var docPath = "pengumuman"
    return try {
      val uid = requireUserId()
      val cleanJudul = judul.trim()
      val cleanIsi = isi.trim()
      require(cleanJudul.length in 2..150) { "Judul pengumuman minimal 2 karakter." }
      require(cleanIsi.length in 2..2000) { "Isi pengumuman minimal 2 karakter." }
      require(kategori in listOf("Info Umum", "Kerja Bakti", "Rapat RT", "Darurat")) {
        "Kategori tidak valid."
      }

      val docRef = db.collection("pengumuman").document()
      docPath = docRef.path
      val payload =
        mapOf(
          "judul" to cleanJudul,
          "isi" to cleanIsi,
          "kategori" to kategori,
          "dibuatOlehUid" to uid,
          "dibuatOlehNama" to pembuatNama.trim().ifBlank { KETUA_RT_DEFAULT_NAME }.take(100),
          "rtCode" to RT_CODE_DEFAULT,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  fun observeAduan(uid: String, isKetuaRtScope: Boolean): Flow<List<AduanWarga>> {
    val query =
      if (isKetuaRtScope) {
        db.collection("aduan_warga").whereEqualTo("rtCode", RT_CODE_DEFAULT)
      } else {
        db.collection("aduan_warga").whereEqualTo("userId", uid)
      }
    return observeCollection<AduanWarga>(query, uid, "aduan_warga").map { list ->
      list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }
  }

  suspend fun submitAduan(
    namaPelapor: String,
    judul: String,
    deskripsi: String,
    fotoBuktiBase64: String?,
  ): Result<Unit> {
    var docPath = "aduan_warga"
    return try {
      val uid = requireUserId()
      val cleanJudul = judul.trim()
      val cleanDesc = deskripsi.trim()
      require(cleanJudul.length in 2..150) { "Judul laporan minimal 2 karakter." }
      require(cleanDesc.length in 3..1000) { "Detail keluhan minimal 3 karakter." }
      if (fotoBuktiBase64 != null) {
        require(fotoBuktiBase64.length <= 250_000) { "Ukuran foto bukti terlalu besar." }
      }

      val docRef = db.collection("aduan_warga").document()
      docPath = docRef.path
      val payload =
        mapOf<String, Any?>(
            "userId" to uid,
            "namaPelapor" to namaPelapor.trim().ifBlank { "Warga RT 01" }.take(100),
            "judul" to cleanJudul,
            "deskripsi" to cleanDesc,
            "fotoBuktiBase64" to fotoBuktiBase64?.takeIf { it.isNotBlank() },
            "status" to "Baru",
            "rtCode" to RT_CODE_DEFAULT,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
          .filterValues { it != null }
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun tanggapiAduan(
    aduanId: String,
    status: String,
    tanggapanRt: String,
  ): Result<Unit> {
    val docPath = "aduan_warga/$aduanId"
    return try {
      requireUserId()
      require(aduanId.isNotBlank()) { "ID aduan tidak valid." }
      require(status in listOf("Baru", "Diproses", "Selesai")) { "Status aduan tidak valid." }
      val cleanTanggapan = tanggapanRt.trim()
      require(cleanTanggapan.length in 1..500) { "Tanggapan wajib diisi." }
      db.collection("aduan_warga")
        .document(aduanId)
        .update(
          mapOf(
            "status" to status,
            "tanggapanRt" to cleanTanggapan,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  // --- INITIAL RT. 01 RW 02 DATA SETUP (EXPLICIT KETUA RT ACTION) ---

  suspend fun seedInitialRtData(): Result<Unit> {
    val docPath = "kartu_keluarga"
    return try {
      val uid = requireUserId()
      val batch = db.batch()
      val cal = Calendar.getInstance()
      val bulan = (cal.get(Calendar.MONTH) + 1).toLong()
      val tahun = cal.get(Calendar.YEAR).toLong()

      val kk1Ref = db.collection("kartu_keluarga").document()
      val kk2Ref = db.collection("kartu_keluarga").document()
      val kk3Ref = db.collection("kartu_keluarga").document()

      batch.set(
        kk1Ref,
        mapOf(
          "noKk" to "3510160101800001",
          "kepalaKeluarga" to "Rudi Setiadi",
          "alamatRumah" to "Jl. Lingkungan RT. 01 RW. 02 No. 01",
          "blokNomor" to "Blok A-01",
          "statusHunian" to "Tetap",
          "aktif" to true,
          "ownerUid" to uid,
          "memberUids" to listOf(uid),
          "rtCode" to RT_CODE_DEFAULT,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.set(
        kk2Ref,
        mapOf(
          "noKk" to "3510160202900002",
          "kepalaKeluarga" to "Budi Santoso",
          "alamatRumah" to "Jl. Lingkungan RT. 01 RW. 02 No. 02",
          "blokNomor" to "Blok A-02",
          "statusHunian" to "Tetap",
          "aktif" to true,
          "ownerUid" to uid,
          "memberUids" to listOf(uid),
          "rtCode" to RT_CODE_DEFAULT,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.set(
        kk3Ref,
        mapOf(
          "noKk" to "3510160303880003",
          "kepalaKeluarga" to "Hendra Wijaya",
          "alamatRumah" to "Jl. Lingkungan RT. 01 RW. 02 No. 05",
          "blokNomor" to "Blok B-01",
          "statusHunian" to "Kontrak",
          "aktif" to true,
          "ownerUid" to uid,
          "memberUids" to listOf(uid),
          "rtCode" to RT_CODE_DEFAULT,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      // Anggota keluarga
      val members = listOf(
        Triple(kk1Ref.id, "Rudi Setiadi" to "3510161505820001", Triple("L", "1982-05-15", "Kepala Keluarga")),
        Triple(kk1Ref.id, "Siti Aminah" to "3510165008850002", Triple("P", "1985-08-10", "Istri")),
        Triple(kk2Ref.id, "Budi Santoso" to "3510162003900003", Triple("L", "1990-03-20", "Kepala Keluarga")),
        Triple(kk2Ref.id, "Dewi Lestari" to "3510166207920004", Triple("P", "1992-07-22", "Istri")),
        Triple(kk2Ref.id, "Arka Pratama" to "3510161011180005", Triple("L", "2018-11-10", "Anak")),
        Triple(kk3Ref.id, "Hendra Wijaya" to "3510160509880006", Triple("L", "1988-09-05", "Kepala Keluarga")),
      )
      for ((kkId, nameNik, details) in members) {
        val wRef = db.collection("warga").document()
        batch.set(
          wRef,
          mapOf(
            "kkId" to kkId,
            "nik" to nameNik.second,
            "namaLengkap" to nameNik.first,
            "jenisKelamin" to details.first,
            "tanggalLahir" to details.second,
            "hubunganKeluarga" to details.third,
            "ownerUid" to uid,
            "memberUids" to listOf(uid),
            "rtCode" to RT_CODE_DEFAULT,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }

      // Saldo Kas Awal + Pengeluaran kebersihan
      val kas1Ref = db.collection("kas_rt").document()
      val kas2Ref = db.collection("kas_rt").document()
      batch.set(
        kas1Ref,
        mapOf(
          "jenisTransaksi" to "Masuk",
          "kategori" to "Saldo Awal Kas",
          "nominal" to 1500000L,
          "keterangan" to "Saldo kas awal kepengurusan RT. 01 RW. 02",
          "tanggalTransaksi" to todayIsoDate(),
          "dicatatOlehUid" to uid,
          "dicatatOlehNama" to KETUA_RT_DEFAULT_NAME,
          "rtCode" to RT_CODE_DEFAULT,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.set(
        kas2Ref,
        mapOf(
          "jenisTransaksi" to "Keluar",
          "kategori" to "Kebersihan & Keamanan",
          "nominal" to 250000L,
          "keterangan" to "Perawatan lampu penerangan jalan & pos kamling RT 01",
          "tanggalTransaksi" to todayIsoDate(),
          "dicatatOlehUid" to uid,
          "dicatatOlehNama" to KETUA_RT_DEFAULT_NAME,
          "rtCode" to RT_CODE_DEFAULT,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      // Tagihan iuran bulan berjalan
      val iuran1Ref = db.collection("iuran_warga").document()
      val iuran2Ref = db.collection("iuran_warga").document()
      batch.set(
        iuran1Ref,
        mapOf(
          "kkId" to kk1Ref.id,
          "kepalaKeluarga" to "Rudi Setiadi",
          "blokNomor" to "Blok A-01",
          "bulan" to bulan,
          "tahun" to tahun,
          "nominal" to 25000L,
          "statusBayar" to "Lunas",
          "kasId" to kas1Ref.id,
          "memberUids" to listOf(uid),
          "rtCode" to RT_CODE_DEFAULT,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.set(
        iuran2Ref,
        mapOf(
          "kkId" to kk2Ref.id,
          "kepalaKeluarga" to "Budi Santoso",
          "blokNomor" to "Blok A-02",
          "bulan" to bulan,
          "tahun" to tahun,
          "nominal" to 25000L,
          "statusBayar" to "Belum Bayar",
          "memberUids" to listOf(uid),
          "rtCode" to RT_CODE_DEFAULT,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      // Pengumuman perdana
      val infoRef = db.collection("pengumuman").document()
      batch.set(
        infoRef,
        mapOf(
          "judul" to "Kerja Bakti Rutin Minggu Pagi RT. 01 RW 02",
          "isi" to "Diharapkan kehadiran seluruh warga RT. 01 RW 02 pada hari Minggu pukul 07.00 WIB untuk kerja bakti pembersihan saluran air dan area pos ronda.",
          "kategori" to "Kerja Bakti",
          "dibuatOlehUid" to uid,
          "dibuatOlehNama" to KETUA_RT_DEFAULT_NAME,
          "rtCode" to RT_CODE_DEFAULT,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      // Contoh pengajuan surat
      val suratRef = db.collection("surat_pengantar").document()
      batch.set(
        suratRef,
        mapOf(
          "userId" to uid,
          "kkId" to kk2Ref.id,
          "namaPemohon" to "Budi Santoso",
          "nikPemohon" to "3510162003900003",
          "noKkPemohon" to "3510160202900002",
          "alamatPemohon" to "Jl. Lingkungan RT. 01 RW. 02 No. 02 (Blok A-02)",
          "jenisSurat" to "Pengantar KTP / KK",
          "keperluan" to "Pembaruan elemen data pekerjaan pada Kartu Keluarga di Disdukcapil",
          "status" to "Menunggu",
          "rtCode" to RT_CODE_DEFAULT,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }
}
