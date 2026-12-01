package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val RT_CODE_DEFAULT = "RT01_RW02"
const val KETUA_RT_BOOTSTRAP_EMAIL = "anvayawijaya@gmail.com"
const val KETUA_RT_DEFAULT_NAME = "Rudi Setiadi"

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val email: String? = null,
  val role: String = "warga",
  val nik: String? = null,
  val noHp: String? = null,
  val kkId: String? = null,
  val rtCode: String = RT_CODE_DEFAULT,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class KartuKeluarga(
  @DocumentId val id: String = "",
  val noKk: String = "",
  val kepalaKeluarga: String = "",
  val alamatRumah: String = "",
  val blokNomor: String? = null,
  val statusHunian: String = "Tetap",
  val aktif: Boolean = true,
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val rtCode: String = RT_CODE_DEFAULT,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Warga(
  @DocumentId val id: String = "",
  val kkId: String = "",
  val nik: String = "",
  val namaLengkap: String = "",
  val jenisKelamin: String = "L",
  val tanggalLahir: String = "",
  val hubunganKeluarga: String = "Kepala Keluarga",
  val noHp: String? = null,
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val rtCode: String = RT_CODE_DEFAULT,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SuratPengantar(
  @DocumentId val id: String = "",
  val userId: String = "",
  val kkId: String? = null,
  val namaPemohon: String = "",
  val nikPemohon: String = "",
  val noKkPemohon: String? = null,
  val alamatPemohon: String = "",
  val jenisSurat: String = "",
  val keperluan: String = "",
  val nomorSurat: String? = null,
  val status: String = "Menunggu",
  val catatanRt: String? = null,
  val lampiranBase64: String? = null,
  val rtCode: String = RT_CODE_DEFAULT,
  val tanggalDisetujui: Timestamp? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class KasRt(
  @DocumentId val id: String = "",
  val jenisTransaksi: String = "Masuk",
  val kategori: String = "",
  val nominal: Long = 0L,
  val keterangan: String = "",
  val tanggalTransaksi: String = "",
  val dicatatOlehUid: String = "",
  val dicatatOlehNama: String = "",
  val rtCode: String = RT_CODE_DEFAULT,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class IuranWarga(
  @DocumentId val id: String = "",
  val kkId: String = "",
  val kepalaKeluarga: String = "",
  val blokNomor: String? = null,
  val bulan: Long = 1L,
  val tahun: Long = 2026L,
  val nominal: Long = 25000L,
  val statusBayar: String = "Belum Bayar",
  val buktiBayarBase64: String? = null,
  val kasId: String? = null,
  val memberUids: List<String> = emptyList(),
  val rtCode: String = RT_CODE_DEFAULT,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Pengumuman(
  @DocumentId val id: String = "",
  val judul: String = "",
  val isi: String = "",
  val kategori: String = "Info Umum",
  val dibuatOlehUid: String = "",
  val dibuatOlehNama: String = "",
  val rtCode: String = RT_CODE_DEFAULT,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AduanWarga(
  @DocumentId val id: String = "",
  val userId: String = "",
  val namaPelapor: String = "",
  val judul: String = "",
  val deskripsi: String = "",
  val fotoBuktiBase64: String? = null,
  val status: String = "Baru",
  val tanggapanRt: String? = null,
  val rtCode: String = RT_CODE_DEFAULT,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)
