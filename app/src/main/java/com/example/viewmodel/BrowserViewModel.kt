package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.adblock.AdBlockEngine
import com.example.ai.ChatMessage
import com.example.ai.GeminiAiService
import com.example.ai.MessageSender
import com.example.customization.AccentColorOption
import com.example.customization.ThemePreset
import com.example.customization.ToolbarPosition
import com.example.customization.UserCustomization
import com.example.customization.WebSearchEngine
import com.example.data.local.BookmarkEntity
import com.example.data.local.BrowserRepository
import com.example.data.local.DownloadEntity
import com.example.data.local.HistoryEntity
import com.example.data.local.OnniFlowDatabase
import com.example.data.local.QuickShortcut
import com.example.download.DownloadCategory
import com.example.download.DownloadManagerHelper
import com.example.imagesearch.ExtractedImage
import com.example.imagesearch.ImageSearchEngine
import com.example.imagesearch.ImageSearchManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.net.URLDecoder
import java.util.UUID

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Início",
    val url: String = "onniflow://home",
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isIncognito: Boolean = false,
    val isDesktopMode: Boolean = false,
    val faviconUrl: String? = null,
    val blockedAdsCount: Int = 0,
    val extractedImages: List<ExtractedImage> = emptyList(),
    val pageTextContent: String = ""
)

enum class ActiveSheet {
    NONE,
    TABS,
    AI_ASSISTANT,
    DOWNLOADS,
    IMAGE_HUB,
    BOOKMARKS_HISTORY,
    SETTINGS
}

data class ContextMenuData(
    val type: Int = 0,
    val extra: String = "",
    val linkUrl: String? = null,
    val imageUrl: String? = null
)

