package com.sortdot.watcher.model

enum class FileCategory(
    val folderName: String,
    val displayLabel: String,
    val subtitle: String,
    val extensions: Set<String>
) {
    IMAGES(
        folderName = "Images",
        displayLabel = "IMAGES",
        subtitle = "JPG · PNG · WEBP · RAW",
        extensions = setOf(
            "jpg", "jpeg", "png", "webp", "gif", "heic", "heif",
            "avif", "bmp", "svg", "dng", "raw", "tiff", "tif", "ico"
        )
    ),
    VIDEOS(
        folderName = "Videos",
        displayLabel = "VIDEOS",
        subtitle = "MP4 · MKV · MOV · WEBM",
        extensions = setOf(
            "mp4", "mkv", "mov", "avi", "webm", "flv", "wmv",
            "m4v", "3gp", "ts", "mts"
        )
    ),
    DOCUMENTS(
        folderName = "Documents",
        displayLabel = "DOCUMENTS",
        subtitle = "PDF · DOCX · TXT · CSV",
        extensions = setOf(
            "pdf", "doc", "docx", "txt", "md", "rtf", "odt",
            "xls", "xlsx", "csv", "ppt", "pptx", "epub", "json", "xml", "log"
        )
    ),
    COMPRESSED(
        folderName = "Compressed",
        displayLabel = "COMPRESSED",
        subtitle = "ZIP · RAR · 7Z · TAR",
        extensions = setOf(
            "zip", "rar", "7z", "tar", "gz", "bz2", "xz",
            "tgz", "zst", "iso", "cab", "lz"
        )
    ),
    AUDIO(
        folderName = "Audio",
        displayLabel = "AUDIO",
        subtitle = "MP3 · FLAC · WAV · OGG",
        extensions = setOf(
            "mp3", "wav", "flac", "aac", "ogg", "m4a", "opus", "wma", "aiff"
        )
    ),
    APKS(
        folderName = "APKs",
        displayLabel = "INSTALLERS",
        subtitle = "APK · XAPK · APKM",
        extensions = setOf(
            "apk", "xapk", "apkm", "apks"
        )
    ),
    MISCELLANEOUS(
        folderName = "Miscellaneous",
        displayLabel = "MISC",
        subtitle = "ALL OTHER FILES",
        extensions = emptySet()
    );

    companion object {
        private val tempExtensions = setOf(
            "tmp", "part", "crdownload", "download", "partial", "pending"
        )

        fun isTempOrHidden(fileName: String): Boolean {
            if (fileName.isBlank() || fileName.startsWith(".")) return true
            val ext = fileName.substringAfterLast('.', "").lowercase()
            return ext in tempExtensions
        }

        fun fromFileName(fileName: String): FileCategory? {
            if (isTempOrHidden(fileName)) return null
            val ext = fileName.substringAfterLast('.', "").lowercase()
            if (ext.isNotEmpty()) {
                val matched = entries.firstOrNull { it != MISCELLANEOUS && ext in it.extensions }
                if (matched != null) return matched
            }
            return MISCELLANEOUS
        }
    }
}
