package com.example.project_scansaji

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.util.LruCache
import android.widget.ImageView
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/** Pemuat gambar sederhana dari link https, dengan cache memori. Tanpa library tambahan. */
object ImageLoader {
    private val cache = LruCache<String, Bitmap>(40)
    private val executor = Executors.newFixedThreadPool(3)
    private val mainHandler = Handler(Looper.getMainLooper())

    fun load(view: ImageView, url: String?, targetPx: Int = 256) {
        view.tag = url
        view.setImageDrawable(null)
        val isData = url?.startsWith("data:image") == true
        if (url.isNullOrBlank() || !(isData || url.startsWith("http"))) return
        // Foto dari galeri berupa teks base64 yang panjang; pakai kunci cache pendek.
        val key = if (isData) "d:${url.length}:${url.hashCode()}" else url
        val cached = cache.get(key)
        if (cached != null) {
            view.setImageBitmap(cached)
            return
        }
        executor.execute {
            val bmp = if (isData) decodeDataUri(url, targetPx) else download(url, targetPx)
            if (bmp != null) cache.put(key, bmp)
            mainHandler.post {
                if (bmp != null && view.tag == url) view.setImageBitmap(bmp)
            }
        }
    }

    private fun decodeDataUri(uri: String, targetPx: Int): Bitmap? {
        return try {
            val bytes = Base64.decode(uri.substringAfter("base64,"), Base64.DEFAULT)
            decodeScaled(bytes, targetPx)
        } catch (e: Exception) {
            null
        }
    }

    private fun download(url: String, targetPx: Int): Bitmap? {
        return try {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            val bytes = conn.inputStream.use { it.readBytes() }
            conn.disconnect()
            decodeScaled(bytes, targetPx)
        } catch (e: Exception) {
            null
        }
    }

    private fun decodeScaled(bytes: ByteArray, targetPx: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= targetPx && bounds.outHeight / (sample * 2) >= targetPx) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        } catch (e: Exception) {
            null
        }
    }
}
