package com.example.swipeclean

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.swipeclean.databinding.ItemTrashMediaBinding

class TrashAdapter(
    private val items: List<MediaItem>,
    private val onSelectionChanged: (Int) -> Unit
) : RecyclerView.Adapter<TrashAdapter.VH>() {

    private val selected = items.indices.toMutableSet()

    fun getSelectedItems(): List<MediaItem> = selected.map { items[it] }
    fun getSelectedCount(): Int = selected.size

    inner class VH(val binding: ItemTrashMediaBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            binding.root.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos == RecyclerView.NO_POSITION) return@setOnClickListener
                if (selected.contains(pos)) selected.remove(pos)
                else selected.add(pos)
                notifyItemChanged(pos)
                onSelectionChanged(selected.size)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemTrashMediaBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        val b = holder.binding // ใช้ตัวแปร b ตัวนี้
        val isSelected = selected.contains(position)

        Glide.with(b.root).load(item.uri).centerCrop().into(b.ivThumb)
        b.checkbox.isChecked = isSelected
        b.overlayDim.visibility = if (isSelected) View.GONE else View.VISIBLE
        b.ivVideoIcon.visibility = if (item.isVideo) View.VISIBLE else View.GONE
        b.tvName.text = item.name
    }

    override fun getItemCount() = items.size
}