package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ConvertedOutputFile
import com.example.data.DpiPreset
import com.example.data.ProcessingState
import com.example.ui.PdfToJpgUiState
import com.example.ui.components.BouncyPrimaryButton
import com.example.ui.components.EmptyPickerHero
import com.example.ui.components.FrostedToolCard
import com.example.ui.components.ProcessingFeedbackSection
import com.example.ui.components.SelectablePillChip
import com.example.ui.components.SelectedPdfHeaderCard
import kotlin.math.roundToInt

@Composable
fun PdfToJpgScreen(
    state: PdfToJpgUiState,
    onPickPdfClick: () -> Unit,
    onClearClick: () -> Unit,
    onTogglePage: (Int) -> Unit,
    onSelectAllPages: (Boolean) -> Unit,
    onDpiChange: (DpiPreset) -> Unit,
    onQualityChange: (Int) -> Unit,
    onConvertClick: () -> Unit,
    onSaveJpegsToGallery: (List<ConvertedOutputFile>) -> Unit,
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
                state.isInspecting -> "loading"
                state.source == null -> "empty"
                else -> "ready"
            },
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
            label = "pdf_to_jpg_state"
        ) { phase ->
            when (phase) {
                "loading" -> {
                    FrostedToolCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                            Text(
                                text = "Reading PDF pages…",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }

                "empty" -> {
                    EmptyPickerHero(
                        icon = Icons.Rounded.PictureAsPdf,
                        title = "PDF to JPEG",
                        subtitle = "Turn any PDF document into crisp, share-ready JPEG photos. Pick specific pages or convert the whole file.",
                        buttonLabel = "Choose PDF File",
                        buttonTestTag = "pick_pdf_to_jpg_button",
                        onPickClick = onPickPdfClick
                    )
                }

                else -> {
                    val source = state.source ?: return@AnimatedContent
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        SelectedPdfHeaderCard(
                            fileName = source.displayName,
                            sizeBytes = source.sizeBytes,
                            pageCount = source.pageCount,
                            onChangeClick = onPickPdfClick,
                            onClearClick = onClearClick
                        )

                        FrostedToolCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Pages (${state.selectedPages.size}/${source.pageCount})",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = { onSelectAllPages(true) }) {
                                        Text("All")
                                    }
                                    TextButton(onClick = { onSelectAllPages(false) }) {
                                        Text("None")
                                    }
                                }
                            }

                            if (source.pageThumbnails.isNotEmpty()) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(vertical = 2.dp)
                                ) {
                                    itemsIndexed(source.pageThumbnails) { idx, thumbFile ->
                                        val isSelected = state.selectedPages.contains(idx)
                                        Surface(
                                            modifier = Modifier
                                                .width(88.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { onTogglePage(idx) }
                                                .testTag("pdf_page_thumb_$idx"),
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(
                                                width = if (isSelected) 2.5.dp else 1.dp,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                                }
                                            ),
                                            color = MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Box(modifier = Modifier.aspectRatio(0.74f)) {
                                                AsyncImage(
                                                    model = thumbFile,
                                                    contentDescription = "Page ${idx + 1}",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.65f),
                                                    modifier = Modifier
                                                        .align(Alignment.BottomStart)
                                                        .padding(6.dp)
                                                ) {
                                                    Text(
                                                        text = "${idx + 1}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.inverseOnSurface,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                                if (isSelected) {
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .padding(6.dp)
                                                            .size(22.dp)
                                                            .clip(CircleShape)
                                                            .background(MaterialTheme.colorScheme.primary),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = "Selected",
                                                            tint = MaterialTheme.colorScheme.onPrimary,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (source.pageCount > source.pageThumbnails.size) {
                                Text(
                                    text = "Previewing first ${source.pageThumbnails.size} of ${source.pageCount} pages. Tap 'All' to include every page.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        FrostedToolCard {
                            Text(
                                text = "Resolution & JPEG Quality",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DpiPreset.entries.forEach { preset ->
                                    SelectablePillChip(
                                        label = preset.label,
                                        subtitle = preset.subtitle,
                                        selected = state.dpiPreset == preset,
                                        onClick = { onDpiChange(preset) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("dpi_chip_${preset.name.lowercase()}")
                                    )
                                }
                            }

                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "JPEG Quality",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = "${state.jpegQuality}%",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = state.jpegQuality.toFloat(),
                                    onValueChange = { onQualityChange(it.roundToInt()) },
                                    valueRange = 50f..100f,
                                    modifier = Modifier.testTag("pdf_to_jpg_quality_slider")
                                )
                            }

                            BouncyPrimaryButton(
                                text = "Convert ${state.selectedPages.size} Page${if (state.selectedPages.size == 1) "" else "s"} to JPEG",
                                icon = Icons.Rounded.Image,
                                enabled = state.selectedPages.isNotEmpty() && state.processingState !is ProcessingState.Working,
                                onClick = onConvertClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("convert_pdf_to_jpg_button")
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
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
