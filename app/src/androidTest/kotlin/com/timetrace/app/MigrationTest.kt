package com.timetrace.app

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.timetrace.core.data.local.TimeTraceDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The first real migration, and the only test that actually exercises it.
 *
 * A fresh install never runs a migration at all, so nothing else in the suite — unit or
 * UI — would notice if MIGRATION_1_2 dropped the memo table. Losing user data is the one
 * failure this app cannot apologise its way out of.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        TimeTraceDatabase::class.java
    )

    @Test
    fun migrate1To2KeepsExistingRowsAndAddsFolders() {
        helper.createDatabase(DB, 1).use { db ->
            db.execSQL(
                "INSERT INTO notes (id,title,content,createdAt,updatedAt,isPinned,isArchived," +
                    "isDeleted,deletedAt,reminderAt,color,remoteEtag,lastSyncedAt,isDirty) " +
                    "VALUES ('n1','旧便签','正文',1,2,0,0,0,NULL,NULL,0,NULL,NULL,1)"
            )
            db.execSQL(
                "INSERT INTO todos (id,title,note,date,isDone,doneAt,reminderAt,reminderEnabled," +
                    "priority,sortOrder,repeatRule,createdAt,updatedAt,isDeleted,deletedAt," +
                    "remoteEtag,lastSyncedAt,isDirty) " +
                    "VALUES ('t1','旧待办','',0,0,NULL,NULL,0,0,0,0,1,2,0,NULL,NULL,NULL,1)"
            )
        }

        helper.runMigrationsAndValidate(DB, 2, true, TimeTraceDatabase.MIGRATION_1_2).use { db ->
            db.query("SELECT title, folderId FROM notes").use { cursor ->
                assertTrue("the existing memo must survive", cursor.moveToFirst())
                assertEquals("旧便签", cursor.getString(0))
                assertTrue("and land in 未分类", cursor.isNull(1))
            }
            db.query("SELECT title FROM todos").use { cursor ->
                assertTrue("the existing todo must survive", cursor.moveToFirst())
                assertEquals("旧待办", cursor.getString(0))
            }
            db.query("SELECT COUNT(*) FROM folders").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("the new table starts empty", 0, cursor.getInt(0))
            }
        }
    }

    /**
     * 隐私备忘录. The column is additive and defaults to 0, so every memo that existed before
     * the upgrade has to come out visible and non-private — a wrong default would either hide
     * memos or claim they are encrypted when they are not.
     */
    @Test
    fun migrate2To3AddsPrivateFlagWithoutTouchingRows() {
        helper.createDatabase(DB, 2).use { db ->
            db.execSQL(
                "INSERT INTO notes (id,title,content,createdAt,updatedAt,isPinned,isArchived," +
                    "isDeleted,deletedAt,reminderAt,color,folderId,remoteEtag,lastSyncedAt,isDirty) " +
                    "VALUES ('n1','旧便签','正文',1,2,0,0,0,NULL,NULL,0,NULL,NULL,NULL,1)"
            )
        }

        helper.runMigrationsAndValidate(DB, 3, true, TimeTraceDatabase.MIGRATION_2_3).use { db ->
            db.query("SELECT title, isPrivate FROM notes").use { cursor ->
                assertTrue("the existing memo must survive", cursor.moveToFirst())
                assertEquals("旧便签", cursor.getString(0))
                assertEquals("and must not become private", 0, cursor.getInt(1))
            }
        }
    }

    private companion object {
        const val DB = "migration-test.db"
    }
}
