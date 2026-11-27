package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ConvertedOutputFile
import com.example.data.FileHelper
import com.example.data.ImageQualityPreset
import com.example.data.PageMarginOption
import com.example.data.PageSizeOption
import com.example.data.ProcessingState
import com.example.ui.JpgToPdfUiState
import com.example.ui.components.BouncyPrimaryButton
import com.example.ui.components.EmptyPickerHero
import com.example.ui.components.FrostedToolCard
import com.example.ui.components.ProcessingFeedbackSection
import com.example.ui.components.SelectablePillChip

@Composable
fun JpgToPdfScreen(
    state: JpgToPdfUiState,
    onPickImagesClick: () -> Unit,
    onMoveImage: (Int, Int) -> Unit,
    onRemoveImage: (String) -> Unit,
    onClearAll: () -> Unit,
    onPageSizeChange: (PageSizeOption) -> Unit,
    onMarginChange: (PageMarginOption) -> Unit,
    onQualityPresetChange: (ImageQualityPreset) -> Unit,
    onOutputNameChange: (String) -> Unit,
    onCreatePdfClick: () -> Unit,
    onSavePdfClick: (ConvertedOutputFile) -> Unit,
    onShareClick: (List<ConvertedOutputFile>) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AnimatedContent(
            targetState = when {
                state.isLoadingImages && state.images.isEmpty() -> "loading"
                state.images.isEmpty() -> "empty"
                else -> "ready"
            },
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
            label = "jpg_to_pdf_state"
        ) { phase ->
            when (phase) {
                "loading" -> {
                    FrostedToolCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                            Text("Loading photos…", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }

                "empty" -> {
                    EmptyPickerHero(
                        icon = Icons.Rounded.PhotoLibrary,
                        title = "JPEG to PDF",
                        subtitle = "Combine one or multiple photos into a neat, ordered PDF document with custom page sizing and compression.",
                        buttonLabel = "Choose Photos / JPEGs",
                        buttonTestTag = "pick_images_for_pdf_button",
                        onPickClick = onPickImagesClick
                    )
                }

                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        FrostedToolCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "${state.images.size} Photo${if (state.images.size == 1) "" else "s"} Selected",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Total: ${FileHelper.formatBytes(state.images.sumOf { it.sizeBytes })}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilledTonalButton(
                                        onClick = onPickImagesClick,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("add_more_images_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AddPhotoAlternate,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Add")
                                    }
                                    TextButton(onClick = onClearAll) {
                                        Text("Reset")
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                state.images.forEachIndexed { index, item ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AsyncImage(
                                                model = item.uri,
                                                contentDescription = item.displayName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(54.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(MaterialTheme.colorScheme.surface)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${index + 1}. ${item.displayName}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${item.width}×${item.height} • ${FileHelper.formatBytes(item.sizeBytes)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(
                                                onClick = { onMoveImage(index, -1) },
                                                enabled = index > 0,
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ArrowUpward,
                                                    contentDescription = "Move up"
                                                )
                                            }
                                            IconButton(
                                                onClick = { onMoveImage(index, 1) },
                                                enabled = index < state.images.lastIndex,
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ArrowDownward,
                                                    contentDescription = "Move down"
                                                )
                                            }
                                            IconButton(
                                                onClick = { onRemoveImage(item.id) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Remove photo"
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        FrostedToolCard {
                            Text("PDF Layout & Size", style = MaterialTheme.typography.titleMedium)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PageSizeOption.entries.forEach { option ->
                                    SelectablePillChip(
                                        label = option.label,
                                        selected = state.pageSize == option,
                                        onClick = { onPageSizeChange(option) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PageMarginOption.entries.forEach { option ->
                                    SelectablePillChip(
                                        label = option.label,
                                        selected = state.margin == option,
                                        onClick = { onMarginChange(option) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ImageQualityPreset.entries.forEach { preset ->
                                    SelectablePillChip(
                                        label = preset.label,
                                        subtitle = "${preset.jpegQuality}%",
                                        selected = state.qualityPreset == preset,
                                        onClick = { onQualityPresetChange(preset) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = state.outputName,
                                onValueChange = onOutputNameChange,
                                label = { Text("PDF File Name") },
                                singleLine = true,
                                trailingIcon = {
                                    if (state.outputName.isNotEmpty()) {
                                        IconButton(onClick = { onOutputNameChange("") }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Clear name")
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("jpg_to_pdf_name_input")
                            )

                            BouncyPrimaryButton(
                                text = "Create PDF (${state.images.size} Page${if (state.images.size == 1) "" else "s"})",
                                icon = Icons.Rounded.PictureAsPdf,
                                enabled = state.images.isNotEmpty() && state.processingState !is ProcessingState.Working,
                                onClick = onCreatePdfClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("create_pdf_from_images_button")
                            )
                        }

                        ProcessingFeedbackSection(
                            state = state.processingState,
                            onSaveJpegsToGallery = {},
                            onSavePdfClick = onSavePdfClick,
                            onShareClick = onShareClick
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
