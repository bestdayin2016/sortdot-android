package com.sortdot.watcher.data

import android.content.Context
import android.content.SharedPreferences
import com.sortdot.watcher.model.FileCategory
import com.sortdot.watcher.model.SortEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class SortRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _enabledCategories = MutableStateFlow(loadEnabledCategories())
    val enabledCategories: StateFlow<Set<FileCategory>> = _enabledCategories.asStateFlow()

    private val _recentEvents = MutableStateFlow(loadEvents())
    val recentEvents: StateFlow<List<SortEvent>> = _recentEvents.asStateFlow()

    private val _categoryCounts = MutableStateFlow(loadCategoryCounts())
    val categoryCounts: StateFlow<Map<FileCategory, Int>> = _categoryCounts.asStateFlow()

    private val _isWatcherRunning = MutableStateFlow(false)
    val isWatcherRunning: StateFlow<Boolean> = _isWatcherRunning.asStateFlow()

    private val _watcherDesired = MutableStateFlow(prefs.getBoolean(KEY_WATCHER_DESIRED, false))
    val watcherDesired: StateFlow<Boolean> = _watcherDesired.asStateFlow()

    private val _autoSortOnStart = MutableStateFlow(prefs.getBoolean(KEY_AUTO_SORT_ON_START, true))
    val autoSortOnStart: StateFlow<Boolean> = _autoSortOnStart.asStateFlow()

    fun setWatcherRunning(running: Boolean) {
        _isWatcherRunning.value = running
    }

    fun setWatcherDesired(desired: Boolean) {
        _watcherDesired.value = desired
        prefs.edit().putBoolean(KEY_WATCHER_DESIRED, desired).apply()
    }

    fun setAutoSortOnStart(enabled: Boolean) {
        _autoSortOnStart.value = enabled
        prefs.edit().putBoolean(KEY_AUTO_SORT_ON_START, enabled).apply()
    }

    fun toggleCategory(category: FileCategory) {
        val current = _enabledCategories.value.toMutableSet()
        if (category in current) {
            current.remove(category)
        } else {
            current.add(category)
        }
        _enabledCategories.value = current
        prefs.edit()
            .putStringSet(KEY_ENABLED_CATEGORIES, current.map { it.name }.toSet())
            .apply()
    }

    @Synchronized
    fun recordSortEvent(event: SortEvent) {
        val updatedEvents = (listOf(event) + _recentEvents.value).take(MAX_HISTORY)
        _recentEvents.value = updatedEvents
        saveEvents(updatedEvents)

        val updatedCounts = _categoryCounts.value.toMutableMap()
        updatedCounts[event.category] = (updatedCounts[event.category] ?: 0) + 1
        _categoryCounts.value = updatedCounts
        prefs.edit().putInt(countKey(event.category), updatedCounts[event.category] ?: 0).apply()
    }

    @Synchronized
    fun removeSortEvent(eventId: String) {
        val target = _recentEvents.value.firstOrNull { it.id == eventId }
        val updatedEvents = _recentEvents.value.filterNot { it.id == eventId }
        _recentEvents.value = updatedEvents
        saveEvents(updatedEvents)

        if (target != null) {
            val updatedCounts = _categoryCounts.value.toMutableMap()
            val nextCount = ((updatedCounts[target.category] ?: 1) - 1).coerceAtLeast(0)
            updatedCounts[target.category] = nextCount
            _categoryCounts.value = updatedCounts
            prefs.edit().putInt(countKey(target.category), nextCount).apply()
        }
    }

    @Synchronized
    fun clearHistory() {
        _recentEvents.value = emptyList()
        prefs.edit().remove(KEY_EVENTS_JSON).apply()
    }

    private fun loadEnabledCategories(): Set<FileCategory> {
        val stored = prefs.getStringSet(KEY_ENABLED_CATEGORIES, null)
            ?: return FileCategory.entries.toSet()
        return stored.mapNotNull { name ->
            runCatching { FileCategory.valueOf(name) }.getOrNull()
        }.toSet()
    }

    private fun loadCategoryCounts(): Map<FileCategory, Int> {
        return FileCategory.entries.associateWith { category ->
            prefs.getInt(countKey(category), 0)
        }
    }

    private fun countKey(category: FileCategory): String = "count_${category.name}"

    private fun loadEvents(): List<SortEvent> {
        val raw = prefs.getString(KEY_EVENTS_JSON, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val category = runCatching {
                        FileCategory.valueOf(obj.getString("category"))
                    }.getOrNull() ?: continue
                    add(
                        SortEvent(
                            id = obj.getString("id"),
                            fileName = obj.getString("fileName"),
                            sourcePath = obj.getString("sourcePath"),
                            destinationPath = obj.getString("destinationPath"),
                            category = category,
                            sizeBytes = obj.optLong("sizeBytes", 0L),
                            timestampMillis = obj.optLong("timestampMillis", 0L)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveEvents(events: List<SortEvent>) {
        val array = JSONArray()
        for (event in events) {
            array.put(
                JSONObject().apply {
                    put("id", event.id)
                    put("fileName", event.fileName)
                    put("sourcePath", event.sourcePath)
                    put("destinationPath", event.destinationPath)
                    put("category", event.category.name)
                    put("sizeBytes", event.sizeBytes)
                    put("timestampMillis", event.timestampMillis)
                }
            )
        }
        prefs.edit().putString(KEY_EVENTS_JSON, array.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "sortdot_prefs"
        private const val KEY_ENABLED_CATEGORIES = "enabled_categories"
        private const val KEY_EVENTS_JSON = "recent_events_json"
        private const val KEY_WATCHER_DESIRED = "watcher_desired"
        private const val KEY_AUTO_SORT_ON_START = "auto_sort_on_start"
        private const val MAX_HISTORY = 40
    }
}
