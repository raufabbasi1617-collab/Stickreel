package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.StayCurrentLandscape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.DailyQuotaState
import com.example.data.model.EnvironmentType
import com.example.data.model.StickAction
import com.example.data.model.StickmanStyle
import com.example.data.model.StickmanVideo
import com.example.data.model.VideoAspect
import com.example.ui.components.StickmanLoadingCanvas
import com.example.ui.components.StickmanStylePreviewCanvas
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
import com.example.ui.viewmodel.GenerationUiState

private val QUICK_IDEAS = listOf(
    "Ninja duel" to "A thrilling 2-minute stickman ninja rooftop duel in light rain with backflips, glowing swords, lightning, and an honorable bow finale.",
    "Chai comedy" to "A funny 2-minute Roman Urdu stickman comedy about two friends ordering chai, panicking at the bill, running away, and celebrating together.",
    "Motivation" to "An inspiring 2-minute stickman story of a student failing at first, training hard at sunrise, climbing a tall mountain, and lifting a golden trophy.",
    "Space trip" to "A glowing 2-minute neon stickman sci-fi adventure entering a lab portal to Mars, floating past stars, meeting a dancing alien, and returning home.",
)

@Composable
fun StudioScreen(
    promptText: String,
    selectedStyle: StickmanStyle,
    selectedAspect: VideoAspect,
    quotaState: DailyQuotaState,
    generationState: GenerationUiState,
    recentVideos: List<StickmanVideo>,
    onPromptChange: (String) -> Unit,
    onStyleSelect: (StickmanStyle) -> Unit,
    onAspectSelect: (VideoAspect) -> Unit,
    onGenerate: () -> Unit,
    onCancelGeneration: () -> Unit,
    onDismissError: () -> Unit,
    onOpenVideo: (StickmanVideo) -> Unit,
    onSeeAllLibrary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                HeroStudioBanner(quotaState = quotaState)
            }

            item {
                PromptComposerCard(
                    promptText = promptText,
                    onPromptChange = onPromptChange,
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Animation Style",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = selectedStyle.tagline,
                            style = MaterialTheme.typography.labelMedium,
                            color = DraftingCyan,
                        )
                    }

                    val stylePreviews = listOf(
                        Triple(StickmanStyle.PAPER_INK, StickAction.RUN, EnvironmentType.STREET),
                        Triple(StickmanStyle.BLUEPRINT, StickAction.THINK, EnvironmentType.LAB),
                        Triple(StickmanStyle.NEON_CYBER, StickAction.BACKFLIP, EnvironmentType.SPACE),
                        Triple(StickmanStyle.CINEMA_NOIR, StickAction.FIGHT_KICK, EnvironmentType.CITY),
                        Triple(StickmanStyle.SUNSET_WARM, StickAction.CELEBRATE, EnvironmentType.MOUNTAIN),
                        Triple(StickmanStyle.COMIC_POP, StickAction.DANCE, EnvironmentType.STAGE),
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        itemsIndexed(stylePreviews) { _, (style, action, env) ->
                            val isSelected = style == selectedStyle
                            StylePreviewCard(
                                style = style,
                                action = action,
                                environment = env,
                                isSelected = isSelected,
                                onClick = { onStyleSelect(style) },
                            )
                        }
                    }
                }
            }

            item {
                FormatAndDurationCard(
                    selectedAspect = selectedAspect,
                    onAspectSelect = onAspectSelect,
                )
            }

            item {
                AnimatedVisibility(visible = generationState is GenerationUiState.Error) {
                    val errorMsg = (generationState as? GenerationUiState.Error)?.message.orEmpty()
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = errorMsg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = onDismissError,
                                modifier = Modifier.testTag("dismiss_error_button"),
                            ) {
                                Text("OK", color = MaterialTheme.colorScheme.onErrorContainer)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = onGenerate,
                    enabled = quotaState.canGenerate && generationState !is GenerationUiState.Generating,
                    shape = MaterialTheme.shapes.large,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Vermilion,
                        contentColor = PaperCream,
                        disabledContainerColor = InkCardElevated,
                        disabledContentColor = PaperDim,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("generate_video_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (quotaState.canGenerate) {
                            "Generate 2:00 Stickman Video"
                        } else {
                            "Daily Limit Reached • Resets ${quotaState.resetCountdown}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MintSuccess,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Free tier • 10 videos/day • Smooth 60fps & MP4 export",
                        style = MaterialTheme.typography.bodySmall,
                        color = PaperDim,
                    )
                }
            }

            if (recentVideos.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Recent Reels",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            TextButton(
                                onClick = onSeeAllLibrary,
                                modifier = Modifier.testTag("see_all_reels_button"),
                            ) {
                                Text("View All (${recentVideos.size})", color = DraftingCyan)
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(recentVideos.take(5), key = { it.id }) { video ->
                                RecentReelCard(
                                    video = video,
                                    onClick = { onOpenVideo(video) },
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }

        // Full-screen AI Director Live Streaming Overlay
        AnimatedVisibility(
            visible = generationState is GenerationUiState.Generating,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            val progress = (generationState as? GenerationUiState.Generating)?.progress
            if (progress != null) {
                GeneratingOverlay(
                    style = selectedStyle,
                    stageLabel = progress.stageLabel,
                    estimatedScenes = progress.estimatedScenes,
                    fraction = progress.fraction,
                    onCancel = onCancelGeneration,
                )
            }
        }
    }
}

