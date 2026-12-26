package com.sortdot.watcher.engine

import com.sortdot.watcher.model.FileCategory
import com.sortdot.watcher.model.SortEvent
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID

sealed class SortResult {
    data class Moved(val event: SortEvent) : SortResult()
    data class Skipped(val reason: String) : SortResult()
    data class Error(val message: String) : SortResult()
}

object FileSorter {

    fun classify(file: File, enabledCategories: Set<FileCategory>): FileCategory? {
        if (!file.exists() || !file.isFile) return null
        val category = FileCategory.fromFileName(file.name) ?: return null
        return if (category in enabledCategories) category else null
    }

    fun resolveUniqueDestination(targetDir: File, fileName: String): File {
        val candidate = File(targetDir, fileName)
        if (!candidate.exists()) return candidate

        val dotIndex = fileName.lastIndexOf('.')
        val baseName = if (dotIndex > 0) fileName.substring(0, dotIndex) else fileName
        val extension = if (dotIndex > 0) fileName.substring(dotIndex) else ""

        var counter = 1
        while (true) {
            val numbered = File(targetDir, "$baseName ($counter)$extension")
            if (!numbered.exists()) return numbered
            counter++
        }
    }

    fun sortFile(
        file: File,
        downloadsDir: File,
        enabledCategories: Set<FileCategory>
    ): SortResult {
        if (!file.exists()) return SortResult.Skipped("File no longer exists")
        if (file.isDirectory) return SortResult.Skipped("Directory ignored")
        if (FileCategory.isTempOrHidden(file.name)) {
            return SortResult.Skipped("Temporary or hidden file ignored")
        }

        // Only sort files directly inside downloadsDir
        val parent = file.parentFile
        if (parent == null || parent.canonicalPath != downloadsDir.canonicalPath) {
            return SortResult.Skipped("Not in root Downloads directory")
        }

        val category = classify(file, enabledCategories)
            ?: return SortResult.Skipped("Category disabled or unsupported extension")

        val targetDir = File(downloadsDir, category.folderName)
        if (!targetDir.exists() && !targetDir.mkdirs()) {
            return SortResult.Error("Could not create ${category.folderName} folder")
        }

        val destination = resolveUniqueDestination(targetDir, file.name)
        val fileSize = file.length()
        val sourcePath = file.absolutePath

        return try {
            try {
                Files.move(
                    file.toPath(),
                    destination.toPath(),
                    StandardCopyOption.ATOMIC_MOVE
                )
            } catch (_: Exception) {
                Files.move(
                    file.toPath(),
                    destination.toPath(),
                    StandardCopyOption.REPLACE_EXISTING
                )
            }

            SortResult.Moved(
                SortEvent(
                    id = UUID.randomUUID().toString(),
                    fileName = destination.name,
                    sourcePath = sourcePath,
                    destinationPath = destination.absolutePath,
                    category = category,
                    sizeBytes = fileSize,
                    timestampMillis = System.currentTimeMillis()
                )
            )
        } catch (e: Exception) {
            SortResult.Error(e.message ?: "Failed to move ${file.name}")
        }
    }

    fun sortAllExisting(
        downloadsDir: File,
        enabledCategories: Set<FileCategory>
    ): List<SortResult.Moved> {
        if (!downloadsDir.exists() || !downloadsDir.isDirectory) return emptyList()
        val files = downloadsDir.listFiles() ?: return emptyList()
        val moved = mutableListOf<SortResult.Moved>()
        for (file in files) {
            if (file.isFile) {
                val result = sortFile(file, downloadsDir, enabledCategories)
                if (result is SortResult.Moved) {
                    moved.add(result)
                }
            }
        }
        return moved
    }

    fun undoSort(event: SortEvent): Boolean {
        val movedFile = File(event.destinationPath)
        if (!movedFile.exists() || !movedFile.isFile) return false

        val originalFile = File(event.sourcePath)
        val downloadsDir = originalFile.parentFile ?: return false
        if (!downloadsDir.exists()) return false

        val restoreTarget = resolveUniqueDestination(downloadsDir, originalFile.name)
        return try {
            Files.move(
                movedFile.toPath(),
                restoreTarget.toPath(),
                StandardCopyOption.REPLACE_EXISTING
            )
            true
        } catch (_: Exception) {
            false
        }
    }
}
