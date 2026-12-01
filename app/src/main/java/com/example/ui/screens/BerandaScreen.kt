package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.KETUA_RT_DEFAULT_NAME
import com.example.data.model.UiState
import com.example.ui.theme.CivicAmber
import com.example.ui.theme.CivicCrimson
import com.example.ui.theme.CivicEmerald
import com.example.ui.theme.HeritageTeal
import com.example.ui.theme.HeritageTealLight
import com.example.ui.theme.NusantaraTerracotta
import com.example.ui.viewmodel.RtViewModel
import com.example.util.formatRupiah

@Composable
fun BerandaScreen(
  viewModel: RtViewModel,
  onNavigateTab: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
  val kkState by viewModel.kartuKeluargaState.collectAsStateWithLifecycle()
  val wargaState by viewModel.wargaState.collectAsStateWithLifecycle()
  val suratState by viewModel.suratState.collectAsStateWithLifecycle()
  val kasState by viewModel.kasState.collectAsStateWithLifecycle()
  val iuranState by viewModel.iuranState.collectAsStateWithLifecycle()
  val pengumumanState by viewModel.pengumumanState.collectAsStateWithLifecycle()
  val aduanState by viewModel.aduanState.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

  val profile = (profileState as? UiState.Success)?.data
  val isKetuaRt = viewModel.isKetuaRtScope || profile?.role in listOf("ketua_rt", "pengurus")
  val displayName =
    profile?.displayName?.takeIf { it.isNotBlank() }
      ?: if (viewModel.isKetuaRtScope) KETUA_RT_DEFAULT_NAME else "Warga RT 01"

  val kkList = (kkState as? UiState.Success)?.data.orEmpty()
  val wargaList = (wargaState as? UiState.Success)?.data.orEmpty()
  val suratList = (suratState as? UiState.Success)?.data.orEmpty()
  val kasList = (kasState as? UiState.Success)?.data.orEmpty()
  val iuranList = (iuranState as? UiState.Success)?.data.orEmpty()
  val pengumumanList = (pengumumanState as? UiState.Success)?.data.orEmpty()
  val aduanList = (aduanState as? UiState.Success)?.data.orEmpty()

  val totalMasuk = kasList.filter { it.jenisTransaksi == "Masuk" }.sumOf { it.nominal }
  val totalKeluar = kasList.filter { it.jenisTransaksi == "Keluar" }.sumOf { it.nominal }
  val saldoKas = totalMasuk - totalKeluar
  val suratMenunggu = suratList.count { it.status == "Menunggu" }
  val iuranBelumLunas = iuranList.count { it.statusBayar != "Lunas" }
  val aduanBaru = aduanList.count { it.status != "Selesai" }

  var showEditProfileDialog by remember { mutableStateOf(false) }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Hero Identity Card with Banner
      item {
        Card(
          shape = RoundedCornerShape(24.dp),
          elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(modifier = Modifier.fillMaxWidth()) {
            Image(
              painter = painterResource(id = com.example.R.drawable.img_rt_community_banner),
              contentDescription = "Lingkungan RT. 01 RW 02",
              contentScale = ContentScale.Crop,
              modifier = Modifier.matchParentSize(),
            )
            Box(
              modifier =
                Modifier
                  .matchParentSize()
                  .background(
                    Brush.linearGradient(
                      colors = listOf(Color(0xE60B3845), Color(0xCC0F4C5C))
                    )
                  )
            )
            Column(modifier = Modifier.padding(20.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  color = if (isKetuaRt) NusantaraTerracotta else CivicEmerald,
                  shape = RoundedCornerShape(20.dp),
                ) {
                  Text(
                    text = if (isKetuaRt) "KETUA RT. 01 / RW. 02" else "WARGA RT. 01 / RW. 02",
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                  )
                }
                IconButton(
                  onClick = { showEditProfileDialog = true },
                  modifier = Modifier.size(48.dp).testTag("edit_profile_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Ubah Profil Warga",
                    tint = Color.White,
                  )
                }
              }

              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Halo, $displayName",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text =
                  if (profile?.nik?.isNotBlank() == true)
                    "NIK: ${profile.nik} • ${profile.noHp ?: "No. HP belum diisi"}"
                  else "Ketuk ikon pensil untuk melengkapi NIK & No. HP Anda",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.85f),
              )

              Spacer(modifier = Modifier.height(16.dp))

              // Live Pulse Strip
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                HeroPulseChip(
                  label = "Saldo Kas RT",
                  value = formatRupiah(saldoKas),
                  modifier = Modifier.weight(1.3f),
                )
                HeroPulseChip(
                  label = if (isKetuaRt) "KK Aktif" else "Tagihan",
                  value = if (isKetuaRt) "${kkList.count { it.aktif }} KK" else "$iuranBelumLunas Belum Lunas",
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
      }

      // First-time setup card for Ketua RT when data is still empty
      if (isKetuaRt && kkState is UiState.Success && kkList.isEmpty() && kasList.isEmpty()) {
        item {
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.AutoAwesome,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Inisialisasi Cepat Data RT. 01 RW 02",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text =
                  "Database lingkungan masih kosong. Anda dapat langsung mengisi data awal contoh (3 KK warga, saldo kas awal, iuran, pengumuman kerja bakti, dan 1 pengajuan surat) atau menambahkannya satu per satu.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
              Spacer(modifier = Modifier.height(12.dp))
              Button(
                onClick = { viewModel.seedInitialRtData() },
                enabled = !isBusy,
                modifier = Modifier.height(48.dp).testTag("seed_rt_data_button"),
              ) {
                Text("Muat Data Awal RT. 01")
              }
            }
          }
        }
      }

      // Summary Badges Row
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          MetricTile(
            title = "Surat Menunggu",
            value = "$suratMenunggu",
            accent = CivicAmber,
            onClick = { onNavigateTab("surat") },
            modifier = Modifier.weight(1f),
          )
          MetricTile(
            title = "Iuran Aktif",
            value = "$iuranBelumLunas",
            accent = HeritageTealLight,
            onClick = { onNavigateTab("keuangan") },
            modifier = Modifier.weight(1f),
          )
          MetricTile(
            title = if (isKetuaRt) "Total Warga" else "Aduan Aktif",
            value = if (isKetuaRt) "${wargaList.size}" else "$aduanBaru",
            accent = if (isKetuaRt) HeritageTeal else CivicCrimson,
            onClick = { onNavigateTab(if (isKetuaRt) "warga" else "info") },
            modifier = Modifier.weight(1f),
          )
        }
      }

      // 4 Core Action Modules Grid
      item {
        Text(
          text = "Layanan Utama Lingkungan",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }

      item {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            ModuleShortcutCard(
              icon = Icons.Rounded.Description,
              title = if (isKetuaRt) "Verifikasi Surat" else "Surat Pengantar",
              subtitle = if (isKetuaRt) "$suratMenunggu menunggu persetujuan" else "Ajukan & cetak PDF QR",
              iconTint = HeritageTeal,
              onClick = { onNavigateTab("surat") },
              modifier = Modifier.weight(1f).testTag("shortcut_surat"),
            )
            ModuleShortcutCard(
              icon = Icons.Rounded.AccountBalanceWallet,
              title = "Kas & Iuran RT",
              subtitle = "Transparansi & bukti bayar",
              iconTint = CivicEmerald,
              onClick = { onNavigateTab("keuangan") },
              modifier = Modifier.weight(1f).testTag("shortcut_keuangan"),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            ModuleShortcutCard(
              icon = Icons.Rounded.FamilyRestroom,
              title = if (isKetuaRt) "Data Warga & KK" else "Kartu Keluarga",
              subtitle = if (isKetuaRt) "${kkList.size} KK • ${wargaList.size} jiwa" else "Kelola data keluarga Anda",
              iconTint = NusantaraTerracotta,
              onClick = { onNavigateTab("warga") },
              modifier = Modifier.weight(1f).testTag("shortcut_warga"),
            )
            ModuleShortcutCard(
              icon = Icons.Rounded.ReportProblem,
              title = "Info & Aduan",
              subtitle = "${pengumumanList.size} pengumuman • $aduanBaru aduan",
              iconTint = CivicCrimson,
              onClick = { onNavigateTab("info") },
              modifier = Modifier.weight(1f).testTag("shortcut_info"),
            )
          }
        }
      }

      // Latest Announcements Preview
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Pengumuman Terbaru",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
          TextButton(onClick = { onNavigateTab("info") }) {
            Text("Lihat Semua")
          }
        }
      }

      if (pengumumanList.isEmpty()) {
        item {
          EmptyStateCard(
            title = "Belum Ada Pengumuman",
            subtitle = "Pengumuman resmi kerja bakti, rapat RT, dan info warga akan tampil di sini.",
          )
        }
      } else {
        items(pengumumanList.take(2).size) { index ->
          val info = pengumumanList[index]
          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth().clickable { onNavigateTab("info") },
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                StatusBadge(label = info.kategori)
                Icon(
                  imageVector = Icons.Rounded.Campaign,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              Text(info.judul, style = MaterialTheme.typography.titleMedium)
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = info.isi,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
              )
            }
          }
        }
      }
    }
  }

  if (showEditProfileDialog) {
    var nama by remember { mutableStateOf(displayName) }
    var nik by remember { mutableStateOf(profile?.nik ?: "") }
    var noHp by remember { mutableStateOf(profile?.noHp ?: "") }

    AlertDialog(
      onDismissRequest = { showEditProfileDialog = false },
      title = { Text("Profil Identitas Warga") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = nama,
            onValueChange = { nama = it },
            label = { Text("Nama Lengkap") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = nik,
            onValueChange = { if (it.length <= 16) nik = it.filter(Char::isDigit) },
            label = { Text("NIK (16 Digit)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = noHp,
            onValueChange = { if (it.length <= 15) noHp = it },
            label = { Text("No. HP / WhatsApp") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (nama.isNotBlank()) {
              viewModel.updateIdentity(nama, nik, noHp)
              showEditProfileDialog = false
            }
          }
        ) {
          Text("Simpan")
        }
      },
      dismissButton = {
        TextButton(onClick = { showEditProfileDialog = false }) { Text("Batal") }
      },
    )
  }
}

@Composable
private fun HeroPulseChip(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    color = Color.White.copy(alpha = 0.14f),
    shape = RoundedCornerShape(14.dp),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = Color.White,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun MetricTile(
  title: String,
  value: String,
  accent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = modifier.clickable(onClick = onClick),
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Box(
        modifier =
          Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(accent)
      )
      Spacer(modifier = Modifier.height(8.dp))
      Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun ModuleShortcutCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  iconTint: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = modifier.clickable(onClick = onClick),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Box(
        modifier =
          Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(iconTint.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(imageVector = icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(24.dp))
      }
      Spacer(modifier = Modifier.height(12.dp))
      Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
      )
    }
  }
}
