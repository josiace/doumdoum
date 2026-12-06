package com.doumdoum.edt.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.doumdoum.edt.R
import com.doumdoum.edt.databinding.ItemContentBinding
import com.doumdoum.edt.network.DecelApi

class ContentAdapter(
    private val onOpen: (DecelApi.ContentItem) -> Unit
) : RecyclerView.Adapter<ContentAdapter.Holder>() {

    private val items = mutableListOf<DecelApi.ContentItem>()

    fun submit(content: List<DecelApi.ContentItem>) {
        items.clear()
        items.addAll(content)
        notifyDataSetChanged()
    }

    class Holder(val binding: ItemContentBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(ItemContentBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = items[position]
        val context = holder.binding.root.context
        holder.binding.contentTitle.text = item.title
        holder.binding.contentSubject.text = item.subjectName
        holder.binding.contentDescription.text = item.description
        holder.binding.contentDescription.visibility =
            if (item.description.isBlank()) View.GONE else View.VISIBLE
        holder.binding.contentAuthor.text = item.authorName
        holder.binding.contentAuthor.visibility =
            if (item.authorName.isNullOrBlank()) View.GONE else View.VISIBLE
        holder.binding.contentPrice.text = if (item.isPurchased) {
            context.getString(R.string.content_purchased)
        } else {
            context.getString(R.string.content_price, item.dcPrice)
        }
        holder.binding.root.setOnClickListener { onOpen(item) }
    }
}
