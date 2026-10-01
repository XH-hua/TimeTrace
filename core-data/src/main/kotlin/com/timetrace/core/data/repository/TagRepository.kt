package com.timetrace.core.data.repository

import com.timetrace.core.data.local.dao.TagDao
import com.timetrace.core.data.local.entity.TagEntity
import com.timetrace.core.data.local.entity.toDomain
import com.timetrace.core.data.model.Tag
import com.timetrace.core.data.util.Ids
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Tags are shared by notes and todos, so they live in one place. */
class TagRepository(private val tagDao: TagDao) {

    fun observeAll(): Flow<List<Tag>> = tagDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    suspend fun all(): List<Tag> = tagDao.all().map { it.toDomain() }

    /** Returns the id of [name], creating the tag when it does not exist yet. */
    suspend fun ensureTag(name: String): String {
        val trimmed = name.trim()
        tagDao.findByName(trimmed)?.let { return it.id }
        val now = System.currentTimeMillis()
        val id = Ids.newId()
        tagDao.upsert(
            TagEntity(
                id = id,
                name = trimmed,
                color = 0,
                createdAt = now,
                updatedAt = now,
                isDeleted = false,
                deletedAt = null
            )
        )
        return id
    }

    suspend fun delete(id: String) = tagDao.softDelete(id, System.currentTimeMillis())
}
