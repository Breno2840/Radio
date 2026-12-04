package com.breno2840.radio

data class RadioStation(
    val id: String,
    val name: String,
    val description: String,
    val coverUrl: String,
    val streamUrl: String,
    val category: String,
    val sortOrder: Int,
)
