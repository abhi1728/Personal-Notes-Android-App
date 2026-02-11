package com.example.personalnotes

import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.personalnotes.databinding.ItemImageBinding

class ImageAdapter(private var imageUris: List<String>) :
    RecyclerView.Adapter<ImageAdapter.ImageViewHolder>() {

    inner class ImageViewHolder(val binding: ItemImageBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ImageViewHolder {
        val binding =
            ItemImageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ImageViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ImageViewHolder, position: Int) {
        val uriString = imageUris[position]
        holder.binding.noteImage.setImageURI(Uri.parse(uriString))
    }

    override fun getItemCount(): Int {
        return imageUris.size
    }

    fun updateImages(newImageUris: List<String>) {
        imageUris = newImageUris
        notifyDataSetChanged()
    }
}
