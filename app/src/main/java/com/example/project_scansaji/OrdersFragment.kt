package com.example.project_scansaji

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.ChipGroup
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.Timestamp
import com.google.firebase.firestore.ListenerRegistration
import java.util.Calendar
import com.google.firebase.firestore.Query

/** Tab Pesanan: ringkasan penjualan hari ini, filter status, dan daftar pesanan masuk (realtime). */
class OrdersFragment : Fragment(R.layout.fragment_orders) {
    private var listener: ListenerRegistration? = null
    private var todayListener: ListenerRegistration? = null
    private var today: List<Order> = emptyList()
    private var all: List<Order> = emptyList()
    private var loaded = false
    private var errorText: String? = null

    private lateinit var progress: ProgressBar
    private lateinit var state: TextView
    private lateinit var chipGroup: ChipGroup
    private lateinit var sumOrders: TextView
    private lateinit var sumActive: TextView
    private lateinit var sumRevenue: TextView
    private val adapter = OrdersAdminAdapter(
        onOpen = { order ->
            startActivity(
                Intent(requireContext(), OrderDetailActivity::class.java)
                    .putExtra(OrderDetailActivity.EXTRA_ID, order.id)
            )
        },
        onAdvance = { order -> advance(order) }
    )

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        progress = view.findViewById(R.id.progressBar)
        state = view.findViewById(R.id.tvState)
        chipGroup = view.findViewById(R.id.chipGroup)
        sumOrders = view.findViewById(R.id.tvSumOrders)
        sumActive = view.findViewById(R.id.tvSumActive)
        sumRevenue = view.findViewById(R.id.tvSumRevenue)
        val list = view.findViewById<RecyclerView>(R.id.rvOrders)
        list.layoutManager = LinearLayoutManager(requireContext())
        list.adapter = adapter
        chipGroup.setOnCheckedStateChangeListener { _, _ -> render() }
    }

    override fun onStart() {
        super.onStart()
        if (!loaded) progress.visibility = View.VISIBLE
        listener = FirebaseFirestore.getInstance().collection("orders")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snap, err ->
                loaded = true
                if (err != null) {
                    errorText = getString(R.string.orders_load_failed) + "\n" + Errors.message(requireContext(), err)
                } else {
                    errorText = null
                    all = snap?.documents?.map { Order.from(it) }?.filter { it.isConfirmed }.orEmpty()
                }
                render()
            }

        // Ringkasan hari ini: semua pesanan sejak pukul 00.00 (tidak terpotong batas 50 pesanan di atas).
        val startOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.time
        todayListener = FirebaseFirestore.getInstance().collection("orders")
            .whereGreaterThanOrEqualTo("createdAt", Timestamp(startOfDay))
            .addSnapshotListener { snap, err ->
                if (err == null) {
                    today = snap?.documents?.map { Order.from(it) }?.filter { it.isConfirmed }.orEmpty()
                    renderSummary()
                }
            }
    }

    override fun onStop() {
        super.onStop()
        listener?.remove()
        listener = null
        todayListener?.remove()
        todayListener = null
    }

    private fun renderSummary() {
        if (!isAdded) return
        sumOrders.text = today.size.toString()
        sumActive.text = today.count { it.status != OrderStatus.DONE }.toString()
        // Penjualan dihitung dari semua pesanan hari ini yang sudah masuk.
        sumRevenue.text = Rupiah.format(today.sumOf { it.total })
    }

    private fun render() {
        progress.visibility = View.GONE
        val checked = chipGroup.checkedChipId
        val shown = all.filter {
            when (checked) {
                R.id.chipNew -> it.status == OrderStatus.NEW
                R.id.chipProcessing -> it.status == OrderStatus.PROCESSING
                R.id.chipReady -> it.status == OrderStatus.READY
                R.id.chipDone -> it.status == OrderStatus.DONE
                else -> it.status != OrderStatus.DONE
            }
        }
        renderSummary()
        adapter.submit(shown)
        val err = errorText
        when {
            err != null && all.isEmpty() -> {
                state.text = err
                state.visibility = View.VISIBLE
            }
            shown.isEmpty() -> {
                state.setText(
                    when (checked) {
                        R.id.chipDone -> R.string.orders_empty_done
                        R.id.chipActive -> R.string.orders_empty_active
                        else -> R.string.orders_empty_filtered
                    }
                )
                state.visibility = View.VISIBLE
            }
            else -> state.visibility = View.GONE
        }
    }

    private fun advance(order: Order) {
        val next = OrderStatus.nextStatus(order.status) ?: return
        FirebaseFirestore.getInstance().collection("orders").document(order.id)
            .update("status", next)
            .addOnFailureListener { e ->
                if (isAdded) {
                    Toast.makeText(
                        requireContext(),
                        getString(R.string.order_update_failed) + " " + Errors.message(requireContext(), e),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }
}
