package com.example.personalnotes

import androidx.lifecycle.ViewModel
import com.example.personalnotes.model.Note
import android.app.Application
import androidx.lifecycle.AndroidViewModel

class NotesViewModel(application: Application):
AndroidViewModel(application){

    private val notesPrefs = NotesPreferences(application)
    private val notesList = mutableListOf<Note>()
    var selectedNote: Note? = null

    init
    {
        val savedNotes = notesPrefs.loadNotes()
        if (savedNotes.isNotEmpty())
        {
            notesList.addAll(savedNotes)

        }
        // If there are no saved notes, the list will simply be empty,
        // and the UI (the Fragment) will be responsible for showing an empty state.
    }

    fun getAllNotes():List<Note>{
        return notesList
    }

    fun addNote(title: String, description: String, imageUris: List<String> = emptyList()) {
        val newNote = Note((notesList.maxOfOrNull { it.id } ?: 0) + 1, title = title, description = description, imageUris = imageUris)
        notesList.add(newNote)
        saveNotes()
    }

    private fun saveNotes() {
        notesPrefs.saveNotes(notesList)
    }

    fun getUserName(): String {
        return notesPrefs.getUserName()
    }

    fun setUserName(name: String) {
        notesPrefs.saveUserName(name)
    }

    fun isFirstLaunch(): Boolean {
        return notesPrefs.isFirstLaunch()
    }
    fun setFirstLaunchComplete() {
        notesPrefs.setFirstLaunchComplete()
    }

    fun toggleFavourite(noteId: Int): Boolean? {
        val noteIndex = notesList.indexOfFirst{it.id == noteId}
        if(noteIndex != -1)
        {
            val note = notesList[noteIndex]
            val updatedNote = note.copy(isFavorite = !note.isFavorite)
            notesList[noteIndex] = updatedNote
            if (selectedNote?.id == noteId) {
                selectedNote = updatedNote
            }
            saveNotes()
            return updatedNote.isFavorite
        }
        return null
    }

    fun deleteNote(noteId: Int){
        notesList.removeAll{it.id == noteId}
        saveNotes()
    }

    fun getNoteById(noteId: Int): Note? {
        return notesList.find { it.id == noteId }
    }

    fun updateNote(noteId: Int, title: String, description: String, isFavorite: Boolean, imageUris: List<String>) {
        val noteIndex = notesList.indexOfFirst { it.id == noteId }
        if (noteIndex != -1) {
            val updatedNote = notesList[noteIndex].copy(title = title, description = description, isFavorite = isFavorite, imageUris = imageUris)
            notesList[noteIndex] = updatedNote
            if (selectedNote?.id == noteId) {
                selectedNote = updatedNote
            }
            saveNotes()
        }
    }
}
