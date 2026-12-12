package com.timetrace.core.data.sync

import com.timetrace.core.data.local.dao.FocusSessionDao
import com.timetrace.core.data.local.dao.FolderDao
import com.timetrace.core.data.local.dao.NoteDao
import com.timetrace.core.data.local.dao.TodoDao
import com.timetrace.core.data.settings.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * What the memo list's top-chrome sync line prints: whether 坚果云 is set up, when it last
 * ran, and how many local rows are still waiting to be uploaded.
 *
 * [unsynced] deliberately leaves out 隐私备忘录 — those rows never go to the cloud, so a
 * count that included them could never reach zero. Tags are not counted either: the tags
 * table has no per-row dirty flag (it merges last-write-wins), so it has no pending state
 * to report.
 */
data class SyncStatus(
    val configured: Boolean = false,
    val lastSyncAt: Long? = null,
    val unsynced: Int = 0
)

/**
 * The read-only side of 坚果云 sync, for screens that only need to *describe* the backlog.
 *
 * [com.timetrace.feature.sync.SyncRepository] lives in feature-sync, which feature-note must
 * not depend on; this small projection lives in core-data next to the DAOs so the memo list
 * can show the banner without pulling the whole WebDAV client into its module.
 */
class SyncStatusRepository(
    private val settings: SettingsRepository,
    private val noteDao: NoteDao,
    private val todoDao: TodoDao,
    private val folderDao: FolderDao,
    private val focusDao: FocusSessionDao
) {

    fun observe(): Flow<SyncStatus> {
        val unsynced = combine(
            noteDao.observeDirtyCount(),
            todoDao.observeDirtyCount(),
            folderDao.observeDirtyCount(),
            focusDao.observeDirtyCount()
        ) { notes, todos, folders, focus -> notes + todos + folders + focus }

        return combine(settings.settings, unsynced) { prefs, pending ->
            // The password flag is the honest test: an account name without a stored
            // application password can never complete a run.
            SyncStatus(
                configured = prefs.syncAccount.isNotBlank() && prefs.syncPasswordSet,
                lastSyncAt = prefs.lastSyncAt,
                unsynced = pending
            )
        }.distinctUntilChanged()
    }
}
