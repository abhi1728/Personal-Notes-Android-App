package com.example.personalnotes

import androidx.recyclerview.widget.RecyclerView
import com.example.personalnotes.model.Note
import android.view.LayoutInflater
import android.view.ViewGroup
import com.example.personalnotes.databinding.ItemNoteBinding

class NotesAdapter(
    private var notes: List<Note>,
    private val onNoteClick: (Note) -> Unit,
    private val onFavouriteClick: (Note) -> Unit,
    private val onDeleteClick: (Note) -> Unit
) : RecyclerView.Adapter<NotesAdapter.NoteViewHolder>() {

    inner class NoteViewHolder(val binding: ItemNoteBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NoteViewHolder {
        val binding = ItemNoteBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return NoteViewHolder(binding)
    }

    override fun onBindViewHolder(holder: NoteViewHolder, position: Int) {
        val note = notes[position]
        holder.binding.apply {
            textNoteTitle.text = note.title
            textNoteDesc.text = note.description
            imageFavourite.setImageResource(
                if (note.isFavorite) R.drawable.star_on
                else R.drawable.star_off
            )

            imageFavourite.setOnClickListener {
                onFavouriteClick(note)
            }

            root.setOnClickListener { onNoteClick(note) }

            root.setOnLongClickListener {
                onDeleteClick(note)
                true
            }
        }
    }

    override fun getItemCount(): Int {
        return notes.size
    }

    fun updateNotes(newNotes: List<Note>) {
        notes = newNotes
        notifyDataSetChanged()
    }
}
