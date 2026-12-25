package com.rag.core.extraction

import com.rag.core.extraction.platform.Context
import android.content.Context as AndroidContext
import android.net.Uri
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import org.apache.poi.xwpf.extractor.XWPFWordExtractor
import org.apache.poi.xwpf.usermodel.XWPFDocument
import java.io.InputStream

actual class TextExtractor {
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
        // pdfbox-android requires this one-time initialisation to load font resources
        PDFBoxResourceLoader.init(androidContext)
        val inputStream: InputStream = androidContext.contentResolver.openInputStream(uri)
            ?: throw ExtractionException("Cannot open PDF: $uri")
        val document = PDDocument.load(inputStream)
        val stripper = PDFTextStripper()
        val text = stripper.getText(document)
        val pageCount = document.numberOfPages
        document.close()
        inputStream.close()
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