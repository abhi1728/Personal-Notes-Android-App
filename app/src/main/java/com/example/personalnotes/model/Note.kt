package com.example.personalnotes.model

data class Note(
    val id: Int,
    val title: String,
    val description: String,
    val isFavorite: Boolean = false,
    val imageUris: List<String> = emptyList()
)
