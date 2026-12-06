package com.example.project_scansaji

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class OrdersAdminAdapter(
    private val onOpen: (Order) -> Unit,
    private val onAdvance: (Order) -> Unit
) : RecyclerView.Adapter<OrdersAdminAdapter.VH>() {

    private var orders: List<Order> = emptyList()

    fun submit(list: List<Order>) {
        orders = list
        notifyDataSetChanged()
    }

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val header: TextView = view.findViewById(R.id.tvOrderHeader)
        val code: TextView = view.findViewById(R.id.tvOrderCodeAdmin)
        val items: TextView = view.findViewById(R.id.tvOrderItemsAdmin)
        val note: TextView = view.findViewById(R.id.tvOrderNoteAdmin)
        val total: TextView = view.findViewById(R.id.tvOrderTotalAdmin)
        val status: TextView = view.findViewById(R.id.tvOrderStatusAdmin)
        val action: Button = view.findViewById(R.id.btnAdvance)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_order_admin, parent, false))

    override fun getItemCount() = orders.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val o = orders[position]
        val ctx = holder.itemView.context
        holder.header.text = ctx.getString(R.string.order_for, o.tableNumber, o.customerName)
        holder.code.text = o.code
        holder.items.text = o.itemsText()
        holder.note.text = ctx.getString(R.string.order_note, o.note)
        holder.note.visibility = if (o.note.isBlank()) View.GONE else View.VISIBLE
        holder.total.text = Rupiah.format(o.total)
        val pay = if (o.paymentStatus == PaymentStatus.PAID) R.string.pay_paid else R.string.pay_cashier
        holder.status.text = ctx.getString(OrderStatus.shortRes(o.status)) + " • " + ctx.getString(pay)
        val hasNext = OrderStatus.nextStatus(o.status) != null
        holder.action.visibility = if (hasNext) View.VISIBLE else View.GONE
        holder.action.setText(OrderStatus.actionRes(o.status))
        holder.action.setOnClickListener { onAdvance(o) }
        holder.itemView.setOnClickListener { onOpen(o) }
    }
}
