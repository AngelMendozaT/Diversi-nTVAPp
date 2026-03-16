package com.diversi.ntvapp.model

data class Channel(
    val id: String,
    val name: String,
    val url: String,
    val logo: String = "",
    val group: String = "",
    val tvgId: String = "",
    val tvgName: String = "",
    val userAgent: String = "",
    val referer: String = "",
    var isFavorite: Boolean = false
)
