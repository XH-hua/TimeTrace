package com.timetrace.core.data.model

/** A label that can be attached to notes and todos alike. */
data class Tag(
    val id: String,
    val name: String,
    val color: Int = 0
)
