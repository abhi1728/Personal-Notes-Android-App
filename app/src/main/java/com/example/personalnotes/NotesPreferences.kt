package com.example.personalnotes
import com.google.gson.Gson
import android.content.Context
import android.content.SharedPreferences
import com.example.personalnotes.model.Note
import com.google.gson.reflect.TypeToken

class NotesPreferences (context: Context){
    private val prefs : SharedPreferences = context.getSharedPreferences("notes_pref", Context.MODE_PRIVATE)
    private val gson = Gson()

    companion object {
        private const val KEY_NOTES = "saved_notes"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_FIRST_LAUNCH = "first_launch" }

    fun saveNotes(notes: List<Note>) {
        val json = gson.toJson(notes)
        prefs.edit().putString(KEY_NOTES, json).apply()
    } //edit is like a temporary notepad, once the editing is done we save it using the putString.

    fun loadNotes(): List<Note> {
        val json = prefs.getString(KEY_NOTES, null) ?: return emptyList() //if the getString is null, return an empty list.
        val type = object : TypeToken<List<Note>>() {}.type
        return gson.fromJson(json, type)

    }

    fun saveUserName(name: String) {
        prefs.edit().putString(KEY_USER_NAME, name).apply()
    }

    fun getUserName(): String {
        return prefs.getString(KEY_USER_NAME, "Guest") ?: "Guest"
    }
    fun isFirstLaunch(): Boolean {
        return prefs.getBoolean(KEY_FIRST_LAUNCH, true) //p1 is the default val, it gets returned only if p0 doesnt exist.
    }

    fun setFirstLaunchComplete() {
        prefs.edit().putBoolean(KEY_FIRST_LAUNCH, false).apply()
    }


    fun clearAll() {
        prefs.edit().clear().apply()
    }

}