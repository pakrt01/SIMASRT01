package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.KETUA_RT_DEFAULT_NAME
import com.example.data.model.SuratPengantar
import com.example.data.model.UiState
import com.example.ui.theme.CivicCrimson
import com.example.ui.theme.CivicEmerald
import com.example.ui.viewmodel.RtViewModel
import com.example.util.PdfSuratGenerator
import com.example.util.decodeBase64ToImageBitmap
import com.example.util.encodeUriToCompressedBase64
import com.example.util.formatTanggalIndonesia

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuratScreen(viewModel: RtViewModel, modifier: Modifier = Modifier) {
  val suratState by viewModel.suratState.collectAsStateWithLifecycle()
  val kkState by viewModel.kartuKeluargaState.collectAsStateWithLifecycle()
  val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

  val profile = (profileState as? UiState.Success)?.data
  val isKetuaRt = viewModel.isKetuaRtScope || profile?.role in listOf("ketua_rt", "pengurus")
  val kkList = (kkState as? UiState.Success)?.data.orEmpty()

  var selectedFilter by remember { mutableStateOf("Semua") }
  var showAjukanSheet by remember { mutableStateOf(false) }
  var previewSurat by remember { mutableStateOf<SuratPengantar?>(null) }
  var rejectTarget by remember { mutableStateOf<SuratPengantar?>(null) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showAjukanSheet = true },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.testTag("fab_ajukan_surat"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Rounded.Add, contentDescription = "Ajukan Surat")
          Spacer(modifier = Modifier.width(8.dp))
          Text("Ajukan Surat", style = MaterialTheme.typography.labelLarge)
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
        // Filter Chips
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(listOf("Semua", "Menunggu", "Disetujui", "Ditolak")) { filter ->
            FilterChip(
              selected = selectedFilter == filter,
              onClick = { selectedFilter = filter },
              label = { Text(filter) },
              modifier = Modifier.testTag("filter_surat_$filter"),
            )
          }
        }

        when (val state = suratState) {
          is UiState.Loading -> LoadingStateBox("Memuat surat pengantar...")
          is UiState.Error -> ErrorStateBox(state.message)
          is UiState.Success -> {
            val filtered =
              if (selectedFilter == "Semua") state.data
              else state.data.filter { it.status == selectedFilter }

            if (filtered.isEmpty()) {
              Box(modifier = Modifier.padding(16.dp)) {
                EmptyStateCard(
                  title = "Belum Ada Surat Pengantar",
                  subtitle =
                    if (isKetuaRt) "Pengajuan surat pengantar dari warga RT. 01 akan muncul di sini."
                    else "Ajukan surat pengantar KTP, KK, Domisili, atau SKTM secara online tanpa antre.",
                  showIllustration = true,
                  action = {
                    Button(onClick = { showAjukanSheet = true }) {
                      Text("Buat Pengajuan Surat")
                    }
                  },
                )
              }
            } else {
              LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                items(filtered, key = { it.id }) { surat ->
                  SuratCardItem(
                    surat = surat,
                    isKetuaRt = isKetuaRt,
                    isBusy = isBusy,
                    onApprove = {
                      viewModel.verifikasiSurat(
                        suratId = surat.id,
                        disetujui = true,
                        catatanRt = "Disetujui secara elektronik oleh Ketua RT. 01",
                      )
                    },
                    onReject = { rejectTarget = surat },
                    onOpenPdfPreview = { previewSurat = surat },
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAjukanSheet) {
    val defaultKk = kkList.firstOrNull()
    AjukanSuratModal(
      defaultNama = profile?.displayName ?: "",
      defaultNik = profile?.nik ?: "",
      defaultNoKk = defaultKk?.noKk ?: "",
      defaultKkId = defaultKk?.id,
      defaultAlamat = defaultKk?.let { "${it.alamatRumah} (${it.blokNomor ?: "-"})" } ?: "RT. 01 RW 02",
      onDismiss = { showAjukanSheet = false },
      onSubmit = { nama, nik, noKk, kkId, alamat, jenis, keperluan, lampiran ->
        viewModel.submitSurat(nama, nik, noKk, kkId, alamat, jenis, keperluan, lampiran)
        showAjukanSheet = false
      },
    )
  }

  if (rejectTarget != null) {
    var alasan by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { rejectTarget = null },
      title = { Text("Tolak Pengajuan Surat") },
      text = {
        OutlinedTextField(
          value = alasan,
          onValueChange = { alasan = it },
          label = { Text("Catatan / Alasan Penolakan") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          colors = ButtonDefaults.buttonColors(containerColor = CivicCrimson),
          onClick = {
            val target = rejectTarget ?: return@Button
            viewModel.verifikasiSurat(
              suratId = target.id,
              disetujui = false,
              catatanRt = alasan.ifBlank { "Data belum lengkap, mohon perbaiki pengajuan." },
            )
            rejectTarget = null
          },
        ) {
          Text("Tolak Surat")
        }
      },
      dismissButton = {
        TextButton(onClick = { rejectTarget = null }) { Text("Batal") }
      },
    )
  }

  if (previewSurat != null) {
    SuratPdfQrBottomSheet(
      surat = previewSurat!!,
      onDismiss = { previewSurat = null },
    )
  }
}

@Composable
private fun SuratCardItem(
  surat: SuratPengantar,
  isKetuaRt: Boolean,
  isBusy: Boolean,
  onApprove: () -> Unit,
  onReject: () -> Unit,
  onOpenPdfPreview: () -> Unit,
) {
  val lampiranBitmap = remember(surat.lampiranBase64) { decodeBase64ToImageBitmap(surat.lampiranBase64) }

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
          text = surat.jenisSurat,
          style = MaterialTheme.typography.titleMedium,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        StatusBadge(label = surat.status)
      }

      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "Pemohon: ${surat.namaPemohon} • NIK ${surat.nikPemohon}",
        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = "Keperluan: ${surat.keperluan}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      if (!surat.nomorSurat.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = "No. Surat: ${surat.nomorSurat}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      if (!surat.catatanRt.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Catatan RT: ${surat.catatanRt}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (lampiranBitmap != null) {
        Spacer(modifier = Modifier.height(10.dp))
        Image(
          bitmap = lampiranBitmap,
          contentDescription = "Lampiran pendukung surat",
          contentScale = ContentScale.Crop,
          modifier =
            Modifier
              .fillMaxWidth()
              .height(120.dp)
              .clip(RoundedCornerShape(12.dp)),
        )
      }

      Spacer(modifier = Modifier.height(12.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
      ) {
        if (isKetuaRt && surat.status == "Menunggu") {
          OutlinedButton(
            onClick = onReject,
            enabled = !isBusy,
            modifier = Modifier.height(44.dp).testTag("reject_surat_${surat.id}"),
          ) {
            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Tolak")
          }
          Button(
            onClick = onApprove,
            enabled = !isBusy,
            colors = ButtonDefaults.buttonColors(containerColor = CivicEmerald),
            modifier = Modifier.height(44.dp).testTag("approve_surat_${surat.id}"),
          ) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Setujui & QR")
          }
        }
        if (surat.status == "Disetujui") {
          Button(
            onClick = onOpenPdfPreview,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier.height(44.dp).testTag("open_pdf_${surat.id}"),
          ) {
            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Lihat & Cetak PDF")
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AjukanSuratModal(
  defaultNama: String,
  defaultNik: String,
  defaultNoKk: String,
  defaultKkId: String?,
  defaultAlamat: String,
  onDismiss: () -> Unit,
  onSubmit: (String, String, String?, String?, String, String, String, String?) -> Unit,
) {
  val context = LocalContext.current
  val jenisOptions = listOf(
    "Pengantar KTP / KK",
    "Surat Keterangan Domisili",
    "Surat Keterangan Tidak Mampu (SKTM)",
    "Pengantar Izin Usaha",
    "Pengantar Nikah (N1-N4)",
    "Surat Keterangan Kematian",
  )

  var expanded by remember { mutableStateOf(false) }
  var jenisSurat by remember { mutableStateOf(jenisOptions.first()) }
  var nama by remember { mutableStateOf(defaultNama) }
  var nik by remember { mutableStateOf(defaultNik) }
  var noKk by remember { mutableStateOf(defaultNoKk) }
  var alamat by remember { mutableStateOf(defaultAlamat) }
  var keperluan by remember { mutableStateOf("") }
  var lampiranBase64 by remember { mutableStateOf<String?>(null) }
  var validationError by remember { mutableStateOf<String?>(null) }

  val photoPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        lampiranBase64 = encodeUriToCompressedBase64(context, uri)
      }
    }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text("Ajukan Surat Pengantar RT", style = MaterialTheme.typography.headlineSmall)

      ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
          value = jenisSurat,
          onValueChange = {},
          readOnly = true,
          label = { Text("Jenis Surat") },
          trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
          modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
          jenisOptions.forEach { option ->
            DropdownMenuItem(
              text = { Text(option) },
              onClick = {
                jenisSurat = option
                expanded = false
              },
            )
          }
        }
      }

      OutlinedTextField(
        value = nama,
        onValueChange = { nama = it },
        label = { Text("Nama Lengkap Pemohon") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("input_surat_nama"),
      )

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
          value = nik,
          onValueChange = { if (it.length <= 16) nik = it.filter(Char::isDigit) },
          label = { Text("NIK (16 Digit)") },
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("input_surat_nik"),
        )
        OutlinedTextField(
          value = noKk,
          onValueChange = { if (it.length <= 16) noKk = it.filter(Char::isDigit) },
          label = { Text("No. KK (Opsional)") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
      }

      OutlinedTextField(
        value = alamat,
        onValueChange = { alamat = it },
        label = { Text("Alamat Rumah (RT 01 RW 02)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      OutlinedTextField(
        value = keperluan,
        onValueChange = { keperluan = it },
        label = { Text("Keperluan Surat") },
        placeholder = { Text("Contoh: Pengurusan e-KTP baru di Disdukcapil") },
        minLines = 2,
        modifier = Modifier.fillMaxWidth().testTag("input_surat_keperluan"),
      )

      OutlinedButton(
        onClick = {
          photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        modifier = Modifier.fillMaxWidth().height(48.dp),
      ) {
        Icon(Icons.Rounded.AttachFile, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(if (lampiranBase64 != null) "Lampiran Foto Terpasang (Ganti)" else "Lampirkan Foto KTP/KK (Opsional)")
      }

      if (validationError != null) {
        Text(
          text = validationError!!,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
        )
      }

      Button(
        onClick = {
          if (nama.trim().length < 2 || nik.trim().length < 5 || alamat.trim().length < 2 || keperluan.trim().length < 3) {
            validationError = "Pastikan nama, NIK, alamat, dan keperluan surat terisi lengkap."
            return@Button
          }
          onSubmit(
            nama,
            nik,
            noKk.ifBlank { null },
            defaultKkId,
            alamat,
            jenisSurat,
            keperluan,
            lampiranBase64,
          )
        },
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_surat_button"),
      ) {
        Text("Kirim Pengajuan Surat")
      }
      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SuratPdfQrBottomSheet(surat: SuratPengantar, onDismiss: () -> Unit) {
  val context = LocalContext.current
  val qrBitmap = remember(surat.id, surat.nomorSurat) {
    PdfSuratGenerator.generateQrBitmap(PdfSuratGenerator.buildValidationPayload(surat), 300).asImageBitmap()
  }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Surface(
        color = Color(0xFFFFFDF9),
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = "RUKUN TETANGGA 01 / RUKUN WARGA 02",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = Color(0xFF182226),
            textAlign = TextAlign.Center,
          )
          Text(
            text = "SURAT PENGANTAR RESMI",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = Color(0xFF0F4C5C),
          )
          Text(
            text = "Nomor: ${surat.nomorSurat ?: "-"}",
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFF566368),
          )
          HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

          PdfFieldRow("Nama Lengkap", surat.namaPemohon)
          PdfFieldRow("NIK", surat.nikPemohon)
          PdfFieldRow("No. KK", surat.noKkPemohon ?: "-")
          PdfFieldRow("Alamat", surat.alamatPemohon)
          PdfFieldRow("Jenis Surat", surat.jenisSurat)
          PdfFieldRow("Keperluan", surat.keperluan)

          Spacer(modifier = Modifier.height(14.dp))
          Box(
            modifier =
              Modifier
                .background(Color.White, RoundedCornerShape(12.dp))
                .padding(8.dp)
          ) {
            Image(
              bitmap = qrBitmap,
              contentDescription = "QR Code Validasi Surat",
              modifier = Modifier.size(130.dp),
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFF0F4C5C))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Ditandatangani Elektronik oleh $KETUA_RT_DEFAULT_NAME",
              style = MaterialTheme.typography.labelSmall,
              color = Color(0xFF0F4C5C),
            )
          }
          Text(
            text = "Tanggal Terbit: ${formatTanggalIndonesia(surat.tanggalDisetujui?.toDate() ?: surat.updatedAt?.toDate())}",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF566368),
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = {
            val file = PdfSuratGenerator.createSuratPdfFile(context, surat)
            PdfSuratGenerator.sharePdf(context, file)
          },
          modifier = Modifier.weight(1f).height(48.dp),
        ) {
          Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Bagikan PDF")
        }
        Button(
          onClick = {
            val file = PdfSuratGenerator.createSuratPdfFile(context, surat)
            PdfSuratGenerator.printPdf(context, file, "Surat_${surat.nomorSurat ?: surat.id}")
          },
          modifier = Modifier.weight(1f).height(48.dp),
        ) {
          Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Cetak / Simpan")
        }
      }
      Spacer(modifier = Modifier.height(20.dp))
    }
  }
}

@Composable
private fun PdfFieldRow(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = Color(0xFF566368),
      modifier = Modifier.width(96.dp),
    )
    Text(": ", style = MaterialTheme.typography.bodySmall, color = Color(0xFF566368))
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
      color = Color(0xFF182226),
      modifier = Modifier.weight(1f),
    )
  }
}