class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val db = OnniFlowDatabase.getDatabase(application)
    val repository = BrowserRepository(db)
    val downloadHelper = DownloadManagerHelper(application, repository, viewModelScope)
    val aiService = GeminiAiService()

    private val prefs = application.getSharedPreferences("onniflow_prefs", Context.MODE_PRIVATE)

    // Customization state
    private val _customization = MutableStateFlow(loadCustomization())
    val customization: StateFlow<UserCustomization> = _customization.asStateFlow()

    // Tabs state
    private val initialTab = BrowserTab(title = "Início", url = "onniflow://home")
    private val _tabs = MutableStateFlow<List<BrowserTab>>(listOf(initialTab))
    val tabs: StateFlow<List<BrowserTab>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow(initialTab.id)
    val activeTabId: StateFlow<String> = _activeTabId.asStateFlow()

    val activeTab: StateFlow<BrowserTab?> = combine(_tabs, _activeTabId) { tabList, activeId ->
        tabList.find { it.id == activeId } ?: tabList.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, initialTab)

    // Sheets & Dialogs state
    private val _activeSheet = MutableStateFlow(ActiveSheet.NONE)
    val activeSheet: StateFlow<ActiveSheet> = _activeSheet.asStateFlow()

    private val _previewImage = MutableStateFlow<ExtractedImage?>(null)
    val previewImage: StateFlow<ExtractedImage?> = _previewImage.asStateFlow()

    private val _contextMenu = MutableStateFlow<ContextMenuData?>(null)
    val contextMenu: StateFlow<ContextMenuData?> = _contextMenu.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    // AI State
    private val _aiMessages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                sender = MessageSender.AI,
                text = "Olá! Eu sou o **OnniAI**, seu assistente integrado ao OnniFlow. Como posso te ajudar com a navegação hoje? Você pode me pedir para resumir a página aberta, explicar conceitos, traduzir textos ou tirar qualquer dúvida."
            )
        )
    )
    val aiMessages: StateFlow<List<ChatMessage>> = _aiMessages.asStateFlow()

    private val _isAiGenerating = MutableStateFlow(false)
    val isAiGenerating: StateFlow<Boolean> = _isAiGenerating.asStateFlow()

    // Downloads State
    val allDownloads: StateFlow<List<DownloadEntity>> = repository.downloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _downloadCategory = MutableStateFlow(DownloadCategory.ALL)
    val downloadCategory: StateFlow<DownloadCategory> = _downloadCategory.asStateFlow()

    private val _downloadSearchQuery = MutableStateFlow("")
    val downloadSearchQuery: StateFlow<String> = _downloadSearchQuery.asStateFlow()

    // Bookmarks & History
    val allBookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allHistory: StateFlow<List<HistoryEntity>> = repository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Default Quick Shortcuts
    val defaultShortcuts = listOf(
        QuickShortcut("google", "Google", "https://www.google.com", "search", 0xFF4285F4),
        QuickShortcut("youtube", "YouTube", "https://www.youtube.com", "video", 0xFFFF0000),
        QuickShortcut("unsplash", "Unsplash HD", "https://unsplash.com", "image", 0xFF10B981),
        QuickShortcut("wikipedia", "Wikipédia", "https://pt.wikipedia.org", "book", 0xFF6366F1),
        QuickShortcut("reddit", "Reddit", "https://www.reddit.com", "chat", 0xFFFF4500),
        QuickShortcut("github", "GitHub", "https://github.com", "code", 0xFF24292E),
        QuickShortcut("g1", "Notícias G1", "https://g1.globo.com", "newspaper", 0xFFC4170C),
        QuickShortcut("techcrunch", "TechCrunch", "https://techcrunch.com", "tech", 0xFF00D664)
    )

    private fun loadCustomization(): UserCustomization {
        val themeOrdinal = prefs.getInt("theme_preset", ThemePreset.NEON_CYBERPUNK.ordinal)
        val accentOrdinal = prefs.getInt("accent_color", AccentColorOption.CYBER_CYAN.ordinal)
        val toolbarOrdinal = prefs.getInt("toolbar_position", ToolbarPosition.BOTTOM.ordinal)
        val searchEngineOrdinal = prefs.getInt("search_engine", WebSearchEngine.GOOGLE.ordinal)

        return UserCustomization(
            themePreset = ThemePreset.entries.getOrElse(themeOrdinal) { ThemePreset.NEON_CYBERPUNK },
            customAccent = AccentColorOption.entries.getOrElse(accentOrdinal) { AccentColorOption.CYBER_CYAN },
            toolbarPosition = ToolbarPosition.entries.getOrElse(toolbarOrdinal) { ToolbarPosition.BOTTOM },
            searchEngine = WebSearchEngine.entries.getOrElse(searchEngineOrdinal) { WebSearchEngine.GOOGLE },
            isAdBlockEnabled = prefs.getBoolean("ad_block", true),
            isTrackerBlockEnabled = prefs.getBoolean("tracker_block", true),
            isCosmeticFilterEnabled = prefs.getBoolean("cosmetic_filter", true),
            isPopupBlockEnabled = prefs.getBoolean("popup_block", true),
            isDesktopMode = prefs.getBoolean("desktop_mode", false),
            isForceDarkModeWeb = prefs.getBoolean("dark_mode_web", false),
            isJavaScriptEnabled = prefs.getBoolean("javascript_enabled", true),
            totalBlockedAds = prefs.getLong("total_blocked_ads", 42L),
            totalBlockedTrackers = prefs.getLong("total_blocked_trackers", 18L)
        )
    }

    private fun saveCustomization(newCustom: UserCustomization) {
        _customization.value = newCustom
        prefs.edit().apply {
            putInt("theme_preset", newCustom.themePreset.ordinal)
            putInt("accent_color", newCustom.customAccent.ordinal)
            putInt("toolbar_position", newCustom.toolbarPosition.ordinal)
            putInt("search_engine", newCustom.searchEngine.ordinal)
            putBoolean("ad_block", newCustom.isAdBlockEnabled)
            putBoolean("tracker_block", newCustom.isTrackerBlockEnabled)
            putBoolean("cosmetic_filter", newCustom.isCosmeticFilterEnabled)
            putBoolean("popup_block", newCustom.isPopupBlockEnabled)
            putBoolean("desktop_mode", newCustom.isDesktopMode)
            putBoolean("dark_mode_web", newCustom.isForceDarkModeWeb)
            putBoolean("javascript_enabled", newCustom.isJavaScriptEnabled)
            putLong("total_blocked_ads", newCustom.totalBlockedAds)
            putLong("total_blocked_trackers", newCustom.totalBlockedTrackers)
            apply()
        }
    }

    fun updateThemePreset(preset: ThemePreset) {
        saveCustomization(_customization.value.copy(themePreset = preset))
    }

    fun updateAccentColor(accent: AccentColorOption) {
        saveCustomization(_customization.value.copy(customAccent = accent))
    }

    fun updateToolbarPosition(position: ToolbarPosition) {
        saveCustomization(_customization.value.copy(toolbarPosition = position))
    }

    fun updateSearchEngine(engine: WebSearchEngine) {
        saveCustomization(_customization.value.copy(searchEngine = engine))
    }

    fun toggleAdBlock(enabled: Boolean) {
        saveCustomization(_customization.value.copy(isAdBlockEnabled = enabled))
    }

    fun toggleTrackerBlock(enabled: Boolean) {
        saveCustomization(_customization.value.copy(isTrackerBlockEnabled = enabled))
    }

    fun toggleCosmeticFilter(enabled: Boolean) {
        saveCustomization(_customization.value.copy(isCosmeticFilterEnabled = enabled))
    }

    fun incrementBlockedAds(count: Int = 1) {
        val updatedTotal = _customization.value.totalBlockedAds + count
        saveCustomization(_customization.value.copy(totalBlockedAds = updatedTotal))
        val currentActive = activeTab.value ?: return
        updateTab(currentActive.id) { it.copy(blockedAdsCount = it.blockedAdsCount + count) }
    }

    fun setActiveSheet(sheet: ActiveSheet) {
        _activeSheet.value = sheet
    }

    fun setPreviewImage(image: ExtractedImage?) {
        _previewImage.value = image
    }

    fun setContextMenu(data: ContextMenuData?) {
        _contextMenu.value = data
    }

    fun showSnackbar(message: String) {
        _snackbarMessage.value = message
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    // Tab Management
    fun createNewTab(url: String = "onniflow://home", isIncognito: Boolean = false): String {
        val newTab = BrowserTab(
            title = if (url == "onniflow://home") "Início" else "Carregando...",
            url = url,
            isIncognito = isIncognito
        )
        _tabs.update { it + newTab }
        _activeTabId.value = newTab.id
        return newTab.id
    }

    fun selectTab(tabId: String) {
        _activeTabId.value = tabId
    }

    fun closeTab(tabId: String) {
        val currentList = _tabs.value
        if (currentList.size <= 1) {
            // Reset the single tab to home
            val newSingleTab = BrowserTab(title = "Início", url = "onniflow://home")
            _tabs.value = listOf(newSingleTab)
            _activeTabId.value = newSingleTab.id
            return
        }

        val nextList = currentList.filter { it.id != tabId }
        _tabs.value = nextList
        if (_activeTabId.value == tabId) {
            _activeTabId.value = nextList.last().id
        }
    }

    fun closeAllTabs() {
        val newTab = BrowserTab(title = "Início", url = "onniflow://home")
        _tabs.value = listOf(newTab)
        _activeTabId.value = newTab.id
    }

    fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        _tabs.update { list ->
            list.map { if (it.id == tabId) transform(it) else it }
        }
    }

    fun updateActiveTabUrlAndTitle(url: String, title: String) {
        val current = activeTab.value ?: return
        val cleanTitle = when {
            url == "onniflow://home" -> "Início"
            title.isNotBlank() -> title
            else -> url
        }

        updateTab(current.id) {
            it.copy(url = url, title = cleanTitle)
        }

        if (!current.isIncognito && url.startsWith("http")) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.addHistory(cleanTitle, url)
            }
        }
    }

    fun updateActiveTabProgress(progress: Int, isLoading: Boolean) {
        val current = activeTab.value ?: return
        updateTab(current.id) {
            it.copy(progress = progress, isLoading = isLoading)
        }
    }

    fun updateActiveTabNavState(canGoBack: Boolean, canGoForward: Boolean) {
        val current = activeTab.value ?: return
        updateTab(current.id) {
            it.copy(canGoBack = canGoBack, canGoForward = canGoForward)
        }
    }

    fun toggleActiveTabDesktopMode() {
        val current = activeTab.value ?: return
        val newMode = !current.isDesktopMode
        updateTab(current.id) { it.copy(isDesktopMode = newMode) }
    }

    fun setExtractedImagesForActiveTab(jsonString: String) {
        val current = activeTab.value ?: return
        try {
            val jsonArray = JSONArray(jsonString)
            val list = mutableListOf<ExtractedImage>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val url = obj.optString("url")
                if (url.isNotBlank()) {
                    list.add(
                        ExtractedImage(
                            url = url,
                            alt = obj.optString("alt"),
                            width = obj.optInt("width", 0),
                            height = obj.optInt("height", 0)
                        )
                    )
                }
            }
            updateTab(current.id) { it.copy(extractedImages = list) }
        } catch (_: Exception) {}
    }

    fun setPageTextForActiveTab(text: String) {
        val current = activeTab.value ?: return
        updateTab(current.id) { it.copy(pageTextContent = text) }
    }

    // Navigation Resolver
    fun navigateTo(input: String) {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return

        val targetUrl = when {
            trimmed.startsWith("onniflow://") -> trimmed
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
            else -> _customization.value.searchEngine.searchUrl + java.net.URLEncoder.encode(trimmed, "UTF-8")
        }

        val current = activeTab.value ?: return
        updateTab(current.id) {
            it.copy(
                url = targetUrl,
                title = if (targetUrl == "onniflow://home") "Início" else "Carregando...",
                isLoading = targetUrl != "onniflow://home",
                blockedAdsCount = 0
            )
        }
    }

    fun navigateToImageSearch(query: String, engine: ImageSearchEngine = ImageSearchEngine.GOOGLE_IMAGES) {
        val searchUrl = engine.buildSearchUrl(query)
        val current = activeTab.value ?: return
        updateTab(current.id) {
            it.copy(url = searchUrl, title = "Pesquisa: $query", isLoading = true)
        }
        _activeSheet.value = ActiveSheet.NONE
    }

    // Bookmarks
    fun toggleBookmarkCurrentPage() {
        val current = activeTab.value ?: return
        if (current.url == "onniflow://home" || !current.url.startsWith("http")) {
            showSnackbar("Não é possível favoritar a tela inicial")
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            val isBookmarked = allBookmarks.value.any { it.url == current.url }
            if (isBookmarked) {
                repository.removeBookmarkByUrl(current.url)
                showSnackbar("Removido dos favoritos")
            } else {
                repository.addBookmark(current.title, current.url, current.faviconUrl)
                showSnackbar("Adicionado aos favoritos")
            }
        }
    }

    fun removeBookmark(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.removeBookmark(id)
            showSnackbar("Favorito excluído")
        }
    }

    fun removeHistory(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.removeHistory(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearHistory()
            showSnackbar("Histórico de navegação limpo")
        }
    }

    // Downloads
    fun setDownloadCategory(category: DownloadCategory) {
        _downloadCategory.value = category
    }

    fun setDownloadSearchQuery(query: String) {
        _downloadSearchQuery.value = query
    }

    fun startDownload(
        url: String,
        userAgent: String? = null,
        contentDisposition: String? = null,
        mimeType: String? = null,
        contentLength: Long = 0
    ) {
        val downloadId = downloadHelper.startDownload(url, userAgent, contentDisposition, mimeType, contentLength)
        if (downloadId > 0) {
            showSnackbar("Download iniciado!")
        } else {
            showSnackbar("Falha ao iniciar download")
        }
    }

    fun openDownloadedFile(download: DownloadEntity) {
        val success = downloadHelper.openFile(download)
        if (!success) {
            showSnackbar("Não foi possível abrir o arquivo")
        }
    }

    fun shareDownloadedFile(download: DownloadEntity) {
        val success = downloadHelper.shareFile(download)
        if (!success) {
            showSnackbar("Não foi possível compartilhar o arquivo")
        }
    }

    fun deleteDownloadedFile(download: DownloadEntity) {
        downloadHelper.deleteFile(download)
        showSnackbar("Arquivo excluído")
    }

    // AI Assistant
    fun sendAiPrompt(prompt: String, imageBitmap: Bitmap? = null) {
        val trimmed = prompt.trim()
        if (trimmed.isBlank() && imageBitmap == null) return

        val userMessage = ChatMessage(
            sender = MessageSender.USER,
            text = trimmed.ifBlank { "Analise esta imagem:" }
        )
        _aiMessages.update { it + userMessage }
        _isAiGenerating.value = true

        val current = activeTab.value
        val pageText = current?.pageTextContent
        val pageTitle = current?.title
        val pageUrl = current?.url

        viewModelScope.launch {
            val result = aiService.askAssistant(
                prompt = trimmed,
                pageTitle = pageTitle,
                pageUrl = pageUrl,
                pageText = pageText,
                history = _aiMessages.value,
                imageBitmap = imageBitmap
            )

            _isAiGenerating.value = false
            result.onSuccess { responseText ->
                _aiMessages.update {
                    it + ChatMessage(sender = MessageSender.AI, text = responseText)
                }
            }.onFailure { error ->
                _aiMessages.update {
                    it + ChatMessage(
                        sender = MessageSender.AI,
                        text = "❌ **Ocorreu um erro ao consultar o OnniAI:**\n${error.localizedMessage ?: "Erro desconhecido. Verifique sua conexão e chave de API."}"
                    )
                }
            }
        }
    }

    fun summarizeCurrentPage() {
        val current = activeTab.value ?: return
        if (current.url == "onniflow://home") {
            _aiMessages.update {
                it + ChatMessage(
                    sender = MessageSender.AI,
                    text = "Você está na tela inicial do OnniFlow. Abra um site ou artigo para que eu possa resumi-lo para você!"
                )
            }
            return
        }

        val prompt = "Faça um resumo executivo em tópicos dos pontos principais desta página."
        sendAiPrompt(prompt)
    }

    fun explainCurrentPage() {
        val current = activeTab.value ?: return
        if (current.url == "onniflow://home") {
            _aiMessages.update {
                it + ChatMessage(
                    sender = MessageSender.AI,
                    text = "Abra uma página web para que eu possa explicá-la em termos simples!"
                )
            }
            return
        }

        val prompt = "Explique o conteúdo desta página de maneira simples e didática."
        sendAiPrompt(prompt)
    }

    fun translateCurrentPage(targetLang: String = "Português") {
        val prompt = "Traduza as informações principais do conteúdo desta página para $targetLang."
        sendAiPrompt(prompt)
    }

    fun clearAiChat() {
        _aiMessages.value = listOf(
            ChatMessage(
                sender = MessageSender.AI,
                text = "Conversa reiniciada. Como posso te ajudar agora?"
            )
        )
    }
}
