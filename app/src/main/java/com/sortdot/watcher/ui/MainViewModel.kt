package com.sortdot.watcher.ui

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sortdot.watcher.SortDotApp
import com.sortdot.watcher.engine.FileSorter
import com.sortdot.watcher.model.FileCategory
import com.sortdot.watcher.model.SortEvent
import com.sortdot.watcher.service.WatcherService
import com.sortdot.watcher.util.StoragePermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class SortDotUiState(
    val hasStorageAccess: Boolean = false,
    val isWatcherRunning: Boolean = false,
    val enabledCategories: Set<FileCategory> = FileCategory.entries.toSet(),
    val categoryCounts: Map<FileCategory, Int> = emptyMap(),
    val recentEvents: List<SortEvent> = emptyList(),
    val autoSortOnStart: Boolean = true,
    val isSortingNow: Boolean = false,
    val statusBanner: String? = null
) {
    val totalSorted: Int
        get() = categoryCounts.values.sum()
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as SortDotApp).repository
    private val _hasStorageAccess = MutableStateFlow(StoragePermissionHelper.hasStorageAccess(application))
    private val _isSortingNow = MutableStateFlow(false)
    private val _statusBanner = MutableStateFlow<String?>(null)

    private val baseState = combine(
        _hasStorageAccess,
        repository.isWatcherRunning,
        repository.enabledCategories,
        repository.categoryCounts,
        repository.recentEvents
    ) { hasAccess, running, enabled, counts, events ->
        SortDotUiState(
            hasStorageAccess = hasAccess,
            isWatcherRunning = running,
            enabledCategories = enabled,
            categoryCounts = counts,
            recentEvents = events
        )
    }

    val uiState: StateFlow<SortDotUiState> = combine(
        baseState,
        repository.autoSortOnStart,
        _isSortingNow,
        _statusBanner
    ) { base, autoSort, sortingNow, banner ->
        base.copy(
            autoSortOnStart = autoSort,
            isSortingNow = sortingNow,
            statusBanner = banner
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SortDotUiState(hasStorageAccess = _hasStorageAccess.value)
    )

    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    fun refreshPermissions() {
        val context = getApplication<Application>()
        _hasStorageAccess.value = StoragePermissionHelper.hasStorageAccess(context)
        if (_hasStorageAccess.value && repository.watcherDesired.value && !repository.isWatcherRunning.value) {
            WatcherService.start(context)
        }
    }

    fun toggleWatcher() {
        val context = getApplication<Application>()
        if (!StoragePermissionHelper.hasStorageAccess(context)) {
            _statusBanner.value = "GRANT ALL FILES ACCESS FIRST"
            return
        }
        if (repository.isWatcherRunning.value) {
            WatcherService.stop(context)
            _statusBanner.value = "WATCHER PAUSED"
        } else {
            WatcherService.start(context)
            _statusBanner.value = "WATCHER ACTIVE"
        }
    }

    fun sortNow() {
        val context = getApplication<Application>()
        if (!StoragePermissionHelper.hasStorageAccess(context)) {
            _statusBanner.value = "GRANT ALL FILES ACCESS FIRST"
            return
        }
        if (_isSortingNow.value) return

        viewModelScope.launch(Dispatchers.IO) {
            _isSortingNow.value = true
            val downloadsDir = StoragePermissionHelper.getDownloadsDirectory()
            val moved = FileSorter.sortAllExisting(
                downloadsDir = downloadsDir,
                enabledCategories = repository.enabledCategories.value
            )
            moved.forEach { repository.recordSortEvent(it.event) }
            _statusBanner.value = if (moved.isEmpty()) {
                "DOWNLOADS ALREADY CLEAN"
            } else {
                "SORTED ${moved.size} FILE${if (moved.size == 1) "" else "S"}"
            }
            _isSortingNow.value = false
        }
    }

    fun toggleCategory(category: FileCategory) {
        repository.toggleCategory(category)
    }

    fun toggleAutoSortOnStart() {
        repository.setAutoSortOnStart(!repository.autoSortOnStart.value)
    }

    fun undoEvent(event: SortEvent) {
        viewModelScope.launch(Dispatchers.IO) {
            val restored = FileSorter.undoSort(event)
            if (restored) {
                repository.removeSortEvent(event.id)
                _statusBanner.value = "RESTORED ${event.fileName.uppercase()}"
            } else {
                repository.removeSortEvent(event.id)
                _statusBanner.value = "FILE NO LONGER AT DESTINATION"
            }
        }
    }

    fun clearHistory() {
        repository.clearHistory()
        _statusBanner.value = "ACTIVITY CLEARED"
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }
}
