package com.timetrace.core.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.timetrace.core.data.local.dao.FolderDao
import com.timetrace.core.data.local.dao.FocusSessionDao
import com.timetrace.core.data.local.dao.NoteDao
import com.timetrace.core.data.local.dao.TagDao
import com.timetrace.core.data.local.dao.TodoDao
import com.timetrace.core.data.local.entity.FolderEntity
import com.timetrace.core.data.local.entity.FocusSessionEntity
import com.timetrace.core.data.local.entity.NoteEntity
import com.timetrace.core.data.local.entity.NoteTagCrossRef
import com.timetrace.core.data.local.entity.TagEntity
import com.timetrace.core.data.local.entity.TodoEntity
import com.timetrace.core.data.local.entity.TodoTagCrossRef

@Database(
    entities = [
        NoteEntity::class,
        TodoEntity::class,
        FocusSessionEntity::class,
        TagEntity::class,
        FolderEntity::class,
        NoteTagCrossRef::class,
        TodoTagCrossRef::class
    ],
    version = 2,
    // Schemas are exported to core-data/schemas so a future version bump can be diffed
    // and given a real migration instead of guessing at the column list.
    exportSchema = true
)
abstract class TimeTraceDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun todoDao(): TodoDao
    abstract fun focusDao(): FocusSessionDao
    abstract fun tagDao(): TagDao
    abstract fun folderDao(): FolderDao

    companion object {
        const val NAME = "timetrace.db"

        /**
         * Every schema change must add an entry here **and** bump [version]. There is
         * deliberately no destructive fallback: a wipe would be silent data loss, and
         * once 坚果云 sync exists it could even look like a mass deletion and propagate
         * to the cloud. A missing migration should fail loudly instead.
         *
         * Example for the next change:
         * ```
         * val MIGRATION_1_2 = object : Migration(1, 2) {
         *     override fun migrate(db: SupportSQLiteDatabase) {
         *         db.execSQL("ALTER TABLE notes ADD COLUMN sticker TEXT")
         *     }
         * }
         * ```
         */
        /**
         * 文件夹: a folders table plus notes.folderId.
         *
         * Purely additive — nothing is rewritten and no column is dropped, so every
         * existing memo survives and simply comes out with folderId = NULL (未分类).
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN folderId TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_notes_folderId ON notes (folderId)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS folders (" +
                        "id TEXT NOT NULL, " +
                        "name TEXT NOT NULL, " +
                        "sortOrder INTEGER NOT NULL, " +
                        "createdAt INTEGER NOT NULL, " +
                        "updatedAt INTEGER NOT NULL, " +
                        "isDeleted INTEGER NOT NULL, " +
                        "deletedAt INTEGER, " +
                        "remoteEtag TEXT, " +
                        "lastSyncedAt INTEGER, " +
                        "isDirty INTEGER NOT NULL, " +
                        "PRIMARY KEY(id))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_folders_isDeleted ON folders (isDeleted)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_folders_isDirty ON folders (isDirty)")
            }
        }

        val MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)
    }
}
