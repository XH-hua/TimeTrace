package com.timetrace.core.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.timetrace.core.data.model.NoteColor
import com.timetrace.core.data.model.NoteSort
import com.timetrace.core.data.security.SecretStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "timetrace_settings")

/** Persists user preferences with DataStore and exposes them as one immutable snapshot. */
class SettingsRepository(
    context: Context,
    private val store: DataStore<Preferences> = context.applicationContext.settingsDataStore
) {

    private val secrets = SecretStore()

    val settings: Flow<AppSettings> = store.data.map { prefs ->
        val defaults = AppSettings()
        val barDefaults = defaults.barTuning
        AppSettings(
            themeMode = prefs[KEY_THEME]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: defaults.themeMode,
            dynamicColor = prefs[KEY_DYNAMIC_COLOR] ?: defaults.dynamicColor,
            brandPalette = prefs[KEY_BRAND_PALETTE] ?: defaults.brandPalette,
            themeAccents = listOf("TEAL", "SAKURA", "LAVENDER", "AMBER", "WALLPAPER").associateWith { palette ->
                prefs[stringPreferencesKey("theme_accent_$palette")] ?: "AUTO"
            },
            sakuraBackground = prefs[KEY_SAKURA_BACKGROUND] ?: defaults.sakuraBackground,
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
            bottomGlassClarity = BottomGlassClarity.fromPreference(prefs[KEY_BOTTOM_GLASS_CLARITY]),
            floatingBarMode = FloatingBarMode.fromPreference(prefs[KEY_FLOATING_BAR_MODE]),
            folderBarAutoCollapse = prefs[KEY_FOLDER_BAR_AUTO_COLLAPSE] ?: true,
            fabStyle = prefs[KEY_FAB_STYLE]?.let { runCatching { FabStyle.valueOf(it) }.getOrNull() }
                ?: defaults.fabStyle,
            noteBodyLayout = NoteBodyLayout.fromStored(prefs[KEY_NOTE_BODY_LAYOUT]),
            noteTypewriter = prefs[KEY_NOTE_TYPEWRITER] ?: false,
            firstLineAsTitle = prefs[KEY_FIRST_LINE_TITLE] ?: false,
            readOnlyNoteIds = prefs[KEY_READ_ONLY_NOTES].orEmpty(),
            showNoteColorInEditor = prefs[KEY_COLOR_IN_EDITOR] ?: defaults.showNoteColorInEditor,
            recentCustomNoteColors = recentColors(prefs[KEY_RECENT_NOTE_COLORS]),
            noteDateDisplay = prefs[KEY_NOTE_DATES]
                ?.let { runCatching { NoteDateDisplay.valueOf(it) }.getOrNull() }
                ?: defaults.noteDateDisplay,
            noteListTime = prefs[KEY_NOTE_LIST_TIME]
                ?.let { runCatching { NoteListTime.valueOf(it) }.getOrNull() }
                ?: defaults.noteListTime,
            heatmapMetric = prefs[KEY_HEATMAP_METRIC] ?: defaults.heatmapMetric,
            heatmapRange = prefs[KEY_HEATMAP_RANGE] ?: defaults.heatmapRange,
            trashRetentionDays = prefs[KEY_TRASH_RETENTION] ?: defaults.trashRetentionDays,
            syncUrl = prefs[KEY_SYNC_URL] ?: defaults.syncUrl,
            syncAccount = prefs[KEY_SYNC_ACCOUNT] ?: defaults.syncAccount,
            syncFolder = prefs[KEY_SYNC_FOLDER] ?: defaults.syncFolder,
            syncPasswordSet = prefs[KEY_SYNC_PASSWORD_SET] ?: false,
            removePublicCopy = prefs[REMOVE_PUBLIC] ?: true,
            conflicts = prefs[CONFLICTS].orEmpty(),
            cloudBackupAt = prefs[CLOUD_BACKUP],
            lastSyncAt = prefs[KEY_LAST_SYNC],
            lastBackupExportAt = prefs[KEY_LAST_BACKUP_EXPORT],
            developerMode = prefs[KEY_DEBUG_OPTIONS] ?: defaults.developerMode,
            experimentalGlass = prefs[KEY_EXPERIMENTAL_GLASS] ?: defaults.experimentalGlass,
            // Only the three knobs 调试选项 still exposes are read back. The radii, the tint
            // alphas and the FAB numbers used to be persisted too, when they had sliders;
            // once the sliders went away those keys became write-once ghosts — a value tuned
            // in an older build would keep overriding the shipped number with no way left in
            // the UI to change it. That is exactly how the tab bar ended up looking flat on a
            // device whose stored bottom radius was tiny: a blur radius near zero draws the
            // sample sharp, which reads as "there is no blur". The keys themselves stay
            // orphaned (nothing deletes user data), they are simply no longer consulted.
            barTuning = BarTuning(
                topRampFromEdge = prefs[KEY_TOP_RAMP] ?: barDefaults.topRampFromEdge,
                bottomRampFromEdge = prefs[KEY_BOTTOM_RAMP] ?: barDefaults.bottomRampFromEdge,
                downsampleBlur = prefs[KEY_DOWNSAMPLE_BLUR] ?: barDefaults.downsampleBlur
            )
        )
    }

    val searchHistory: Flow<List<String>> = store.data.map { prefs ->
        decodeSearchHistory(prefs[KEY_SEARCH_HISTORY])
    }

    suspend fun addSearchHistory(term: String) = store.edit { prefs ->
        val current = decodeSearchHistory(prefs[KEY_SEARCH_HISTORY])
        prefs[KEY_SEARCH_HISTORY] = encodeSearchHistory(mergeSearchHistory(current, term))
    }

    suspend fun clearSearchHistory() = store.edit { prefs ->
        prefs.remove(KEY_SEARCH_HISTORY)
    }

    suspend fun setThemeMode(mode: ThemeMode) = put(KEY_THEME, mode.name)
    suspend fun setDynamicColor(enabled: Boolean) = put(KEY_DYNAMIC_COLOR, enabled)
    suspend fun setBrandPalette(palette: String) = put(KEY_BRAND_PALETTE, palette)
    suspend fun setThemeAccent(palette: String, accent: String) = put(stringPreferencesKey("theme_accent_$palette"), accent)
    suspend fun setSakuraBackground(enabled: Boolean) = put(KEY_SAKURA_BACKGROUND, enabled)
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
    suspend fun setBottomGlassClarity(clarity: BottomGlassClarity) = put(KEY_BOTTOM_GLASS_CLARITY, clarity.name)

    suspend fun setFloatingBarMode(mode: FloatingBarMode) = put(KEY_FLOATING_BAR_MODE, mode.name)
    suspend fun setFolderBarAutoCollapse(enabled: Boolean) = put(KEY_FOLDER_BAR_AUTO_COLLAPSE, enabled)

    suspend fun setFabStyle(style: FabStyle) = put(KEY_FAB_STYLE, style.name)

    suspend fun setNoteBodyLayout(value: NoteBodyLayout) = put(KEY_NOTE_BODY_LAYOUT, value.name)

    suspend fun setNoteTypewriter(enabled: Boolean) = put(KEY_NOTE_TYPEWRITER, enabled)

    suspend fun getReadingPosition(noteId: String): String? = store.data.first()[readingKey(noteId)]

    suspend fun setReadingPosition(noteId: String, position: String?) {
        val key = readingKey(noteId)
        store.edit { prefs ->
            if (position == null) prefs.remove(key) else prefs[key] = position
        }
    }

    private fun readingKey(noteId: String) = stringPreferencesKey("note_reading_" + noteId)
    suspend fun forgetPublicNote(id: String) {
        store.edit { prefs ->
            prefs.remove(readingKey(id))
            prefs[KEY_READ_ONLY_NOTES] = prefs[KEY_READ_ONLY_NOTES].orEmpty() - id
        }
    }


    suspend fun setFirstLineAsTitle(enabled: Boolean) = put(KEY_FIRST_LINE_TITLE, enabled)

    suspend fun setNoteReadOnly(id: String, readOnly: Boolean) {
        store.edit { prefs ->
            val current = prefs[KEY_READ_ONLY_NOTES].orEmpty()
            prefs[KEY_READ_ONLY_NOTES] = if (readOnly) current + id else current - id
        }
    }

    private fun recentColors(encoded: String?): List<Int> =
        encoded.orEmpty().splitToSequence(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { NoteColor.isOpaqueArgb(it) }
            .distinct()
            .take(RECENT_COLOR_LIMIT)
            .toList()

    /** Only the public editor may add colors to this shared history. */
    suspend fun rememberCustomNoteColor(argb: Int) {
        val color = NoteColor.custom(argb).raw
        store.edit { prefs ->
            val previous = recentColors(prefs[KEY_RECENT_NOTE_COLORS])
            prefs[KEY_RECENT_NOTE_COLORS] = (listOf(color) + (previous - color))
                .take(RECENT_COLOR_LIMIT).joinToString(",")
        }
    }

    suspend fun setShowNoteColorInEditor(enabled: Boolean) = put(KEY_COLOR_IN_EDITOR, enabled)
    suspend fun setNoteDateDisplay(display: NoteDateDisplay) = put(KEY_NOTE_DATES, display.name)
    suspend fun setHeatmapMetric(name: String) = put(KEY_HEATMAP_METRIC, name)
    suspend fun setHeatmapRange(name: String) = put(KEY_HEATMAP_RANGE, name)

    suspend fun setTrashRetentionDays(days: Int) = put(KEY_TRASH_RETENTION, days.coerceIn(0, 365))
    // ---- 坚果云 credentials -------------------------------------------------------

    suspend fun setRemovePublic(value: Boolean) = put(REMOVE_PUBLIC, value)
    suspend fun setCloudBackupAt(time: Long) = put(CLOUD_BACKUP, time)
    suspend fun markConflict(token: String, pending: Boolean) {
        store.edit {
            val current = it[CONFLICTS].orEmpty()
            it[CONFLICTS] = if (pending) current + token else current - token
        }
    }

    suspend fun resetSyncState() {
        store.edit {
            it.remove(KEY_LAST_SYNC)
            it.remove(CONFLICTS)
        }
    }

    suspend fun saveConnection(url: String, account: String, folder: String, password: String, changed: Boolean) {
        val encrypted = requireNotNull(secrets.encrypt(password))
        store.edit {
            it[KEY_SYNC_URL] = url
            it[KEY_SYNC_ACCOUNT] = account
            it[KEY_SYNC_FOLDER] = folder
            it[KEY_SYNC_PASSWORD] = encrypted
            it[KEY_SYNC_PASSWORD_SET] = true
            if (changed) {
                it.remove(KEY_LAST_BACKUP_EXPORT)
                it.remove(KEY_LAST_SYNC)
                it.remove(CLOUD_BACKUP)
                it.remove(CONFLICTS)
            }
        }
    }

    /**
     * The decrypted 应用密码, or null when unset or no longer decryptable.
     *
     * A Keystore key does not survive everything: restoring the app onto a new device (Auto
     * Backup copies the DataStore file but not the key), or resetting the screen lock, leaves
     * the ciphertext in place and permanently unreadable. The DataStore flag `syncPasswordSet`
     * would then keep the settings row saying 已设置 while every sync failed with 401 — the
     * comment in [SecretStore] promises to forget the password in that case, so this is where
     * that promise is kept: the stale bytes are deleted and the flag is lowered, and the UI
     * asks for the password again.
     */
    suspend fun syncPassword(): String? {
        val raw = store.data.first()[KEY_SYNC_PASSWORD] ?: return null
        secrets.decrypt(raw)?.let { return it }
        store.edit { prefs ->
            prefs.remove(KEY_SYNC_PASSWORD)
            prefs[KEY_SYNC_PASSWORD_SET] = false
        }
        return null
    }

    suspend fun setLastBackupExportAt(millis: Long) = put(KEY_LAST_BACKUP_EXPORT, millis)

    suspend fun setLastSyncAt(millis: Long) = put(KEY_LAST_SYNC, millis)

    // ---- 调试选项 -----------------------------------------------------------------

    suspend fun setDeveloperMode(enabled: Boolean) = put(KEY_DEBUG_OPTIONS, enabled)

    /** 实验模式 · 无渐变带的玻璃栏。只换渲染用的那一套数，不改 [barTuning] 本身。 */
    suspend fun setExperimentalGlass(enabled: Boolean) = put(KEY_EXPERIMENTAL_GLASS, enabled)

    /**
     * Writes the three knobs 调试选项 still owns: the two ramp widths and the blur
     * implementation. The radii/tints are shipped numbers now, so they are not written —
     * see the note where they are read.
     */
    suspend fun setBarTuning(tuning: BarTuning) = store.edit { prefs ->
        prefs[KEY_TOP_RAMP] = tuning.topRampFromEdge
        prefs[KEY_BOTTOM_RAMP] = tuning.bottomRampFromEdge
        prefs[KEY_DOWNSAMPLE_BLUR] = tuning.downsampleBlur
    }

    private suspend fun <T> put(key: Preferences.Key<T>, value: T) {
        store.edit { it[key] = value }
    }

    private companion object {
        val KEY_THEME = stringPreferencesKey("theme_mode")
        val KEY_DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val KEY_BRAND_PALETTE = stringPreferencesKey("brand_palette")
        val KEY_SAKURA_BACKGROUND = booleanPreferencesKey("sakura_background")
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
        /** 0.9.6: 设置 · 样式 → 悬浮按钮样式（默认 / 液态玻璃）。 */
        val KEY_BOTTOM_GLASS_CLARITY = stringPreferencesKey("bottom_glass_clarity")
        val KEY_FLOATING_BAR_MODE = stringPreferencesKey("floating_bar_mode")
        val KEY_FOLDER_BAR_AUTO_COLLAPSE = booleanPreferencesKey("folder_bar_auto_collapse")
        val KEY_FAB_STYLE = stringPreferencesKey("fab_style")
        val KEY_SEARCH_HISTORY = stringPreferencesKey("search_history_v1")
        val KEY_NOTE_BODY_LAYOUT = stringPreferencesKey("note_body_layout")
        val KEY_NOTE_TYPEWRITER = booleanPreferencesKey("note_typewriter")
        val KEY_FIRST_LINE_TITLE = booleanPreferencesKey("first_line_as_title")
        val KEY_READ_ONLY_NOTES = stringSetPreferencesKey("read_only_note_ids")
        val KEY_COLOR_IN_EDITOR = booleanPreferencesKey("show_note_color_in_editor")
        val KEY_RECENT_NOTE_COLORS = stringPreferencesKey("recent_custom_note_colors")
        const val RECENT_COLOR_LIMIT = 6
        val KEY_NOTE_DATES = stringPreferencesKey("note_date_display")
        val KEY_NOTE_LIST_TIME = stringPreferencesKey("note_list_time")
        val KEY_HEATMAP_METRIC = stringPreferencesKey("heatmap_metric")
        val KEY_HEATMAP_RANGE = stringPreferencesKey("heatmap_range")
        val KEY_TRASH_RETENTION = intPreferencesKey("trash_retention_days")
        val CONFLICTS = stringSetPreferencesKey("sync_conflicts")
        val CLOUD_BACKUP = longPreferencesKey("cloud_backup_time")
        val REMOVE_PUBLIC = booleanPreferencesKey("remove_public_copy")
        val KEY_SYNC_URL = stringPreferencesKey("sync_url")
        val KEY_SYNC_ACCOUNT = stringPreferencesKey("sync_account")
        val KEY_SYNC_FOLDER = stringPreferencesKey("sync_folder")
        val KEY_SYNC_PASSWORD = stringPreferencesKey("sync_password_encrypted")
        val KEY_SYNC_PASSWORD_SET = booleanPreferencesKey("sync_password_set")
        val KEY_LAST_BACKUP_EXPORT = longPreferencesKey("last_backup_export_at")
        val KEY_LAST_SYNC = longPreferencesKey("last_sync_at")

        // 调试选项 · 栏参数
        /**
         * A new key (0.8.4), so upgrading from a build where 开发者模式 was left on starts
         * with 调试选项 off. The old `developer_mode` key is intentionally orphaned.
         */
        val KEY_DEBUG_OPTIONS = booleanPreferencesKey("debug_options_enabled")
        /** 0.8.7: 实验模式 · 无渐变带的玻璃栏。 */
        val KEY_EXPERIMENTAL_GLASS = booleanPreferencesKey("experimental_glass")
        val KEY_TOP_RAMP = floatPreferencesKey("bar_top_ramp")
        val KEY_BOTTOM_RAMP = floatPreferencesKey("bar_bottom_ramp")
        /** 0.8.0 experimental: draw the blur ourselves instead of a large `RenderEffect`. */
        val KEY_DOWNSAMPLE_BLUR = booleanPreferencesKey("bar_downsample_blur")

        // Orphaned on purpose (0.8.5): the radii and tints had sliders until 0.8.3, and the
        // keys they wrote were still being honoured — a number tuned there could override the
        // shipped value forever, with no control left to change it back. The keys are:
        // bar_top_blur, bar_top_heavy_blur, bar_top_tint_alpha, bar_bottom_blur,
        // bar_bottom_heavy_blur, bar_bottom_tint_alpha, bar_fab_blur, bar_fab_tint_alpha.
        // They are no longer read or written; whatever is in DataStore is left alone.
    }
}
