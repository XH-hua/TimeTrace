package com.timetrace.core.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.timetrace.core.data.model.NoteSort
import com.timetrace.core.data.security.SecretStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "timetrace_settings")

/** Persists user preferences with DataStore and exposes them as one immutable snapshot. */
class SettingsRepository(context: Context) {

    private val store = context.applicationContext.settingsDataStore

    private val secrets = SecretStore()

    val settings: Flow<AppSettings> = store.data.map { prefs ->
        val defaults = AppSettings()
        val barDefaults = defaults.barTuning
        AppSettings(
            themeMode = prefs[KEY_THEME]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: defaults.themeMode,
            dynamicColor = prefs[KEY_DYNAMIC_COLOR] ?: defaults.dynamicColor,
            visualStyle = prefs[KEY_VISUAL_STYLE]?.let { runCatching { VisualStyle.valueOf(it) }.getOrNull() }
                ?: defaults.visualStyle,
            reduceMotion = prefs[KEY_REDUCE_MOTION] ?: defaults.reduceMotion,
            focusMinutes = prefs[KEY_FOCUS_MIN] ?: defaults.focusMinutes,
            shortBreakMinutes = prefs[KEY_SHORT_BREAK] ?: defaults.shortBreakMinutes,
            longBreakMinutes = prefs[KEY_LONG_BREAK] ?: defaults.longBreakMinutes,
            longBreakInterval = prefs[KEY_LONG_INTERVAL] ?: defaults.longBreakInterval,
            dailyFocusGoalMinutes = prefs[KEY_DAILY_GOAL] ?: defaults.dailyFocusGoalMinutes,
            focusFlow = prefs[KEY_FOCUS_FLOW]
                ?.let { runCatching { FocusFlow.valueOf(it) }.getOrNull() }
                // Legacy switch: "on" meant the whole cycle ran hands-free.
                ?: prefs[KEY_AUTO_NEXT]?.let { if (it) FocusFlow.AUTO_ALL else FocusFlow.AUTO_BREAK }
                ?: defaults.focusFlow,
            noteSort = prefs[KEY_NOTE_SORT]?.let { runCatching { NoteSort.valueOf(it) }.getOrNull() }
                ?: defaults.noteSort,
            noteLayout = prefs[KEY_NOTE_LAYOUT]?.let { runCatching { NoteLayout.valueOf(it) }.getOrNull() }
                ?: defaults.noteLayout,
            showNoteColorInEditor = prefs[KEY_COLOR_IN_EDITOR] ?: defaults.showNoteColorInEditor,
            noteDateDisplay = prefs[KEY_NOTE_DATES]
                ?.let { runCatching { NoteDateDisplay.valueOf(it) }.getOrNull() }
                ?: defaults.noteDateDisplay,
            noteListTime = prefs[KEY_NOTE_LIST_TIME]
                ?.let { runCatching { NoteListTime.valueOf(it) }.getOrNull() }
                ?: defaults.noteListTime,
            heatmapMetric = prefs[KEY_HEATMAP_METRIC] ?: defaults.heatmapMetric,
            heatmapRange = prefs[KEY_HEATMAP_RANGE] ?: defaults.heatmapRange,
            trashRetentionDays = prefs[KEY_TRASH_RETENTION] ?: defaults.trashRetentionDays,
            dailyReviewReminder = prefs[KEY_REVIEW_REMINDER] ?: defaults.dailyReviewReminder,
            syncUrl = prefs[KEY_SYNC_URL] ?: defaults.syncUrl,
            syncAccount = prefs[KEY_SYNC_ACCOUNT] ?: defaults.syncAccount,
            syncFolder = prefs[KEY_SYNC_FOLDER] ?: defaults.syncFolder,
            syncPasswordSet = prefs[KEY_SYNC_PASSWORD_SET] ?: false,
            lastSyncAt = prefs[KEY_LAST_SYNC],
            developerMode = prefs[KEY_DEVELOPER_MODE] ?: defaults.developerMode,
            // Every bar number is read field by field, so a key that was never written falls
            // back to the shipped default rather than zeroing the whole group.
            barTuning = BarTuning(
                topBlur = prefs[KEY_TOP_BLUR] ?: barDefaults.topBlur,
                topHeavyBlur = prefs[KEY_TOP_HEAVY_BLUR] ?: barDefaults.topHeavyBlur,
                topTintAlpha = prefs[KEY_TOP_TINT] ?: barDefaults.topTintAlpha,
                topRampFromEdge = prefs[KEY_TOP_RAMP] ?: barDefaults.topRampFromEdge,
                bottomBlur = prefs[KEY_BOTTOM_BLUR] ?: barDefaults.bottomBlur,
                bottomHeavyBlur = prefs[KEY_BOTTOM_HEAVY_BLUR] ?: barDefaults.bottomHeavyBlur,
                bottomTintAlpha = prefs[KEY_BOTTOM_TINT] ?: barDefaults.bottomTintAlpha,
                bottomRampFromEdge = prefs[KEY_BOTTOM_RAMP] ?: barDefaults.bottomRampFromEdge,
                fabBlur = prefs[KEY_FAB_BLUR] ?: barDefaults.fabBlur,
                fabTintAlpha = prefs[KEY_FAB_TINT] ?: barDefaults.fabTintAlpha,
                freezeSample = prefs[KEY_FREEZE_SAMPLE] ?: barDefaults.freezeSample,
                downsampleBlur = prefs[KEY_DOWNSAMPLE_BLUR] ?: barDefaults.downsampleBlur
            )
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) = put(KEY_THEME, mode.name)
    suspend fun setDynamicColor(enabled: Boolean) = put(KEY_DYNAMIC_COLOR, enabled)
    suspend fun setVisualStyle(style: VisualStyle) = put(KEY_VISUAL_STYLE, style.name)
    suspend fun setReduceMotion(enabled: Boolean) = put(KEY_REDUCE_MOTION, enabled)
    suspend fun setNoteListTime(value: NoteListTime) = put(KEY_NOTE_LIST_TIME, value.name)

    suspend fun setFocusMinutes(minutes: Int) = put(KEY_FOCUS_MIN, minutes.coerceIn(1, 180))
    suspend fun setShortBreakMinutes(minutes: Int) = put(KEY_SHORT_BREAK, minutes.coerceIn(1, 60))
    suspend fun setLongBreakMinutes(minutes: Int) = put(KEY_LONG_BREAK, minutes.coerceIn(1, 120))
    suspend fun setLongBreakInterval(count: Int) = put(KEY_LONG_INTERVAL, count.coerceIn(2, 12))
    suspend fun setDailyFocusGoalMinutes(minutes: Int) = put(KEY_DAILY_GOAL, minutes.coerceIn(10, 720))
    suspend fun setFocusFlow(flow: FocusFlow) = put(KEY_FOCUS_FLOW, flow.name)

    suspend fun setNoteSort(sort: NoteSort) = put(KEY_NOTE_SORT, sort.name)
    suspend fun setNoteLayout(layout: NoteLayout) = put(KEY_NOTE_LAYOUT, layout.name)

    suspend fun setShowNoteColorInEditor(enabled: Boolean) = put(KEY_COLOR_IN_EDITOR, enabled)
    suspend fun setNoteDateDisplay(display: NoteDateDisplay) = put(KEY_NOTE_DATES, display.name)
    suspend fun setHeatmapMetric(name: String) = put(KEY_HEATMAP_METRIC, name)
    suspend fun setHeatmapRange(name: String) = put(KEY_HEATMAP_RANGE, name)

    suspend fun setTrashRetentionDays(days: Int) = put(KEY_TRASH_RETENTION, days.coerceIn(0, 365))
    suspend fun setDailyReviewReminder(enabled: Boolean) = put(KEY_REVIEW_REMINDER, enabled)
    // ---- 坚果云 credentials -------------------------------------------------------

    suspend fun setSyncUrl(url: String) = put(KEY_SYNC_URL, url.trim())
    suspend fun setSyncAccount(account: String) = put(KEY_SYNC_ACCOUNT, account.trim())
    suspend fun setSyncFolder(folder: String) = put(KEY_SYNC_FOLDER, folder.trim().ifBlank { "时迹" })

    /** Stores the 应用密码 encrypted. Nothing sensitive is ever written in the clear. */
    suspend fun setSyncPassword(password: String) {
        val trimmed = password.trim()
        val encrypted = if (trimmed.isEmpty()) null else secrets.encrypt(trimmed)
        store.edit { prefs ->
            if (encrypted == null) prefs.remove(KEY_SYNC_PASSWORD) else prefs[KEY_SYNC_PASSWORD] = encrypted
            prefs[KEY_SYNC_PASSWORD_SET] = encrypted != null
        }
    }

    /** The decrypted 应用密码, or null when unset or no longer decryptable. */
    suspend fun syncPassword(): String? {
        val raw = store.data.first()[KEY_SYNC_PASSWORD] ?: return null
        return secrets.decrypt(raw)
    }

    suspend fun setLastSyncAt(millis: Long) = put(KEY_LAST_SYNC, millis)

    // ---- 开发者模式 ---------------------------------------------------------------

    suspend fun setDeveloperMode(enabled: Boolean) = put(KEY_DEVELOPER_MODE, enabled)

    /** Writes back any field the caller changed; the rest are left as they are. */
    suspend fun setBarTuning(tuning: BarTuning) = store.edit { prefs ->
        prefs[KEY_TOP_BLUR] = tuning.topBlur
        prefs[KEY_TOP_HEAVY_BLUR] = tuning.topHeavyBlur
        prefs[KEY_TOP_TINT] = tuning.topTintAlpha
        prefs[KEY_TOP_RAMP] = tuning.topRampFromEdge
        prefs[KEY_BOTTOM_BLUR] = tuning.bottomBlur
        prefs[KEY_BOTTOM_HEAVY_BLUR] = tuning.bottomHeavyBlur
        prefs[KEY_BOTTOM_TINT] = tuning.bottomTintAlpha
        prefs[KEY_BOTTOM_RAMP] = tuning.bottomRampFromEdge
        prefs[KEY_FAB_BLUR] = tuning.fabBlur
        prefs[KEY_FAB_TINT] = tuning.fabTintAlpha
        prefs[KEY_FREEZE_SAMPLE] = tuning.freezeSample
        prefs[KEY_DOWNSAMPLE_BLUR] = tuning.downsampleBlur
    }

    private suspend fun <T> put(key: Preferences.Key<T>, value: T) {
        store.edit { it[key] = value }
    }

    private companion object {
        val KEY_THEME = stringPreferencesKey("theme_mode")
        val KEY_DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val KEY_VISUAL_STYLE = stringPreferencesKey("visual_style")
        val KEY_REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val KEY_FOCUS_MIN = intPreferencesKey("focus_minutes")
        val KEY_SHORT_BREAK = intPreferencesKey("short_break_minutes")
        val KEY_LONG_BREAK = intPreferencesKey("long_break_minutes")
        val KEY_LONG_INTERVAL = intPreferencesKey("long_break_interval")
        val KEY_DAILY_GOAL = intPreferencesKey("daily_focus_goal_minutes")
        /** Superseded by KEY_FOCUS_FLOW; still read so an upgrade keeps the old choice. */
        val KEY_AUTO_NEXT = booleanPreferencesKey("auto_start_next")
        val KEY_FOCUS_FLOW = stringPreferencesKey("focus_flow")
        val KEY_NOTE_SORT = stringPreferencesKey("note_sort")
        val KEY_NOTE_LAYOUT = stringPreferencesKey("note_layout")
        val KEY_COLOR_IN_EDITOR = booleanPreferencesKey("show_note_color_in_editor")
        val KEY_NOTE_DATES = stringPreferencesKey("note_date_display")
        val KEY_NOTE_LIST_TIME = stringPreferencesKey("note_list_time")
        val KEY_HEATMAP_METRIC = stringPreferencesKey("heatmap_metric")
        val KEY_HEATMAP_RANGE = stringPreferencesKey("heatmap_range")
        val KEY_TRASH_RETENTION = intPreferencesKey("trash_retention_days")
        val KEY_REVIEW_REMINDER = booleanPreferencesKey("daily_review_reminder")
        val KEY_SYNC_URL = stringPreferencesKey("sync_url")
        val KEY_SYNC_ACCOUNT = stringPreferencesKey("sync_account")
        val KEY_SYNC_FOLDER = stringPreferencesKey("sync_folder")
        val KEY_SYNC_PASSWORD = stringPreferencesKey("sync_password_encrypted")
        val KEY_SYNC_PASSWORD_SET = booleanPreferencesKey("sync_password_set")
        val KEY_LAST_SYNC = longPreferencesKey("last_sync_at")

        // 开发者模式 · 栏调参
        val KEY_DEVELOPER_MODE = booleanPreferencesKey("developer_mode")
        val KEY_TOP_BLUR = floatPreferencesKey("bar_top_blur")
        val KEY_TOP_HEAVY_BLUR = floatPreferencesKey("bar_top_heavy_blur")
        val KEY_TOP_TINT = floatPreferencesKey("bar_top_tint_alpha")
        val KEY_TOP_RAMP = floatPreferencesKey("bar_top_ramp")
        val KEY_BOTTOM_BLUR = floatPreferencesKey("bar_bottom_blur")
        val KEY_BOTTOM_HEAVY_BLUR = floatPreferencesKey("bar_bottom_heavy_blur")
        val KEY_BOTTOM_TINT = floatPreferencesKey("bar_bottom_tint_alpha")
        val KEY_BOTTOM_RAMP = floatPreferencesKey("bar_bottom_ramp")
        val KEY_FAB_BLUR = floatPreferencesKey("bar_fab_blur")
        val KEY_FAB_TINT = floatPreferencesKey("bar_fab_tint_alpha")
        val KEY_FREEZE_SAMPLE = booleanPreferencesKey("bar_freeze_sample")
        /** 0.7.9+ diagnostic: draw the blur ourselves instead of a `RenderEffect`. */
        val KEY_DOWNSAMPLE_BLUR = booleanPreferencesKey("bar_downsample_blur")
    }
}
