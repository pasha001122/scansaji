package com.example.project_scansaji

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Detail satu pesanan: rincian item, catatan, total, dan tombol untuk memajukan status. */
class OrderDetailActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_ID = "order_id"
    }

    private var listener: ListenerRegistration? = null
    private var orderId: String = ""
    private var current: Order? = null

    private lateinit var progress: ProgressBar
    private lateinit var content: View
    private lateinit var btnAdvance: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_order_detail)
        findViewById<View>(R.id.root).applySystemBarsPadding()
        orderId = intent.getStringExtra(EXTRA_ID).orEmpty()
        progress = findViewById(R.id.progressBar)
        content = findViewById(R.id.scrollContent)
        btnAdvance = findViewById(R.id.btnAdvance)
        content.visibility = View.INVISIBLE
        btnAdvance.visibility = View.GONE

        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }
        btnAdvance.setOnClickListener { advance() }

        if (orderId.isEmpty()) {
            Toast.makeText(this, getString(R.string.order_not_found), Toast.LENGTH_LONG).show()
            finish()
        }
    }

    override fun onStart() {
        super.onStart()
        if (orderId.isEmpty()) return
        listener = FirebaseFirestore.getInstance().collection("orders").document(orderId)
            .addSnapshotListener { doc, err ->
                progress.visibility = View.GONE
                if (err != null) {
                    Toast.makeText(this, Errors.message(this, err), Toast.LENGTH_LONG).show()
                    finish()
                    return@addSnapshotListener
                }
                if (doc == null || !doc.exists()) {
                    Toast.makeText(this, getString(R.string.order_not_found), Toast.LENGTH_LONG).show()
                    finish()
                    return@addSnapshotListener
                }
                bind(Order.from(doc))
            }
    }

    override fun onStop() {
        super.onStop()
        listener?.remove()
        listener = null
    }

    private fun bind(o: Order) {
        current = o
        content.visibility = View.VISIBLE
        findViewById<TextView>(R.id.tvCode).text = getString(R.string.detail_code, o.code)
        findViewById<TextView>(R.id.tvStatus).text =
            getString(R.string.detail_status) + ": " + getString(OrderStatus.shortRes(o.status))

        val sb = StringBuilder()
        sb.append(getString(R.string.detail_table)).append(": ").append(o.tableNumber).append('\n')
        sb.append(getString(R.string.detail_customer)).append(": ").append(o.customerName)
        if (o.createdAt > 0L) {
            val fmt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"))
            sb.append('\n').append(getString(R.string.detail_time)).append(": ").append(fmt.format(Date(o.createdAt)))
        }
        findViewById<TextView>(R.id.tvInfo).text = sb.toString()
        findViewById<TextView>(R.id.tvItems).text = o.itemsDetailText()

        val hasNote = o.note.isNotBlank()
        findViewById<TextView>(R.id.tvNoteLabel).visibility = if (hasNote) View.VISIBLE else View.GONE
        findViewById<TextView>(R.id.tvNote).apply {
            text = o.note
            visibility = if (hasNote) View.VISIBLE else View.GONE
        }
        findViewById<TextView>(R.id.tvTotal).text = Rupiah.format(o.total)

        val hasNext = OrderStatus.nextStatus(o.status) != null
        btnAdvance.visibility = if (hasNext) View.VISIBLE else View.GONE
        btnAdvance.setText(OrderStatus.actionRes(o.status))
    }

    private fun advance() {
        val o = current ?: return
        val next = OrderStatus.nextStatus(o.status) ?: return
        btnAdvance.isEnabled = false
        FirebaseFirestore.getInstance().collection("orders").document(o.id)
            .update("status", next)
            .addOnCompleteListener { btnAdvance.isEnabled = true }
            .addOnFailureListener { e ->
                Toast.makeText(
                    this,
                    getString(R.string.order_update_failed) + " " + Errors.message(this, e),
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}
