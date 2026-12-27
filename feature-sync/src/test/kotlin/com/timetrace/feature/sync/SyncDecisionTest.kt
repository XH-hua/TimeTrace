package com.timetrace.feature.sync

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The merge rule is the heart of the sync: get it wrong and either an edit is lost or a
 * deletion comes back from the dead. Every branch is pinned down here.
 */
class SyncDecisionTest {

    private fun local(
        updatedAt: Long = 100L,
        isDeleted: Boolean = false,
        lastSyncedAt: Long? = 100L,
        isDirty: Boolean = false
    ) = RowState(updatedAt, isDeleted, lastSyncedAt, isDirty)

    @Test
    fun untouchedOnBothSidesIsANoOp() {
        assertEquals(Decision.NOTHING, decide(local(), local(updatedAt = 100L)))
    }

    @Test
    fun localEditGoesUp() {
        assertEquals(Decision.PUSH, decide(local(isDirty = true), local(updatedAt = 100L)))
    }

    @Test
    fun remoteEditComesDown() {
        assertEquals(Decision.PULL, decide(local(), local(updatedAt = 150L)))
    }

    @Test
    fun bothSidesEditedBecomesAConflictCopy() {
        // Never overwrite: the caller keeps the local row and parks the remote one beside it.
        assertEquals(Decision.CONFLICT, decide(local(isDirty = true), local(updatedAt = 150L)))
    }

    @Test
    fun aRowTheCloudNeverSawIsPushed() {
        assertEquals(Decision.PUSH, decide(local(lastSyncedAt = null, isDirty = true), null))
    }

    @Test
    fun aRowThatVanishedUpstreamIsRemovedLocally() {
        // Deletions travel as tombstones, so absence means it was purged on another
        // device and this copy should not be pushed back.
        assertEquals(Decision.REMOTE_GONE, decide(local(lastSyncedAt = 500L), null))
    }

    @Test
    fun aMissingCloudFileMustNotBeReadAsAMassDeletion() {
        // Losing the cloud copy (account reset, files removed) must not wipe the library.
        assertEquals(Decision.PUSH, decide(local(lastSyncedAt = 500L), null, cloudAuthoritative = false))
    }

    @Test
    fun anExistingCloudFileThatLacksTheRowIsARealDeletion() {
        assertEquals(Decision.REMOTE_GONE, decide(local(lastSyncedAt = 500L), null, cloudAuthoritative = true))
    }

    @Test
    fun locallyEditedRowSurvivesRemoteAbsence() {
        assertEquals(Decision.PUSH, decide(local(isDirty = true), null))
    }

    @Test
    fun sameRemoteRevisionUsesSameConflictCopyOnRetry() {
        val first = conflictCopyId("notes", "note-1", 200L)
        assertEquals(first, conflictCopyId("notes", "note-1", 200L))
        org.junit.Assert.assertNotEquals(first, conflictCopyId("notes", "note-1", 201L))
    }

    @Test
    fun aRemoteOnlyRowIsPulled() {
        assertEquals(Decision.PULL, decide(local(lastSyncedAt = null), local(updatedAt = 10L)))
    }
}
