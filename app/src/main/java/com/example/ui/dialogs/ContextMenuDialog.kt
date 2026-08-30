package com.example.ui.dialogs

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.imagesearch.ImageSearchManager
import com.example.viewmodel.ActiveSheet
import com.example.viewmodel.BrowserViewModel
import com.example.viewmodel.ContextMenuData

@Composable
fun ContextMenuDialog(
    data: ContextMenuData,
    viewModel: BrowserViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isImage = data.imageUrl != null
    val targetUrl = data.imageUrl ?: data.linkUrl ?: data.extra

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isImage) "Opções da Imagem" else "Opções do Link",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = targetUrl,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (isImage && data.imageUrl != null) {
                    ContextMenuItem(
                        icon = Icons.Default.Download,
                        title = "Baixar Imagem",
                        subtitle = "Salvar em Downloads",
                        onClick = {
                            viewModel.startDownload(data.imageUrl, mimeType = "image/*")
                            onDismiss()
                        }
                    )

                    ContextMenuItem(
                        icon = Icons.Default.AutoAwesome,
                        title = "Perguntar à IA sobre esta Imagem",
                        subtitle = "Análise inteligente pelo OnniAI",
                        onClick = {
                            onDismiss()
                            viewModel.setActiveSheet(ActiveSheet.AI_ASSISTANT)
                            viewModel.sendAiPrompt("Analise esta imagem em detalhes: ${data.imageUrl}")
                        }
                    )

                    ContextMenuItem(
                        icon = Icons.Default.Search,
                        title = "Pesquisa Reversa no Google Lens",
                        subtitle = "Descubra a origem desta imagem",
                        onClick = {
                            val reverseUrl = ImageSearchManager.buildReverseSearchUrl(data.imageUrl)
                            viewModel.navigateTo(reverseUrl)
                            onDismiss()
                        }
                    )

                    ContextMenuItem(
                        icon = Icons.Default.ContentCopy,
                        title = "Copiar Link da Imagem",
                        subtitle = "Copiar URL para a área de transferência",
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("URL da Imagem", data.imageUrl))
                            viewModel.showSnackbar("Link copiado!")
                            onDismiss()
                        }
                    )
                } else if (data.linkUrl != null) {
                    ContextMenuItem(
                        icon = Icons.Default.Tab,
                        title = "Abrir em Nova Guia",
                        subtitle = "Abre o link em segundo plano",
                        onClick = {
                            viewModel.createNewTab(data.linkUrl)
                            viewModel.showSnackbar("Aberta em nova guia")
                            onDismiss()
                        }
                    )

                    ContextMenuItem(
                        icon = Icons.Default.Download,
                        title = "Baixar Destino do Link",
                        subtitle = "Iniciar download do arquivo",
                        onClick = {
                            viewModel.startDownload(data.linkUrl)
                            onDismiss()
                        }
                    )

                    ContextMenuItem(
                        icon = Icons.Default.ContentCopy,
                        title = "Copiar Endereço do Link",
                        subtitle = "Copiar para a área de transferência",
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("URL do Link", data.linkUrl))
                            viewModel.showSnackbar("Link copiado!")
                            onDismiss()
                        }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
        shape = RoundedCornerShape(24.dp)
    )
}

@Composable
fun ContextMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