@Composable
private fun HeroStudioBanner(quotaState: DailyQuotaState) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_studio_1798218911796)
    } else {
        null
    }

    Card(
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, InkOutline),
        colors = CardDefaults.cardColors(containerColor = InkCard),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(186.dp),
        ) {
            AsyncImage(
                model = R.drawable.img_hero_studio_1798218911796,
                contentDescription = "StickReel animation studio artwork",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                InkVoid.copy(alpha = 0.94f),
                                InkVoid.copy(alpha = 0.72f),
                                InkVoid.copy(alpha = 0.16f),
                            )
                        )
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = Vermilion,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = "FREE STUDIO",
                            style = MaterialTheme.typography.labelSmall,
                            color = PaperCream,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        color = InkVoid.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, InkOutline),
                    ) {
                        Text(
                            text = "2:00 FULL FILM",
                            style = MaterialTheme.typography.labelSmall,
                            color = DraftingCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                Column(modifier = Modifier.fillMaxWidth(0.72f)) {
                    Text(
                        text = "StickReel",
                        style = MaterialTheme.typography.displayMedium,
                        color = PaperCream,
                    )
                    Text(
                        text = "One prompt to smooth 2-minute stickman cinema.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PaperCream.copy(alpha = 0.85f),
                        maxLines = 2,
                    )
                }

                // Daily 10-video Free Quota Meter
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(quotaState.limit) { index ->
                            val isRemaining = index < quotaState.remaining
                            Box(
                                modifier = Modifier
                                    .size(width = 14.dp, height = 6.dp)
                                    .clip(CircleShape)
                                    .background(if (isRemaining) Vermilion else PaperDim.copy(alpha = 0.28f)),
                            )
                        }
                    }
                    Text(
                        text = "${quotaState.remaining}/${quotaState.limit} LEFT TODAY",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (quotaState.remaining > 0) PaperCream else MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun PromptComposerCard(
    promptText: String,
    onPromptChange: (String) -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = InkCard),
        border = BorderStroke(1.dp, InkOutline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MovieCreation,
                        contentDescription = null,
                        tint = Vermilion,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Your Stickman Story Prompt",
                        style = MaterialTheme.typography.titleMedium,
                        color = PaperCream,
                    )
                }
                Text(
                    text = "${promptText.length}/600",
                    style = MaterialTheme.typography.labelSmall,
                    color = PaperDim,
                )
            }

            OutlinedTextField(
                value = promptText,
                onValueChange = onPromptChange,
                placeholder = {
                    Text(
                        text = "Example: Two stickman friends on a rooftop at night racing to catch a falling star... (English, Roman Urdu, Hindi — any language!)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PaperDim,
                    )
                },
                minLines = 4,
                maxLines = 6,
                shape = MaterialTheme.shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Vermilion,
                    unfocusedBorderColor = InkOutline,
                    focusedContainerColor = InkVoid,
                    unfocusedContainerColor = InkVoid,
                    focusedTextColor = PaperCream,
                    unfocusedTextColor = PaperCream,
                    cursorColor = Vermilion,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("prompt_input"),
            )

            // One-tap quick idea chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(QUICK_IDEAS) { (label, fullPrompt) ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = InkCardElevated,
                        border = BorderStroke(1.dp, InkOutline),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onPromptChange(fullPrompt) }
                            .testTag("quick_prompt_${label.lowercase().replace(' ', '_')}"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp),
                        ) {
                            Text(
                                text = "+ $label",
                                style = MaterialTheme.typography.bodySmall,
                                color = PaperCream,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StylePreviewCard(
    style: StickmanStyle,
    action: StickAction,
    environment: EnvironmentType,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val borderColor = if (isSelected) Vermilion else InkOutline
    val borderWidth = if (isSelected) 2.5.dp else 1.dp

    Column(
        modifier = Modifier
            .width(126.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(InkCard)
            .border(borderWidth, borderColor, MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .padding(6.dp)
            .testTag("style_card_${style.name.lowercase()}"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp)
                .clip(MaterialTheme.shapes.small),
        ) {
            StickmanStylePreviewCanvas(
                style = style,
                action = action,
                environment = environment,
                isSelected = isSelected,
                modifier = Modifier.fillMaxSize(),
            )
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Vermilion),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = PaperCream,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
        Text(
            text = style.displayName,
            style = MaterialTheme.typography.titleSmall,
            color = if (isSelected) PaperCream else PaperCream.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun FormatAndDurationCard(
    selectedAspect: VideoAspect,
    onAspectSelect: (VideoAspect) -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = InkCard),
        border = BorderStroke(1.dp, InkOutline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VideoAspect.entries.forEach { aspect ->
                val selected = aspect == selectedAspect
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (selected) Vermilion.copy(alpha = 0.16f) else InkVoid,
                    border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) Vermilion else InkOutline),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onAspectSelect(aspect) }
                        .testTag("aspect_${aspect.name.lowercase()}"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Icon(
                            imageVector = if (aspect == VideoAspect.LANDSCAPE_16_9) {
                                Icons.Rounded.StayCurrentLandscape
                            } else {
                                Icons.Rounded.Smartphone
                            },
                            contentDescription = null,
                            tint = if (selected) Vermilion else PaperDim,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (aspect == VideoAspect.LANDSCAPE_16_9) "16:9 Wide" else "9:16 Reel",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) PaperCream else PaperDim,
                        )
                    }
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = DraftingCyan.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, DraftingCyan.copy(alpha = 0.5f)),
                modifier = Modifier.height(52.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = DraftingCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "02:00",
                        style = MaterialTheme.typography.labelMedium,
                        color = DraftingCyan,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentReelCard(
    video: StickmanVideo,
    onClick: () -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = InkCard),
        border = BorderStroke(1.dp, InkOutline),
        modifier = Modifier
            .width(176.dp)
            .clickable(onClick = onClick)
            .testTag("recent_reel_${video.id}"),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f),
            ) {
                StickmanVideoCanvas(
                    video = video,
                    timeSeconds = 4f,
                    showSubtitles = false,
                    showWatermark = false,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(InkVoid.copy(alpha = 0.72f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play",
                        tint = PaperCream,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Surface(
                    color = InkVoid.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp),
                ) {
                    Text(
                        text = "02:00",
                        style = MaterialTheme.typography.labelSmall,
                        color = PaperCream,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = PaperCream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${video.style.displayName} • ${video.scenes.size} scenes",
                    style = MaterialTheme.typography.bodySmall,
                    color = PaperDim,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun GeneratingOverlay(
    style: StickmanStyle,
    stageLabel: String,
    estimatedScenes: Int,
    fraction: Float,
    onCancel: () -> Unit,
) {
    val animatedFraction by animateFloatAsState(
        targetValue = fraction.coerceIn(0.04f, 1f),
        animationSpec = spring(),
        label = "gen_progress",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(InkVoid.copy(alpha = 0.94f)),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = InkCard),
            border = BorderStroke(1.dp, InkOutline),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .padding(24.dp),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(MaterialTheme.shapes.large)
                        .border(1.dp, InkOutline, MaterialTheme.shapes.large),
                ) {
                    StickmanLoadingCanvas(
                        style = style,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Surface(
                        color = Vermilion,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                    ) {
                        Text(
                            text = "DIRECTING 02:00 FILM",
                            style = MaterialTheme.typography.labelSmall,
                            color = PaperCream,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                Text(
                    text = stageLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = PaperCream,
                )

                Text(
                    text = if (estimatedScenes > 0) {
                        "Scenes choreographed: $estimatedScenes / 12+ • ${(animatedFraction * 100).toInt()}%"
                    } else {
                        "AI is planning smooth motion, camera cuts & narration..."
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = DraftingCyan,
                )

                LinearProgressIndicator(
                    progress = { animatedFraction },
                    color = Vermilion,
                    trackColor = InkOutline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                )

                OutlinedButton(
                    onClick = onCancel,
                    border = BorderStroke(1.dp, InkOutline),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("cancel_generation_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = PaperCream,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cancel", color = PaperCream)
                }
            }
        }
    }
}
