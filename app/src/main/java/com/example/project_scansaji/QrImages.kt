package com.example.project_scansaji

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/** Membuat gambar QR dan lembar QR siap cetak untuk satu meja. */
object QrImages {
    private const val POSTER_W = 1080
    private const val POSTER_H = 1500
    private const val BRAND = 0xFFD65A25.toInt()
    private const val TEXT = 0xFF28221E.toInt()
    private const val MUTED = 0xFF6B625B.toInt()

    /** QR persegi hitam-putih dengan sisi [size] piksel. */
    fun qr(text: String, size: Int): Bitmap {
        val hints = hashMapOf<EncodeHintType, Any>(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to 1
        )
        val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints)
        val w = matrix.width
        val h = matrix.height
        val pixels = IntArray(w * h)
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                pixels[row + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    /** Lembar siap cetak: nama kedai, ajakan memindai, QR, dan nomor meja. */
    fun poster(ctx: Context, label: String): Bitmap {
        val bmp = Bitmap.createBitmap(POSTER_W, POSTER_H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.WHITE)

        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 10f
            color = BRAND
        }
        c.drawRoundRect(RectF(30f, 30f, POSTER_W - 30f, POSTER_H - 30f), 48f, 48f, border)

        val cx = POSTER_W / 2f
        drawCentered(c, ctx.getString(R.string.app_name), cx, 190f, 96f, BRAND, true)
        drawCentered(c, ctx.getString(R.string.qr_scan_to_order), cx, 275f, 52f, MUTED, false)

        val qrSize = 800
        val code = qr(TableLabels.urlFor(label), qrSize)
        c.drawBitmap(code, (POSTER_W - qrSize) / 2f, 330f, null)
        code.recycle()

        drawCentered(c, ctx.getString(R.string.table_name, label), cx, 1300f, 140f, TEXT, true)
        drawCentered(c, AppConfig.WEB_URL.removePrefix("https://"), cx, 1395f, 40f, MUTED, false)
        return bmp
    }

    /** Menulis teks rata tengah; ukurannya dikecilkan otomatis bila terlalu lebar. */
    private fun drawCentered(c: Canvas, text: String, cx: Float, baseline: Float, size: Float, color: Int, bold: Boolean) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textAlign = Paint.Align.CENTER
            textSize = size
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
        val maxWidth = POSTER_W - 160f
        val width = paint.measureText(text)
        if (width > maxWidth) paint.textSize = size * maxWidth / width
        c.drawText(text, cx, baseline, paint)
    }
}
