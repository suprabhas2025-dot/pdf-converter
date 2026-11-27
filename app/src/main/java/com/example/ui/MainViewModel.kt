package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CompressMode
import com.example.data.CompressionLevel
import com.example.data.ConvertedOutputFile
import com.example.data.DpiPreset
import com.example.data.FileHelper
import com.example.data.ImageQualityPreset
import com.example.data.ImageSourceItem
import com.example.data.OrganizeMode
import com.example.data.PageMarginOption
import com.example.data.PageSizeOption
import com.example.data.PdfSourceInfo
import com.example.data.PdfToolkitProcessor
import com.example.data.ProcessingState
import com.example.data.ToolTab
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PdfToJpgUiState(
    val source: PdfSourceInfo? = null,
    val selectedPages: Set<Int> = emptySet(),
    val dpiPreset: DpiPreset = DpiPreset.HIGH,
    val jpegQuality: Int = 88,
    val isInspecting: Boolean = false,
    val processingState: ProcessingState = ProcessingState.Idle
)

data class JpgToPdfUiState(
    val images: List<ImageSourceItem> = emptyList(),
    val pageSize: PageSizeOption = PageSizeOption.A4_PORTRAIT,
    val margin: PageMarginOption = PageMarginOption.SMALL,
    val qualityPreset: ImageQualityPreset = ImageQualityPreset.BALANCED,
    val outputName: String = "SnapPDF_Photos",
    val isLoadingImages: Boolean = false,
    val processingState: ProcessingState = ProcessingState.Idle
)

data class CompressUiState(
    val mode: CompressMode = CompressMode.IMAGE_JPEG,
    val images: List<ImageSourceItem> = emptyList(),
    val imageQuality: Int = 72,
    val maxDimensionPx: Int = 1600,
    val pdfSource: PdfSourceInfo? = null,
    val pdfLevel: CompressionLevel = CompressionLevel.BALANCED,
    val isInspecting: Boolean = false,
    val processingState: ProcessingState = ProcessingState.Idle
)

