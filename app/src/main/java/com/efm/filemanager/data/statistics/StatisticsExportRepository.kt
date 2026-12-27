package com.efm.filemanager.data.statistics

import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

private const val PDF_PAGE_WIDTH = 595
private const val PDF_PAGE_HEIGHT = 842
private const val PDF_MARGIN = 40f
private const val PDF_LINE_HEIGHT = 20f
private const val PDF_TITLE_LINE_HEIGHT = 30f
private const val PDF_TEXT_SIZE = 12f
private const val PDF_TITLE_TEXT_SIZE = 16f

/**
 * Statistics' own export, kept separate from [StatisticsRepository] rather than growing its
 * already busier constructor -- a plain Keystore-free [Context] dependency this repository would
 * otherwise be the only one of [StatisticsRepository]'s callers to need. No new Gradle dependency
 * for either format: CSV is a plain string write, same [android.content.ContentResolver] pattern
 * every other export in this app already uses, and PDF generation is `android.graphics.pdf.PdfDocument`
 * -- the same SDK package [com.efm.filemanager.data.preview.PdfPageRenderer] already uses for the
 * read side (`PdfRenderer`), just the write side of it.
 */
class StatisticsExportRepository
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        suspend fun exportCsv(
            uri: Uri,
            csv: String,
        ) = withContext(Dispatchers.IO) {
            context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray()) }
        }

        suspend fun exportPdf(
            uri: Uri,
            title: String,
            lines: List<String>,
        ) = withContext(Dispatchers.IO) {
            val document = PdfDocument()
            writePages(document, title, lines)
            context.contentResolver.openOutputStream(uri)?.use { document.writeTo(it) }
            document.close()
        }

        private fun writePages(
            document: PdfDocument,
            title: String,
            lines: List<String>,
        ) {
            val titlePaint = Paint().apply { textSize = PDF_TITLE_TEXT_SIZE }
            val linePaint = Paint().apply { textSize = PDF_TEXT_SIZE }
            val usableHeight = PDF_PAGE_HEIGHT - 2 * PDF_MARGIN - PDF_TITLE_LINE_HEIGHT
            val linesPerPage = (usableHeight / PDF_LINE_HEIGHT).toInt().coerceAtLeast(1)
            val pages = if (lines.isEmpty()) listOf(emptyList()) else lines.chunked(linesPerPage)
            pages.forEachIndexed { pageIndex, pageLines ->
                val pageInfo = PdfDocument.PageInfo.Builder(PDF_PAGE_WIDTH, PDF_PAGE_HEIGHT, pageIndex + 1).create()
                val page = document.startPage(pageInfo)
                var y = PDF_MARGIN + PDF_TITLE_LINE_HEIGHT
                if (pageIndex == 0) page.canvas.drawText(title, PDF_MARGIN, PDF_MARGIN + PDF_TITLE_TEXT_SIZE, titlePaint)
                pageLines.forEach { line ->
                    page.canvas.drawText(line, PDF_MARGIN, y, linePaint)
                    y += PDF_LINE_HEIGHT
                }
                document.finishPage(page)
            }
        }
    }

/**
 * Pure (no Android types) -- quotes a field only when it needs it (contains a comma, quote, or
 * newline), doubling any embedded quote, the standard minimal CSV escaping rule.
 */
internal fun List<Pair<String, String>>.toCsv(): String {
    val header = "Metric,Value"
    val rows = joinToString(separator = "\n") { (label, value) -> "${csvField(label)},${csvField(value)}" }
    return if (isEmpty()) header else "$header\n$rows"
}

private fun csvField(value: String): String =
    if (value.contains(',') || value.contains('"') || value.contains('\n')) {
        "\"${value.replace("\"", "\"\"")}\""
    } else {
        value
    }
