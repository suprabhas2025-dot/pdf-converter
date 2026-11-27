package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.CompressMode
import com.example.data.ConvertedOutputFile
import com.example.data.FileHelper
import com.example.data.OrganizeMode
import com.example.data.ToolTab
import com.example.ui.components.AnimatedVillageBackdrop
import com.example.ui.screens.CompressScreen
import com.example.ui.screens.JpgToPdfScreen
import com.example.ui.screens.OrganizePdfScreen
import com.example.ui.screens.PdfToJpgScreen

private enum class PdfPickTarget {
    PDF_TO_JPG,
    COMPRESS_PDF,
    EXTRACT_PAGES
}

private enum class ImagePickTarget {
    JPG_TO_PDF,
    COMPRESS_JPEG
}

@Composable
fun SnapPdfApp(
    viewModel: MainViewModel = viewModel()
) {
    val context = LocalContext.current
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val peekBackground by viewModel.peekBackground.collectAsStateWithLifecycle()
    val pdfToJpgState by viewModel.pdfToJpg.collectAsStateWithLifecycle()
    val jpgToPdfState by viewModel.jpgToPdf.collectAsStateWithLifecycle()
    val compressState by viewModel.compress.collectAsStateWithLifecycle()
    val organizeState by viewModel.organize.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    BackHandler(enabled = selectedTab != ToolTab.PDF_TO_JPEG) {
        viewModel.selectTab(ToolTab.PDF_TO_JPEG)
    }

    var pendingPdfPickTarget by remember { mutableStateOf(PdfPickTarget.PDF_TO_JPG) }
    var pendingImagePickTarget by remember { mutableStateOf(ImagePickTarget.JPG_TO_PDF) }
    var pendingPdfToSave by remember { mutableStateOf<ConvertedOutputFile?>(null) }

    val singlePdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            when (pendingPdfPickTarget) {
                PdfPickTarget.PDF_TO_JPG -> viewModel.loadPdfForJpg(uri)
                PdfPickTarget.COMPRESS_PDF -> viewModel.loadPdfToCompress(uri)
                PdfPickTarget.EXTRACT_PAGES -> viewModel.loadPdfToExtract(uri)
            }
        }
    }

    val multiPdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.addMergePdfs(uris)
        }
    }

    val multiImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 50)
    ) { uris ->
        if (uris.isNotEmpty()) {
            when (pendingImagePickTarget) {
                ImagePickTarget.JPG_TO_PDF -> viewModel.addImagesForPdf(uris)
                ImagePickTarget.COMPRESS_JPEG -> viewModel.loadImagesToCompress(uris)
            }
        }
    }

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { destUri ->
        val fileToSave = pendingPdfToSave
        if (destUri != null && fileToSave != null) {
            viewModel.saveFileToUri(fileToSave, destUri)
        }
        pendingPdfToSave = null
    }

    val savePdfAction: (ConvertedOutputFile) -> Unit = { output ->
        pendingPdfToSave = output
        createPdfLauncher.launch(output.displayName)
    }

    val shareAction: (List<ConvertedOutputFile>) -> Unit = { outputs ->
        val intent = FileHelper.createShareIntent(context, outputs)
        if (intent != null) {
            context.startActivity(intent)
        } else {
            viewModel.showMessage("No converted files available to share")
        }
    }

    val foregroundAlpha by animateFloatAsState(
        targetValue = if (peekBackground) 0.08f else 1f,
        animationSpec = tween(durationMillis = 280),
        label = "peek_foreground_alpha"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVillageBackdrop(
            selectedTab = selectedTab,
            peekBackground = peekBackground
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 680.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.navigationBarsPadding()
                    )
                },
                topBar = {
                    SnapPdfTopBar(
                        selectedTab = selectedTab,
                        peekBackground = peekBackground,
                        onTogglePeek = viewModel::togglePeekBackground
                    )
                },
                bottomBar = {
                    if (!useNavRail) {
                        SnapPdfBottomBar(
                            selectedTab = selectedTab,
                            onSelectTab = viewModel::selectTab
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        SnapPdfNavigationRail(
                            selectedTab = selectedTab,
                            onSelectTab = viewModel::selectTab
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .graphicsLayer { alpha = foregroundAlpha },
                        contentAlignment = Alignment.TopCenter
                    ) {
                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                                (fadeIn(tween(220)) + slideInHorizontally(
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                ) { it / 8 * direction }) togetherWith
                                    (fadeOut(tween(150)) + slideOutHorizontally { -it / 8 * direction })
                            },
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(max = 640.dp)
                                .fillMaxWidth(),
                            label = "tab_content"
                        ) { tab ->
                            when (tab) {
                                ToolTab.PDF_TO_JPEG -> PdfToJpgScreen(
                                    state = pdfToJpgState,
                                    onPickPdfClick = {
                                        pendingPdfPickTarget = PdfPickTarget.PDF_TO_JPG
                                        singlePdfPicker.launch(arrayOf("application/pdf"))
                                    },
                                    onClearClick = viewModel::clearPdfToJpg,
                                    onTogglePage = viewModel::togglePdfToJpgPage,
                                    onSelectAllPages = viewModel::selectAllPdfToJpgPages,
                                    onDpiChange = viewModel::setPdfToJpgDpi,
                                    onQualityChange = viewModel::setPdfToJpgQuality,
                                    onConvertClick = viewModel::convertPdfToJpg,
                                    onSaveJpegsToGallery = viewModel::saveJpegsToGallery,
                                    onShareClick = shareAction
                                )

                                ToolTab.JPEG_TO_PDF -> JpgToPdfScreen(
                                    state = jpgToPdfState,
                                    onPickImagesClick = {
                                        pendingImagePickTarget = ImagePickTarget.JPG_TO_PDF
                                        multiImagePicker.launch(
                                            PickVisualMediaRequest(
                                                ActivityResultContracts.PickVisualMedia.ImageOnly
                                            )
                                        )
                                    },
                                    onMoveImage = viewModel::moveImageInPdf,
                                    onRemoveImage = viewModel::removeImageFromPdf,
                                    onClearAll = viewModel::clearJpgToPdf,
                                    onPageSizeChange = viewModel::setJpgToPdfPageSize,
                                    onMarginChange = viewModel::setJpgToPdfMargin,
                                    onQualityPresetChange = viewModel::setJpgToPdfQuality,
                                    onOutputNameChange = viewModel::setJpgToPdfOutputName,
                                    onCreatePdfClick = viewModel::convertJpgToPdf,
                                    onSavePdfClick = savePdfAction,
                                    onShareClick = shareAction
                                )

                                ToolTab.COMPRESS -> CompressScreen(
                                    state = compressState,
                                    onModeChange = viewModel::setCompressMode,
                                    onPickImagesClick = {
                                        pendingImagePickTarget = ImagePickTarget.COMPRESS_JPEG
                                        multiImagePicker.launch(
                                            PickVisualMediaRequest(
                                                ActivityResultContracts.PickVisualMedia.ImageOnly
                                            )
                                        )
                                    },
                                    onRemoveImage = viewModel::removeCompressImage,
                                    onImageSettingsChange = viewModel::setCompressImageSettings,
                                    onPickPdfClick = {
                                        pendingPdfPickTarget = PdfPickTarget.COMPRESS_PDF
                                        singlePdfPicker.launch(arrayOf("application/pdf"))
                                    },
                                    onPdfLevelChange = viewModel::setCompressPdfLevel,
                                    onCompressClick = viewModel::runCompression,
                                    onClearClick = viewModel::clearCompress,
                                    onSaveJpegsToGallery = viewModel::saveJpegsToGallery,
                                    onSavePdfClick = savePdfAction,
                                    onShareClick = shareAction
                                )

                                ToolTab.ORGANIZE -> OrganizePdfScreen(
                                    state = organizeState,
                                    onModeChange = viewModel::setOrganizeMode,
                                    onPickMergePdfsClick = {
                                        multiPdfPicker.launch(arrayOf("application/pdf"))
                                    },
                                    onMoveMergePdf = viewModel::moveMergePdf,
                                    onRemoveMergePdf = viewModel::removeMergePdf,
                                    onMergeOutputNameChange = viewModel::setMergeOutputName,
                                    onPickExtractPdfClick = {
                                        pendingPdfPickTarget = PdfPickTarget.EXTRACT_PAGES
                                        singlePdfPicker.launch(arrayOf("application/pdf"))
                                    },
                                    onToggleExtractPage = viewModel::toggleExtractPage,
                                    onSelectAllExtractPages = viewModel::selectAllExtractPages,
                                    onRunOrganizeClick = viewModel::runOrganizeAction,
                                    onClearClick = viewModel::clearOrganize,
                                    onSavePdfClick = savePdfAction,
                                    onShareClick = shareAction
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SnapPdfTopBar(
    selectedTab: ToolTab,
    peekBackground: Boolean,
    onTogglePeek: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
            tonalElevation = 2.dp,
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "SnapPDF",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = selectedTab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        FilledTonalIconButton(
            onClick = onTogglePeek,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("peek_background_button")
        ) {
            Icon(
                imageVector = if (peekBackground) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                contentDescription = if (peekBackground) "Show tools" else "Peek background art"
            )
        }
    }
}

@Composable
private fun SnapPdfBottomBar(
    selectedTab: ToolTab,
    onSelectTab: (ToolTab) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        tonalElevation = 4.dp,
        shadowElevation = 6.dp
    ) {
        NavigationBar(
            containerColor = Color.Transparent,
            modifier = Modifier.navigationBarsPadding()
        ) {
            ToolTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                val (filledIcon, outlinedIcon) = tabIcons(tab)
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    icon = {
                        Icon(
                            imageVector = if (selected) filledIcon else outlinedIcon,
                            contentDescription = tab.label
                        )
                    },
                    label = {
                        Text(
                            text = tab.label,
                            maxLines = 1,
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                )
            }
        }
    }
}

@Composable
private fun SnapPdfNavigationRail(
    selectedTab: ToolTab,
    onSelectTab: (ToolTab) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
        tonalElevation = 4.dp
    ) {
        NavigationRail(
            containerColor = Color.Transparent,
            modifier = Modifier
                .fillMaxHeight()
                .navigationBarsPadding()
        ) {
            Spacer(modifier = Modifier.weight(0.2f))
            ToolTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                val (filledIcon, outlinedIcon) = tabIcons(tab)
                NavigationRailItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    icon = {
                        Icon(
                            imageVector = if (selected) filledIcon else outlinedIcon,
                            contentDescription = tab.label
                        )
                    },
                    label = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                )
            }
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

private fun tabIcons(tab: ToolTab): Pair<ImageVector, ImageVector> {
    return when (tab) {
        ToolTab.PDF_TO_JPEG -> Icons.Rounded.PictureAsPdf to Icons.Outlined.PictureAsPdf
        ToolTab.JPEG_TO_PDF -> Icons.Rounded.Image to Icons.Outlined.Image
        ToolTab.COMPRESS -> Icons.Rounded.Compress to Icons.Outlined.Compress
        ToolTab.ORGANIZE -> Icons.Rounded.AutoAwesomeMotion to Icons.Outlined.AutoAwesomeMotion
    }
}
