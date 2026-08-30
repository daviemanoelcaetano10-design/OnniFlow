package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.BrowserScreen
import com.example.ui.theme.OnniFlowTheme
import com.example.viewmodel.ActiveSheet
import com.example.viewmodel.BrowserViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: BrowserViewModel = viewModel()
            val customization by viewModel.customization.collectAsState()
            val activeSheet by viewModel.activeSheet.collectAsState()
            val previewImage by viewModel.previewImage.collectAsState()
            val contextMenu by viewModel.contextMenu.collectAsState()
            val activeTab by viewModel.activeTab.collectAsState()

            // Global Back Handler for sheets and modals
            BackHandler(enabled = activeSheet != ActiveSheet.NONE || previewImage != null || contextMenu != null) {
                when {
                    previewImage != null -> viewModel.setPreviewImage(null)
                    contextMenu != null -> viewModel.setContextMenu(null)
                    activeSheet != ActiveSheet.NONE -> viewModel.setActiveSheet(ActiveSheet.NONE)
                }
            }

            OnniFlowTheme(customization = customization) {
                BrowserScreen(
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

