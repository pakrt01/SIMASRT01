package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream
import kotlin.math.max

fun encodeUriToCompressedBase64(context: Context, uri: Uri, maxDimension: Int = 640): String? {
  return try {
    val inputStream = context.contentResolver.openInputStream(uri) ?: return null
    val original = inputStream.use { BitmapFactory.decodeStream(it) } ?: return null

    val scale =
      if (original.width > maxDimension || original.height > maxDimension) {
        maxDimension.toFloat() / max(original.width, original.height).toFloat()
      } else {
        1f
      }
    val targetWidth = (original.width * scale).toInt().coerceAtLeast(1)
    val targetHeight = (original.height * scale).toInt().coerceAtLeast(1)
    val scaled =
      if (scale < 1f) Bitmap.createScaledBitmap(original, targetWidth, targetHeight, true)
      else original

    val outputStream = ByteArrayOutputStream()
    var quality = 72
    scaled.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
    while (outputStream.size() > 140_000 && quality > 30) {
      outputStream.reset()
      quality -= 12
      scaled.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
    }

    if (scaled !== original) scaled.recycle()
    original.recycle()

    Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
  } catch (_: Exception) {
    null
  }
}

fun decodeBase64ToImageBitmap(base64: String?): ImageBitmap? {
  if (base64.isNullOrBlank()) return null
  return try {
    val bytes = Base64.decode(base64, Base64.DEFAULT)
    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
    bitmap.asImageBitmap()
  } catch (_: Exception) {
    null
  }
}
