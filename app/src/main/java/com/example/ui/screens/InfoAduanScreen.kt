package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AduanWarga
import com.example.data.model.Pengumuman
import com.example.data.model.UiState
import com.example.ui.viewmodel.RtViewModel
import com.example.util.decodeBase64ToImageBitmap
import com.example.util.encodeUriToCompressedBase64
import com.example.util.formatTanggalIndonesia

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoAduanScreen(viewModel: RtViewModel, modifier: Modifier = Modifier) {
  val context = LocalContext.current
  val pengumumanState by viewModel.pengumumanState.collectAsStateWithLifecycle()
  val aduanState by viewModel.aduanState.collectAsStateWithLifecycle()
  val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

  val profile = (profileState as? UiState.Success)?.data
  val isKetuaRt = viewModel.isKetuaRtScope || profile?.role in listOf("ketua_rt", "pengurus")

  var selectedTab by remember { mutableIntStateOf(0) } // 0 = Pengumuman, 1 = Aduan Warga
  var showBuatPengumuman by remember { mutableStateOf(false) }
  var showTulisAduan by remember { mutableStateOf(false) }
  var tanggapiTarget by remember { mutableStateOf<AduanWarga?>(null) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    floatingActionButton = {
      if (selectedTab == 0 && isKetuaRt) {
        FloatingActionButton(
          onClick = { showBuatPengumuman = true },
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
          modifier = Modifier.testTag("fab_buat_pengumuman"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.AddAlert, contentDescription = "Buat Pengumuman")
            Spacer(modifier = Modifier.width(8.dp))
            Text("Pengumuman", style = MaterialTheme.typography.labelLarge)
          }
        }
      } else if (selectedTab == 1) {
        FloatingActionButton(
          onClick = { showTulisAduan = true },
          containerColor = MaterialTheme.colorScheme.secondary,
          contentColor = MaterialTheme.colorScheme.onSecondary,
          modifier = Modifier.testTag("fab_tulis_aduan"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.EditNote, contentDescription = "Tulis Aduan")
            Spacer(modifier = Modifier.width(8.dp))
            Text("Tulis Aduan", style = MaterialTheme.typography.labelLarge)
          }
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
          SegmentedButton(
            selected = selectedTab == 0,
            onClick = { selectedTab = 0 },
            shape = SegmentedButtonDefaults.itemShape(0, 2),
            modifier = Modifier.testTag("tab_pengumuman"),
          ) {
            Text("Papan Pengumuman")
          }
          SegmentedButton(
            selected = selectedTab == 1,
            onClick = { selectedTab = 1 },
            shape = SegmentedButtonDefaults.itemShape(1, 2),
            modifier = Modifier.testTag("tab_aduan"),
          ) {
            Text("Aduan Warga")
          }
        }

        if (selectedTab == 0) {
          when (val state = pengumumanState) {
            is UiState.Loading -> LoadingStateBox("Memuat papan pengumuman...")
            is UiState.Error -> ErrorStateBox(state.message)
            is UiState.Success -> {
              if (state.data.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                  EmptyStateCard(
                    title = "Belum Ada Pengumuman RT",
                    subtitle = "Informasi kerja bakti, rapat warga, dan pengumuman resmi RT. 01 RW 02 akan tampil di sini.",
                  )
                }
              } else {
                LazyColumn(
                  contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  items(state.data, key = { it.id }) { info ->
                    PengumumanCardItem(info = info)
                  }
                }
              }
            }
          }
        } else {
          when (val state = aduanState) {
            is UiState.Loading -> LoadingStateBox("Memuat aduan warga...")
            is UiState.Error -> ErrorStateBox(state.message)
            is UiState.Success -> {
              if (state.data.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                  EmptyStateCard(
                    title = "Belum Ada Laporan Aduan",
                    subtitle = "Laporkan keluhan fasilitas umum, lampu jalan, atau keamanan lingkungan langsung ke Ketua RT.",
                    action = {
                      Button(onClick = { showTulisAduan = true }) {
                        Text("Kirim Aduan Pertama")
                      }
                    },
                  )
                }
              } else {
                LazyColumn(
                  contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  items(state.data, key = { it.id }) { aduan ->
                    AduanCardItem(
                      aduan = aduan,
                      isKetuaRt = isKetuaRt,
                      isBusy = isBusy,
                      onTanggapi = { tanggapiTarget = aduan },
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showBuatPengumuman) {
    var judul by remember { mutableStateOf("") }
    var isi by remember { mutableStateOf("") }
    var kategori by remember { mutableStateOf("Info Umum") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = { showBuatPengumuman = false }) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("Terbitkan Pengumuman RT", style = MaterialTheme.typography.headlineSmall)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          listOf("Info Umum", "Kerja Bakti", "Rapat RT", "Darurat").forEachIndexed { idx, cat ->
            SegmentedButton(
              selected = kategori == cat,
              onClick = { kategori = cat },
              shape = SegmentedButtonDefaults.itemShape(idx, 4),
            ) {
              Text(cat, maxLines = 1, style = MaterialTheme.typography.labelSmall)
            }
          }
        }
        OutlinedTextField(
          value = judul,
          onValueChange = { judul = it },
          label = { Text("Judul Pengumuman") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = isi,
          onValueChange = { isi = it },
          label = { Text("Isi Pengumuman") },
          minLines = 4,
          modifier = Modifier.fillMaxWidth(),
        )
        if (errorMsg != null) {
          Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        Button(
          onClick = {
            if (judul.trim().length < 2 || isi.trim().length < 2) {
              errorMsg = "Judul dan isi pengumuman wajib diisi."
              return@Button
            }
            viewModel.publishPengumuman(judul, isi, kategori)
            showBuatPengumuman = false
          },
          modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_pengumuman_button"),
        ) {
          Text("Terbitkan Pengumuman")
        }
        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }

  if (showTulisAduan) {
    var judul by remember { mutableStateOf("") }
    var deskripsi by remember { mutableStateOf("") }
    var fotoBase64 by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val picker =
      rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
          fotoBase64 = encodeUriToCompressedBase64(context, uri)
        }
      }

    ModalBottomSheet(onDismissRequest = { showTulisAduan = false }) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("Kirim Aduan / Keluhan Warga", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(
          value = judul,
          onValueChange = { judul = it },
          label = { Text("Judul Laporan") },
          placeholder = { Text("Contoh: Lampu PJU Blok A-05 mati") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = deskripsi,
          onValueChange = { deskripsi = it },
          label = { Text("Detail Keluhan & Lokasi") },
          minLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedButton(
          onClick = {
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          },
          modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
          Icon(Icons.Rounded.CameraAlt, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(if (fotoBase64 != null) "Foto Bukti Terpasang (Ganti)" else "Pilih Foto Bukti (Opsional)")
        }
        if (errorMsg != null) {
          Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        Button(
          onClick = {
            if (judul.trim().length < 2 || deskripsi.trim().length < 3) {
              errorMsg = "Judul dan detail keluhan wajib diisi lengkap."
              return@Button
            }
            viewModel.submitAduan(judul, deskripsi, fotoBase64)
            showTulisAduan = false
          },
          modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_aduan_button"),
        ) {
          Text("Kirim Laporan Aduan")
        }
        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }

  if (tanggapiTarget != null) {
    val target = tanggapiTarget!!
    var status by remember { mutableStateOf(if (target.status == "Baru") "Diproses" else target.status) }
    var tanggapan by remember { mutableStateOf(target.tanggapanRt ?: "") }

    AlertDialog(
      onDismissRequest = { tanggapiTarget = null },
      title = { Text("Tindak Lanjut Aduan Warga") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf("Baru", "Diproses", "Selesai").forEachIndexed { idx, s ->
              SegmentedButton(
                selected = status == s,
                onClick = { status = s },
                shape = SegmentedButtonDefaults.itemShape(idx, 3),
              ) { Text(s) }
            }
          }
          OutlinedTextField(
            value = tanggapan,
            onValueChange = { tanggapan = it },
            label = { Text("Tanggapan Resmi Ketua RT") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (tanggapan.isNotBlank()) {
              viewModel.tanggapiAduan(target.id, status, tanggapan)
              tanggapiTarget = null
            }
          }
        ) {
          Text("Simpan Tanggapan")
        }
      },
      dismissButton = {
        TextButton(onClick = { tanggapiTarget = null }) { Text("Batal") }
      },
    )
  }
}

@Composable
private fun PengumumanCardItem(info: Pengumuman) {
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        StatusBadge(label = info.kategori)
        Text(
          text = formatTanggalIndonesia(info.createdAt?.toDate()),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
      Text(info.judul, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
      Spacer(modifier = Modifier.height(6.dp))
      Text(info.isi, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = "Diterbitkan oleh ${info.dibuatOlehNama}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
      )
    }
  }
}

@Composable
private fun AduanCardItem(
  aduan: AduanWarga,
  isKetuaRt: Boolean,
  isBusy: Boolean,
  onTanggapi: () -> Unit,
) {
  val fotoBmp = remember(aduan.fotoBuktiBase64) { decodeBase64ToImageBitmap(aduan.fotoBuktiBase64) }
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = aduan.judul,
          style = MaterialTheme.typography.titleMedium,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        StatusBadge(label = aduan.status)
      }
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "Pelapor: ${aduan.namaPelapor} • ${formatTanggalIndonesia(aduan.createdAt?.toDate())}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(aduan.deskripsi, style = MaterialTheme.typography.bodySmall)

      if (fotoBmp != null) {
        Spacer(modifier = Modifier.height(10.dp))
        Image(
          bitmap = fotoBmp,
          contentDescription = "Foto bukti aduan",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(12.dp)),
        )
      }

      if (!aduan.tanggapanRt.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "Tanggapan RT: ${aduan.tanggapanRt}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(10.dp),
          )
        }
      }

      if (isKetuaRt) {
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(
            onClick = onTanggapi,
            enabled = !isBusy,
            modifier = Modifier.height(44.dp).testTag("tanggapi_aduan_${aduan.id}"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Tanggapi / Ubah Status")
          }
        }
      }
    }
  }
}
