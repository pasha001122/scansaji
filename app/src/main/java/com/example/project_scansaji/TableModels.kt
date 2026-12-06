package com.example.project_scansaji

import android.net.Uri
import com.google.firebase.firestore.DocumentSnapshot

/** Pengaturan yang dipakai lintas layar. Ganti WEB_URL jika alamat hosting berubah. */
object AppConfig {
    const val WEB_URL = "https://scansaji.web.app"
}

data class TableItem(val label: String) {
    /** Alamat yang dibuka pelanggan saat memindai QR meja ini. */
    val url: String get() = TableLabels.urlFor(label)

    companion object {
        fun from(doc: DocumentSnapshot) = TableItem(label = doc.getString("label") ?: doc.id)
    }
}

object TableLabels {
    const val MAX_BATCH = 100
    private val VALID = Regex("^[A-Z0-9]{1,10}$")
    private val RANGE = Regex("^(\\d{1,3})-(\\d{1,3})$")

    fun urlFor(label: String): String = AppConfig.WEB_URL + "/?meja=" + Uri.encode(label)

    /**
     * Mengubah isian admin menjadi daftar nomor meja.
     * "5" atau "A12" menghasilkan satu meja, "1-10" menghasilkan meja 1 sampai 10.
     * Mengembalikan null jika formatnya tidak valid.
     */
    fun parse(input: String): List<String>? {
        val s = input.trim().uppercase().replace(" ", "")
        val range = RANGE.matchEntire(s)
        if (range != null) {
            val from = range.groupValues[1].toInt()
            val to = range.groupValues[2].toInt()
            if (from > to || to - from + 1 > MAX_BATCH) return null
            return (from..to).map { it.toString() }
        }
        return if (VALID.matches(s)) listOf(s) else null
    }

    /** Urutan tampil: meja bernomor dulu (1, 2, 10), lalu yang berhuruf (A1, B2). */
    val ORDER: Comparator<TableItem> =
        compareBy<TableItem>({ it.label.toIntOrNull() ?: Int.MAX_VALUE }, { it.label })
}
