package com.timetrace.app

import com.timetrace.core.data.settings.AppSettings
import com.timetrace.core.data.util.TimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class BackupRecencyTest {
    private val today = LocalDate.of(2026, 12, 30)
    private val now = today.atTime(0, 5).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun daysAgo(days: Long) =
        today.minusDays(days).atTime(23, 55).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Test
    fun latestBackupUsesNewerExportOrCloudBackupAndIgnoresSync() {
        val synced = AppSettings(lastSyncAt = now)
        assertNull(latestBackupAt(synced))
        val local = synced.copy(lastBackupExportAt = daysAgo(2))
        val cloud = synced.copy(cloudBackupAt = daysAgo(2))
        assertEquals(daysAgo(2), latestBackupAt(local))
        assertEquals(daysAgo(2), latestBackupAt(cloud))
        assertEquals(daysAgo(1), latestBackupAt(local.copy(cloudBackupAt = daysAgo(1))))
        assertEquals(daysAgo(1), latestBackupAt(cloud.copy(lastBackupExportAt = daysAgo(1))))
    }

    @Test
    fun relativeDaysUseLocalMidnightAndClampFutureDates() {
        assertEquals("今天", formatRelativeDays(now, now))
        assertEquals("昨天", formatRelativeDays(daysAgo(1), now))
        assertEquals("5 天前", formatRelativeDays(daysAgo(5), now))
        assertEquals("今天", formatRelativeDays(daysAgo(-1), now))
    }

    @Test
    fun timestampIncludesAbsoluteAndRelativeTimeWhenAvailable() {
        assertEquals("暂无记录", formatBackupTimestamp(null, now))
        val yesterday = daysAgo(1)
        assertEquals("${TimeUtils.formatDateTime(yesterday)}（昨天）", formatBackupTimestamp(yesterday, now))
    }

    @Test
    fun missingBackupHasShortSummaryAndExportHint() {
        val settings = AppSettings(lastSyncAt = now)
        assertEquals("尚未备份", backupRecencySummary(settings, now))
        assertEquals("尚未备份，建议定期导出", backupRecencyHint(settings, now))
    }

    @Test
    fun reminderStartsOnFourteenthLocalDaySinceLatestBackup() {
        val old = AppSettings(lastBackupExportAt = daysAgo(15))
        fun hint(at: Long) = backupRecencyHint(old.copy(cloudBackupAt = at), now)
        assertEquals("上次备份：今天", hint(now))
        assertEquals("上次备份：13 天前", hint(daysAgo(13)))
        assertEquals("上次备份：14 天前（建议重新备份）", hint(daysAgo(14)))
        assertEquals("上次备份：15 天前（建议重新备份）", backupRecencyHint(old, now))
    }
}
