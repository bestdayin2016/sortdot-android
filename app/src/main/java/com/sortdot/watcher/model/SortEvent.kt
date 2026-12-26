package com.sortdot.watcher.model

data class SortEvent(
    val id: String,
    val fileName: String,
    val sourcePath: String,
    val destinationPath: String,
    val category: FileCategory,
    val sizeBytes: Long,
    val timestampMillis: Long
)
