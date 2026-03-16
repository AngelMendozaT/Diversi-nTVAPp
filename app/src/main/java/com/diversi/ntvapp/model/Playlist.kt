package com.diversi.ntvapp.model

data class Playlist(
    val id: Long = 0,
    val name: String,
    val url: String,
    val isActive: Boolean = true,
    val lastUpdated: Long = 0L
)
