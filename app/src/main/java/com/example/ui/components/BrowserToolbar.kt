package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.customization.UserCustomization
import com.example.viewmodel.ActiveSheet
import com.example.viewmodel.BrowserTab
import com.example.viewmodel.BrowserViewModel
import java.net.URI

@Composable
fun BrowserToolbar(
    tab: BrowserTab,
    tabsCount: Int,
    customization: UserCustomization,
    viewModel: BrowserViewModel,
    modifier: Modifier = Modifier
) {
    var isEditingUrl by remember { mutableStateOf(false) }
    var urlInputText by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var showMenu by remember { mutableStateOf(false) }

    val isHome = tab.url == "onniflow://home"

    LaunchedEffect(isEditingUrl) {
        if (isEditingUrl) {
            urlInputText = if (isHome) "" else tab.url
            focusRequester.requestFocus()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF0A0A0A).copy(alpha = 0.90f))
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.08f),
                shape = androidx.compose.ui.graphics.RectangleShape
            )
    ) {
        // Linear Progress Bar during webpage loading
        if (tab.isLoading && !isHome) {
            val progressAnim by animateFloatAsState(
                targetValue = (tab.progress / 100f).coerceIn(0.05f, 1f),
                label = "progress"
            )
            LinearProgressIndicator(
                progress = { progressAnim },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = Color.Transparent
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Home / Back Button
            if (!isEditingUrl) {
                if (!isHome) {
                    IconButton(
                        onClick = { viewModel.navigateTo("onniflow://home") },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = "Início",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (tab.canGoBack) {
                    IconButton(
                        onClick = { viewModel.navigateTo(tab.url) /* handled by back handler or webview */ },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Central Omnibox / URL Field
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .testTag("omnibox_surface")
                    .clickable { isEditingUrl = true },
                color = Color.White.copy(alpha = 0.06f),
                shape = RoundedCornerShape(22.dp),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (isEditingUrl) MaterialTheme.colorScheme.primary
                    else Color.White.copy(alpha = 0.12f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Security or Search Icon
                    if (!isHome && tab.url.startsWith("https://")) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Conexão Segura",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    } else if (isHome) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Pesquisar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    if (isEditingUrl) {
                        BasicTextField(
                            value = urlInputText,
                            onValueChange = { urlInputText = it },
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(focusRequester)
                                .testTag("omnibox_input_field"),
                            textStyle = TextStyle(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 14.sp
                            ),
                            singleLine = true,
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    if (urlInputText.isNotBlank()) {
                                        viewModel.navigateTo(urlInputText)
                                    }
                                    isEditingUrl = false
                                    focusManager.clearFocus()
                                }
                            )
                        )

                        if (urlInputText.isNotBlank()) {
                            IconButton(
                                onClick = { urlInputText = "" },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Limpar",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    } else {
                        // Display clean URL or title
                        val displayUrl = formatDisplayUrl(tab.url)
                        Text(
                            text = displayUrl,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (isHome) FontWeight.Normal else FontWeight.Medium
                            ),
                            color = if (isHome) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        // AdBlock Shield Pill Badge in Omnibox
                        if (!isHome && customization.isAdBlockEnabled) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                modifier = Modifier.clickable {
                                    viewModel.showSnackbar("🛡️ Bloqueador ativo: ${tab.blockedAdsCount} anúncios bloqueados nesta página")
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Shield,
                                        contentDescription = "Shield",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    if (tab.blockedAdsCount > 0) {
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "${tab.blockedAdsCount}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!isEditingUrl) {
                // Refresh / Stop Button
                if (!isHome) {
                    IconButton(
                        onClick = { viewModel.navigateTo(tab.url) },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = if (tab.isLoading) Icons.Default.Close else Icons.Default.Refresh,
                            contentDescription = "Atualizar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Tabs Switcher Button with Badge
                IconButton(
                    onClick = { viewModel.setActiveSheet(ActiveSheet.TABS) },
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("tabs_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .border(
                                1.8.dp,
                                MaterialTheme.colorScheme.onSurface,
                                RoundedCornerShape(6.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$tabsCount",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Menu & More Options
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("browser_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Menu",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Assistente OnniAI") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            onClick = {
                                showMenu = false
                                viewModel.setActiveSheet(ActiveSheet.AI_ASSISTANT)
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("Pesquisa & Imagens da Página") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Image,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            },
                            onClick = {
                                showMenu = false
                                viewModel.setActiveSheet(ActiveSheet.IMAGE_HUB)
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("Downloads") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Download,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                            },
                            onClick = {
                                showMenu = false
                                viewModel.setActiveSheet(ActiveSheet.DOWNLOADS)
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("Favoritos & Histórico") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Bookmark,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                showMenu = false
                                viewModel.setActiveSheet(ActiveSheet.BOOKMARKS_HISTORY)
                            }
                        )

                        DropdownMenuItem(
                            text = {
                                Text(if (tab.isDesktopMode) "Versão para Celular" else "Versão para Computador")
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Home,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                showMenu = false
                                viewModel.toggleActiveTabDesktopMode()
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("Personalizar & Configurações") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Shield,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                showMenu = false
                                viewModel.setActiveSheet(ActiveSheet.SETTINGS)
                            }
                        )
                    }
                }
            } else {
                IconButton(
                    onClick = {
                        isEditingUrl = false
                        focusManager.clearFocus()
                    },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cancelar",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

private fun formatDisplayUrl(url: String): String {
    if (url == "onniflow://home") return "Pesquisar ou digitar URL"
    return try {
        val uri = URI(url)
        val host = uri.host ?: url
        host.removePrefix("www.")
    } catch (_: Exception) {
        url.removePrefix("https://").removePrefix("http://").removePrefix("www.")
    }
}
