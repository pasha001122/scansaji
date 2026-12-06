package com.example.project_scansaji

import com.google.firebase.firestore.DocumentSnapshot

object OrderStatus {
    const val NEW = "baru"
    const val PROCESSING = "diproses"
    const val READY = "siap"
    const val DONE = "selesai"

    /** Teks status singkat. */
    fun shortRes(s: String): Int = when (s) {
        PROCESSING -> R.string.short_processing
        READY -> R.string.short_ready
        DONE -> R.string.short_done
        else -> R.string.short_new
    }

    fun nextStatus(s: String): String? = when (s) {
        NEW -> PROCESSING
        PROCESSING -> READY
        READY -> DONE
        else -> null
    }

    fun actionRes(s: String): Int = when (s) {
        NEW -> R.string.action_process
        PROCESSING -> R.string.action_ready
        else -> R.string.action_done
    }
}

object PaymentStatus {
    const val PENDING = "menunggu"
    const val PAID = "lunas"
    const val CASHIER = "kasir"
    const val FAILED = "gagal"
}

data class OrderLine(val name: String, val price: Long, val qty: Long, val note: String = "")

data class Order(
    val id: String,
    val customerName: String,
    val tableNumber: String,
    val items: List<OrderLine>,
    val total: Long,
    val note: String,
    val status: String,
    val createdAt: Long = 0L,
    val paymentStatus: String = PaymentStatus.CASHIER
) {
    /** Pesanan online yang belum lunas (atau gagal) belum boleh masuk ke dapur. */
    val isConfirmed: Boolean get() = paymentStatus != PaymentStatus.PENDING && paymentStatus != PaymentStatus.FAILED

    val code: String get() = id.take(5).uppercase()

    fun itemsText(): String = items.joinToString("\n") {
        "${it.qty}× ${it.name}" + if (it.note.isNotEmpty()) " (${it.note})" else ""
    }

    /** Rincian per baris untuk layar detail: jumlah, nama, dan subtotal. */
    fun itemsDetailText(): String = items.joinToString("\n") {
        "${it.qty}× ${it.name}  —  ${Rupiah.format(it.price * it.qty)}" +
            if (it.note.isNotEmpty()) "\n      Catatan: ${it.note}" else ""
    }

    companion object {
        @Suppress("UNCHECKED_CAST")
        fun from(doc: DocumentSnapshot): Order {
            val raw = (doc.get("items") as? List<Map<String, Any>>).orEmpty()
            val lines = raw.map {
                OrderLine(
                    name = it["name"] as? String ?: "",
                    price = (it["price"] as? Number)?.toLong() ?: 0L,
                    qty = (it["qty"] as? Number)?.toLong() ?: 0L,
                    note = it["note"] as? String ?: ""
                )
            }
            return Order(
                id = doc.id,
                customerName = doc.getString("customerName") ?: "",
                tableNumber = doc.getString("tableNumber") ?: "",
                items = lines,
                total = doc.getLong("total") ?: 0L,
                note = doc.getString("note") ?: "",
                status = doc.getString("status") ?: OrderStatus.NEW,
                createdAt = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L,
                paymentStatus = doc.getString("paymentStatus") ?: PaymentStatus.CASHIER
            )
        }
    }
}
