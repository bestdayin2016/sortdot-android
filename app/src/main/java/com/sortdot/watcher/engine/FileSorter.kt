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

    private val categoryFolderNames: Set<String> =
        FileCategory.entries.map { it.folderName.lowercase() }.toSet()

    fun isCategoryFolder(dir: File, downloadsDir: File): Boolean {
        val parent = dir.parentFile ?: return false
        return parent.canonicalPath == downloadsDir.canonicalPath &&
            dir.name.lowercase() in categoryFolderNames
    }

    fun isInsideCategoryFolder(file: File, downloadsDir: File): Boolean {
        val rootPath = downloadsDir.canonicalPath
        val filePath = file.canonicalPath
        if (!filePath.startsWith(rootPath + File.separator)) return false
        val relative = filePath.removePrefix(rootPath + File.separator)
        val firstSegment = relative.substringBefore(File.separatorChar)
        // If there is no separator, the file is directly in Downloads root (not inside a subfolder)
        if (firstSegment == relative) return false
        return firstSegment.lowercase() in categoryFolderNames
    }

    private fun hasHiddenPathSegment(file: File, downloadsDir: File): Boolean {
        val rootPath = downloadsDir.canonicalPath
        val filePath = file.canonicalPath
        if (!filePath.startsWith(rootPath + File.separator)) return true
        val relative = filePath.removePrefix(rootPath + File.separator)
        return relative.split(File.separatorChar).any { it.startsWith(".") }
    }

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

        val rootPath = downloadsDir.canonicalPath
        val filePath = file.canonicalPath
        if (!filePath.startsWith(rootPath + File.separator)) {
            return SortResult.Skipped("Outside Downloads directory")
        }
        if (hasHiddenPathSegment(file, downloadsDir)) {
            return SortResult.Skipped("Inside hidden directory")
        }
        if (isInsideCategoryFolder(file, downloadsDir)) {
            return SortResult.Skipped("Already inside a category folder")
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
        val moved = mutableListOf<SortResult.Moved>()
        val rootPath = downloadsDir.canonicalPath
        downloadsDir.walkTopDown()
            .onEnter { dir ->
                if (dir.canonicalPath == rootPath) {
                    true
                } else {
                    !dir.name.startsWith(".") && !isCategoryFolder(dir, downloadsDir)
                }
            }
            .forEach { file ->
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
        val originalDir = originalFile.parentFile ?: return false
        if (!originalDir.exists() && !originalDir.mkdirs()) return false

        val restoreTarget = resolveUniqueDestination(originalDir, originalFile.name)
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
