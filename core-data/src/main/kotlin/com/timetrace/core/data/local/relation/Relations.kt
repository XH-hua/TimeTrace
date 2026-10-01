package com.timetrace.core.data.local.relation

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation
import com.timetrace.core.data.local.entity.NoteEntity
import com.timetrace.core.data.local.entity.NoteTagCrossRef
import com.timetrace.core.data.local.entity.TagEntity
import com.timetrace.core.data.local.entity.TodoEntity
import com.timetrace.core.data.local.entity.TodoTagCrossRef

/** A note together with the tags attached to it. */
data class NoteWithTags(
    @Embedded val note: NoteEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = NoteTagCrossRef::class,
            parentColumn = "noteId",
            entityColumn = "tagId"
        )
    )
    val tags: List<TagEntity>
)

/** A todo together with the tags attached to it. */
data class TodoWithTags(
    @Embedded val todo: TodoEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = TodoTagCrossRef::class,
            parentColumn = "todoId",
            entityColumn = "tagId"
        )
    )
    val tags: List<TagEntity>
)
