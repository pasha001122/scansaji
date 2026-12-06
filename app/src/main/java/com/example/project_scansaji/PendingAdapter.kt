package com.example.project_scansaji

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

data class PendingUser(val id: String, val name: String, val email: String)

class PendingAdapter(
    private val onApprove: (PendingUser) -> Unit,
    private val onReject: (PendingUser) -> Unit
) : RecyclerView.Adapter<PendingAdapter.VH>() {

    private var users: List<PendingUser> = emptyList()

    fun submit(list: List<PendingUser>) {
        users = list
        notifyDataSetChanged()
    }

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = view.findViewById(R.id.tvPendingName)
        val email: TextView = view.findViewById(R.id.tvPendingEmail)
        val approve: Button = view.findViewById(R.id.btnApprove)
        val reject: Button = view.findViewById(R.id.btnReject)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_pending_user, parent, false))

    override fun getItemCount() = users.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val u = users[position]
        holder.name.text = u.name
        holder.email.text = u.email
        holder.approve.setOnClickListener { onApprove(u) }
        holder.reject.setOnClickListener { onReject(u) }
    }
}
