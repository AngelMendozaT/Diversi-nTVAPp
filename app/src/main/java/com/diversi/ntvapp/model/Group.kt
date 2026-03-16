package com.diversi.ntvapp.model

data class Group(
    val name: String,
    val channels: List<Channel>,
    var isExpanded: Boolean = true
)
