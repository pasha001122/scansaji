package com.example.project_scansaji

import com.google.firebase.firestore.DocumentSnapshot
import java.text.NumberFormat
import java.util.Locale

/** Daftar kategori menu. Dipakai di form admin dan nanti di tab menu pelanggan. */
object MenuCategories {
    val ALL = listOf("Burger", "Ayam Goreng", "Paket Hemat", "Snack", "Minuman")
}

data class FoodItem(
    val id: String,
    val name: String,
    val description: String,
    val price: Long,
    val category: String,
    val imageUrl: String,
    val available: Boolean,
    val recommended: Boolean = false,
    val signature: Boolean = false
) {
    companion object {
        fun from(doc: DocumentSnapshot) = FoodItem(
            id = doc.id,
            name = doc.getString("name") ?: "",
            description = doc.getString("description") ?: "",
            price = doc.getLong("price") ?: 0L,
            category = doc.getString("category") ?: "",
            imageUrl = doc.getString("imageUrl") ?: "",
            available = doc.getBoolean("available") ?: true,
            recommended = doc.getBoolean("recommended") ?: false,
            signature = doc.getBoolean("signature") ?: false
        )
    }
}

object Rupiah {
    private val locale = Locale.Builder().setLanguage("id").setRegion("ID").build()
    fun format(value: Long): String = "Rp " + NumberFormat.getInstance(locale).format(value)
}
