package com.example.data.local

import kotlinx.coroutines.flow.Flow

class BrowserRepository(private val database: OnniFlowDatabase) {
    val bookmarks: Flow<List<BookmarkEntity>> = database.bookmarkDao().getAllBookmarks()
    val history: Flow<List<HistoryEntity>> = database.historyDao().getAllHistory()
    val downloads: Flow<List<DownloadEntity>> = database.downloadDao().getAllDownloads()

    fun getTabs(isIncognito: Boolean): Flow<List<TabEntity>> = database.tabDao().getTabs(isIncognito)

    fun isBookmarked(url: String): Flow<Boolean> = database.bookmarkDao().isBookmarked(url)

    suspend fun addBookmark(title: String, url: String, faviconUrl: String? = null): Long {
        return database.bookmarkDao().insertBookmark(
            BookmarkEntity(
                title = title.ifBlank { url },
                url = url,
                faviconUrl = faviconUrl
            )
        )
    }

    suspend fun removeBookmark(id: Long) {
        database.bookmarkDao().deleteBookmark(id)
    }

    suspend fun removeBookmarkByUrl(url: String) {
        database.bookmarkDao().deleteBookmarkByUrl(url)
    }

    suspend fun addHistory(title: String, url: String) {
        if (url.isNotBlank() && !url.startsWith("about:") && !url.startsWith("chrome:")) {
            database.historyDao().insertHistory(
                HistoryEntity(
                    title = title.ifBlank { url },
                    url = url,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun removeHistory(id: Long) {
        database.historyDao().deleteHistory(id)
    }

    suspend fun clearHistory() {
        database.historyDao().clearHistory()
    }

    suspend fun searchHistory(query: String): List<HistoryEntity> {
        return database.historyDao().searchHistory(query)
    }

    suspend fun addDownload(
        downloadId: Long,
        fileName: String,
        fileUrl: String,
        filePath: String,
        mimeType: String,
        totalBytes: Long,
        status: String = "DOWNLOADING"
    ): Long {
        return database.downloadDao().insertDownload(
            DownloadEntity(
                downloadId = downloadId,
                fileName = fileName,
                fileUrl = fileUrl,
                filePath = filePath,
                mimeType = mimeType,
                totalBytes = totalBytes,
                status = status
            )
        )
    }

    suspend fun updateDownload(download: DownloadEntity) {
        database.downloadDao().updateDownload(download)
    }

    suspend fun getDownloadBySystemId(downloadId: Long): DownloadEntity? {
        return database.downloadDao().getDownloadBySystemId(downloadId)
    }

    suspend fun removeDownload(id: Long) {
        database.downloadDao().deleteDownload(id)
    }

    suspend fun saveTab(tab: TabEntity): Long {
        return database.tabDao().insertTab(tab)
    }

    suspend fun updateTab(tab: TabEntity) {
        database.tabDao().updateTab(tab)
    }

    suspend fun deleteTab(id: Long) {
        database.tabDao().deleteTab(id)
    }

    suspend fun clearIncognitoTabs() {
        database.tabDao().clearIncognitoTabs()
    }
}
