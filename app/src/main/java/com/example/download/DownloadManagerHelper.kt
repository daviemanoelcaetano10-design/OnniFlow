package com.example.download

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.webkit.MimeTypeMap
import android.webkit.URLUtil
import androidx.core.content.FileProvider
import com.example.data.local.BrowserRepository
import com.example.data.local.DownloadEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.net.URLDecoder
import java.util.Locale

class DownloadManagerHelper(
    private val context: Context,
    private val repository: BrowserRepository,
    private val scope: CoroutineScope
) {
    private val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager

    fun startDownload(
        url: String,
        userAgent: String? = null,
        contentDisposition: String? = null,
        mimeType: String? = null,
        contentLength: Long = 0
    ): Long {
        try {
            var resolvedFileName = sanitizeFileName(
                URLUtil.guessFileName(url, contentDisposition, mimeType)
            )

            if (resolvedFileName.isBlank() || resolvedFileName == "downloadfile.bin") {
                val uri = Uri.parse(url)
                val lastPath = uri.lastPathSegment
                if (!lastPath.isNullOrBlank()) {
                    resolvedFileName = sanitizeFileName(lastPath)
                }
            }

            val resolvedMimeType = mimeType ?: getMimeTypeFromFileName(resolvedFileName)

            val uri = Uri.parse(url)
            val request = DownloadManager.Request(uri).apply {
                setTitle(resolvedFileName)
                setDescription("Baixando com OnniFlow...")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setAllowedOverMetered(true)
                setAllowedOverRoaming(true)
                if (!userAgent.isNullOrBlank()) {
                    addRequestHeader("User-Agent", userAgent)
                }
                if (!resolvedMimeType.isNullOrBlank()) {
                    setMimeType(resolvedMimeType)
                }
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, resolvedFileName)
            }

            val downloadId = downloadManager.enqueue(request)
            val destinationPath = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                resolvedFileName
            ).absolutePath

            scope.launch(Dispatchers.IO) {
                repository.addDownload(
                    downloadId = downloadId,
                    fileName = resolvedFileName,
                    fileUrl = url,
                    filePath = destinationPath,
                    mimeType = resolvedMimeType ?: "application/octet-stream",
                    totalBytes = contentLength,
                    status = "DOWNLOADING"
                )
            }

            return downloadId
        } catch (e: Exception) {
            e.printStackTrace()
            return -1
        }
    }

    fun openFile(download: DownloadEntity): Boolean {
        return try {
            val file = File(download.filePath)
            if (!file.exists()) return false

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, download.mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Abrir com").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun shareFile(download: DownloadEntity): Boolean {
        return try {
            val file = File(download.filePath)
            if (!file.exists()) return false

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = download.mimeType.ifBlank { "*/*" }
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Compartilhar arquivo").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun cancelDownload(downloadId: Long) {
        try {
            downloadManager.remove(downloadId)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun deleteFile(download: DownloadEntity) {
        scope.launch(Dispatchers.IO) {
            try {
                if (download.downloadId > 0) {
                    downloadManager.remove(download.downloadId)
                }
                val file = File(download.filePath)
                if (file.exists()) {
                    file.delete()
                }
                repository.removeDownload(download.id)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    companion object {
        fun sanitizeFileName(name: String): String {
            return try {
                var decoded = URLDecoder.decode(name, "UTF-8")
                decoded = decoded.replace("[/\\\\:*?\"<>|]".toRegex(), "_")
                decoded.trim()
            } catch (_: Exception) {
                name.replace("[/\\\\:*?\"<>|]".toRegex(), "_")
            }
        }

        fun getMimeTypeFromFileName(fileName: String): String {
            val extension = fileName.substringAfterLast('.', "")
            if (extension.isNotBlank()) {
                val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension.lowercase(Locale.ROOT))
                if (mime != null) return mime
            }
            return when (fileName.substringAfterLast('.').lowercase(Locale.ROOT)) {
                "apk" -> "application/vnd.android.package-archive"
                "pdf" -> "application/pdf"
                "zip", "rar", "7z", "tar", "gz" -> "application/zip"
                "mp3", "wav", "ogg", "m4a", "flac" -> "audio/*"
                "mp4", "mkv", "avi", "mov", "webm" -> "video/*"
                "jpg", "jpeg", "png", "webp", "gif", "svg" -> "image/*"
                "txt", "md", "csv", "json" -> "text/plain"
                "doc", "docx" -> "application/msword"
                "xls", "xlsx" -> "application/vnd.ms-excel"
                else -> "*/*"
            }
        }

        fun formatFileSize(bytes: Long): String {
            if (bytes <= 0) return "0 B"
            val units = arrayOf("B", "KB", "MB", "GB", "TB")
            val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt().coerceIn(0, units.size - 1)
            val value = bytes / Math.pow(1024.0, digitGroups.toDouble())
            return String.format(Locale.getDefault(), "%.1f %s", value, units[digitGroups])
        }

        fun getCategoryForMime(mimeType: String, fileName: String): DownloadCategory {
            val mime = mimeType.lowercase(Locale.ROOT)
            val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
            return when {
                mime.startsWith("image/") || ext in listOf("jpg", "jpeg", "png", "webp", "gif", "svg") -> DownloadCategory.IMAGES
                mime.startsWith("video/") || ext in listOf("mp4", "mkv", "avi", "mov", "webm") -> DownloadCategory.VIDEOS
                mime.startsWith("audio/") || ext in listOf("mp3", "wav", "ogg", "m4a", "flac") -> DownloadCategory.AUDIO
                mime.contains("pdf") || mime.contains("document") || mime.contains("msword") || mime.contains("sheet") || ext in listOf("pdf", "doc", "docx", "xls", "xlsx", "txt") -> DownloadCategory.DOCS
                ext == "apk" || mime.contains("package-archive") -> DownloadCategory.APKS
                mime.contains("zip") || mime.contains("tar") || ext in listOf("zip", "rar", "7z", "gz") -> DownloadCategory.ARCHIVES
                else -> DownloadCategory.OTHERS
            }
        }
    }
}

enum class DownloadCategory(val label: String) {
    ALL("Todos"),
    IMAGES("Imagens"),
    VIDEOS("Vídeos"),
    DOCS("Documentos"),
    APKS("APKs"),
    AUDIO("Áudio"),
    ARCHIVES("Arquivos"),
    OTHERS("Outros")
}
