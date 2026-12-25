package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.EnvironmentType
import com.example.data.model.PromptTemplate
import com.example.data.model.StickAction
import com.example.data.model.StickmanTemplates
import com.example.ui.components.StickmanStylePreviewCanvas
import com.example.ui.theme.DraftingCyan
import com.example.ui.theme.InkCard
import com.example.ui.theme.InkOutline
import com.example.ui.theme.PaperCream
import com.example.ui.theme.PaperDim
import com.example.ui.theme.Vermilion

@Composable
fun TemplatesScreen(
    onSelectTemplate: (PromptTemplate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val categories = remember {
        listOf("All") + StickmanTemplates.items.map { it.category }.distinct()
    }
    var selectedCategory by remember { mutableStateOf("All") }

    val filtered = remember(selectedCategory) {
        if (selectedCategory == "All") StickmanTemplates.items
        else StickmanTemplates.items.filter { it.category == selectedCategory }
    }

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
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Story Ideas",
                        style = MaterialTheme.typography.headlineLarge,
                        color = PaperCream,
                    )
                    Text(
                        text = "Tap any 2-minute Stickman script starter to load it straight into Studio.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PaperDim,
                    )
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { category ->
                        val selected = category == selectedCategory
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCategory = category },
                            label = { Text(category) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Vermilion,
                                selectedLabelColor = PaperCream,
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("template_cat_${category.lowercase().replace(' ', '_')}"),
                        )
                    }
                }
            }

            items(filtered, key = { it.id }) { template ->
                TemplateCard(
                    template = template,
                    onClick = { onSelectTemplate(template) },
                )
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun TemplateCard(
    template: PromptTemplate,
    onClick: () -> Unit,
) {
    val (action, env) = when (template.id) {
        "ninja_rooftop" -> StickAction.FIGHT_KICK to EnvironmentType.CITY
        "chai_comedy" -> StickAction.LAUGH to EnvironmentType.STREET
        "zero_to_hero" -> StickAction.CELEBRATE to EnvironmentType.MOUNTAIN
        "space_odyssey" -> StickAction.FLY to EnvironmentType.SPACE
        "exam_night" -> StickAction.TYPE to EnvironmentType.CLASSROOM
        "blueprint_inventor" -> StickAction.THINK to EnvironmentType.LAB
        "street_concert" -> StickAction.PLAY_MUSIC to EnvironmentType.STAGE
        else -> StickAction.BACKFLIP to EnvironmentType.ARENA
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = InkCard),
        border = BorderStroke(1.dp, InkOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("template_card_${template.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(84.dp)
                    .clip(MaterialTheme.shapes.medium),
            ) {
                StickmanStylePreviewCanvas(
                    style = template.recommendedStyle,
                    action = action,
                    environment = env,
                    isSelected = false,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = Vermilion.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = template.category.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Vermilion,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                    Text(
                        text = "${template.recommendedAspect.label} • 02:00",
                        style = MaterialTheme.typography.labelSmall,
                        color = DraftingCyan,
                    )
                }

                Text(
                    text = template.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = PaperCream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = template.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = PaperDim,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Use template",
                tint = PaperCream,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
