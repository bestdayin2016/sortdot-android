package com.sortdot.watcher

import com.sortdot.watcher.engine.FileSorter
import com.sortdot.watcher.engine.SortResult
import com.sortdot.watcher.model.FileCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FileSorterTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `classifies extensions into expected categories`() {
        assertEquals(FileCategory.IMAGES, FileCategory.fromFileName("wallpaper.PNG"))
        assertEquals(FileCategory.VIDEOS, FileCategory.fromFileName("clip.mp4"))
        assertEquals(FileCategory.DOCUMENTS, FileCategory.fromFileName("invoice.pdf"))
        assertEquals(FileCategory.COMPRESSED, FileCategory.fromFileName("backup.7z"))
        assertEquals(FileCategory.AUDIO, FileCategory.fromFileName("track.flac"))
        assertEquals(FileCategory.APKS, FileCategory.fromFileName("app-release.apk"))
        assertEquals(FileCategory.MISCELLANEOUS, FileCategory.fromFileName("firmware.bin"))
        assertEquals(FileCategory.MISCELLANEOUS, FileCategory.fromFileName("no_extension"))
        assertNull(FileCategory.fromFileName("download.crdownload"))
        assertNull(FileCategory.fromFileName(".hidden.jpg"))
    }

    @Test
    fun `sorts files into category subfolders and handles duplicates`() {
        val downloads = tempFolder.newFolder("Download")
        val first = File(downloads, "photo.jpg").apply { writeText("one") }
        val archive = File(downloads, "archive.zip").apply { writeText("zip") }
        val partial = File(downloads, "movie.mp4.part").apply { writeText("partial") }

        val enabled = FileCategory.entries.toSet()

        val result1 = FileSorter.sortFile(first, downloads, enabled)
        assertTrue(result1 is SortResult.Moved)
        assertFalse(first.exists())
        assertTrue(File(downloads, "Images/photo.jpg").exists())

        // Create another file with the same name
        val duplicate = File(downloads, "photo.jpg").apply { writeText("two") }
        val result2 = FileSorter.sortFile(duplicate, downloads, enabled)
        assertTrue(result2 is SortResult.Moved)
        assertTrue(File(downloads, "Images/photo (1).jpg").exists())

        // Compressed archive
        val result3 = FileSorter.sortFile(archive, downloads, enabled)
        assertTrue(result3 is SortResult.Moved)
        assertTrue(File(downloads, "Compressed/archive.zip").exists())

        // Partial download must be skipped
        val result4 = FileSorter.sortFile(partial, downloads, enabled)
        assertTrue(result4 is SortResult.Skipped)
        assertTrue(partial.exists())
    }

    @Test
    fun `respects disabled categories and undoes moves`() {
        val downloads = tempFolder.newFolder("Download2")
        val doc = File(downloads, "notes.txt").apply { writeText("hello") }
        val vid = File(downloads, "trailer.mkv").apply { writeText("video") }

        val onlyDocs = setOf(FileCategory.DOCUMENTS)
        val moved = FileSorter.sortAllExisting(downloads, onlyDocs)

        assertEquals(1, moved.size)
        assertEquals(FileCategory.DOCUMENTS, moved[0].event.category)
        assertTrue(File(downloads, "Documents/notes.txt").exists())
        assertTrue(vid.exists()) // Videos disabled, stays in root

        val undone = FileSorter.undoSort(moved[0].event)
        assertTrue(undone)
        assertTrue(File(downloads, "notes.txt").exists())
        assertFalse(File(downloads, "Documents/notes.txt").exists())
    }

    @Test
    fun `sorts nested subfolders while skipping category folders`() {
        val downloads = tempFolder.newFolder("Download3")
        val telegramNested = File(downloads, "Telegram/nested").apply { mkdirs() }
        val shot = File(telegramNested, "shot.jpg").apply { writeText("img") }
        val bin = File(downloads, "Browser/data.bin").apply {
            parentFile?.mkdirs()
            writeText("bin")
        }
        val alreadySorted = File(downloads, "Images/keep.png").apply {
            parentFile?.mkdirs()
            writeText("keep")
        }

        val moved = FileSorter.sortAllExisting(downloads, FileCategory.entries.toSet())
        assertEquals(2, moved.size)
        assertTrue(File(downloads, "Images/shot.jpg").exists())
        assertTrue(File(downloads, "Miscellaneous/data.bin").exists())
        assertTrue(alreadySorted.exists())
        assertFalse(shot.exists())
        assertFalse(bin.exists())

        // Undo restores back to original nested subfolder
        val shotEvent = moved.first { it.event.fileName == "shot.jpg" }.event
        assertTrue(FileSorter.undoSort(shotEvent))
        assertTrue(File(telegramNested, "shot.jpg").exists())
    }
}
