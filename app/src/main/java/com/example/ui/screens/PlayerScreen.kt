package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ClosedCaptionOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.StickmanStyle
import com.example.data.model.StickmanVideo
import com.example.data.model.VideoAspect
import com.example.data.model.formatTimecode
import com.example.engine.ExportQuality
import com.example.engine.NarrationManager
import com.example.ui.components.StickmanVideoCanvas
import com.example.ui.theme.DraftingCyan
import com.example.ui.theme.InkCard
import com.example.ui.theme.InkCardElevated
import com.example.ui.theme.InkOutline
import com.example.ui.theme.InkVoid
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.PaperCream
import com.example.ui.theme.PaperDim
import com.example.ui.theme.Vermilion
import com.example.ui.viewmodel.ExportUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    video: StickmanVideo,
    exportState: ExportUiState,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onStyleChange: (StickmanStyle) -> Unit,
    onEditSceneNarration: (Int, String) -> Unit,
    onStartExport: (ExportQuality, Boolean) -> Unit,
    onCancelExport: () -> Unit,
    onResetExport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val narrationManager = remember { NarrationManager(context) }
    DisposableEffect(Unit) {
        onDispose { narrationManager.release() }
    }

    var isPlaying by remember(video.id) { mutableStateOf(true) }
    var currentTime by remember(video.id) { mutableFloatStateOf(0f) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var showSubtitles by remember { mutableStateOf(true) }
    var voiceoverEnabled by remember { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var editingSceneIndex by remember { mutableStateOf<Int?>(null) }
    var editingNarrationText by remember { mutableStateOf("") }
    var lastSpokenScene by remember(video.id) { mutableIntStateOf(-1) }

    BackHandler {
        if (isFullscreen) isFullscreen = false else onBack()
    }

    val activeSceneIndex = video.indexOfSceneAt(currentTime)
    val activeScene = video.scenes.getOrNull(activeSceneIndex)

    // Smooth 60fps animation clock
    LaunchedEffect(isPlaying, playbackSpeed, video.id) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val next = currentTime + dt * playbackSpeed
                    if (next >= video.durationSeconds) {
                        currentTime = video.durationSeconds
                        isPlaying = false
                        narrationManager.stop()
                    } else {
                        currentTime = next
                    }
                }
                lastNanos = nanos
            }
        }
    }

    // Trigger synchronized TTS narration on scene change
    LaunchedEffect(activeSceneIndex, isPlaying, voiceoverEnabled) {
        if (!voiceoverEnabled || !isPlaying) {
            narrationManager.stop()
            return@LaunchedEffect
        }
        if (activeSceneIndex != lastSpokenScene && activeScene != null) {
            lastSpokenScene = activeSceneIndex
            narrationManager.speak(activeScene.narration)
        }
    }

    val aspectRatio = if (video.aspect == VideoAspect.LANDSCAPE_16_9) 16f / 9f else 9f / 16f

    if (isFullscreen) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(InkVoid),
        ) {
            StickmanVideoCanvas(
                video = video,
                timeSeconds = currentTime,
                showSubtitles = showSubtitles,
                showWatermark = true,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .aspectRatio(aspectRatio.coerceIn(0.56f, 1.85f))
                    .clickable { isPlaying = !isPlaying },
            )
            IconButton(
                onClick = { isFullscreen = false },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .background(InkVoid.copy(alpha = 0.7f), CircleShape)
                    .testTag("exit_fullscreen_button"),
            ) {
                Icon(Icons.Rounded.FullscreenExit, contentDescription = "Exit fullscreen", tint = PaperCream)
            }
            Surface(
                color = InkVoid.copy(alpha = 0.72f),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    IconButton(onClick = { isPlaying = !isPlaying }) {
                        Icon(
                            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play or pause",
                            tint = PaperCream,
                        )
                    }
                    Text(
                        text = "${formatTimecode(currentTime)} / ${formatTimecode(video.durationSeconds)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = PaperCream,
                    )
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(InkVoid),
        contentPadding = PaddingValues(bottom = 28.dp),
    ) {
        // Top Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("player_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = PaperCream,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = PaperCream,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${video.style.displayName} • ${video.scenes.size} scenes • 02:00",
                        style = MaterialTheme.typography.labelSmall,
                        color = DraftingCyan,
                    )
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("player_favorite_button"),
                ) {
                    Icon(
                        imageVector = if (video.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (video.isFavorite) Vermilion else PaperDim,
                    )
                }
                Button(
                    onClick = { showExportSheet = true },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Vermilion,
                        contentColor = PaperCream,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .padding(end = 6.dp)
                        .testTag("open_export_sheet_button"),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("MP4", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Video Stage Canvas
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .then(
                            if (video.aspect == VideoAspect.PORTRAIT_9_16) {
                                Modifier
                                    .widthIn(max = 260.dp)
                                    .fillMaxWidth()
                                    .aspectRatio(9f / 16f)
                            } else {
                                Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 660.dp)
                                    .aspectRatio(16f / 9f)
                            }
                        )
                        .clip(MaterialTheme.shapes.large)
                        .border(1.dp, InkOutline, MaterialTheme.shapes.large)
                        .clickable {
                            if (currentTime >= video.durationSeconds) currentTime = 0f
                            isPlaying = !isPlaying
                        },
                ) {
                    StickmanVideoCanvas(
                        video = video,
                        timeSeconds = currentTime,
                        showSubtitles = showSubtitles,
                        showWatermark = true,
                        modifier = Modifier.fillMaxSize(),
                    )
                    IconButton(
                        onClick = { isFullscreen = true },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .background(InkVoid.copy(alpha = 0.65f), CircleShape)
                            .testTag("fullscreen_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fullscreen,
                            contentDescription = "Fullscreen",
                            tint = PaperCream,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        // Timeline & Transport Controls
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Slider(
                    value = currentTime.coerceIn(0f, video.durationSeconds),
                    onValueChange = {
                        currentTime = it
                        lastSpokenScene = -1
                    },
                    valueRange = 0f..video.durationSeconds,
                    colors = SliderDefaults.colors(
                        thumbColor = Vermilion,
                        activeTrackColor = Vermilion,
                        inactiveTrackColor = InkOutline,
                    ),
                    modifier = Modifier.testTag("video_timeline_slider"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatTimecode(currentTime),
                        style = MaterialTheme.typography.labelMedium,
                        color = PaperCream,
                    )
                    Text(
                        text = "Scene ${activeSceneIndex + 1} / ${video.scenes.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = DraftingCyan,
                    )
                    Text(
                        text = formatTimecode(video.durationSeconds),
                        style = MaterialTheme.typography.labelMedium,
                        color = PaperDim,
                    )
                }

                // Playback Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { voiceoverEnabled = !voiceoverEnabled },
                        modifier = Modifier.testTag("toggle_voiceover_button"),
                    ) {
                        Icon(
                            imageVector = if (voiceoverEnabled) {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            },
                            contentDescription = "Voiceover narration",
                            tint = if (voiceoverEnabled) DraftingCyan else PaperDim,
                        )
                    }

                    IconButton(
                        onClick = {
                            currentTime = (currentTime - 10f).coerceAtLeast(0f)
                            lastSpokenScene = -1
                        },
                        modifier = Modifier.testTag("rewind_10_button"),
                    ) {
                        Icon(Icons.Rounded.Replay10, contentDescription = "Rewind 10 seconds", tint = PaperCream)
                    }

                    Surface(
                        color = Vermilion,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .clickable {
                                if (currentTime >= video.durationSeconds) {
                                    currentTime = 0f
                                    lastSpokenScene = -1
                                }
                                isPlaying = !isPlaying
                            }
                            .testTag("play_pause_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = PaperCream,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            currentTime = (currentTime + 10f).coerceAtMost(video.durationSeconds)
                            lastSpokenScene = -1
                        },
                        modifier = Modifier.testTag("forward_10_button"),
                    ) {
                        Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10 seconds", tint = PaperCream)
                    }

                    IconButton(
                        onClick = { showSubtitles = !showSubtitles },
                        modifier = Modifier.testTag("toggle_subtitles_button"),
                    ) {
                        Icon(
                            imageVector = if (showSubtitles) {
                                Icons.Rounded.ClosedCaption
                            } else {
                                Icons.Rounded.ClosedCaptionOff
                            },
                            contentDescription = "Subtitles",
                            tint = if (showSubtitles) DraftingCyan else PaperDim,
                        )
                    }
                }

                // Speed chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Speed:", style = MaterialTheme.typography.bodySmall, color = PaperDim)
                    Spacer(modifier = Modifier.width(8.dp))
                    listOf(0.5f, 1f, 1.5f, 2f).forEach { speed ->
                        val active = playbackSpeed == speed
                        Surface(
                            color = if (active) DraftingCyan.copy(alpha = 0.2f) else InkCard,
                            border = BorderStroke(1.dp, if (active) DraftingCyan else InkOutline),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .height(48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { playbackSpeed = speed }
                                .testTag("speed_${speed}x"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            ) {
                                Text(
                                    text = if (speed == 1f) "1×" else "${speed}×",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) DraftingCyan else PaperDim,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Active Scene Script Card
        if (activeScene != null) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = InkCard),
                    border = BorderStroke(1.dp, InkOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Scene ${activeScene.sceneNumber}: ${activeScene.title}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PaperCream,
                                )
                                Text(
                                    text = "${activeScene.environment.name} • ${activeScene.cameraMove.name} • ${activeScene.weather.name}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DraftingCyan,
                                )
                            }
                            IconButton(
                                onClick = {
                                    editingSceneIndex = activeSceneIndex
                                    editingNarrationText = activeScene.narration
                                },
                                modifier = Modifier.testTag("edit_scene_narration_button"),
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit narration", tint = PaperCream)
                            }
                        }

                        Text(
                            text = activeScene.narration,
                            style = MaterialTheme.typography.bodyLarge,
                            color = PaperCream.copy(alpha = 0.92f),
                        )
                    }
                }
            }
        }

        // Scene Chapter Strip
        item {
            Column(
                modifier = Modifier.padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Storyboard Chapters",
                    style = MaterialTheme.typography.titleMedium,
                    color = PaperCream,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(video.scenes) { idx, scene ->
                        val startSec = video.startTimeOfScene(idx)
                        val selected = idx == activeSceneIndex
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (selected) Vermilion.copy(alpha = 0.16f) else InkCard,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) Vermilion else InkOutline),
                            modifier = Modifier
                                .width(136.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable {
                                    currentTime = startSec + 0.05f
                                    lastSpokenScene = -1
                                }
                                .testTag("scene_chapter_$idx"),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "#${scene.sceneNumber} • ${formatTimecode(startSec)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Vermilion else DraftingCyan,
                                )
                                Text(
                                    text = scene.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PaperCream,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = scene.characters.joinToString(", ") { it.action.name.lowercase() },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PaperDim,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live Style Re-skin Bar
        item {
            Column(
                modifier = Modifier.padding(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Switch Video Theme Live",
                    style = MaterialTheme.typography.titleMedium,
                    color = PaperCream,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(StickmanStyle.entries) { style ->
                        val active = style == video.style
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) Vermilion else InkCard,
                            border = BorderStroke(1.dp, if (active) Vermilion else InkOutline),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onStyleChange(style) }
                                .testTag("live_style_${style.name.lowercase()}"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            ) {
                                Text(
                                    text = style.displayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = PaperCream,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Inline Narration Editor Dialog
    editingSceneIndex?.let { idx ->
        AlertDialog(
            onDismissRequest = { editingSceneIndex = null },
            containerColor = InkCard,
            title = { Text("Edit Scene ${idx + 1} Narration", color = PaperCream) },
            text = {
                OutlinedTextField(
                    value = editingNarrationText,
                    onValueChange = { editingNarrationText = it.take(220) },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_narration_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEditSceneNarration(idx, editingNarrationText)
                        editingSceneIndex = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Vermilion, contentColor = PaperCream),
                    modifier = Modifier.testTag("save_narration_button"),
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingSceneIndex = null }) {
                    Text("Cancel", color = PaperCream)
                }
            },
        )
    }

    // MP4 Export Bottom Sheet
    if (showExportSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var selectedQuality by remember { mutableStateOf(ExportQuality.FAST_480P) }
        var includeSubsInExport by remember { mutableStateOf(true) }

        ModalBottomSheet(
            onDismissRequest = {
                if (exportState !is ExportUiState.Exporting) {
                    showExportSheet = false
                    onResetExport()
                }
            },
            sheetState = sheetState,
            containerColor = InkCard,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "Export 2:00 Stickman MP4",
                    style = MaterialTheme.typography.headlineMedium,
                    color = PaperCream,
                )

                when (exportState) {
                    ExportUiState.Idle -> {
                        Text(
                            text = "Renders your smooth ${video.aspect.label} animation directly on device and saves to Movies/StickReel.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PaperDim,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ExportQuality.entries.forEach { quality ->
                                val selected = quality == selectedQuality
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (selected) Vermilion.copy(alpha = 0.18f) else InkVoid,
                                    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) Vermilion else InkOutline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(MaterialTheme.shapes.medium)
                                        .clickable { selectedQuality = quality }
                                        .padding(14.dp)
                                        .testTag("export_quality_${quality.name.lowercase()}"),
                                ) {
                                    Column {
                                        Text(quality.label, style = MaterialTheme.typography.titleSmall, color = PaperCream)
                                        Text("${quality.fps} fps MP4", style = MaterialTheme.typography.bodySmall, color = PaperDim)
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Burn subtitles into video", style = MaterialTheme.typography.bodyLarge, color = PaperCream)
                            Switch(
                                checked = includeSubsInExport,
                                onCheckedChange = { includeSubsInExport = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = Vermilion),
                            )
                        }

                        Button(
                            onClick = { onStartExport(selectedQuality, includeSubsInExport) },
                            colors = ButtonDefaults.buttonColors(containerColor = Vermilion, contentColor = PaperCream),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("start_mp4_export_button"),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Render & Save MP4", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    is ExportUiState.Exporting -> {
                        val prog = exportState.progress
                        Text(prog.stage, style = MaterialTheme.typography.titleMedium, color = DraftingCyan)
                        LinearProgressIndicator(
                            progress = { prog.fraction.coerceIn(0f, 1f) },
                            color = Vermilion,
                            trackColor = InkOutline,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape),
                        )
                        Text(
                            text = "${(prog.fraction * 100).toInt()}% • Frame ${prog.currentFrame} of ${prog.totalFrames}",
                            style = MaterialTheme.typography.labelMedium,
                            color = PaperDim,
                        )
                        OutlinedButton(
                            onClick = onCancelExport,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("cancel_export_button"),
                        ) {
                            Text("Cancel Export", color = PaperCream)
                        }
                    }

                    is ExportUiState.Success -> {
                        val res = exportState.result
                        val mb = res.sizeBytes / (1024f * 1024f)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MintSuccess, modifier = Modifier.size(28.dp))
                            Column {
                                Text("Saved to Gallery!", style = MaterialTheme.typography.titleMedium, color = MintSuccess)
                                Text(
                                    "${res.displayName} • ${"%.1f".format(mb)} MB",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PaperDim,
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "video/mp4"
                                        putExtra(Intent.EXTRA_STREAM, res.shareUri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Stickman MP4"))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Vermilion, contentColor = PaperCream),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("share_exported_mp4_button"),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share MP4")
                            }
                            OutlinedButton(
                                onClick = {
                                    showExportSheet = false
                                    onResetExport()
                                },
                                border = BorderStroke(1.dp, InkOutline),
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("done_export_button"),
                            ) {
                                Text("Done", color = PaperCream)
                            }
                        }
                    }

                    is ExportUiState.Error -> {
                        Text(exportState.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                        Button(
                            onClick = { onResetExport() },
                            colors = ButtonDefaults.buttonColors(containerColor = InkCardElevated, contentColor = PaperCream),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Text("Try Again")
                        }
                    }
                }
            }
        }
    }
}
