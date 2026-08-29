package com.rag.core.extraction

import com.rag.core.extraction.platform.Context
import android.content.Context as AndroidContext
import android.net.Uri
import androidx.annotation.RequiresApi
import org.apache.pdfbox.Loader
import org.apache.pdfbox.text.PDFTextStripper
import org.apache.poi.xwpf.extractor.XWPFWordExtractor
import org.apache.poi.xwpf.usermodel.XWPFDocument
import java.io.InputStream
import java.io.File
import java.io.FileOutputStream

actual class TextExtractor {
    @RequiresApi(api = 21)
    actual fun extractText(path: String, mimeType: String, context: Context?): ExtractionResult {
        val ctx = context ?: throw ExtractionException("Android Context is required for text extraction")
        val uri = Uri.parse(path)
        return when (mimeType) {
            SupportedMimeTypes.PDF -> extractPdf(ctx, uri)
            SupportedMimeTypes.DOCX -> extractDocx(ctx, uri)
            SupportedMimeTypes.TXT -> extractTxt(ctx, uri)
            else -> throw ExtractionException("Unsupported MIME type: $mimeType")
        }
    }

    actual fun supports(mimeType: String): Boolean = SupportedMimeTypes.isSupported(mimeType)

    private fun extractPdf(context: Context, uri: Uri): ExtractionResult {
        val androidContext = context.androidContext
        // Copy content:// URI to temp file for PDFBox
        val tempFile = File(androidContext.cacheDir, "temp_${System.currentTimeMillis()}.pdf")
        androidContext.contentResolver.openInputStream(uri)?.use { input ->
            tempFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        val document = Loader.loadPDF(tempFile)
        val stripper = PDFTextStripper()
        val text = stripper.getText(document)
        val pageCount = document.numberOfPages
        document.close()
        tempFile.delete()
        return ExtractionResult(
            text = text.trim(),
            pageCount = pageCount,
            metadata = mapOf("format" to "PDF")
        )
    }

    private fun extractDocx(context: Context, uri: Uri): ExtractionResult {
        val androidContext = context.androidContext
        val inputStream: InputStream = androidContext.contentResolver.openInputStream(uri)
            ?: throw ExtractionException("Cannot open DOCX: $uri")
        val document = XWPFDocument(inputStream)
        val extractor = XWPFWordExtractor(document)
        val text = extractor.text
        val pageCount = estimateDocxPages(text)
        document.close()
        inputStream.close()
        return ExtractionResult(
            text = text.trim(),
            pageCount = pageCount,
            metadata = mapOf("format" to "DOCX")
        )
    }

    private fun extractTxt(context: Context, uri: Uri): ExtractionResult {
        val androidContext = context.androidContext
        val inputStream: InputStream = androidContext.contentResolver.openInputStream(uri)
            ?: throw ExtractionException("Cannot open TXT: $uri")
        val text = inputStream.bufferedReader().readText()
        inputStream.close()
        return ExtractionResult(
            text = text.trim(),
            pageCount = null,
            metadata = mapOf("format" to "TXT")
        )
    }

    /**
     * Rough page estimation for DOCX: ~3000 chars per page.
     */
    private fun estimateDocxPages(text: String): Int {
        return maxOf(1, text.length / 3000)
    }
}

actual fun createTextExtractor(): TextExtractor = TextExtractor()