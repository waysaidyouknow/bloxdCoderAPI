package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppTab
import com.example.data.CodeTarget
import com.example.data.LoadState
import com.example.firebase.configureAppCheck
import com.example.ui.MainViewModel
import com.example.ui.screens.AiCoderScreen
import com.example.ui.screens.ApiExplorerScreen
import com.example.ui.screens.CodeCheckerScreen
import com.example.ui.screens.SaveSnippetDialog
import com.example.ui.screens.SavedScreen
import com.example.ui.screens.TrainPromptScreen
import com.example.ui.theme.BloxdCoderTheme
import com.example.ui.theme.VoxelEmerald
import com.example.ui.theme.VoxelEmeraldContainer

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            BloxdCoderTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    BloxdCoderApp()
                }
            }
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val icon: ImageVector
)

private val NAV_DESTINATIONS = listOf(
    NavDestination(AppTab.CODER, Icons.Rounded.AutoAwesome),
    NavDestination(AppTab.CHECKER, Icons.Rounded.FactCheck),
    NavDestination(AppTab.EXPLORER, Icons.Rounded.MenuBook),
    NavDestination(AppTab.TRAIN, Icons.Rounded.Tune),
    NavDestination(AppTab.SAVED, Icons.Rounded.Bookmark)
)

@Composable
private fun BloxdCoderApp(
    viewModel: MainViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val savedSnippets by viewModel.savedSnippets.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingSaveDraft by remember { mutableStateOf<Pair<String, CodeTarget>?>(null) }

    val importPromptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importTrainPromptFromUri(uri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (uiState.currentTab != AppTab.CODER) {
        BackHandler {
            viewModel.selectTab(AppTab.CODER)
        }
    }

    val copyToClipboard: (String) -> Unit = remember(context) {
        { text ->
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Bloxd.io Code", text))
            viewModel.notifyMessage("Copied to clipboard")
        }
    }

    val indexedCount = (uiState.catalogState as? LoadState.Success)?.data?.totalIndexedItems ?: 0

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 0.dp
                    ) {
                        NAV_DESTINATIONS.forEach { dest ->
                            val selected = uiState.currentTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = dest.tab.label
                                    )
                                },
                                label = { Text(dest.tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = VoxelEmerald,
                                    selectedTextColor = VoxelEmerald,
                                    indicatorColor = VoxelEmeraldContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_${dest.tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        NAV_DESTINATIONS.forEach { dest ->
                            val selected = uiState.currentTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = dest.tab.label
                                    )
                                },
                                label = { Text(dest.tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = VoxelEmerald,
                                    selectedTextColor = VoxelEmerald,
                                    indicatorColor = VoxelEmeraldContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("rail_${dest.tab.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (uiState.currentTab) {
                        AppTab.CODER -> AiCoderScreen(
                            messages = messages,
                            streaming = uiState.streaming,
                            codeTarget = uiState.codeTarget,
                            strictVerifyEnabled = uiState.strictVerifyEnabled,
                            promptInput = uiState.promptInput,
                            indexedCount = indexedCount,
                            validator = viewModel.validator,
                            onSelectTarget = viewModel::selectCodeTarget,
                            onToggleStrictVerify = viewModel::toggleStrictVerify,
                            onPromptChange = viewModel::updatePromptInput,
                            onSendPrompt = viewModel::sendPrompt,
                            onStop = viewModel::stopGeneration,
                            onClearChat = viewModel::clearChat,
                            onCopyCode = copyToClipboard,
                            onSaveCode = { code, target -> pendingSaveDraft = code to target },
                            onOpenChecker = viewModel::openInChecker,
                            onFixCode = viewModel::fixCodeWithAi
                        )

                        AppTab.CHECKER -> CodeCheckerScreen(
                            code = uiState.checkerCode,
                            target = uiState.checkerTarget,
                            report = uiState.checkerReport,
                            onCodeChange = viewModel::updateCheckerCode,
                            onSelectTarget = viewModel::selectCheckerTarget,
                            onStripComments = viewModel::stripCommentsInChecker,
                            onCopyCode = copyToClipboard,
                            onSaveCode = { code, target -> pendingSaveDraft = code to target },
                            onFixWithAi = viewModel::fixCodeWithAi
                        )

                        AppTab.EXPLORER -> ApiExplorerScreen(
                            catalogState = uiState.catalogState,
                            selectedCategory = uiState.selectedRefCategory,
                            searchQuery = uiState.refSearchQuery,
                            selectedDoc = uiState.selectedDocEntry,
                            onSelectCategory = viewModel::selectRefCategory,
                            onSearchChange = viewModel::updateRefSearch,
                            onOpenDoc = viewModel::openDocDetail,
                            onCopyText = copyToClipboard,
                            onAskAi = viewModel::askAiAboutDoc
                        )

                        AppTab.TRAIN -> {
                            val catalogDefault = (uiState.catalogState as? LoadState.Success)?.data?.trainingPrompt.orEmpty()
                            val savedText = uiState.activeCustomTrainPrompt ?: catalogDefault
                            TrainPromptScreen(
                                draftPrompt = uiState.trainPromptDraft,
                                isCustomPrompt = uiState.isCustomTrainPrompt,
                                hasUnsavedChanges = uiState.trainPromptDraft.trim() != savedText.trim(),
                                catalogState = uiState.catalogState,
                                liveSystemPreview = uiState.liveSystemPromptPreview,
                                onDraftChange = viewModel::updateTrainPromptDraft,
                                onSavePrompt = viewModel::saveTrainPrompt,
                                onResetPrompt = viewModel::resetTrainPromptToDefault,
                                onImportTxt = { importPromptLauncher.launch(arrayOf("text/plain", "text/*")) },
                                onCopyPrompt = copyToClipboard,
                                onCopyFullApiPrompt = {
                                    viewModel.buildExportableTrainPromptText(copyToClipboard)
                                }
                            )
                        }

                        AppTab.SAVED -> SavedScreen(
                            snippets = savedSnippets,
                            searchQuery = uiState.savedSearchQuery,
                            filterTarget = uiState.savedFilterTarget,
                            onSearchChange = viewModel::updateSavedSearch,
                            onSelectFilter = viewModel::selectSavedFilter,
                            onCopyCode = copyToClipboard,
                            onOpenChecker = viewModel::openInChecker,
                            onDeleteSnippet = viewModel::deleteSnippet,
                            onRequestNewSnippet = { pendingSaveDraft = "" to CodeTarget.WORLD_CODE }
                        )
                    }
                }
            }
        }
    }

    pendingSaveDraft?.let { (code, target) ->
        SaveSnippetDialog(
            initialCode = code,
            initialTarget = target,
            onDismiss = { pendingSaveDraft = null },
            onSave = viewModel::saveSnippet
        )
    }
}
