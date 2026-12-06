package com.example.project_scansaji

import android.content.Context
import android.widget.Toast
import com.google.firebase.firestore.FirebaseFirestore

/** Mengganti katalog lama satu kali dengan katalog demo restoran cepat saji dan menambah meja 1-10. */
object FastFoodDemoSeeder {
    private const val PREFS = "scansaji_demo_seed"
    private const val KEY_MENU_DONE = "fast_food_menu_v1"
    private const val KEY_TABLE_DONE = "fast_food_tables_v1"

    private data class DemoMenu(
        val id: String, val name: String, val description: String, val price: Long,
        val category: String, val imageUrl: String, val recommended: Boolean = false,
        val signature: Boolean = false
    )

    private val menu = listOf(
        DemoMenu("classic_beef_burger", "Classic Beef Burger", "Roti burger lembut, patty sapi, selada, tomat, dan saus spesial.", 25000, "Burger", "https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=900&q=85", true, true),
        DemoMenu("double_cheese_burger", "Double Cheese Burger", "Dua patty sapi dengan keju cheddar dan saus creamy.", 35000, "Burger", "https://images.unsplash.com/photo-1572802419224-296b0aeee0d9?auto=format&fit=crop&w=900&q=85", true),
        DemoMenu("crispy_chicken_burger", "Crispy Chicken Burger", "Ayam crispy, selada segar, dan saus mayo dalam roti wijen.", 23000, "Burger", "https://images.unsplash.com/photo-1606755962773-d324e0a13086?w=900&q=85"),
        DemoMenu("crispy_fried_chicken", "Crispy Fried Chicken", "Ayam goreng tepung renyah dengan bumbu gurih.", 18000, "Ayam Goreng", "https://images.unsplash.com/photo-1626082927389-6cd097cdc6ec?w=900&q=85", true, true),
        DemoMenu("spicy_chicken", "Spicy Chicken", "Ayam goreng renyah dengan balutan bumbu pedas.", 20000, "Ayam Goreng", "https://images.unsplash.com/photo-1626645738196-c2a7c87a8f58?w=900&q=85"),
        DemoMenu("chicken_wings", "Chicken Wings", "Sayap ayam goreng dengan saus barbeque.", 22000, "Ayam Goreng", "https://images.unsplash.com/photo-1527477396000-e27163b481c2?w=900&q=85"),
        DemoMenu("burger_combo", "Burger Combo", "Classic beef burger, kentang goreng, dan minuman cola.", 42000, "Paket Hemat", "https://images.unsplash.com/photo-1550547660-d9450f859349?w=900&q=85", true),
        DemoMenu("chicken_combo", "Chicken Combo", "Satu potong ayam crispy, nasi, dan iced tea.", 30000, "Paket Hemat", "https://images.unsplash.com/photo-1626082927389-6cd097cdc6ec?w=900&q=85"),
        DemoMenu("family_feast", "Family Feast", "Paket berbagi berisi ayam goreng, kentang, dan minuman.", 99000, "Paket Hemat", "https://images.unsplash.com/photo-1513104890138-7c749659a591?w=900&q=85"),
        DemoMenu("french_fries", "French Fries", "Kentang goreng renyah dengan taburan garam.", 12000, "Snack", "https://images.unsplash.com/photo-1573080496219-bb080dd4f877?w=900&q=85"),
        DemoMenu("onion_rings", "Onion Rings", "Irisan bawang berbalut tepung crispy.", 15000, "Snack", "https://images.unsplash.com/photo-1639024471283-03518883512d?w=900&q=85"),
        DemoMenu("iced_cola", "Iced Cola", "Minuman cola dingin dengan es batu.", 8000, "Minuman", "https://images.unsplash.com/photo-1581636625402-29b2a704ef13?w=900&q=85"),
        DemoMenu("iced_lemon_tea", "Iced Lemon Tea", "Teh lemon segar disajikan dingin.", 9000, "Minuman", "https://images.unsplash.com/photo-1556679343-c7306c1976bc?w=900&q=85"),
        DemoMenu("mineral_water", "Mineral Water", "Air mineral botol.", 6000, "Minuman", "https://images.unsplash.com/photo-1523362628745-0c100150b504?w=900&q=85")
    )

    fun seedIfNeeded(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val db = FirebaseFirestore.getInstance()
        // Perbarui foto Double Cheese Burger juga pada instalasi yang sudah pernah menjalankan seeder.
        db.collection("menus").document("double_cheese_burger")
            .update("imageUrl", "https://images.unsplash.com/photo-1572802419224-296b0aeee0d9?auto=format&fit=crop&w=900&q=85")
        if (!prefs.getBoolean(KEY_MENU_DONE, false)) {
            db.collection("menus").get().addOnSuccessListener { snapshot ->
                val batch = db.batch()
                snapshot.documents.forEach { batch.delete(it.reference) }
                menu.forEach { item ->
                    val data = hashMapOf<String, Any>(
                        "name" to item.name, "description" to item.description, "price" to item.price,
                        "category" to item.category, "imageUrl" to item.imageUrl, "available" to true,
                        "recommended" to item.recommended, "signature" to item.signature,
                        "createdAt" to System.currentTimeMillis()
                    )
                    batch.set(db.collection("menus").document(item.id), data)
                }
                batch.commit().addOnSuccessListener {
                    prefs.edit().putBoolean(KEY_MENU_DONE, true).apply()
                    Toast.makeText(context, context.getString(R.string.seed_menu_done), Toast.LENGTH_LONG).show()
                }
            }
        }
        if (!prefs.getBoolean(KEY_TABLE_DONE, false)) {
            db.collection("tables").get().addOnSuccessListener { snapshot ->
                val existing = snapshot.documents.map { it.id }.toSet()
                val missing = (1..10).map { "MEJA%02d".format(it) }.filter { it !in existing }
                if (missing.isEmpty()) {
                    prefs.edit().putBoolean(KEY_TABLE_DONE, true).apply()
                } else {
                    val batch = db.batch()
                    missing.forEach { label ->
                        batch.set(db.collection("tables").document(label), hashMapOf<String, Any>(
                            "label" to label, "createdAt" to System.currentTimeMillis()
                        ))
                    }
                    batch.commit().addOnSuccessListener {
                        prefs.edit().putBoolean(KEY_TABLE_DONE, true).apply()
                        Toast.makeText(context, context.getString(R.string.seed_tables_done), Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }
}
