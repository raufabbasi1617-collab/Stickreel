package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.VideoLibrary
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.theme.InkSurface
import com.example.ui.theme.InkVoid
import com.example.ui.theme.PaperCream
import com.example.ui.theme.PaperDim
import com.example.ui.theme.Vermilion
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.StickReelViewModel

@Composable
fun StickReelApp(
    viewModel: StickReelViewModel = viewModel(),
) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val promptText by viewModel.promptText.collectAsStateWithLifecycle()
    val selectedStyle by viewModel.selectedStyle.collectAsStateWithLifecycle()
    val selectedAspect by viewModel.selectedAspect.collectAsStateWithLifecycle()
    val quotaState by viewModel.quotaState.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val activeVideo by viewModel.activeVideo.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val allVideos by viewModel.allVideos.collectAsStateWithLifecycle()
    val favoriteVideos by viewModel.favoriteVideos.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeSnackbar()
    }

    Scaffold(
        containerColor = InkVoid,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val currentVideo = activeVideo
        if (currentVideo != null) {
            PlayerScreen(
                video = currentVideo,
                exportState = exportState,
                onBack = viewModel::closePlayer,
                onToggleFavorite = { viewModel.toggleFavorite(currentVideo) },
                onStyleChange = viewModel::updateActiveVideoStyle,
                onEditSceneNarration = viewModel::updateSceneNarration,
                onStartExport = viewModel::exportActiveVideo,
                onCancelExport = viewModel::cancelExport,
                onResetExport = viewModel::resetExportState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
            return@Scaffold
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val useRail = maxWidth >= 700.dp

            val contentSlot: @Composable (Modifier) -> Unit = { mod ->
                when (selectedTab) {
                    AppTab.STUDIO -> StudioScreen(
                        promptText = promptText,
                        selectedStyle = selectedStyle,
                        selectedAspect = selectedAspect,
                        quotaState = quotaState,
                        generationState = generationState,
                        recentVideos = allVideos,
                        onPromptChange = viewModel::updatePrompt,
                        onStyleSelect = viewModel::selectStyle,
                        onAspectSelect = viewModel::selectAspect,
                        onGenerate = viewModel::generateVideo,
                        onCancelGeneration = viewModel::cancelGeneration,
                        onDismissError = viewModel::dismissGenerationError,
                        onOpenVideo = viewModel::openVideo,
                        onSeeAllLibrary = { viewModel.selectTab(AppTab.LIBRARY) },
                        modifier = mod,
                    )

                    AppTab.LIBRARY -> LibraryScreen(
                        allVideos = allVideos,
                        favoriteVideos = favoriteVideos,
                        onOpenVideo = viewModel::openVideo,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onDeleteVideo = viewModel::deleteVideo,
                        onGoCreate = { viewModel.selectTab(AppTab.STUDIO) },
                        modifier = mod,
                    )

                    AppTab.TEMPLATES -> TemplatesScreen(
                        onSelectTemplate = viewModel::applyTemplate,
                        modifier = mod,
                    )
                }
            }

            if (useRail) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        containerColor = InkSurface,
                        modifier = Modifier.background(InkSurface),
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == selectedTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { TabIcon(tab, selected) },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = Vermilion,
                                    selectedTextColor = PaperCream,
                                    indicatorColor = Vermilion.copy(alpha = 0.16f),
                                    unselectedIconColor = PaperDim,
                                    unselectedTextColor = PaperDim,
                                ),
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                            )
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        contentSlot(Modifier.fillMaxSize())
                    }
                }
            } else {
                Scaffold(
                    containerColor = InkVoid,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        NavigationBar(
                            containerColor = InkSurface,
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = tab == selectedTab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = { TabIcon(tab, selected) },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Vermilion,
                                        selectedTextColor = PaperCream,
                                        indicatorColor = Vermilion.copy(alpha = 0.16f),
                                        unselectedIconColor = PaperDim,
                                        unselectedTextColor = PaperDim,
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                )
                            }
                        }
                    },
                ) { tabPadding ->
                    contentSlot(
                        Modifier
                            .fillMaxSize()
                            .padding(tabPadding)
                    )
                }
            }
        }
    }
}

@Composable
private fun TabIcon(tab: AppTab, selected: Boolean) {
    val icon = when (tab) {
        AppTab.STUDIO -> if (selected) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome
        AppTab.LIBRARY -> if (selected) Icons.Rounded.VideoLibrary else Icons.Outlined.VideoLibrary
        AppTab.TEMPLATES -> if (selected) Icons.Rounded.Lightbulb else Icons.Outlined.Lightbulb
    }
    Icon(imageVector = icon, contentDescription = tab.label)
}
