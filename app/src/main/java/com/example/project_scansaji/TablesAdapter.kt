package com.example.project_scansaji

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class TablesAdapter(private val onClick: (TableItem) -> Unit) :
    RecyclerView.Adapter<TablesAdapter.VH>() {

    private var items: List<TableItem> = emptyList()

    fun submit(list: List<TableItem>) {
        items = list
        notifyDataSetChanged()
    }

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = view.findViewById(R.id.tvTableName)
        val link: TextView = view.findViewById(R.id.tvTableLink)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_table, parent, false)
        return VH(v)
    }

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.name.text = holder.itemView.context.getString(R.string.table_name, item.label)
        holder.link.text = item.url.removePrefix("https://")
        holder.itemView.setOnClickListener { onClick(item) }
    }
}