data class OrganizeUiState(
    val mode: OrganizeMode = OrganizeMode.MERGE_PDFS,
    val mergeSources: List<PdfSourceInfo> = emptyList(),
    val mergeOutputName: String = "SnapPDF_Merged",
    val extractSource: PdfSourceInfo? = null,
    val extractPages: Set<Int> = emptySet(),
    val isInspecting: Boolean = false,
    val processingState: ProcessingState = ProcessingState.Idle
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val processor = PdfToolkitProcessor(application.applicationContext)

    private val _selectedTab = MutableStateFlow(ToolTab.PDF_TO_JPEG)
    val selectedTab: StateFlow<ToolTab> = _selectedTab.asStateFlow()

    private val _peekBackground = MutableStateFlow(false)
    val peekBackground: StateFlow<Boolean> = _peekBackground.asStateFlow()

    private val _pdfToJpg = MutableStateFlow(PdfToJpgUiState())
    val pdfToJpg: StateFlow<PdfToJpgUiState> = _pdfToJpg.asStateFlow()

    private val _jpgToPdf = MutableStateFlow(JpgToPdfUiState())
    val jpgToPdf: StateFlow<JpgToPdfUiState> = _jpgToPdf.asStateFlow()

    private val _compress = MutableStateFlow(CompressUiState())
    val compress: StateFlow<CompressUiState> = _compress.asStateFlow()

    private val _organize = MutableStateFlow(OrganizeUiState())
    val organize: StateFlow<OrganizeUiState> = _organize.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>()
    val snackbarMessages = _snackbarMessages.asSharedFlow()

    fun selectTab(tab: ToolTab) {
        _selectedTab.value = tab
    }

    fun togglePeekBackground() {
        _peekBackground.value = !_peekBackground.value
    }

    fun showMessage(msg: String) {
        viewModelScope.launch {
            _snackbarMessages.emit(msg)
        }
    }

    // --- PDF -> JPEG ---

    fun loadPdfForJpg(uri: Uri) {
        viewModelScope.launch {
            _pdfToJpg.update { it.copy(isInspecting = true, processingState = ProcessingState.Idle) }
            try {
                val info = processor.inspectPdf(uri)
                val allPages = (0 until info.pageCount).toSet()
                _pdfToJpg.update {
                    it.copy(
                        source = info,
                        selectedPages = allPages,
                        isInspecting = false,
                        processingState = ProcessingState.Idle
                    )
                }
            } catch (e: Exception) {
                _pdfToJpg.update {
                    it.copy(
                        isInspecting = false,
                        processingState = ProcessingState.Error(e.message ?: "Failed to open PDF")
                    )
                }
            }
        }
    }

    fun togglePdfToJpgPage(pageIndex: Int) {
        _pdfToJpg.update { state ->
            val updated = state.selectedPages.toMutableSet()
            if (updated.contains(pageIndex)) updated.remove(pageIndex) else updated.add(pageIndex)
            state.copy(selectedPages = updated, processingState = ProcessingState.Idle)
        }
    }

    fun selectAllPdfToJpgPages(selectAll: Boolean) {
        _pdfToJpg.update { state ->
            val count = state.source?.pageCount ?: 0
            state.copy(
                selectedPages = if (selectAll) (0 until count).toSet() else emptySet(),
                processingState = ProcessingState.Idle
            )
        }
    }

    fun setPdfToJpgDpi(dpiPreset: DpiPreset) {
        _pdfToJpg.update { it.copy(dpiPreset = dpiPreset, processingState = ProcessingState.Idle) }
    }

    fun setPdfToJpgQuality(quality: Int) {
        _pdfToJpg.update { it.copy(jpegQuality = quality.coerceIn(50, 100)) }
    }

    fun convertPdfToJpg() {
        val state = _pdfToJpg.value
        val source = state.source ?: return
        viewModelScope.launch {
            _pdfToJpg.update {
                it.copy(processingState = ProcessingState.Working(0.05f, "Starting conversion…"))
            }
            try {
                val outputs = processor.convertPdfToJpegs(
                    source = source,
                    selectedPageIndices = state.selectedPages.toList(),
                    dpiPreset = state.dpiPreset,
                    jpegQuality = state.jpegQuality
                ) { progress, text ->
                    _pdfToJpg.update {
                        it.copy(processingState = ProcessingState.Working(progress, text))
                    }
                }
                val totalAfter = outputs.sumOf { it.sizeBytes }
                _pdfToJpg.update {
                    it.copy(
                        processingState = ProcessingState.Completed(
                            outputs = outputs,
                            headline = "${outputs.size} JPEG${if (outputs.size == 1) "" else "s"} ready!",
                            totalBeforeBytes = source.sizeBytes,
                            totalAfterBytes = totalAfter
                        )
                    )
                }
            } catch (e: Exception) {
                _pdfToJpg.update {
                    it.copy(
                        processingState = ProcessingState.Error(
                            e.message ?: "Could not convert PDF pages"
                        )
                    )
                }
            }
        }
    }

    fun clearPdfToJpg() {
        _pdfToJpg.value = PdfToJpgUiState()
    }

    // --- JPEG -> PDF ---

    fun addImagesForPdf(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _jpgToPdf.update { it.copy(isLoadingImages = true, processingState = ProcessingState.Idle) }
            try {
                val loaded = processor.inspectImages(uris)
                _jpgToPdf.update {
                    it.copy(
                        images = it.images + loaded,
                        isLoadingImages = false,
                        processingState = ProcessingState.Idle
                    )
                }
            } catch (e: Exception) {
                _jpgToPdf.update {
                    it.copy(
                        isLoadingImages = false,
                        processingState = ProcessingState.Error(e.message ?: "Could not load photos")
                    )
                }
            }
        }
    }

    fun moveImageInPdf(index: Int, delta: Int) {
        _jpgToPdf.update { state ->
            val target = index + delta
            if (index !in state.images.indices || target !in state.images.indices) return@update state
            val list = state.images.toMutableList()
            val item = list.removeAt(index)
            list.add(target, item)
            state.copy(images = list, processingState = ProcessingState.Idle)
        }
    }

    fun removeImageFromPdf(id: String) {
        _jpgToPdf.update { state ->
            state.copy(
                images = state.images.filterNot { it.id == id },
                processingState = ProcessingState.Idle
            )
        }
    }

    fun setJpgToPdfPageSize(size: PageSizeOption) {
        _jpgToPdf.update { it.copy(pageSize = size, processingState = ProcessingState.Idle) }
    }

    fun setJpgToPdfMargin(margin: PageMarginOption) {
        _jpgToPdf.update { it.copy(margin = margin, processingState = ProcessingState.Idle) }
    }

    fun setJpgToPdfQuality(preset: ImageQualityPreset) {
        _jpgToPdf.update { it.copy(qualityPreset = preset, processingState = ProcessingState.Idle) }
    }

    fun setJpgToPdfOutputName(name: String) {
        _jpgToPdf.update { it.copy(outputName = name) }
    }

    fun convertJpgToPdf() {
        val state = _jpgToPdf.value
        if (state.images.isEmpty()) return
        viewModelScope.launch {
            _jpgToPdf.update {
                it.copy(processingState = ProcessingState.Working(0.05f, "Preparing pages…"))
            }
            try {
                val safeName = state.outputName.trim().ifEmpty { "SnapPDF_Photos" }
                val output = processor.convertImagesToPdf(
                    images = state.images,
                    pageSizeOption = state.pageSize,
                    marginOption = state.margin,
                    qualityPreset = state.qualityPreset,
                    outputFileName = safeName
                ) { progress, text ->
                    _jpgToPdf.update {
                        it.copy(processingState = ProcessingState.Working(progress, text))
                    }
                }
                _jpgToPdf.update {
                    it.copy(
                        processingState = ProcessingState.Completed(
                            outputs = listOf(output),
                            headline = "PDF created (${state.images.size} page${if (state.images.size == 1) "" else "s"})",
                            totalBeforeBytes = output.originalSizeBytes ?: 0L,
                            totalAfterBytes = output.sizeBytes
                        )
                    )
                }
            } catch (e: Exception) {
                _jpgToPdf.update {
                    it.copy(
                        processingState = ProcessingState.Error(
                            e.message ?: "Failed to create PDF"
                        )
                    )
                }
            }
        }
    }

    fun clearJpgToPdf() {
        _jpgToPdf.value = JpgToPdfUiState()
    }

    // --- Compress ---

    fun setCompressMode(mode: CompressMode) {
        _compress.update { it.copy(mode = mode, processingState = ProcessingState.Idle) }
    }

    fun loadImagesToCompress(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _compress.update { it.copy(isInspecting = true, processingState = ProcessingState.Idle) }
            try {
                val loaded = processor.inspectImages(uris)
                _compress.update {
                    it.copy(
                        images = it.images + loaded,
                        isInspecting = false
                    )
                }
            } catch (e: Exception) {
                _compress.update {
                    it.copy(
                        isInspecting = false,
                        processingState = ProcessingState.Error(e.message ?: "Failed to load images")
                    )
                }
            }
        }
    }

    fun removeCompressImage(id: String) {
        _compress.update { state ->
            state.copy(
                images = state.images.filterNot { it.id == id },
                processingState = ProcessingState.Idle
            )
        }
    }

    fun setCompressImageSettings(quality: Int, maxDim: Int) {
        _compress.update {
            it.copy(
                imageQuality = quality.coerceIn(10, 95),
                maxDimensionPx = maxDim,
                processingState = ProcessingState.Idle
            )
        }
    }

    fun loadPdfToCompress(uri: Uri) {
        viewModelScope.launch {
            _compress.update { it.copy(isInspecting = true, processingState = ProcessingState.Idle) }
            try {
                val info = processor.inspectPdf(uri)
                _compress.update {
                    it.copy(pdfSource = info, isInspecting = false)
                }
            } catch (e: Exception) {
                _compress.update {
                    it.copy(
                        isInspecting = false,
                        processingState = ProcessingState.Error(e.message ?: "Could not open PDF")
                    )
                }
            }
        }
    }

    fun setCompressPdfLevel(level: CompressionLevel) {
        _compress.update { it.copy(pdfLevel = level, processingState = ProcessingState.Idle) }
    }

    fun runCompression() {
        val state = _compress.value
        viewModelScope.launch {
            _compress.update {
                it.copy(processingState = ProcessingState.Working(0.05f, "Compressing…"))
            }
            try {
                if (state.mode == CompressMode.IMAGE_JPEG) {
                    val outputs = processor.compressJpegs(
                        images = state.images,
                        quality = state.imageQuality,
                        maxDimensionPx = state.maxDimensionPx
                    ) { progress, text ->
                        _compress.update {
                            it.copy(processingState = ProcessingState.Working(progress, text))
                        }
                    }
                    val before = state.images.sumOf { it.sizeBytes }
                    val after = outputs.sumOf { it.sizeBytes }
                    val pct = FileHelper.calculateSavingsPercent(before, after)
                    _compress.update {
                        it.copy(
                            processingState = ProcessingState.Completed(
                                outputs = outputs,
                                headline = if (pct > 0) "Reduced by $pct%" else "Compression complete",
                                totalBeforeBytes = before,
                                totalAfterBytes = after
                            )
                        )
                    }
                } else {
                    val pdf = state.pdfSource ?: return@launch
                    val output = processor.compressPdf(
                        source = pdf,
                        level = state.pdfLevel
                    ) { progress, text ->
                        _compress.update {
                            it.copy(processingState = ProcessingState.Working(progress, text))
                        }
                    }
                    val pct = FileHelper.calculateSavingsPercent(pdf.sizeBytes, output.sizeBytes)
                    _compress.update {
                        it.copy(
                            processingState = ProcessingState.Completed(
                                outputs = listOf(output),
                                headline = if (pct > 0) "PDF reduced by $pct%" else "Optimized PDF ready",
                                totalBeforeBytes = pdf.sizeBytes,
                                totalAfterBytes = output.sizeBytes
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                _compress.update {
                    it.copy(
                        processingState = ProcessingState.Error(
                            e.message ?: "Compression failed"
                        )
                    )
                }
            }
        }
    }

    fun clearCompress() {
        val currentMode = _compress.value.mode
        _compress.value = CompressUiState(mode = currentMode)
    }

    // --- Merge & Split ---

    fun setOrganizeMode(mode: OrganizeMode) {
        _organize.update { it.copy(mode = mode, processingState = ProcessingState.Idle) }
    }

    fun addMergePdfs(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _organize.update { it.copy(isInspecting = true, processingState = ProcessingState.Idle) }
            try {
                val loaded = uris.map { processor.inspectPdf(it, thumbMaxWidth = 140) }
                _organize.update {
                    it.copy(
                        mergeSources = it.mergeSources + loaded,
                        isInspecting = false
                    )
                }
            } catch (e: Exception) {
                _organize.update {
                    it.copy(
                        isInspecting = false,
                        processingState = ProcessingState.Error(e.message ?: "Failed to load PDFs")
                    )
                }
            }
        }
    }

    fun moveMergePdf(index: Int, delta: Int) {
        _organize.update { state ->
            val target = index + delta
            if (index !in state.mergeSources.indices || target !in state.mergeSources.indices) {
                return@update state
            }
            val list = state.mergeSources.toMutableList()
            val moved = list.removeAt(index)
            list.add(target, moved)
            state.copy(mergeSources = list, processingState = ProcessingState.Idle)
        }
    }

    fun removeMergePdf(id: String) {
        _organize.update { state ->
            state.copy(
                mergeSources = state.mergeSources.filterNot { it.id == id },
                processingState = ProcessingState.Idle
            )
        }
    }

    fun setMergeOutputName(name: String) {
        _organize.update { it.copy(mergeOutputName = name) }
    }

    fun loadPdfToExtract(uri: Uri) {
        viewModelScope.launch {
            _organize.update { it.copy(isInspecting = true, processingState = ProcessingState.Idle) }
            try {
                val info = processor.inspectPdf(uri)
                _organize.update {
                    it.copy(
                        extractSource = info,
                        extractPages = if (info.pageCount > 0) setOf(0) else emptySet(),
                        isInspecting = false
                    )
                }
            } catch (e: Exception) {
                _organize.update {
                    it.copy(
                        isInspecting = false,
                        processingState = ProcessingState.Error(e.message ?: "Could not open PDF")
                    )
                }
            }
        }
    }

    fun toggleExtractPage(pageIndex: Int) {
        _organize.update { state ->
            val set = state.extractPages.toMutableSet()
            if (set.contains(pageIndex)) set.remove(pageIndex) else set.add(pageIndex)
            state.copy(extractPages = set, processingState = ProcessingState.Idle)
        }
    }

    fun selectAllExtractPages(selectAll: Boolean) {
        _organize.update { state ->
            val count = state.extractSource?.pageCount ?: 0
            state.copy(
                extractPages = if (selectAll) (0 until count).toSet() else emptySet(),
                processingState = ProcessingState.Idle
            )
        }
    }

    fun runOrganizeAction() {
        val state = _organize.value
        viewModelScope.launch {
            _organize.update {
                it.copy(processingState = ProcessingState.Working(0.05f, "Working on PDF…"))
            }
            try {
                if (state.mode == OrganizeMode.MERGE_PDFS) {
                    val safeName = state.mergeOutputName.trim().ifEmpty { "SnapPDF_Merged" }
                    val output = processor.mergePdfs(state.mergeSources, safeName) { p, text ->
                        _organize.update {
                            it.copy(processingState = ProcessingState.Working(p, text))
                        }
                    }
                    val totalPages = state.mergeSources.sumOf { it.pageCount }
                    _organize.update {
                        it.copy(
                            processingState = ProcessingState.Completed(
                                outputs = listOf(output),
                                headline = "Merged ${state.mergeSources.size} PDFs ($totalPages pages)",
                                totalBeforeBytes = output.originalSizeBytes ?: 0L,
                                totalAfterBytes = output.sizeBytes
                            )
                        )
                    }
                } else {
                    val source = state.extractSource ?: return@launch
                    val output = processor.extractPdfPages(
                        source = source,
                        selectedPageIndices = state.extractPages.toList()
                    ) { p, text ->
                        _organize.update {
                            it.copy(processingState = ProcessingState.Working(p, text))
                        }
                    }
                    _organize.update {
                        it.copy(
                            processingState = ProcessingState.Completed(
                                outputs = listOf(output),
                                headline = "Extracted ${state.extractPages.size} page${if (state.extractPages.size == 1) "" else "s"}",
                                totalBeforeBytes = source.sizeBytes,
                                totalAfterBytes = output.sizeBytes
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                _organize.update {
                    it.copy(
                        processingState = ProcessingState.Error(
                            e.message ?: "PDF operation failed"
                        )
                    )
                }
            }
        }
    }

    fun clearOrganize() {
        val mode = _organize.value.mode
        _organize.value = OrganizeUiState(mode = mode)
    }

    // --- Export helpers ---

    fun saveJpegsToGallery(outputs: List<ConvertedOutputFile>) {
        viewModelScope.launch {
            val count = FileHelper.saveJpegsToGallery(getApplication(), outputs)
            if (count > 0) {
                showMessage("Saved $count JPEG${if (count == 1) "" else "s"} to Pictures/SnapPDF")
            } else {
                showMessage("Could not save to Gallery — try Share instead")
            }
        }
    }

    fun saveFileToUri(source: ConvertedOutputFile, destUri: Uri) {
        viewModelScope.launch {
            val ok = FileHelper.copyFileToSafUri(getApplication(), source.file, destUri)
            showMessage(
                if (ok) "Saved ${source.displayName}" else "Could not save file"
            )
        }
    }
}
