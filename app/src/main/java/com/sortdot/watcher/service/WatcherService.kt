package com.sortdot.watcher.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.FileObserver
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.sortdot.watcher.MainActivity
import com.sortdot.watcher.R
import com.sortdot.watcher.SortDotApp
import com.sortdot.watcher.data.SortRepository
import com.sortdot.watcher.engine.FileSorter
import com.sortdot.watcher.engine.SortResult
import com.sortdot.watcher.model.FileCategory
import com.sortdot.watcher.util.StoragePermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.ConcurrentHashMap

class WatcherService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val pendingJobs = ConcurrentHashMap<String, Job>()
    private var fileObserver: FileObserver? = null
    private lateinit var repository: SortRepository

    override fun onCreate() {
        super.onCreate()
        repository = (application as SortDotApp).repository
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                repository.setWatcherDesired(false)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SORT_NOW -> {
                startForegroundWithNotification()
                serviceScope.launch {
                    sortExistingDownloads()
                }
                return START_STICKY
            }
        }

        if (!StoragePermissionHelper.hasStorageAccess(this)) {
            repository.setWatcherRunning(false)
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundWithNotification()
        repository.setWatcherRunning(true)
        repository.setWatcherDesired(true)
        startObservingDownloads()

        if (repository.autoSortOnStart.value) {
            serviceScope.launch {
                sortExistingDownloads()
            }
        }

        return START_STICKY
    }

    override fun onDestroy() {
        fileObserver?.stopWatching()
        fileObserver = null
        pendingJobs.values.forEach { it.cancel() }
        pendingJobs.clear()
        repository.setWatcherRunning(false)
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundWithNotification() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startObservingDownloads() {
        fileObserver?.stopWatching()
        val downloadsDir = StoragePermissionHelper.getDownloadsDirectory()
        if (!downloadsDir.exists()) {
            downloadsDir.mkdirs()
        }

        val eventMask = FileObserver.CLOSE_WRITE or
            FileObserver.MOVED_TO or
            FileObserver.CREATE

        val observer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            object : FileObserver(downloadsDir, eventMask) {
                override fun onEvent(event: Int, path: String?) {
                    handleFileEvent(downloadsDir, path)
                }
            }
        } else {
            @Suppress("DEPRECATION")
            object : FileObserver(downloadsDir.absolutePath, eventMask) {
                override fun onEvent(event: Int, path: String?) {
                    handleFileEvent(downloadsDir, path)
                }
            }
        }

        observer.startWatching()
        fileObserver = observer
    }

    private fun handleFileEvent(downloadsDir: File, relativePath: String?) {
        if (relativePath.isNullOrBlank()) return
        if (FileCategory.isTempOrHidden(relativePath)) return

        val targetFile = File(downloadsDir, relativePath)
        // Cancel any previous debounce job for the same filename
        pendingJobs[relativePath]?.cancel()

        val job = serviceScope.launch {
            // Wait for download managers / browsers to finish flushing & renaming
            delay(SETTLE_DELAY_MS)
            if (!targetFile.exists() || !targetFile.isFile) return@launch

            val initialSize = targetFile.length()
            delay(STABILITY_CHECK_MS)
            if (!targetFile.exists() || !targetFile.isFile) return@launch

            val stableSize = targetFile.length()
            if (initialSize != stableSize || stableSize == 0L) {
                // Still writing; wait a bit longer
                delay(SETTLE_DELAY_MS)
            }

            if (!targetFile.exists() || !targetFile.isFile) return@launch
            val result = FileSorter.sortFile(
                file = targetFile,
                downloadsDir = downloadsDir,
                enabledCategories = repository.enabledCategories.value
            )
            if (result is SortResult.Moved) {
                repository.recordSortEvent(result.event)
                updateNotification()
            }
            pendingJobs.remove(relativePath)
        }
        pendingJobs[relativePath] = job
    }

    private fun sortExistingDownloads() {
        val downloadsDir = StoragePermissionHelper.getDownloadsDirectory()
        val movedList = FileSorter.sortAllExisting(
            downloadsDir = downloadsDir,
            enabledCategories = repository.enabledCategories.value
        )
        if (movedList.isNotEmpty()) {
            movedList.forEach { repository.recordSortEvent(it.event) }
            updateNotification()
        }
    }

    private fun updateNotification() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, WatcherService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val totalSorted = repository.categoryCounts.value.values.sum()
        val contentText = if (totalSorted > 0) {
            "ACTIVE · $totalSorted FILES SORTED"
        } else {
            "ACTIVE · MONITORING /DOWNLOAD"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_sort)
            .setContentTitle("SORT. WATCHER")
            .setContentText(contentText)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppIntent)
            .addAction(0, "STOP", stopIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "sortdot_watcher_channel"
        private const val NOTIFICATION_ID = 1001
        private const val SETTLE_DELAY_MS = 1200L
        private const val STABILITY_CHECK_MS = 350L

        const val ACTION_START = "com.sortdot.watcher.ACTION_START"
        const val ACTION_STOP = "com.sortdot.watcher.ACTION_STOP"
        const val ACTION_SORT_NOW = "com.sortdot.watcher.ACTION_SORT_NOW"

        fun start(context: Context) {
            val intent = Intent(context, WatcherService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, WatcherService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
