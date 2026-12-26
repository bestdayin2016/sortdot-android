package com.sortdot.watcher.model

import androidx.compose.runtime.Immutable

@Immutable
data class SortEvent(
    val id: String,
    val fileName: String,
    val sourcePath: String,
    val destinationPath: String,
    val category: FileCategory,
    val sizeBytes: Long,
    val timestampMillis: Long
)
