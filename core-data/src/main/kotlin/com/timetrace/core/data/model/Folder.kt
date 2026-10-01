package com.timetrace.core.data.model

/**
 * A single-level folder a memo can belong to.
 *
 * One folder per memo, no nesting: that keeps "move" a single choice and keeps the list
 * filter a flat row of chips. Tags already cover the cross-cutting case, so folders are
 * free to mean "where does this live".
 */
data class Folder(
    val id: String,
    val name: String,
    val sortOrder: Int = 0,
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null
)
