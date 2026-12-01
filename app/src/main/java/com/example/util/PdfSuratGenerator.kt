package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.data.model.KETUA_RT_DEFAULT_NAME
import com.example.data.model.SuratPengantar
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object PdfSuratGenerator {

  fun buildValidationPayload(surat: SuratPengantar): String {
    val nomor = surat.nomorSurat ?: "DRAFT"
    return "SAH-RT01-RW02|NO:$nomor|NAMA:${surat.namaPemohon}|NIK:${surat.nikPemohon}|JENIS:${surat.jenisSurat}|KETUA:$KETUA_RT_DEFAULT_NAME"
  }

  fun generateQrBitmap(content: String, sizePx: Int = 280): Bitmap {
    val hints = mapOf(EncodeHintType.MARGIN to 1)
    val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    for (x in 0 until sizePx) {
      for (y in 0 until sizePx) {
        bitmap.setPixel(x, y, if (bitMatrix[x, y]) Color.BLACK else Color.WHITE)
      }
    }
    return bitmap
  }

  fun createSuratPdfFile(context: Context, surat: SuratPengantar): File {
    val dir = File(context.cacheDir, "surat_pdf").apply { mkdirs() }
    val safeName = (surat.nomorSurat ?: surat.id).replace(Regex("[^a-zA-Z0-9_-]"), "_")
    val pdfFile = File(dir, "Surat_Pengantar_$safeName.pdf")

    val document = PdfDocument()
    // A4 at 72 DPI: 595 x 842
    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
    val page = document.startPage(pageInfo)
    val canvas = page.canvas

    val titlePaint = Paint().apply {
      color = Color.BLACK
      textSize = 14f
      typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
    }
    val subtitlePaint = Paint().apply {
      color = Color.BLACK
      textSize = 11f
      typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
      textAlign = Paint.Align.CENTER
    }
    val headingPaint = Paint().apply {
      color = Color.BLACK
      textSize = 13f
      typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
      isUnderlineText = true
    }
    val bodyPaint = Paint().apply {
      color = Color.BLACK
      textSize = 11.5f
      typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
    }
    val boldBodyPaint = Paint().apply {
      color = Color.BLACK
      textSize = 11.5f
      typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    val linePaint = Paint().apply {
      color = Color.BLACK
      strokeWidth = 2f
    }

    val centerX = 595f / 2f
    var y = 58f

    // KOP SURAT
    canvas.drawText("RUKUN TETANGGA 01 / RUKUN WARGA 02", centerX, y, titlePaint)
    y += 18f
    canvas.drawText("SEKRETARIAT LINGKUNGAN RT. 01 RW. 02", centerX, y, titlePaint)
    y += 16f
    canvas.drawText("Sistem Administrasi Warga Terpadu RT. 01 RW. 02", centerX, y, subtitlePaint)
    y += 12f
    canvas.drawLine(50f, y, 545f, y, linePaint)
    linePaint.strokeWidth = 0.8f
    canvas.drawLine(50f, y + 3f, 545f, y + 3f, linePaint)

    y += 34f
    canvas.drawText("SURAT PENGANTAR", centerX, y, headingPaint)
    y += 18f
    val nomorPaint = Paint(bodyPaint).apply { textAlign = Paint.Align.CENTER }
    canvas.drawText("Nomor: ${surat.nomorSurat ?: "-"}", centerX, y, nomorPaint)

    y += 32f
    canvas.drawText(
      "Yang bertanda tangan di bawah ini, Ketua Rukun Tetangga (RT) 01 RW 02,",
      55f,
      y,
      bodyPaint,
    )
    y += 18f
    canvas.drawText("dengan ini menerangkan bahwa:", 55f, y, bodyPaint)

    y += 28f
    val rows = listOf(
      "Nama Lengkap" to surat.namaPemohon.uppercase(),
      "NIK" to surat.nikPemohon,
      "Nomor KK" to (surat.noKkPemohon?.ifBlank { "-" } ?: "-"),
      "Alamat" to surat.alamatPemohon,
      "Jenis Pengantar" to surat.jenisSurat,
      "Keperluan" to surat.keperluan,
    )

    for ((label, value) in rows) {
      canvas.drawText(label, 70f, y, bodyPaint)
      canvas.drawText(":", 195f, y, bodyPaint)
      val lines = wrapText(value, 320f, boldBodyPaint)
      lines.forEachIndexed { idx, line ->
        canvas.drawText(line, 210f, y + (idx * 17f), if (label == "Nama Lengkap" || label == "Jenis Pengantar") boldBodyPaint else bodyPaint)
      }
      y += (lines.size.coerceAtLeast(1) * 18f) + 6f
    }

    y += 14f
    canvas.drawText(
      "Orang tersebut di atas adalah benar-benar warga kami yang berdomisili di lingkungan RT. 01 RW. 02.",
      55f,
      y,
      bodyPaint,
    )
    y += 20f
    canvas.drawText(
      "Demikian Surat Pengantar ini dibuat dengan sebenarnya untuk dipergunakan sebagaimana mestinya.",
      55f,
      y,
      bodyPaint,
    )

    // Signature + QR Code block
    y += 45f
    val signCenterX = 430f
    val signCenterPaint = Paint(bodyPaint).apply { textAlign = Paint.Align.CENTER }
    val signBoldPaint = Paint(boldBodyPaint).apply {
      textAlign = Paint.Align.CENTER
      isUnderlineText = true
    }

    val tglText = formatTanggalIndonesia(surat.tanggalDisetujui?.toDate() ?: surat.updatedAt?.toDate())
    canvas.drawText("Ditetapkan tanggal $tglText", signCenterX, y, signCenterPaint)
    y += 16f
    canvas.drawText("Ketua RT. 01 / RW. 02", signCenterX, y, signCenterPaint)

    y += 12f
    val qrBitmap = generateQrBitmap(buildValidationPayload(surat), 100)
    canvas.drawBitmap(qrBitmap, signCenterX - 50f, y, null)
    qrBitmap.recycle()

    y += 116f
    canvas.drawText(KETUA_RT_DEFAULT_NAME.uppercase(), signCenterX, y, signBoldPaint)
    y += 14f
    val smallNote = Paint(subtitlePaint).apply {
      textSize = 9f
      textAlign = Paint.Align.CENTER
    }
    canvas.drawText("Ditandatangani secara elektronik", signCenterX, y, smallNote)

    // Footer verification note
    val footerPaint = Paint().apply {
      color = Color.DKGRAY
      textSize = 8.5f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    canvas.drawLine(50f, 775f, 545f, 775f, linePaint)
    canvas.drawText(
      "* Dokumen ini sah dan diterbitkan secara elektronik melalui Aplikasi Warga RT. 01 RW. 02.",
      55f,
      792f,
      footerPaint,
    )
    canvas.drawText(
      "Pindai QR Code untuk memverifikasi nomor surat dan identitas warga pemohon.",
      55f,
      805f,
      footerPaint,
    )

    document.finishPage(page)
    FileOutputStream(pdfFile).use { out -> document.writeTo(out) }
    document.close()
    return pdfFile
  }

  private fun wrapText(text: String, maxWidth: Float, paint: Paint): List<String> {
    val words = text.split(" ")
    val lines = mutableListOf<String>()
    var currentLine = ""
    for (word in words) {
      val candidate = if (currentLine.isEmpty()) word else "$currentLine $word"
      if (paint.measureText(candidate) <= maxWidth) {
        currentLine = candidate
      } else {
        if (currentLine.isNotEmpty()) lines.add(currentLine)
        currentLine = word
      }
    }
    if (currentLine.isNotEmpty()) lines.add(currentLine)
    return if (lines.isEmpty()) listOf("-") else lines
  }

  fun sharePdf(context: Context, pdfFile: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    context.startActivity(Intent.createChooser(intent, "Bagikan / Buka Surat PDF"))
  }

  fun printPdf(context: Context, pdfFile: File, jobName: String) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
    val adapter =
      object : PrintDocumentAdapter() {
        override fun onLayout(
          oldAttributes: PrintAttributes?,
          newAttributes: PrintAttributes?,
          cancellationSignal: CancellationSignal?,
          callback: LayoutResultCallback?,
          extras: Bundle?,
        ) {
          if (cancellationSignal?.isCanceled == true) {
            callback?.onLayoutCancelled()
            return
          }
          val info =
            PrintDocumentInfo.Builder(pdfFile.name)
              .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
              .setPageCount(1)
              .build()
          callback?.onLayoutFinished(info, true)
        }

        override fun onWrite(
          pages: Array<out PageRange>?,
          destination: ParcelFileDescriptor?,
          cancellationSignal: CancellationSignal?,
          callback: WriteResultCallback?,
        ) {
          try {
            FileInputStream(pdfFile).use { input ->
              FileOutputStream(destination?.fileDescriptor).use { output ->
                input.copyTo(output)
              }
            }
            callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
          } catch (e: Exception) {
            callback?.onWriteFailed(e.message)
          }
        }
      }
    printManager.print(jobName, adapter, PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build())
  }
}
