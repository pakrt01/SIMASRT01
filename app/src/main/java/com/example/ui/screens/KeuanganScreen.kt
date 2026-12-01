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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.IuranWarga
import com.example.data.model.KasRt
import com.example.data.model.UiState
import com.example.ui.theme.CivicCrimson
import com.example.ui.theme.CivicEmerald
import com.example.ui.theme.HeritageTeal
import com.example.ui.viewmodel.RtViewModel
import com.example.util.decodeBase64ToImageBitmap
import com.example.util.encodeUriToCompressedBase64
import com.example.util.formatRupiah
import com.example.util.namaBulanIndonesia
import com.example.util.todayIsoDate
import java.util.Calendar

@Composable
fun KeuanganScreen(viewModel: RtViewModel, modifier: Modifier = Modifier) {
  val context = LocalContext.current
  val iuranState by viewModel.iuranState.collectAsStateWithLifecycle()
  val kasState by viewModel.kasState.collectAsStateWithLifecycle()
  val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

  val profile = (profileState as? UiState.Success)?.data
  val isKetuaRt = viewModel.isKetuaRtScope || profile?.role in listOf("ketua_rt", "pengurus")

  var selectedTab by remember { mutableIntStateOf(0) } // 0 = Tagihan Iuran, 1 = Buku Kas RT
  var showCatatKasDialog by remember { mutableStateOf(false) }
  var showGenerateIuranDialog by remember { mutableStateOf(false) }
  var proofPreviewIuran by remember { mutableStateOf<IuranWarga?>(null) }
  var confirmLunasTarget by remember { mutableStateOf<IuranWarga?>(null) }
  var uploadTargetId by remember { mutableStateOf<String?>(null) }

  val proofPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      val targetId = uploadTargetId
      if (uri != null && targetId != null) {
        val base64 = encodeUriToCompressedBase64(context, uri)
        if (base64 != null) {
          viewModel.uploadBuktiBayar(targetId, base64)
        }
      }
      uploadTargetId = null
    }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    floatingActionButton = {
      if (isKetuaRt) {
        FloatingActionButton(
          onClick = {
            if (selectedTab == 0) showGenerateIuranDialog = true
            else showCatatKasDialog = true
          },
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
          modifier = Modifier.testTag("fab_keuangan"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = if (selectedTab == 0) Icons.Rounded.CalendarMonth else Icons.Rounded.Add,
              contentDescription = null,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (selectedTab == 0) "Buat Tagihan" else "Catat Kas",
              style = MaterialTheme.typography.labelLarge,
            )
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
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            modifier = Modifier.testTag("tab_tagihan_iuran"),
          ) {
            Text("Tagihan Iuran")
          }
          SegmentedButton(
            selected = selectedTab == 1,
            onClick = { selectedTab = 1 },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            modifier = Modifier.testTag("tab_buku_kas"),
          ) {
            Text("Buku Kas RT")
          }
        }

        if (selectedTab == 0) {
          when (val state = iuranState) {
            is UiState.Loading -> LoadingStateBox("Memuat tagihan iuran...")
            is UiState.Error -> ErrorStateBox(state.message)
            is UiState.Success -> {
              if (state.data.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                  EmptyStateCard(
                    title = "Belum Ada Tagihan Iuran",
                    subtitle =
                      if (isKetuaRt) "Gunakan tombol Buat Tagihan untuk menerbitkan tagihan bulanan ke seluruh KK aktif."
                      else "Tagihan iuran bulanan untuk Kartu Keluarga Anda akan tampil di sini.",
                    action =
                      if (isKetuaRt) {
                        {
                          Button(onClick = { showGenerateIuranDialog = true }) {
                            Text("Buat Tagihan Bulan Ini")
                          }
                        }
                      } else null,
                  )
                }
              } else {
                LazyColumn(
                  contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  items(state.data, key = { it.id }) { iuran ->
                    IuranCardItem(
                      iuran = iuran,
                      isKetuaRt = isKetuaRt,
                      isBusy = isBusy,
                      onUploadProof = {
                        uploadTargetId = iuran.id
                        proofPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                      },
                      onViewProof = { proofPreviewIuran = iuran },
                      onConfirmLunas = { confirmLunasTarget = iuran },
                    )
                  }
                }
              }
            }
          }
        } else {
          when (val state = kasState) {
            is UiState.Loading -> LoadingStateBox("Memuat buku kas RT...")
            is UiState.Error -> ErrorStateBox(state.message)
            is UiState.Success -> {
              val kasList = state.data
              val totalMasuk = kasList.filter { it.jenisTransaksi == "Masuk" }.sumOf { it.nominal }
              val totalKeluar = kasList.filter { it.jenisTransaksi == "Keluar" }.sumOf { it.nominal }
              val saldo = totalMasuk - totalKeluar

              LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                item {
                  KasSummaryBanner(saldo = saldo, masuk = totalMasuk, keluar = totalKeluar)
                }
                if (kasList.isEmpty()) {
                  item {
                    EmptyStateCard(
                      title = "Belum Ada Mutasi Kas",
                      subtitle = "Transaksi kas masuk dan pengeluaran RT. 01 RW 02 akan tercatat transparan di sini.",
                    )
                  }
                } else {
                  items(kasList, key = { it.id }) { kas ->
                    KasMutasiCard(kas = kas)
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (proofPreviewIuran != null) {
    val bmp = remember(proofPreviewIuran?.buktiBayarBase64) {
      decodeBase64ToImageBitmap(proofPreviewIuran?.buktiBayarBase64)
    }
    AlertDialog(
      onDismissRequest = { proofPreviewIuran = null },
      title = { Text("Bukti Pembayaran ${proofPreviewIuran?.kepalaKeluarga}") },
      text = {
        if (bmp != null) {
          Image(
            bitmap = bmp,
            contentDescription = "Bukti pembayaran iuran",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(12.dp)),
          )
        } else {
          Text("Gambar bukti pembayaran tidak tersedia.")
        }
      },
      confirmButton = {
        TextButton(onClick = { proofPreviewIuran = null }) { Text("Tutup") }
      },
    )
  }

  if (confirmLunasTarget != null) {
    val target = confirmLunasTarget!!
    AlertDialog(
      onDismissRequest = { confirmLunasTarget = null },
      title = { Text("Konfirmasi Pembayaran Lunas") },
      text = {
        Text(
          "Tandai iuran ${namaBulanIndonesia(target.bulan.toInt())} ${target.tahun} atas nama KK ${target.kepalaKeluarga} sebesar ${formatRupiah(target.nominal)} sebagai LUNAS dan masukkan otomatis ke Kas RT?"
        )
      },
      confirmButton = {
        Button(
          colors = ButtonDefaults.buttonColors(containerColor = CivicEmerald),
          onClick = {
            viewModel.konfirmasiLunas(target)
            confirmLunasTarget = null
          },
        ) {
          Text("Ya, Konfirmasi Lunas")
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmLunasTarget = null }) { Text("Batal") }
      },
    )
  }

  if (showGenerateIuranDialog) {
    val cal = remember { Calendar.getInstance() }
    var bulanStr by remember { mutableStateOf((cal.get(Calendar.MONTH) + 1).toString()) }
    var tahunStr by remember { mutableStateOf(cal.get(Calendar.YEAR).toString()) }
    var nominalStr by remember { mutableStateOf("25000") }

    AlertDialog(
      onDismissRequest = { showGenerateIuranDialog = false },
      title = { Text("Terbitkan Tagihan Bulanan") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            "Sistem membuat tagihan untuk seluruh KK aktif yang belum ditagih pada periode ini (KK status Kos otomatis 60%).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = bulanStr,
              onValueChange = { bulanStr = it.filter(Char::isDigit).take(2) },
              label = { Text("Bulan (1-12)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = tahunStr,
              onValueChange = { tahunStr = it.filter(Char::isDigit).take(4) },
              label = { Text("Tahun") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier.weight(1f),
            )
          }
          OutlinedTextField(
            value = nominalStr,
            onValueChange = { nominalStr = it.filter(Char::isDigit) },
            label = { Text("Nominal Standar (Rp)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val b = bulanStr.toIntOrNull() ?: return@Button
            val t = tahunStr.toIntOrNull() ?: return@Button
            val nom = nominalStr.toLongOrNull() ?: return@Button
            viewModel.generateTagihanBulanan(b, t, nom)
            showGenerateIuranDialog = false
          }
        ) {
          Text("Buat Tagihan")
        }
      },
      dismissButton = {
        TextButton(onClick = { showGenerateIuranDialog = false }) { Text("Batal") }
      },
    )
  }

  if (showCatatKasDialog) {
    var jenis by remember { mutableStateOf("Keluar") }
    var kategori by remember { mutableStateOf("Kebersihan & Keamanan") }
    var nominalStr by remember { mutableStateOf("") }
    var keterangan by remember { mutableStateOf("") }

    AlertDialog(
      onDismissRequest = { showCatatKasDialog = false },
      title = { Text("Catat Transaksi Kas RT") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
              selected = jenis == "Keluar",
              onClick = { jenis = "Keluar" },
              shape = SegmentedButtonDefaults.itemShape(0, 2),
            ) { Text("Kas Keluar") }
            SegmentedButton(
              selected = jenis == "Masuk",
              onClick = { jenis = "Masuk" },
              shape = SegmentedButtonDefaults.itemShape(1, 2),
            ) { Text("Kas Masuk") }
          }
          OutlinedTextField(
            value = kategori,
            onValueChange = { kategori = it },
            label = { Text("Kategori") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = nominalStr,
            onValueChange = { nominalStr = it.filter(Char::isDigit) },
            label = { Text("Nominal (Rp)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = keterangan,
            onValueChange = { keterangan = it },
            label = { Text("Keterangan") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val nom = nominalStr.toLongOrNull() ?: return@Button
            if (kategori.trim().length >= 2 && keterangan.trim().length >= 2 && nom > 0) {
              viewModel.addKasRt(jenis, kategori, nom, keterangan, todayIsoDate())
              showCatatKasDialog = false
            }
          }
        ) {
          Text("Simpan Kas")
        }
      },
      dismissButton = {
        TextButton(onClick = { showCatatKasDialog = false }) { Text("Batal") }
      },
    )
  }
}

@Composable
private fun IuranCardItem(
  iuran: IuranWarga,
  isKetuaRt: Boolean,
  isBusy: Boolean,
  onUploadProof: () -> Unit,
  onViewProof: () -> Unit,
  onConfirmLunas: () -> Unit,
) {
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
          text = "Iuran ${namaBulanIndonesia(iuran.bulan.toInt())} ${iuran.tahun}",
          style = MaterialTheme.typography.titleMedium,
        )
        StatusBadge(label = iuran.statusBayar)
      }
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "KK ${iuran.kepalaKeluarga} ${iuran.blokNomor?.let { "($it)" } ?: ""}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = formatRupiah(iuran.nominal),
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
      )

      Spacer(modifier = Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
      ) {
        if (!iuran.buktiBayarBase64.isNullOrBlank()) {
          TextButton(onClick = onViewProof) {
            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Lihat Bukti")
          }
        }
        if (iuran.statusBayar != "Lunas") {
          if (!isKetuaRt) {
            Button(
              onClick = onUploadProof,
              enabled = !isBusy,
              modifier = Modifier.height(44.dp).testTag("upload_bukti_${iuran.id}"),
            ) {
              Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(if (iuran.statusBayar == "Belum Bayar") "Unggah Bukti" else "Ganti Bukti")
            }
          } else {
            Button(
              onClick = onConfirmLunas,
              enabled = !isBusy,
              colors = ButtonDefaults.buttonColors(containerColor = CivicEmerald),
              modifier = Modifier.height(44.dp).testTag("konfirmasi_lunas_${iuran.id}"),
            ) {
              Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Konfirmasi Lunas")
            }
          }
        }
      }
    }
  }
}

