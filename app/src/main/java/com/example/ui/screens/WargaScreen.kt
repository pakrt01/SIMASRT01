package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Female
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Male
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.KartuKeluarga
import com.example.data.model.UiState
import com.example.data.model.Warga
import com.example.ui.theme.HeritageTeal
import com.example.ui.theme.NusantaraTerracotta
import com.example.ui.viewmodel.RtViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WargaScreen(viewModel: RtViewModel, modifier: Modifier = Modifier) {
  val kkState by viewModel.kartuKeluargaState.collectAsStateWithLifecycle()
  val wargaState by viewModel.wargaState.collectAsStateWithLifecycle()
  val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

  val profile = (profileState as? UiState.Success)?.data
  val isKetuaRt = viewModel.isKetuaRtScope || profile?.role in listOf("ketua_rt", "pengurus")

  var searchQuery by remember { mutableStateOf("") }
  var showAddKkSheet by remember { mutableStateOf(false) }
  var addAnggotaTarget by remember { mutableStateOf<KartuKeluarga?>(null) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showAddKkSheet = true },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.testTag("fab_tambah_kk"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Rounded.GroupAdd, contentDescription = "Tambah Kartu Keluarga")
          Spacer(modifier = Modifier.width(8.dp))
          Text("Tambah KK", style = MaterialTheme.typography.labelLarge)
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
        val kkList = (kkState as? UiState.Success)?.data.orEmpty()
        val wargaList = (wargaState as? UiState.Success)?.data.orEmpty()

        // Demografi Summary Strip
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
          ) {
            DemoStatItem("KK Aktif", "${kkList.count { it.aktif }}", Icons.Rounded.Home)
            DemoStatItem("Total Jiwa", "${wargaList.size}", Icons.Rounded.People)
            DemoStatItem("Laki-laki", "${wargaList.count { it.jenisKelamin == "L" }}", Icons.Rounded.Male)
            DemoStatItem("Perempuan", "${wargaList.count { it.jenisKelamin == "P" }}", Icons.Rounded.Female)
          }
        }

        // Search Bar
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("Cari nama kepala keluarga, No. KK, atau blok...") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Cari warga") },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { searchQuery = "" }) {
                Icon(Icons.Rounded.Clear, contentDescription = "Hapus pencarian")
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier =
            Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 4.dp)
              .testTag("search_warga_input"),
        )

        Spacer(modifier = Modifier.height(6.dp))

        when (val state = kkState) {
          is UiState.Loading -> LoadingStateBox("Memuat data Kartu Keluarga...")
          is UiState.Error -> ErrorStateBox(state.message)
          is UiState.Success -> {
            val filteredKk =
              if (searchQuery.isBlank()) state.data
              else {
                val q = searchQuery.trim().lowercase()
                state.data.filter { kk ->
                  kk.kepalaKeluarga.lowercase().contains(q) ||
                    kk.noKk.lowercase().contains(q) ||
                    (kk.blokNomor?.lowercase()?.contains(q) == true) ||
                    kk.alamatRumah.lowercase().contains(q)
                }
              }

            if (filteredKk.isEmpty()) {
              Box(modifier = Modifier.padding(16.dp)) {
                EmptyStateCard(
                  title = "Belum Ada Data Kartu Keluarga",
                  subtitle = "Tambahkan Kartu Keluarga dan anggota keluarga Anda untuk pendataan RT. 01 RW 02.",
                  action = {
                    Button(onClick = { showAddKkSheet = true }) {
                      Text("Daftarkan Kartu Keluarga")
                    }
                  },
                )
              }
            } else {
              LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                items(filteredKk, key = { it.id }) { kk ->
                  val members = wargaList.filter { it.kkId == kk.id }
                  KartuKeluargaCard(
                    kk = kk,
                    members = members,
                    isKetuaRt = isKetuaRt,
                    isBusy = isBusy,
                    onAddMember = { addAnggotaTarget = kk },
                    onToggleAktif = { viewModel.toggleKkAktif(kk.id, !kk.aktif) },
                    onDeleteMember = { wargaId -> viewModel.deleteWarga(wargaId) },
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAddKkSheet) {
    TambahKkBottomSheet(
      onDismiss = { showAddKkSheet = false },
      onSubmit = { noKk, kepala, nik, jk, tgl, alamat, blok, hunian, noHp ->
        viewModel.createKartuKeluarga(noKk, kepala, nik, jk, tgl, alamat, blok, hunian, noHp)
        showAddKkSheet = false
      },
    )
  }

  if (addAnggotaTarget != null) {
    val target = addAnggotaTarget!!
    TambahAnggotaBottomSheet(
      kk = target,
      onDismiss = { addAnggotaTarget = null },
      onSubmit = { nik, nama, jk, tgl, hub, noHp ->
        viewModel.addAnggotaKeluarga(target, nik, nama, jk, tgl, hub, noHp)
        addAnggotaTarget = null
      },
    )
  }
}

@Composable
private fun DemoStatItem(label: String, value: String, icon: ImageVector) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
    Spacer(modifier = Modifier.height(2.dp))
    Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}

@Composable
private fun KartuKeluargaCard(
  kk: KartuKeluarga,
  members: List<Warga>,
  isKetuaRt: Boolean,
  isBusy: Boolean,
  onAddMember: () -> Unit,
  onToggleAktif: () -> Unit,
  onDeleteMember: (String) -> Unit,
) {
  var expanded by remember { mutableStateOf(false) }

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier
              .size(46.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = kk.blokNomor?.take(6) ?: "RT01",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(kk.kepalaKeluarga, style = MaterialTheme.typography.titleMedium)
            StatusBadge(label = kk.statusHunian)
          }
          Text(
            text = "No. KK: ${kk.noKk}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "${kk.alamatRumah} • ${members.size} jiwa • ${if (kk.aktif) "Aktif" else "Nonaktif"}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(48.dp)) {
          Icon(
            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = if (expanded) "Tutup daftar anggota" else "Lihat anggota keluarga",
          )
        }
      }

      AnimatedVisibility(visible = expanded) {
        Column(modifier = Modifier.padding(top = 10.dp)) {
          HorizontalDivider()
          Spacer(modifier = Modifier.height(8.dp))
          if (members.isEmpty()) {
            Text(
              text = "Belum ada anggota keluarga tercatat.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(vertical = 6.dp),
            )
          } else {
            members.forEach { member ->
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier =
                    Modifier
                      .size(32.dp)
                      .clip(CircleShape)
                      .background(
                        (if (member.jenisKelamin == "L") HeritageTeal else NusantaraTerracotta).copy(alpha = 0.14f)
                      ),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = if (member.jenisKelamin == "L") Icons.Rounded.Male else Icons.Rounded.Female,
                    contentDescription = member.jenisKelamin,
                    tint = if (member.jenisKelamin == "L") HeritageTeal else NusantaraTerracotta,
                    modifier = Modifier.size(18.dp),
                  )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(member.namaLengkap, style = MaterialTheme.typography.titleSmall)
                  Text(
                    text = "${member.hubunganKeluarga} • NIK: ${member.nik} • Lahir: ${member.tanggalLahir}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (member.hubunganKeluarga != "Kepala Keluarga") {
                  IconButton(
                    onClick = { onDeleteMember(member.id) },
                    enabled = !isBusy,
                    modifier = Modifier.size(40.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.DeleteOutline,
                      contentDescription = "Hapus anggota",
                      tint = MaterialTheme.colorScheme.error,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = onAddMember,
              enabled = !isBusy,
              modifier = Modifier.weight(1f).height(44.dp).testTag("add_anggota_${kk.id}"),
            ) {
              Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Tambah Anggota")
            }
            if (isKetuaRt) {
              TextButton(
                onClick = onToggleAktif,
                enabled = !isBusy,
                modifier = Modifier.height(44.dp),
              ) {
                Text(if (kk.aktif) "Nonaktifkan" else "Aktifkan")
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TambahKkBottomSheet(
  onDismiss: () -> Unit,
  onSubmit: (String, String, String, String, String, String, String?, String, String?) -> Unit,
) {
  var noKk by remember { mutableStateOf("") }
  var kepala by remember { mutableStateOf("") }
  var nik by remember { mutableStateOf("") }
  var jk by remember { mutableStateOf("L") }
  var tglLahir by remember { mutableStateOf("1988-05-15") }
  var statusHunian by remember { mutableStateOf("Tetap") }
  var blok by remember { mutableStateOf("") }
  var alamat by remember { mutableStateOf("Jl. Lingkungan RT. 01 RW. 02") }
  var noHp by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text("Tambah Kartu Keluarga (KK)", style = MaterialTheme.typography.headlineSmall)
      OutlinedTextField(
        value = noKk,
        onValueChange = { if (it.length <= 16) noKk = it.filter(Char::isDigit) },
        label = { Text("Nomor KK (16 Digit)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("input_kk_nomor"),
      )
      OutlinedTextField(
        value = kepala,
        onValueChange = { kepala = it },
        label = { Text("Nama Kepala Keluarga") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("input_kk_kepala"),
      )
      OutlinedTextField(
        value = nik,
        onValueChange = { if (it.length <= 16) nik = it.filter(Char::isDigit) },
        label = { Text("NIK Kepala Keluarga (16 Digit)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("input_kk_nik"),
      )

      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
          selected = jk == "L",
          onClick = { jk = "L" },
          shape = SegmentedButtonDefaults.itemShape(0, 2),
        ) { Text("Laki-laki") }
        SegmentedButton(
          selected = jk == "P",
          onClick = { jk = "P" },
          shape = SegmentedButtonDefaults.itemShape(1, 2),
        ) { Text("Perempuan") }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
          value = tglLahir,
          onValueChange = { tglLahir = it },
          label = { Text("Tgl Lahir (YYYY-MM-DD)") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = blok,
          onValueChange = { blok = it },
          label = { Text("Blok / No. Rumah") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
      }

      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        listOf("Tetap", "Kontrak", "Kos").forEachIndexed { idx, option ->
          SegmentedButton(
            selected = statusHunian == option,
            onClick = { statusHunian = option },
            shape = SegmentedButtonDefaults.itemShape(idx, 3),
          ) { Text(option) }
        }
      }

      OutlinedTextField(
        value = alamat,
        onValueChange = { alamat = it },
        label = { Text("Alamat Lengkap") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = noHp,
        onValueChange = { noHp = it },
        label = { Text("No. HP / WhatsApp (Opsional)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      if (errorMsg != null) {
        Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
      }

      Button(
        onClick = {
          if (noKk.length < 5 || kepala.trim().length < 2 || nik.length < 5 || alamat.trim().length < 3 || tglLahir.trim().length < 4) {
            errorMsg = "Lengkapi No. KK, Nama Kepala Keluarga, NIK, Tanggal Lahir, dan Alamat."
            return@Button
          }
          onSubmit(noKk, kepala, nik, jk, tglLahir, alamat, blok.ifBlank { null }, statusHunian, noHp.ifBlank { null })
        },
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_kk_button"),
      ) {
        Text("Simpan Kartu Keluarga")
      }
      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TambahAnggotaBottomSheet(
  kk: KartuKeluarga,
  onDismiss: () -> Unit,
  onSubmit: (String, String, String, String, String, String?) -> Unit,
) {
  val hubunganOptions = listOf("Istri", "Anak", "Orang Tua", "Famili Lain")
  var expanded by remember { mutableStateOf(false) }
  var hubungan by remember { mutableStateOf(hubunganOptions.first()) }
  var nik by remember { mutableStateOf("") }
  var nama by remember { mutableStateOf("") }
  var jk by remember { mutableStateOf("P") }
  var tglLahir by remember { mutableStateOf("1992-01-01") }
  var noHp by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text("Tambah Anggota Keluarga", style = MaterialTheme.typography.headlineSmall)
      Text("KK: ${kk.kepalaKeluarga} (${kk.noKk})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)

      OutlinedTextField(
        value = nik,
        onValueChange = { if (it.length <= 16) nik = it.filter(Char::isDigit) },
        label = { Text("NIK Anggota (16 Digit)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = nama,
        onValueChange = { nama = it },
        label = { Text("Nama Lengkap") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
          value = hubungan,
          onValueChange = {},
          readOnly = true,
          label = { Text("Hubungan Keluarga") },
          trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
          modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
          hubunganOptions.forEach { option ->
            DropdownMenuItem(
              text = { Text(option) },
              onClick = {
                hubungan = option
                expanded = false
              },
            )
          }
        }
      }

      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
          selected = jk == "L",
          onClick = { jk = "L" },
          shape = SegmentedButtonDefaults.itemShape(0, 2),
        ) { Text("Laki-laki") }
        SegmentedButton(
          selected = jk == "P",
          onClick = { jk = "P" },
          shape = SegmentedButtonDefaults.itemShape(1, 2),
        ) { Text("Perempuan") }
      }

      OutlinedTextField(
        value = tglLahir,
        onValueChange = { tglLahir = it },
        label = { Text("Tanggal Lahir (YYYY-MM-DD)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = noHp,
        onValueChange = { noHp = it },
        label = { Text("No. HP (Opsional)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      if (errorMsg != null) {
        Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
      }

      Button(
        onClick = {
          if (nik.length < 5 || nama.trim().length < 2 || tglLahir.trim().length < 4) {
            errorMsg = "Pastikan NIK, Nama Lengkap, dan Tanggal Lahir sudah terisi."
            return@Button
          }
          onSubmit(nik, nama, jk, tglLahir, hubungan, noHp.ifBlank { null })
        },
        modifier = Modifier.fillMaxWidth().height(52.dp),
      ) {
        Text("Simpan Anggota Keluarga")
      }
      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}
