package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.customization.ToolbarPosition
import com.example.ui.components.BrowserToolbar
import com.example.ui.components.HomeScreen
import com.example.ui.components.WebViewContainer
import com.example.ui.dialogs.ContextMenuDialog
import com.example.ui.dialogs.ImagePreviewDialog
import com.example.ui.sheets.AiSheet
import com.example.ui.sheets.BookmarksHistorySheet
import com.example.ui.sheets.DownloadsSheet
import com.example.ui.sheets.ImageHubSheet
import com.example.ui.sheets.SettingsSheet
import com.example.ui.sheets.TabsSheet
import com.example.viewmodel.ActiveSheet
import com.example.viewmodel.BrowserViewModel

@Composable
fun BrowserScreen(
    viewModel: BrowserViewModel,
    modifier: Modifier = Modifier
) {
    val customization by viewModel.customization.collectAsState()
    val tabs by viewModel.tabs.collectAsState()
    val activeTabId by viewModel.activeTabId.collectAsState()
    val activeTab by viewModel.activeTab.collectAsState()
    val activeSheet by viewModel.activeSheet.collectAsState()
    val previewImage by viewModel.previewImage.collectAsState()
    val contextMenuData by viewModel.contextMenu.collectAsState()
    val snackbarMsg by viewModel.snackbarMessage.collectAsState()

    // AI, Downloads, Bookmarks & History
    val aiMessages by viewModel.aiMessages.collectAsState()
    val isAiGenerating by viewModel.isAiGenerating.collectAsState()
    val downloads by viewModel.allDownloads.collectAsState()
    val selectedDownloadCategory by viewModel.downloadCategory.collectAsState()
    val bookmarks by viewModel.allBookmarks.collectAsState()
    val history by viewModel.allHistory.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMsg) {
        snackbarMsg?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }

    val currentTab = activeTab ?: tabs.firstOrNull() ?: return
    val isHome = currentTab.url == "onniflow://home"

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (customization.toolbarPosition == ToolbarPosition.TOP) {
                BrowserToolbar(
                    tab = currentTab,
                    tabsCount = tabs.size,
                    customization = customization,
                    viewModel = viewModel
                )
            }
        },
        bottomBar = {
            if (customization.toolbarPosition == ToolbarPosition.BOTTOM) {
                BrowserToolbar(
                    tab = currentTab,
                    tabsCount = tabs.size,
                    customization = customization,
                    viewModel = viewModel
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Main Content Area: Home Screen vs Webview
            if (isHome) {
                HomeScreen(
                    customization = customization,
                    viewModel = viewModel
                )
            } else {
                WebViewContainer(
                    tab = currentTab,
                    customization = customization,
                    viewModel = viewModel
                )

                // Quick Floating AI & Tools Pill when browsing web pages
                AnimatedVisibility(
                    visible = !isHome,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 },
                    modifier = Modifier
                        .align(
                            if (customization.toolbarPosition == ToolbarPosition.BOTTOM) Alignment.TopEnd
                            else Alignment.BottomEnd
                        )
                        .padding(16.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                        shadowElevation = 8.dp,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // Quick AI Assistant Button with Gradient
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.clickable {
                                    viewModel.setActiveSheet(ActiveSheet.AI_ASSISTANT)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = "OnniAI",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "OnniAI",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }

                            // Extract Images Quick Button
                            val extractedCount = currentTab.extractedImages.size
                            IconButton(
                                onClick = { viewModel.setActiveSheet(ActiveSheet.IMAGE_HUB) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (extractedCount > 0) {
                                            Badge(
                                                containerColor = MaterialTheme.colorScheme.secondary
                                            ) {
                                                Text("$extractedCount")
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Image,
                                        contentDescription = "Imagens da página",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            // Bookmark Toggle
                            val isBookmarked = bookmarks.any { it.url == currentTab.url }
                            IconButton(
                                onClick = { viewModel.toggleBookmarkCurrentPage() },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = "Favoritar",
                                    tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Active Bottom Sheets
        when (activeSheet) {
            ActiveSheet.TABS -> {
                TabsSheet(
                    tabs = tabs,
                    activeTabId = activeTabId,
                    viewModel = viewModel,
                    onDismiss = { viewModel.setActiveSheet(ActiveSheet.NONE) }
                )
            }
            ActiveSheet.AI_ASSISTANT -> {
                AiSheet(
                    activeTab = currentTab,
                    messages = aiMessages,
                    isGenerating = isAiGenerating,
                    viewModel = viewModel,
                    onDismiss = { viewModel.setActiveSheet(ActiveSheet.NONE) }
                )
            }
            ActiveSheet.IMAGE_HUB -> {
                ImageHubSheet(
                    activeTab = currentTab,
                    viewModel = viewModel,
                    onDismiss = { viewModel.setActiveSheet(ActiveSheet.NONE) }
                )
            }
            ActiveSheet.DOWNLOADS -> {
                DownloadsSheet(
                    downloads = downloads,
                    selectedCategory = selectedDownloadCategory,
                    viewModel = viewModel,
                    onDismiss = { viewModel.setActiveSheet(ActiveSheet.NONE) }
                )
            }
            ActiveSheet.BOOKMARKS_HISTORY -> {
                BookmarksHistorySheet(
                    bookmarks = bookmarks,
                    history = history,
                    viewModel = viewModel,
                    onDismiss = { viewModel.setActiveSheet(ActiveSheet.NONE) }
                )
            }
            ActiveSheet.SETTINGS -> {
                SettingsSheet(
                    customization = customization,
                    viewModel = viewModel,
                    onDismiss = { viewModel.setActiveSheet(ActiveSheet.NONE) }
                )
            }
            ActiveSheet.NONE -> {}
        }

        // Fullscreen Image Preview Dialog
        previewImage?.let { img ->
            ImagePreviewDialog(
                image = img,
                viewModel = viewModel,
                onDismiss = { viewModel.setPreviewImage(null) }
            )
        }

        // Webview Context Menu Dialog
        contextMenuData?.let { ctxData ->
            ContextMenuDialog(
                data = ctxData,
                viewModel = viewModel,
                onDismiss = { viewModel.setContextMenu(null) }
            )
        }
    }
}
