package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CivicAmber
import com.example.ui.theme.CivicAmberContainer
import com.example.ui.theme.CivicCrimson
import com.example.ui.theme.CivicCrimsonContainer
import com.example.ui.theme.CivicEmerald
import com.example.ui.theme.CivicEmeraldContainer
import com.example.ui.theme.OnCivicAmberContainer
import com.example.ui.theme.OnCivicCrimsonContainer
import com.example.ui.theme.OnCivicEmeraldContainer

@Composable
fun StatusBadge(label: String, modifier: Modifier = Modifier) {
  val (bgColor, fgColor) =
    when (label) {
      "Disetujui", "Lunas", "Selesai", "Aktif", "Tetap" ->
        CivicEmeraldContainer to OnCivicEmeraldContainer
      "Menunggu", "Menunggu Verifikasi", "Diproses", "Kerja Bakti", "Kontrak" ->
        CivicAmberContainer to OnCivicAmberContainer
      "Ditolak", "Belum Bayar", "Darurat", "Nonaktif" ->
        CivicCrimsonContainer to OnCivicCrimsonContainer
      else ->
        MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    }

  Surface(
    color = bgColor,
    shape = RoundedCornerShape(20.dp),
    modifier = modifier,
  ) {
    Text(
      text = label,
      color = fgColor,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun LoadingStateBox(message: String = "Memuat data...") {
  Box(
    modifier = Modifier.fillMaxSize().padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun ErrorStateBox(message: String) {
  Box(
    modifier = Modifier.fillMaxSize().padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      color = MaterialTheme.colorScheme.errorContainer,
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Icon(
          imageVector = Icons.Rounded.ErrorOutline,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onErrorContainer,
          modifier = Modifier.size(36.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = message,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onErrorContainer,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@Composable
fun EmptyStateCard(
  title: String,
  subtitle: String,
  showIllustration: Boolean = false,
  action: (@Composable () -> Unit)? = null,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(20.dp),
    tonalElevation = 1.dp,
    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      if (showIllustration) {
        Image(
          painter = painterResource(id = com.example.R.drawable.img_empty_surat),
          contentDescription = title,
          contentScale = ContentScale.Crop,
          modifier =
            Modifier
              .height(140.dp)
              .fillMaxWidth(0.75f)
              .clip(RoundedCornerShape(16.dp)),
        )
        Spacer(modifier = Modifier.height(16.dp))
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      if (action != null) {
        Spacer(modifier = Modifier.height(16.dp))
        action()
      }
    }
  }
}

fun statusAccentColor(status: String): Color =
  when (status) {
    "Disetujui", "Lunas", "Selesai" -> CivicEmerald
    "Menunggu", "Menunggu Verifikasi", "Diproses" -> CivicAmber
    else -> CivicCrimson
  }
