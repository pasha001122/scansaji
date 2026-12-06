package com.example.project_scansaji

import android.content.Context
import android.graphics.Paint
import android.graphics.RectF
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import java.io.FileOutputStream
import java.io.IOException

/** Mencetak lembar QR lewat layanan cetak Android (printer, atau simpan sebagai PDF). */
object QrPrint {
    /** Satu meja dicetak besar satu halaman; beberapa meja dicetak 4 per halaman (2 x 2). */
    fun print(context: Context, labels: List<String>) {
        if (labels.isEmpty()) return
        val manager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val perPage = if (labels.size == 1) 1 else 4
        manager.print("ScanSaji QR Meja", QrPrintAdapter(context.applicationContext, labels, perPage), null)
    }
}

private class QrPrintAdapter(
    private val ctx: Context,
    private val labels: List<String>,
    private val perPage: Int
) : PrintDocumentAdapter() {

    private var pdf: PrintedPdfDocument? = null
    private val pageCount get() = (labels.size + perPage - 1) / perPage

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        pdf?.close()
        pdf = PrintedPdfDocument(ctx, newAttributes)
        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }
        val info = PrintDocumentInfo.Builder("qr-meja.pdf")
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(pageCount)
            .build()
        callback.onLayoutFinished(info, newAttributes != oldAttributes)
    }

    override fun onWrite(
        pages: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback
    ) {
        val doc = pdf
        if (doc == null) {
            callback.onWriteFailed(null)
            return
        }
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        val columns = if (perPage == 1) 1 else 2
        val rows = if (perPage == 1) 1 else 2

        for (p in 0 until pageCount) {
            if (!inRange(pages, p)) continue
            if (cancellationSignal?.isCanceled == true) {
                callback.onWriteCancelled()
                return
            }
            val page = doc.startPage(p)
            val area = page.info.contentRect
            val cellW = area.width() / columns.toFloat()
            val cellH = area.height() / rows.toFloat()
            val chunk = labels.drop(p * perPage).take(perPage)

            chunk.forEachIndexed { i, label ->
                val poster = QrImages.poster(ctx, label)
                // Muat lembar ke dalam sel tanpa mengubah perbandingan sisinya.
                val pad = 10f
                val scale = minOf((cellW - 2 * pad) / poster.width, (cellH - 2 * pad) / poster.height)
                val w = poster.width * scale
                val h = poster.height * scale
                val left = area.left + (i % columns) * cellW + (cellW - w) / 2f
                val top = area.top + (i / columns) * cellH + (cellH - h) / 2f
                page.canvas.drawBitmap(poster, null, RectF(left, top, left + w, top + h), paint)
                poster.recycle()
            }
            doc.finishPage(page)
        }

        try {
            FileOutputStream(destination.fileDescriptor).use { doc.writeTo(it) }
        } catch (e: IOException) {
            callback.onWriteFailed(e.toString())
            return
        }
        callback.onWriteFinished(pages)
    }

    override fun onFinish() {
        pdf?.close()
        pdf = null
    }

    private fun inRange(pages: Array<out PageRange>, index: Int) =
        pages.any { index >= it.start && index <= it.end }
}
