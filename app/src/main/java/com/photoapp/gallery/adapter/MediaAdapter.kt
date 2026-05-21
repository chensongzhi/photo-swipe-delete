package com.photoapp.gallery.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions
import com.photoapp.gallery.R
import com.photoapp.gallery.model.MediaItem

class MediaAdapter(
    private var items: List<MediaItem>,
    private val onItemClick: (MediaItem) -> Unit
) : RecyclerView.Adapter<MediaAdapter.MediaViewHolder>() {
    
    class MediaViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imageView: ImageView = itemView.findViewById(R.id.imageView)
        val videoIcon: ImageView = itemView.findViewById(R.id.videoIcon)
        val nameText: TextView = itemView.findViewById(R.id.nameText)
    }
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MediaViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_media, parent, false)
        return MediaViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: MediaViewHolder, position: Int) {
        val item = items[position]
        
        if (item.isVideo) {
            holder.videoIcon.visibility = View.VISIBLE
        } else {
            holder.videoIcon.visibility = View.GONE
        }
        
        Glide.with(holder.itemView.context)
            .load(item.path)
            .centerCrop()
            .transition(DrawableTransitionOptions.withCrossFade())
            .placeholder(R.color.placeholder_color)
            .error(R.color.error_color)
            .into(holder.imageView)
        
        holder.nameText.text = item.displayName
        
        holder.itemView.setOnClickListener {
            onItemClick(item)
        }
    }
    
    override fun getItemCount() = items.size
    
    fun updateItems(newItems: List<MediaItem>) {
        items = newItems
        notifyDataSetChanged()
    }
    
    fun removeItem(position: Int) {
        if (position >= 0 && position < items.size) {
            val mutableList = items.toMutableList()
            mutableList.removeAt(position)
            items = mutableList
            notifyItemRemoved(position)
            notifyItemRangeChanged(position, items.size)
        }
    }
}
