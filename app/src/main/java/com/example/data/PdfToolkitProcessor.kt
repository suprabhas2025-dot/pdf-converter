package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min
import kotlin.math.roundToInt

class PdfToolkitProcessor(private val context: Context) {

    suspend fun inspectPdf(uri: Uri, thumbMaxWidth: Int = 220): PdfSourceInfo =
        withContext(Dispatchers.IO) {
            val (name, size) = FileHelper.queryUriMetadata(context, uri)
            val thumbDir = File(context.cacheDir, "snappdf_thumbs_${System.currentTimeMillis()}").apply {
                mkdirs()
            }
            val thumbs = mutableListOf<File>()
            var pageCount = 0

            val pfd = context.contentResolver.openFileDescriptor(uri, "r")
                ?: throw IllegalStateException("Cannot open PDF file")

            pfd.use { descriptor ->
                PdfRenderer(descriptor).use { renderer ->
                    pageCount = renderer.pageCount
                    val previewLimit = min(pageCount, 40)
                    for (i in 0 until previewLimit) {
                        renderer.openPage(i).use { page ->
                            val aspect = page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()
                            val w = thumbMaxWidth.coerceAtLeast(80)
                            val h = (w * aspect).roundToInt().coerceAtLeast(80)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val thumbFile = File(thumbDir, "thumb_${i + 1}.jpg")
                            FileHelper.saveBitmapAsJpeg(bmp, thumbFile, 78)
                            bmp.recycle()
                            thumbs.add(thumbFile)
                        }
                    }
                }
            }

            PdfSourceInfo(
                uri = uri,
                displayName = name,
                sizeBytes = size,
                pageCount = pageCount,
                pageThumbnails = thumbs
            )
        }

    suspend fun inspectImages(uris: List<Uri>): List<ImageSourceItem> =
        withContext(Dispatchers.IO) {
            uris.map { uri ->
                val (name, size) = FileHelper.queryUriMetadata(context, uri)
                val (w, h) = FileHelper.readImageDimensions(context, uri)
                ImageSourceItem(
                    uri = uri,
                    displayName = name,
                    sizeBytes = size,
                    width = w,
                    height = h
                )
            }
        }

