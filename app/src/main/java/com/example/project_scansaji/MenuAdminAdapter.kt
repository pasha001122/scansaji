package com.example.project_scansaji

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class MenuAdminAdapter(private val onClick: (FoodItem) -> Unit) :
    RecyclerView.Adapter<MenuAdminAdapter.VH>() {

    private var items: List<FoodItem> = emptyList()

    fun submit(list: List<FoodItem>) {
        items = list
        notifyDataSetChanged()
    }

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val thumb: ImageView = view.findViewById(R.id.ivThumb)
        val name: TextView = view.findViewById(R.id.tvItemName)
        val info: TextView = view.findViewById(R.id.tvItemInfo)
        val price: TextView = view.findViewById(R.id.tvItemPrice)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_menu_admin, parent, false)
        return VH(v)
    }

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        val ctx = holder.itemView.context
        holder.name.text = item.name
        val status = ctx.getString(if (item.available) R.string.status_available else R.string.status_sold_out)
        holder.info.text = ctx.getString(R.string.menu_item_info, item.category, status)
        holder.price.text = Rupiah.format(item.price)
        ImageLoader.load(holder.thumb, item.imageUrl, 400)
        holder.itemView.setOnClickListener { onClick(item) }
    }
}
