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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CallMerge
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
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
import com.example.data.OrganizeMode
import com.example.data.ProcessingState
import com.example.ui.OrganizeUiState
import com.example.ui.components.BouncyPrimaryButton
import com.example.ui.components.EmptyPickerHero
import com.example.ui.components.FrostedToolCard
import com.example.ui.components.ProcessingFeedbackSection
import com.example.ui.components.SelectablePillChip
import com.example.ui.components.SelectedPdfHeaderCard

@Composable
fun OrganizePdfScreen(
    state: OrganizeUiState,
    onModeChange: (OrganizeMode) -> Unit,
    onPickMergePdfsClick: () -> Unit,
    onMoveMergePdf: (Int, Int) -> Unit,
    onRemoveMergePdf: (String) -> Unit,
    onMergeOutputNameChange: (String) -> Unit,
    onPickExtractPdfClick: () -> Unit,
    onToggleExtractPage: (Int) -> Unit,
    onSelectAllExtractPages: (Boolean) -> Unit,
    onRunOrganizeClick: () -> Unit,
    onClearClick: () -> Unit,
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
                OrganizeMode.entries.forEach { mode ->
                    SelectablePillChip(
                        label = mode.label,
                        selected = state.mode == mode,
                        onClick = { onModeChange(mode) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("organize_mode_${mode.name.lowercase()}")
                    )
                }
            }
        }

        AnimatedContent(
            targetState = state.mode,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(140)) },
            label = "organize_mode_content"
        ) { mode ->
            when (mode) {
                OrganizeMode.MERGE_PDFS -> {
                    when {
                        state.isInspecting && state.mergeSources.isEmpty() -> {
                            FrostedToolCard {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                    Text("Loading PDFs…", style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }

                        state.mergeSources.isEmpty() -> {
                            EmptyPickerHero(
                                icon = Icons.Rounded.CallMerge,
                                title = "Merge PDFs",
                                subtitle = "Combine multiple PDF documents into one clean file in the exact order you want.",
                                buttonLabel = "Choose PDFs to Merge",
                                buttonTestTag = "pick_merge_pdfs_button",
                                onPickClick = onPickMergePdfsClick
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
                                                text = "${state.mergeSources.size} PDF${if (state.mergeSources.size == 1) "" else "s"} • ${state.mergeSources.sumOf { it.pageCount }} Pages",
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(
                                                text = FileHelper.formatBytes(state.mergeSources.sumOf { it.sizeBytes }),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            FilledTonalButton(
                                                onClick = onPickMergePdfsClick,
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Add,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Add")
                                            }
                                            TextButton(onClick = onClearClick) {
                                                Text("Reset")
                                            }
                                        }
                                    }

                                    state.mergeSources.forEachIndexed { idx, pdf ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(42.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.PictureAsPdf,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "${idx + 1}. ${pdf.displayName}",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${pdf.pageCount} pages • ${FileHelper.formatBytes(pdf.sizeBytes)}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onMoveMergePdf(idx, -1) },
                                                    enabled = idx > 0,
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
                                                }
                                                IconButton(
                                                    onClick = { onMoveMergePdf(idx, 1) },
                                                    enabled = idx < state.mergeSources.lastIndex,
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
                                                }
                                                IconButton(
                                                    onClick = { onRemoveMergePdf(pdf.id) },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove PDF")
                                                }
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = state.mergeOutputName,
                                        onValueChange = onMergeOutputNameChange,
                                        label = { Text("Merged File Name") },
                                        singleLine = true,
                                        trailingIcon = {
                                            if (state.mergeOutputName.isNotEmpty()) {
                                                IconButton(onClick = { onMergeOutputNameChange("") }) {
                                                    Icon(Icons.Rounded.Close, contentDescription = "Clear name")
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    BouncyPrimaryButton(
                                        text = if (state.mergeSources.size < 2) {
                                            "Add 1 more PDF to Merge"
                                        } else {
                                            "Merge ${state.mergeSources.size} PDFs"
                                        },
                                        icon = Icons.Rounded.CallMerge,
                                        enabled = state.mergeSources.size >= 2 && state.processingState !is ProcessingState.Working,
                                        onClick = onRunOrganizeClick,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("run_merge_pdfs_button")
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

                OrganizeMode.EXTRACT_PAGES -> {
                    when {
                        state.isInspecting -> {
                            FrostedToolCard {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                    Text("Reading PDF pages…", style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }

                        state.extractSource == null -> {
                            EmptyPickerHero(
                                icon = Icons.Rounded.ContentCut,
                                title = "Split / Extract Pages",
                                subtitle = "Pick only the pages you need from a large PDF and export them as a new clean PDF.",
                                buttonLabel = "Choose PDF to Split",
                                buttonTestTag = "pick_extract_pdf_button",
                                onPickClick = onPickExtractPdfClick
                            )
                        }

                        else -> {
                            val source = state.extractSource
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                SelectedPdfHeaderCard(
                                    fileName = source.displayName,
                                    sizeBytes = source.sizeBytes,
                                    pageCount = source.pageCount,
                                    onChangeClick = onPickExtractPdfClick,
                                    onClearClick = onClearClick
                                )

                                FrostedToolCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Tap Pages to Keep (${state.extractPages.size}/${source.pageCount})",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            TextButton(onClick = { onSelectAllExtractPages(true) }) {
                                                Text("All")
                                            }
                                            TextButton(onClick = { onSelectAllExtractPages(false) }) {
                                                Text("None")
                                            }
                                        }
                                    }

                                    if (source.pageThumbnails.isNotEmpty()) {
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            itemsIndexed(source.pageThumbnails) { idx, thumb ->
                                                val selected = state.extractPages.contains(idx)
                                                Surface(
                                                    modifier = Modifier
                                                        .width(88.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .clickable { onToggleExtractPage(idx) },
                                                    shape = RoundedCornerShape(14.dp),
                                                    border = BorderStroke(
                                                        width = if (selected) 2.5.dp else 1.dp,
                                                        color = if (selected) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                                        }
                                                    )
                                                ) {
                                                    Box(modifier = Modifier.aspectRatio(0.74f)) {
                                                        AsyncImage(
                                                            model = thumb,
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
                                                        if (selected) {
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

                                    BouncyPrimaryButton(
                                        text = "Extract ${state.extractPages.size} Page${if (state.extractPages.size == 1) "" else "s"}",
                                        icon = Icons.Rounded.ContentCut,
                                        enabled = state.extractPages.isNotEmpty() && state.processingState !is ProcessingState.Working,
                                        onClick = onRunOrganizeClick,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("run_extract_pages_button")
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
