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
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoSizeSelectSmall
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.CompressMode
import com.example.data.CompressionLevel
import com.example.data.ConvertedOutputFile
import com.example.data.FileHelper
import com.example.data.ProcessingState
import com.example.ui.CompressUiState
import com.example.ui.components.BouncyPrimaryButton
import com.example.ui.components.EmptyPickerHero
import com.example.ui.components.FrostedToolCard
import com.example.ui.components.ProcessingFeedbackSection
import com.example.ui.components.SelectablePillChip
import com.example.ui.components.SelectedPdfHeaderCard
import kotlin.math.roundToInt

@Composable
fun CompressScreen(
    state: CompressUiState,
    onModeChange: (CompressMode) -> Unit,
    onPickImagesClick: () -> Unit,
    onRemoveImage: (String) -> Unit,
    onImageSettingsChange: (quality: Int, maxDim: Int) -> Unit,
    onPickPdfClick: () -> Unit,
    onPdfLevelChange: (CompressionLevel) -> Unit,
    onCompressClick: () -> Unit,
    onClearClick: () -> Unit,
    onSaveJpegsToGallery: (List<ConvertedOutputFile>) -> Unit,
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
        FrostedToolCard(contentPadding = PaddingValues(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompressMode.entries.forEach { mode ->
                    SelectablePillChip(
                        label = mode.label,
                        selected = state.mode == mode,
                        onClick = { onModeChange(mode) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("compress_mode_${mode.name.lowercase()}")
                    )
                }
            }
        }

        AnimatedContent(
            targetState = state.mode,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(140)) },
            label = "compress_mode_content"
        ) { mode ->
            when (mode) {
                CompressMode.IMAGE_JPEG -> {
                    if (state.images.isEmpty()) {
                        EmptyPickerHero(
                            icon = Icons.Rounded.PhotoSizeSelectSmall,
                            title = "Shrink JPEG Size",
                            subtitle = "Make bulky photos lightweight for email, forms, and messaging while keeping crisp detail.",
                            buttonLabel = "Choose Photos to Shrink",
                            buttonTestTag = "pick_images_compress_button",
                            onPickClick = onPickImagesClick
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            FrostedToolCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = "${state.images.size} Image${if (state.images.size == 1) "" else "s"}",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "Original: ${FileHelper.formatBytes(state.images.sumOf { it.sizeBytes })}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        FilledTonalButton(
                                            onClick = onPickImagesClick,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Add")
                                        }
                                        TextButton(onClick = onClearClick) {
                                            Text("Reset")
                                        }
                                    }
                                }

                                state.images.forEach { img ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AsyncImage(
                                                model = img.uri,
                                                contentDescription = img.displayName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(MaterialTheme.colorScheme.surface)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = img.displayName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${img.width}×${img.height} • ${FileHelper.formatBytes(img.sizeBytes)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(
                                                onClick = { onRemoveImage(img.id) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Remove image"
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            FrostedToolCard {
                                Text("Compression Strength", style = MaterialTheme.typography.titleMedium)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CompressionLevel.entries.forEach { preset ->
                                        val isChosen = state.imageQuality == preset.jpegQuality &&
                                            state.maxDimensionPx == preset.maxImageDimension
                                        SelectablePillChip(
                                            label = preset.label,
                                            subtitle = "${preset.jpegQuality}%",
                                            selected = isChosen,
                                            onClick = {
                                                onImageSettingsChange(
                                                    preset.jpegQuality,
                                                    preset.maxImageDimension
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Custom Quality", style = MaterialTheme.typography.labelLarge)
                                        Text(
                                            text = "${state.imageQuality}%",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Slider(
                                        value = state.imageQuality.toFloat(),
                                        onValueChange = {
                                            onImageSettingsChange(it.roundToInt(), state.maxDimensionPx)
                                        },
                                        valueRange = 15f..95f,
                                        modifier = Modifier.testTag("compress_image_quality_slider")
                                    )
                                }

                                Text("Max Resolution", style = MaterialTheme.typography.labelLarge)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(0 to "Original", 1920 to "1920px", 1280 to "1280px", 800 to "800px")
                                        .forEach { (dim, label) ->
                                            SelectablePillChip(
                                                label = label,
                                                selected = state.maxDimensionPx == dim,
                                                onClick = { onImageSettingsChange(state.imageQuality, dim) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                }

                                BouncyPrimaryButton(
                                    text = "Compress ${state.images.size} Photo${if (state.images.size == 1) "" else "s"}",
                                    icon = Icons.Rounded.Compress,
                                    enabled = state.processingState !is ProcessingState.Working,
                                    onClick = onCompressClick,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("run_compress_button")
                                )
                            }

                            ProcessingFeedbackSection(
                                state = state.processingState,
                                onSaveJpegsToGallery = onSaveJpegsToGallery,
                                onSavePdfClick = {},
                                onShareClick = onShareClick
                            )
                        }
                    }
                }

                CompressMode.PDF_DOCUMENT -> {
                    when {
                        state.isInspecting -> {
                            FrostedToolCard {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                    Text("Reading PDF…", style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }

                        state.pdfSource == null -> {
                            EmptyPickerHero(
                                icon = Icons.Rounded.PictureAsPdf,
                                title = "Reduce PDF Size",
                                subtitle = "Optimize oversized scanned PDFs and image-heavy documents to upload or share effortlessly.",
                                buttonLabel = "Choose PDF to Reduce",
                                buttonTestTag = "pick_pdf_compress_button",
                                onPickClick = onPickPdfClick
                            )
                        }

                        else -> {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                SelectedPdfHeaderCard(
                                    fileName = state.pdfSource.displayName,
                                    sizeBytes = state.pdfSource.sizeBytes,
                                    pageCount = state.pdfSource.pageCount,
                                    onChangeClick = onPickPdfClick,
                                    onClearClick = onClearClick
                                )

                                FrostedToolCard {
                                    Text("Reduction Level", style = MaterialTheme.typography.titleMedium)
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CompressionLevel.entries.forEach { level ->
                                            SelectablePillChip(
                                                label = level.label,
                                                subtitle = level.description,
                                                selected = state.pdfLevel == level,
                                                onClick = { onPdfLevelChange(level) },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("pdf_level_${level.name.lowercase()}")
                                            )
                                        }
                                    }

                                    BouncyPrimaryButton(
                                        text = "Reduce PDF Size",
                                        icon = Icons.Rounded.Compress,
                                        enabled = state.processingState !is ProcessingState.Working,
                                        onClick = onCompressClick,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("run_compress_pdf_button")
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
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
