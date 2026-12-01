package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val localeId = Locale.forLanguageTag("id-ID")

fun formatRupiah(nominal: Long): String {
  val formatter = NumberFormat.getNumberInstance(localeId)
  return "Rp ${formatter.format(nominal)}"
}

fun namaBulanIndonesia(bulan: Int): String {
  return when (bulan) {
    1 -> "Januari"
    2 -> "Februari"
    3 -> "Maret"
    4 -> "April"
    5 -> "Mei"
    6 -> "Juni"
    7 -> "Juli"
    8 -> "Agustus"
    9 -> "September"
    10 -> "Oktober"
    11 -> "November"
    12 -> "Desember"
    else -> "Bulan $bulan"
  }
}

fun formatTanggalIndonesia(date: Date?): String {
  if (date == null) return "-"
  val sdf = SimpleDateFormat("dd MMM yyyy", localeId)
  return sdf.format(date)
}

fun todayIsoDate(): String {
  val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
  return sdf.format(Date())
}
