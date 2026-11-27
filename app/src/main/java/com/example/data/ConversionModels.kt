package com.example.data

import android.net.Uri
import java.io.File
import java.util.UUID

enum class ToolTab(val label: String) {
    PDF_TO_JPEG("PDF → JPG"),
    JPEG_TO_PDF("JPG → PDF"),
    COMPRESS("Compress"),
    ORGANIZE("Merge & Split")
}

enum class DpiPreset(val label: String, val dpi: Int, val subtitle: String) {
    STANDARD("Standard", 150, "Fast & light"),
    HIGH("Crisp", 220, "Recommended"),
    PRINT("Print HD", 300, "Sharpest detail")
}

enum class PageSizeOption(val label: String) {
    FIT_IMAGE("Fit Photo"),
    A4_PORTRAIT("A4 Page"),
    US_LETTER("US Letter")
}

enum class PageMarginOption(val label: String, val marginPoints: Int) {
    NONE("Full Bleed", 0),
    SMALL("Slim", 24),
    MEDIUM("Framed", 48)
}

enum class ImageQualityPreset(val label: String, val jpegQuality: Int, val maxDimensionPx: Int) {
    COMPACT("Compact", 62, 1400),
    BALANCED("Balanced", 80, 2000),
    HIGH("High Detail", 92, 2800)
}

enum class CompressionLevel(
    val label: String,
    val description: String,
    val pdfDpi: Int,
    val jpegQuality: Int,
    val maxImageDimension: Int
) {
    EXTREME("Smallest", "Max space saved (email/chat)", 96, 45, 1080),
    BALANCED("Balanced", "Great clarity, smaller size", 136, 68, 1600),
    LIGHT("Gentle", "Near-original look", 180, 84, 2200)
}

enum class CompressMode(val label: String) {
    IMAGE_JPEG("JPEG / Photo"),
    PDF_DOCUMENT("PDF File")
}

enum class OrganizeMode(val label: String) {
    MERGE_PDFS("Merge PDFs"),
    EXTRACT_PAGES("Extract Pages")
}

data class PdfSourceInfo(
    val id: String = UUID.randomUUID().toString(),
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long,
    val pageCount: Int,
    val pageThumbnails: List<File> = emptyList()
)

data class ImageSourceItem(
    val id: String = UUID.randomUUID().toString(),
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long,
    val width: Int,
    val height: Int
)

data class ConvertedOutputFile(
    val id: String = UUID.randomUUID().toString(),
    val file: File,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val originalSizeBytes: Long? = null,
    val pageNumber: Int? = null
)

sealed interface ProcessingState {
    data object Idle : ProcessingState
    data class Working(
        val progress: Float,
        val statusText: String
    ) : ProcessingState

    data class Completed(
        val outputs: List<ConvertedOutputFile>,
        val headline: String,
        val totalBeforeBytes: Long,
        val totalAfterBytes: Long
    ) : ProcessingState

    data class Error(val message: String) : ProcessingState
}
