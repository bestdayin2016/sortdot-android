package com.sortdot.watcher

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.sortdot.watcher.ui.MainViewModel
import com.sortdot.watcher.ui.SortDotScreen
import com.sortdot.watcher.ui.theme.NothingTheme
import com.sortdot.watcher.util.StoragePermissionHelper

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Notification permission is optional; service still runs */ }

    private val legacyStorageLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPermissions()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !StoragePermissionHelper.hasNotificationPermission(this)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            val state by viewModel.uiState.collectAsState()
            NothingTheme {
                SortDotScreen(
                    state = state,
                    onRequestStoragePermission = ::requestStorageAccess,
                    onToggleWatcher = { viewModel.toggleWatcher() },
                    onSortNow = { viewModel.sortNow() },
                    onToggleCategory = { viewModel.toggleCategory(it) },
                    onToggleAutoSortOnStart = { viewModel.toggleAutoSortOnStart() },
                    onUndoEvent = { viewModel.undoEvent(it) },
                    onClearHistory = { viewModel.clearHistory() },
                    onDismissBanner = { viewModel.dismissBanner() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissions()
    }

    private fun requestStorageAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            startActivity(StoragePermissionHelper.createAllFilesAccessIntent(this))
        } else {
            legacyStorageLauncher.launch(
                arrayOf(
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                )
            )
        }
    }
}