    suspend fun convertPdfToJpegs(
        source: PdfSourceInfo,
        selectedPageIndices: List<Int>,
        dpiPreset: DpiPreset,
        jpegQuality: Int,
        onProgress: (Float, String) -> Unit
    ): List<ConvertedOutputFile> = withContext(Dispatchers.IO) {
        val outDir = FileHelper.prepareOutputDir(context, "pdf_to_jpg")
        val baseName = FileHelper.stripExtension(source.displayName)
        val sortedPages = selectedPageIndices.distinct().sorted().filter { it in 0 until source.pageCount }
        require(sortedPages.isNotEmpty()) { "Select at least one page to convert" }

        val pfd = context.contentResolver.openFileDescriptor(source.uri, "r")
            ?: throw IllegalStateException("Unable to read PDF")

        val results = mutableListOf<ConvertedOutputFile>()
        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                val total = sortedPages.size
                sortedPages.forEachIndexed { idx, pageIndex ->
                    onProgress(
                        (idx.toFloat() / total.toFloat()),
                        "Rendering page ${pageIndex + 1} (${idx + 1}/$total)…"
                    )
                    renderer.openPage(pageIndex).use { page ->
                        val scale = dpiPreset.dpi / 72f
                        var targetW = (page.width * scale).roundToInt().coerceAtLeast(100)
                        var targetH = (page.height * scale).roundToInt().coerceAtLeast(100)
                        val maxSide = 3000
                        if (targetW > maxSide || targetH > maxSide) {
                            val clampScale = min(
                                maxSide.toFloat() / targetW.toFloat(),
                                maxSide.toFloat() / targetH.toFloat()
                            )
                            targetW = (targetW * clampScale).roundToInt()
                            targetH = (targetH * clampScale).roundToInt()
                        }

                        val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                        val outName = "${baseName}_page_${pageIndex + 1}.jpg"
                        val outFile = File(outDir, outName)
                        val outBytes = FileHelper.saveBitmapAsJpeg(bitmap, outFile, jpegQuality)
                        bitmap.recycle()

                        results.add(
                            ConvertedOutputFile(
                                file = outFile,
                                displayName = outName,
                                mimeType = "image/jpeg",
                                sizeBytes = outBytes,
                                pageNumber = pageIndex + 1
                            )
                        )
                    }
                }
            }
        }
        onProgress(1f, "Done!")
        results
    }

    suspend fun convertImagesToPdf(
        images: List<ImageSourceItem>,
        pageSizeOption: PageSizeOption,
        marginOption: PageMarginOption,
        qualityPreset: ImageQualityPreset,
        outputFileName: String,
        onProgress: (Float, String) -> Unit
    ): ConvertedOutputFile = withContext(Dispatchers.IO) {
        require(images.isNotEmpty()) { "Select at least one image" }
        val outDir = FileHelper.prepareOutputDir(context, "jpg_to_pdf")
        val cleanName = if (outputFileName.endsWith(".pdf", ignoreCase = true)) {
            outputFileName
        } else {
            "$outputFileName.pdf"
        }
        val outFile = File(outDir, cleanName)
        val document = PdfDocument()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        try {
            val total = images.size
            images.forEachIndexed { index, item ->
                onProgress(
                    index.toFloat() / total.toFloat(),
                    "Adding photo ${index + 1} of $total…"
                )
                val rawBmp = FileHelper.decodeSampledOrientedBitmap(
                    context = context,
                    uri = item.uri,
                    maxDimensionPx = qualityPreset.maxDimensionPx
                )
                val quantizedBmp = requantizeBitmapAsJpeg(rawBmp, qualityPreset.jpegQuality)
                if (quantizedBmp !== rawBmp) rawBmp.recycle()

                val margin = marginOption.marginPoints
                val (pageW, pageH) = when (pageSizeOption) {
                    PageSizeOption.FIT_IMAGE -> {
                        val maxPageSide = 1440f
                        val scale = min(
                            1f,
                            min(maxPageSide / quantizedBmp.width, maxPageSide / quantizedBmp.height)
                        )
                        val w = (quantizedBmp.width * scale).roundToInt().coerceAtLeast(100) + margin * 2
                        val h = (quantizedBmp.height * scale).roundToInt().coerceAtLeast(100) + margin * 2
                        w to h
                    }
                    PageSizeOption.A4_PORTRAIT -> 595 to 842
                    PageSizeOption.US_LETTER -> 612 to 792
                }

                val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, index + 1).create()
                val page = document.startPage(pageInfo)
                val canvas: Canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                val availW = (pageW - margin * 2).coerceAtLeast(10).toFloat()
                val availH = (pageH - margin * 2).coerceAtLeast(10).toFloat()
                val fitScale = min(availW / quantizedBmp.width, availH / quantizedBmp.height)
                val drawW = quantizedBmp.width * fitScale
                val drawH = quantizedBmp.height * fitScale
                val left = margin + (availW - drawW) / 2f
                val top = margin + (availH - drawH) / 2f

                canvas.drawBitmap(
                    quantizedBmp,
                    null,
                    RectF(left, top, left + drawW, top + drawH),
                    paint
                )
                document.finishPage(page)
                quantizedBmp.recycle()
            }

            onProgress(0.95f, "Writing PDF file…")
            FileOutputStream(outFile).use { fos ->
                document.writeTo(fos)
            }
        } finally {
            document.close()
        }

        onProgress(1f, "Done!")
        ConvertedOutputFile(
            file = outFile,
            displayName = cleanName,
            mimeType = "application/pdf",
            sizeBytes = outFile.length(),
            originalSizeBytes = images.sumOf { it.sizeBytes }
        )
    }

    suspend fun compressJpegs(
        images: List<ImageSourceItem>,
        quality: Int,
        maxDimensionPx: Int,
        onProgress: (Float, String) -> Unit
    ): List<ConvertedOutputFile> = withContext(Dispatchers.IO) {
        require(images.isNotEmpty()) { "Select at least one image to compress" }
        val outDir = FileHelper.prepareOutputDir(context, "compressed_jpg")
        val results = mutableListOf<ConvertedOutputFile>()
        val total = images.size

        images.forEachIndexed { idx, item ->
            onProgress(
                idx.toFloat() / total.toFloat(),
                "Compressing image ${idx + 1} of $total…"
            )
            val bmp = FileHelper.decodeSampledOrientedBitmap(
                context = context,
                uri = item.uri,
                maxDimensionPx = maxDimensionPx
            )
            val base = FileHelper.stripExtension(item.displayName)
            val outName = "${base}_compressed.jpg"
            val outFile = File(outDir, outName)
            val outBytes = FileHelper.saveBitmapAsJpeg(bmp, outFile, quality)
            bmp.recycle()

            results.add(
                ConvertedOutputFile(
                    file = outFile,
                    displayName = outName,
                    mimeType = "image/jpeg",
                    sizeBytes = outBytes,
                    originalSizeBytes = item.sizeBytes
                )
            )
        }
        onProgress(1f, "Done!")
        results
    }

    suspend fun compressPdf(
        source: PdfSourceInfo,
        level: CompressionLevel,
        onProgress: (Float, String) -> Unit
    ): ConvertedOutputFile = withContext(Dispatchers.IO) {
        val outDir = FileHelper.prepareOutputDir(context, "compressed_pdf")
        val baseName = FileHelper.stripExtension(source.displayName)
        val outName = "${baseName}_reduced.pdf"
        val outFile = File(outDir, outName)

        val pfd = context.contentResolver.openFileDescriptor(source.uri, "r")
            ?: throw IllegalStateException("Unable to read PDF")

        val document = PdfDocument()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        try {
            pfd.use { descriptor ->
                PdfRenderer(descriptor).use { renderer ->
                    val total = renderer.pageCount
                    for (i in 0 until total) {
                        onProgress(
                            i.toFloat() / total.toFloat(),
                            "Optimizing page ${i + 1} of $total…"
                        )
                        renderer.openPage(i).use { page ->
                            val scale = level.pdfDpi / 72f
                            var renderW = (page.width * scale).roundToInt().coerceAtLeast(100)
                            var renderH = (page.height * scale).roundToInt().coerceAtLeast(100)
                            val maxSide = level.maxImageDimension
                            if (renderW > maxSide || renderH > maxSide) {
                                val clamp = min(maxSide.toFloat() / renderW, maxSide.toFloat() / renderH)
                                renderW = (renderW * clamp).roundToInt()
                                renderH = (renderH * clamp).roundToInt()
                            }

                            val rendered = Bitmap.createBitmap(renderW, renderH, Bitmap.Config.ARGB_8888)
                            rendered.eraseColor(Color.WHITE)
                            page.render(rendered, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                            val quantized = requantizeBitmapAsJpeg(rendered, level.jpegQuality)
                            if (quantized !== rendered) rendered.recycle()

                            val pageInfo = PdfDocument.PageInfo.Builder(page.width, page.height, i + 1).create()
                            val outPage = document.startPage(pageInfo)
                            outPage.canvas.drawColor(Color.WHITE)
                            outPage.canvas.drawBitmap(
                                quantized,
                                null,
                                RectF(0f, 0f, page.width.toFloat(), page.height.toFloat()),
                                paint
                            )
                            document.finishPage(outPage)
                            quantized.recycle()
                        }
                    }
                }
            }
            onProgress(0.95f, "Saving reduced PDF…")
            FileOutputStream(outFile).use { fos ->
                document.writeTo(fos)
            }
        } finally {
            document.close()
        }

        onProgress(1f, "Done!")
        ConvertedOutputFile(
            file = outFile,
            displayName = outName,
            mimeType = "application/pdf",
            sizeBytes = outFile.length(),
            originalSizeBytes = source.sizeBytes
        )
    }

    suspend fun mergePdfs(
        sources: List<PdfSourceInfo>,
        outputFileName: String,
        onProgress: (Float, String) -> Unit
    ): ConvertedOutputFile = withContext(Dispatchers.IO) {
        require(sources.size >= 2) { "Pick at least 2 PDFs to merge" }
        val outDir = FileHelper.prepareOutputDir(context, "merged_pdf")
        val cleanName = if (outputFileName.endsWith(".pdf", ignoreCase = true)) {
            outputFileName
        } else {
            "$outputFileName.pdf"
        }
        val outFile = File(outDir, cleanName)
        val totalPages = sources.sumOf { it.pageCount }.coerceAtLeast(1)
        var processedPages = 0
        val document = PdfDocument()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        try {
            for ((docIdx, source) in sources.withIndex()) {
                val pfd = context.contentResolver.openFileDescriptor(source.uri, "r")
                    ?: throw IllegalStateException("Could not open ${source.displayName}")
                pfd.use { descriptor ->
                    PdfRenderer(descriptor).use { renderer ->
                        for (p in 0 until renderer.pageCount) {
                            processedPages++
                            onProgress(
                                processedPages.toFloat() / totalPages.toFloat(),
                                "Merging file ${docIdx + 1}/${sources.size} • Page ${p + 1}"
                            )
                            renderer.openPage(p).use { page ->
                                val scale = 180f / 72f
                                val renderW = (page.width * scale).roundToInt().coerceIn(100, 2200)
                                val renderH = (page.height * scale).roundToInt().coerceIn(100, 2200)
                                val bmp = Bitmap.createBitmap(renderW, renderH, Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                                val pageInfo = PdfDocument.PageInfo.Builder(
                                    page.width,
                                    page.height,
                                    processedPages
                                ).create()
                                val outPage = document.startPage(pageInfo)
                                outPage.canvas.drawColor(Color.WHITE)
                                outPage.canvas.drawBitmap(
                                    bmp,
                                    null,
                                    RectF(0f, 0f, page.width.toFloat(), page.height.toFloat()),
                                    paint
                                )
                                document.finishPage(outPage)
                                bmp.recycle()
                            }
                        }
                    }
                }
            }
            FileOutputStream(outFile).use { fos -> document.writeTo(fos) }
        } finally {
            document.close()
        }

        onProgress(1f, "Done!")
        ConvertedOutputFile(
            file = outFile,
            displayName = cleanName,
            mimeType = "application/pdf",
            sizeBytes = outFile.length(),
            originalSizeBytes = sources.sumOf { it.sizeBytes }
        )
    }

    suspend fun extractPdfPages(
        source: PdfSourceInfo,
        selectedPageIndices: List<Int>,
        onProgress: (Float, String) -> Unit
    ): ConvertedOutputFile = withContext(Dispatchers.IO) {
        val sortedPages = selectedPageIndices.distinct().sorted().filter { it in 0 until source.pageCount }
        require(sortedPages.isNotEmpty()) { "Select at least one page to extract" }
        val outDir = FileHelper.prepareOutputDir(context, "extract_pdf")
        val base = FileHelper.stripExtension(source.displayName)
        val outName = "${base}_extracted.pdf"
        val outFile = File(outDir, outName)

        val pfd = context.contentResolver.openFileDescriptor(source.uri, "r")
            ?: throw IllegalStateException("Could not open PDF")

        val document = PdfDocument()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        try {
            pfd.use { descriptor ->
                PdfRenderer(descriptor).use { renderer ->
                    val total = sortedPages.size
                    sortedPages.forEachIndexed { idx, pageIdx ->
                        onProgress(
                            idx.toFloat() / total.toFloat(),
                            "Extracting page ${pageIdx + 1} (${idx + 1}/$total)…"
                        )
                        renderer.openPage(pageIdx).use { page ->
                            val scale = 180f / 72f
                            val renderW = (page.width * scale).roundToInt().coerceIn(100, 2200)
                            val renderH = (page.height * scale).roundToInt().coerceIn(100, 2200)
                            val bmp = Bitmap.createBitmap(renderW, renderH, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                            val pageInfo = PdfDocument.PageInfo.Builder(
                                page.width,
                                page.height,
                                idx + 1
                            ).create()
                            val outPage = document.startPage(pageInfo)
                            outPage.canvas.drawColor(Color.WHITE)
                            outPage.canvas.drawBitmap(
                                bmp,
                                null,
                                RectF(0f, 0f, page.width.toFloat(), page.height.toFloat()),
                                paint
                            )
                            document.finishPage(outPage)
                            bmp.recycle()
                        }
                    }
                }
            }
            FileOutputStream(outFile).use { fos -> document.writeTo(fos) }
        } finally {
            document.close()
        }

        onProgress(1f, "Done!")
        ConvertedOutputFile(
            file = outFile,
            displayName = outName,
            mimeType = "application/pdf",
            sizeBytes = outFile.length(),
            originalSizeBytes = source.sizeBytes
        )
    }

    private fun requantizeBitmapAsJpeg(source: Bitmap, quality: Int): Bitmap {
        val baos = ByteArrayOutputStream()
        source.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(15, 100), baos)
        val bytes = baos.toByteArray()
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: source
    }
}
