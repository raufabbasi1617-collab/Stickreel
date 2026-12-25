package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.StickmanVideo
import com.example.ui.components.StickmanVideoCanvas
import com.example.ui.theme.DraftingCyan
import com.example.ui.theme.InkCard
import com.example.ui.theme.InkOutline
import com.example.ui.theme.InkVoid
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.PaperCream
import com.example.ui.theme.PaperDim
import com.example.ui.theme.RoseError
import com.example.ui.theme.Vermilion
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LibraryScreen(
    allVideos: List<StickmanVideo>,
    favoriteVideos: List<StickmanVideo>,
    onOpenVideo: (StickmanVideo) -> Unit,
    onToggleFavorite: (StickmanVideo) -> Unit,
    onDeleteVideo: (StickmanVideo) -> Unit,
    onGoCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showFavoritesOnly by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<StickmanVideo?>(null) }

    val displayed = if (showFavoritesOnly) favoriteVideos else allVideos

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "My Stickman Reels",
                        style = MaterialTheme.typography.headlineLarge,
                        color = PaperCream,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = !showFavoritesOnly,
                            onClick = { showFavoritesOnly = false },
                            label = { Text("All (${allVideos.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Vermilion,
                                selectedLabelColor = PaperCream,
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("filter_all_videos"),
                        )
                        FilterChip(
                            selected = showFavoritesOnly,
                            onClick = { showFavoritesOnly = true },
                            label = { Text("Favorites (${favoriteVideos.size})") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Vermilion,
                                selectedLabelColor = PaperCream,
                                selectedLeadingIconColor = PaperCream,
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("filter_favorite_videos"),
                        )
                    }
                }
            }

            if (displayed.isEmpty()) {
                item {
                    EmptyLibraryCard(
                        isFavoritesFilter = showFavoritesOnly,
                        onGoCreate = onGoCreate,
                    )
                }
            } else {
                items(displayed, key = { it.id }) { video ->
                    LibraryVideoCard(
                        video = video,
                        onPlay = { onOpenVideo(video) },
                        onToggleFavorite = { onToggleFavorite(video) },
                        onDelete = { pendingDelete = video },
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }

        pendingDelete?.let { video ->
            AlertDialog(
                onDismissRequest = { pendingDelete = null },
                containerColor = InkCard,
                title = { Text("Delete Reel?", color = PaperCream) },
                text = {
                    Text(
                        "\"${video.title}\" will be removed from your StickReel library.",
                        color = PaperDim,
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onDeleteVideo(video)
                            pendingDelete = null
                        },
                        modifier = Modifier.testTag("confirm_delete_video"),
                    ) {
                        Text("Delete", color = RoseError)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDelete = null }) {
                        Text("Cancel", color = PaperCream)
                    }
                },
            )
        }
    }
}

@Composable
private fun LibraryVideoCard(
    video: StickmanVideo,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
) {
    val dateFormat = remember { SimpleDateFormat("MMM d • HH:mm", Locale.getDefault()) }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = InkCard),
        border = BorderStroke(1.dp, InkOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
            .testTag("library_video_card_${video.id}"),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
            ) {
                StickmanVideoCanvas(
                    video = video,
                    timeSeconds = 5.5f,
                    showSubtitles = false,
                    showWatermark = false,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(InkVoid.copy(alpha = 0.72f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play video",
                        tint = PaperCream,
                        modifier = Modifier.size(34.dp),
                    )
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = InkVoid.copy(alpha = 0.80f),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = video.style.displayName.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = DraftingCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    if (!video.exportedUri.isNullOrBlank()) {
                        Surface(
                            color = MintSuccess.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = "MP4 SAVED",
                                style = MaterialTheme.typography.labelSmall,
                                color = MintSuccess,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                Surface(
                    color = InkVoid.copy(alpha = 0.84f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                ) {
                    Text(
                        text = "02:00 • ${video.aspect.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = PaperCream,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = PaperCream,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${video.scenes.size} scenes • ${dateFormat.format(Date(video.createdAtMillis))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = PaperDim,
                    )
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("fav_button_${video.id}"),
                ) {
                    Icon(
                        imageVector = if (video.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (video.isFavorite) "Remove favorite" else "Add favorite",
                        tint = if (video.isFavorite) Vermilion else PaperDim,
                        modifier = Modifier.size(22.dp),
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_button_${video.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete video",
                        tint = PaperDim,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyLibraryCard(
    isFavoritesFilter: Boolean,
    onGoCreate: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_reel_1798218912635)
    } else {
        null
    }

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = InkCard),
        border = BorderStroke(1.dp, InkOutline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AsyncImage(
                model = R.drawable.img_empty_reel_1798218912635,
                contentDescription = "Empty Stickman film reel",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.78f)
                    .aspectRatio(4f / 3f)
                    .clip(MaterialTheme.shapes.large),
            )
            Text(
                text = if (isFavoritesFilter) "No favorite reels yet" else "Your reel shelf is ready",
                style = MaterialTheme.typography.titleLarge,
                color = PaperCream,
            )
            Text(
                text = if (isFavoritesFilter) {
                    "Tap the heart on any Stickman video to keep it handy here."
                } else {
                    "Write one prompt and StickReel will direct a smooth 2-minute Stickman movie."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = PaperDim,
                textAlign = TextAlign.Center,
            )
            if (!isFavoritesFilter) {
                Button(
                    onClick = onGoCreate,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Vermilion,
                        contentColor = PaperCream,
                    ),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("empty_create_cta"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Create First Video")
                }
            }
        }
    }
}
