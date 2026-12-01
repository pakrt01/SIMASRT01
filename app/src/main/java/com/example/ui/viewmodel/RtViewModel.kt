package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AduanWarga
import com.example.data.model.IuranWarga
import com.example.data.model.KETUA_RT_BOOTSTRAP_EMAIL
import com.example.data.model.KETUA_RT_DEFAULT_NAME
import com.example.data.model.KartuKeluarga
import com.example.data.model.KasRt
import com.example.data.model.Pengumuman
import com.example.data.model.SuratPengantar
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.Warga
import com.example.data.repository.RtRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RtViewModel(
  private val repository: RtRepository,
  val currentUserId: String,
  private val currentUserEmail: String?,
  private val currentDisplayName: String?,
) : ViewModel() {

  val isKetuaRtScope: Boolean =
    currentUserEmail.equals(KETUA_RT_BOOTSTRAP_EMAIL, ignoreCase = true)

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val messages: SharedFlow<String> = _messages.asSharedFlow()

  init {
    viewModelScope.launch {
      val fallbackName =
        if (isKetuaRtScope) KETUA_RT_DEFAULT_NAME
        else currentDisplayName?.takeIf { it.isNotBlank() } ?: "Warga RT 01"
      repository.ensureUserProfile(currentUserId, fallbackName, currentUserEmail)
    }
  }

  private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
    this.map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $label", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat $label"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val userProfile: StateFlow<UiState<UserProfile?>> =
    repository.observeUserProfile(currentUserId).toUiState("profil pengguna")

  val kartuKeluargaState: StateFlow<UiState<List<KartuKeluarga>>> =
    repository.observeKartuKeluarga(currentUserId, isKetuaRtScope).toUiState("Kartu Keluarga")

  val wargaState: StateFlow<UiState<List<Warga>>> =
    repository.observeWarga(currentUserId, isKetuaRtScope).toUiState("data warga")

  val suratState: StateFlow<UiState<List<SuratPengantar>>> =
    repository.observeSurat(currentUserId, isKetuaRtScope).toUiState("surat pengantar")

  val kasState: StateFlow<UiState<List<KasRt>>> =
    repository.observeKasRt(currentUserId).toUiState("kas RT")

  val iuranState: StateFlow<UiState<List<IuranWarga>>> =
    repository.observeIuran(currentUserId, isKetuaRtScope).toUiState("iuran warga")

  val pengumumanState: StateFlow<UiState<List<Pengumuman>>> =
    repository.observePengumuman(currentUserId).toUiState("pengumuman RT")

  val aduanState: StateFlow<UiState<List<AduanWarga>>> =
    repository.observeAduan(currentUserId, isKetuaRtScope).toUiState("aduan warga")

  fun resolvedDisplayName(): String {
    val profile = (userProfile.value as? UiState.Success)?.data
    return profile?.displayName?.takeIf { it.isNotBlank() }
      ?: if (isKetuaRtScope) KETUA_RT_DEFAULT_NAME
      else currentDisplayName?.takeIf { it.isNotBlank() } ?: "Warga RT 01"
  }

  private fun runMutation(successMessage: String, block: suspend () -> Result<Unit>) {
    viewModelScope.launch {
      _isBusy.value = true
      val result = block()
      _isBusy.value = false
      result.fold(
        onSuccess = { _messages.tryEmit(successMessage) },
        onFailure = { e -> _messages.tryEmit(e.localizedMessage ?: "Terjadi kesalahan saat menyimpan data.") },
      )
    }
  }

  fun updateIdentity(displayName: String, nik: String?, noHp: String?) {
    runMutation("Profil warga diperbarui.") {
      repository.updateUserIdentity(currentUserId, displayName, nik, noHp)
    }
  }

  fun createKartuKeluarga(
    noKk: String,
    kepalaKeluarga: String,
    nikKepala: String,
    jenisKelamin: String,
    tanggalLahir: String,
    alamatRumah: String,
    blokNomor: String?,
    statusHunian: String,
    noHp: String?,
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.createKartuKeluargaWithKepala(
          noKk = noKk,
          kepalaKeluarga = kepalaKeluarga,
          nikKepala = nikKepala,
          jenisKelamin = jenisKelamin,
          tanggalLahir = tanggalLahir,
          alamatRumah = alamatRumah,
          blokNomor = blokNomor,
          statusHunian = statusHunian,
          noHp = noHp,
        )
      _isBusy.value = false
      res.fold(
        onSuccess = { _messages.tryEmit("Kartu Keluarga berhasil ditambahkan.") },
        onFailure = { e -> _messages.tryEmit(e.localizedMessage ?: "Gagal menyimpan Kartu Keluarga.") },
      )
    }
  }

  fun addAnggotaKeluarga(
    kk: KartuKeluarga,
    nik: String,
    namaLengkap: String,
    jenisKelamin: String,
    tanggalLahir: String,
    hubunganKeluarga: String,
    noHp: String?,
  ) {
    runMutation("Anggota keluarga berhasil ditambahkan.") {
      repository.addAnggotaKeluarga(kk, nik, namaLengkap, jenisKelamin, tanggalLahir, hubunganKeluarga, noHp)
    }
  }

  fun toggleKkAktif(kkId: String, aktifBaru: Boolean) {
    val label = if (aktifBaru) "Status KK diaktifkan kembali." else "Status KK dinonaktifkan."
    runMutation(label) { repository.toggleKkAktif(kkId, aktifBaru) }
  }

  fun deleteWarga(wargaId: String) {
    runMutation("Data anggota keluarga dihapus.") { repository.deleteWarga(wargaId) }
  }

  fun submitSurat(
    namaPemohon: String,
    nikPemohon: String,
    noKkPemohon: String?,
    kkId: String?,
    alamatPemohon: String,
    jenisSurat: String,
    keperluan: String,
    lampiranBase64: String?,
  ) {
    runMutation("Pengajuan surat pengantar terkirim ke Ketua RT.") {
      repository.submitSuratPengantar(
        namaPemohon = namaPemohon,
        nikPemohon = nikPemohon,
        noKkPemohon = noKkPemohon,
        kkId = kkId,
        alamatPemohon = alamatPemohon,
        jenisSurat = jenisSurat,
        keperluan = keperluan,
        lampiranBase64 = lampiranBase64,
      )
    }
  }

  fun verifikasiSurat(suratId: String, disetujui: Boolean, catatanRt: String?) {
    val currentList = (suratState.value as? UiState.Success)?.data.orEmpty()
    val approvedCount = currentList.count { it.status == "Disetujui" } + 1
    val msg = if (disetujui) "Surat disetujui & nomor surat resmi diterbitkan." else "Pengajuan surat ditolak."
    runMutation(msg) {
      repository.verifikasiSurat(suratId, disetujui, catatanRt, approvedCount)
    }
  }

  fun addKasRt(
    jenisTransaksi: String,
    kategori: String,
    nominal: Long,
    keterangan: String,
    tanggalTransaksi: String,
  ) {
    runMutation("Transaksi Kas RT berhasil dicatat.") {
      repository.addKasRt(
        jenisTransaksi = jenisTransaksi,
        kategori = kategori,
        nominal = nominal,
        keterangan = keterangan,
        tanggalTransaksi = tanggalTransaksi,
        pencatatNama = resolvedDisplayName(),
      )
    }
  }

  fun generateTagihanBulanan(bulan: Int, tahun: Int, nominalStandar: Long) {
    val daftarKk = (kartuKeluargaState.value as? UiState.Success)?.data.orEmpty()
    val existingIuran = (iuranState.value as? UiState.Success)?.data.orEmpty()
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.generateTagihanBulanan(daftarKk, existingIuran, bulan, tahun, nominalStandar)
      _isBusy.value = false
      res.fold(
        onSuccess = { count ->
          val msg =
            if (count > 0) "$count tagihan iuran baru dibuat untuk $bulan/$tahun."
            else "Semua KK aktif sudah memiliki tagihan untuk $bulan/$tahun."
          _messages.tryEmit(msg)
        },
        onFailure = { e -> _messages.tryEmit(e.localizedMessage ?: "Gagal membuat tagihan bulanan.") },
      )
    }
  }

  fun uploadBuktiBayar(iuranId: String, buktiBase64: String) {
    runMutation("Bukti pembayaran berhasil diunggah. Menunggu konfirmasi RT.") {
      repository.uploadBuktiBayarIuran(iuranId, buktiBase64)
    }
  }

  fun konfirmasiLunas(iuran: IuranWarga) {
    runMutation("Iuran ditandai Lunas & otomatis masuk Kas RT.") {
      repository.konfirmasiLunasAtomic(iuran, resolvedDisplayName())
    }
  }

  fun publishPengumuman(judul: String, isi: String, kategori: String) {
    runMutation("Pengumuman RT berhasil diterbitkan.") {
      repository.publishPengumuman(judul, isi, kategori, resolvedDisplayName())
    }
  }

  fun submitAduan(judul: String, deskripsi: String, fotoBuktiBase64: String?) {
    runMutation("Laporan aduan berhasil dikirim ke Pengurus RT.") {
      repository.submitAduan(resolvedDisplayName(), judul, deskripsi, fotoBuktiBase64)
    }
  }

  fun tanggapiAduan(aduanId: String, status: String, tanggapanRt: String) {
    runMutation("Tanggapan aduan warga disimpan.") {
      repository.tanggapiAduan(aduanId, status, tanggapanRt)
    }
  }

  fun seedInitialRtData() {
    runMutation("Data contoh awal RT. 01 RW 02 berhasil dimuat.") {
      repository.seedInitialRtData()
    }
  }

  private companion object {
    const val TAG = "RtViewModel"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