@Composable
private fun KasSummaryBanner(saldo: Long, masuk: Long, keluar: Long) {
  Card(
    shape = RoundedCornerShape(22.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .background(Brush.linearGradient(listOf(HeritageTeal, CivicEmerald)))
          .padding(20.dp)
    ) {
      Column {
        Text(
          text = "Saldo Kas RT. 01 RW 02 Saat Ini",
          style = MaterialTheme.typography.bodySmall,
          color = Color.White.copy(alpha = 0.8f),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = formatRupiah(saldo),
          style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
          color = Color.White,
        )
        HorizontalDivider(
          modifier = Modifier.padding(vertical = 14.dp),
          color = Color.White.copy(alpha = 0.2f),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Column {
            Text("Total Pemasukan", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
            Text(
              text = formatRupiah(masuk),
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = Color(0xFFB7F4D8),
            )
          }
          Column(horizontalAlignment = Alignment.End) {
            Text("Total Pengeluaran", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
            Text(
              text = formatRupiah(keluar),
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = Color(0xFFFFD8A8),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun KasMutasiCard(kas: KasRt) {
  val isMasuk = kas.jenisTransaksi == "Masuk"
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background((if (isMasuk) CivicEmerald else CivicCrimson).copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (isMasuk) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
          contentDescription = kas.jenisTransaksi,
          tint = if (isMasuk) CivicEmerald else CivicCrimson,
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(kas.kategori, style = MaterialTheme.typography.titleSmall)
        Text(kas.keterangan, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
          text = "${kas.tanggalTransaksi} • Oleh ${kas.dicatatOlehNama}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = "${if (isMasuk) "+" else "-"} ${formatRupiah(kas.nominal)}",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = if (isMasuk) CivicEmerald else CivicCrimson,
      )
    }
  }
}
