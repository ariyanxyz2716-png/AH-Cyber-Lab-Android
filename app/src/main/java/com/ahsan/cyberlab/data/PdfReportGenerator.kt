package com.ahsan.cyberlab.data

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import java.io.OutputStream

/**
 * PDF report export via android.graphics.pdf.PdfDocument.
 * Reports are written only to a location the user chooses (SAF CreateDocument).
 */
object PdfReportGenerator {

    fun writeReport(context: Context, uri: Uri, title: String, lines: List<String>): Boolean {
        val document = PdfDocument()
        val pageWidth = 595   // A4 at 72 dpi
        val pageHeight = 842
        val margin = 48f
        val titlePaint = Paint().apply {
            color = Color.BLACK
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headingPaint = Paint().apply {
            color = Color.rgb(0x0A, 0x3D, 0x62)
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.BLACK
            textSize = 11f
        }
        val smallPaint = Paint().apply {
            color = Color.GRAY
            textSize = 9f
        }

        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = document.startPage(pageInfo)
        var canvas: Canvas = page.canvas
        var y = margin + 10f

        fun newPage() {
            document.finishPage(page)
            pageNumber++
            pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            page = document.startPage(pageInfo)
            canvas = page.canvas
            y = margin + 10f
        }

        canvas.drawText("AH Cyber Lab — $title", margin, y, titlePaint)
        y += 22f
        canvas.drawText("Generated locally on this device. No data was uploaded.", margin, y, smallPaint)
        y += 28f

        for (line in lines) {
            val paint = if (line.startsWith("# ")) headingPaint else bodyPaint
            val text = line.removePrefix("# ").removePrefix("## ")
            val wrapped = wrapText(text, paint, pageWidth - 2 * margin)
            for (segment in wrapped) {
                if (y > pageHeight - margin) newPage()
                canvas.drawText(segment, margin, y, paint)
                y += if (line.startsWith("# ")) 20f else 16f
            }
            if (line.startsWith("# ")) y += 6f
        }

        canvas.drawText("Page $pageNumber — AH Cyber Lab (local report)", margin, pageHeight - 24f, smallPaint)
        document.finishPage(page)

        return try {
            val out: OutputStream? = context.contentResolver.openOutputStream(uri)
            out?.use { document.writeTo(it) }
            true
        } catch (e: Exception) {
            false
        } finally {
            document.close()
        }
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (paint.measureText(text) <= maxWidth) return listOf(text)
        val words = text.split(" ")
        val result = mutableListOf<String>()
        var current = ""
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = candidate
            } else {
                if (current.isNotEmpty()) result += current
                current = word
            }
        }
        if (current.isNotEmpty()) result += current
        return result.ifEmpty { listOf("") }
    }
}
