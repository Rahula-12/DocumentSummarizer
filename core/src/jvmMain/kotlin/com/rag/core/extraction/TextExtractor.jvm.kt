package com.rag.core.extraction

import com.rag.core.extraction.platform.Context
import org.apache.pdfbox.Loader
import org.apache.pdfbox.text.PDFTextStripper
import org.apache.poi.xwpf.extractor.XWPFWordExtractor
import org.apache.poi.xwpf.usermodel.XWPFDocument
import java.io.File
import java.io.FileInputStream
import java.nio.charset.StandardCharsets

actual class TextExtractor {
    actual fun extractText(path: String, mimeType: String, context: Context?): ExtractionResult {
        return when (mimeType) {
            SupportedMimeTypes.PDF -> extractPdf(path)
            SupportedMimeTypes.DOCX -> extractDocx(path)
            SupportedMimeTypes.TXT -> extractTxt(path)
            else -> throw ExtractionException("Unsupported MIME type: $mimeType")
        }
    }

    actual fun supports(mimeType: String): Boolean = SupportedMimeTypes.isSupported(mimeType)

    private fun extractPdf(path: String): ExtractionResult {
        val file = File(path)
        val document = Loader.loadPDF(file)
        val stripper = PDFTextStripper()
        val text = stripper.getText(document)
        val pageCount = document.numberOfPages
        document.close()
        return ExtractionResult(
            text = text.trim(),
            pageCount = pageCount,
            metadata = mapOf("format" to "PDF", "fileSize" to file.length().toString())
        )
    }

    private fun extractDocx(path: String): ExtractionResult {
        val file = File(path)
        val inputStream = FileInputStream(file)
        val document = XWPFDocument(inputStream)
        val extractor = XWPFWordExtractor(document)
        val text = extractor.text
        val pageCount = estimateDocxPages(text)
        document.close()
        inputStream.close()
        return ExtractionResult(
            text = text.trim(),
            pageCount = pageCount,
            metadata = mapOf("format" to "DOCX", "fileSize" to file.length().toString())
        )
    }

    private fun extractTxt(path: String): ExtractionResult {
        val file = File(path)
        val text = file.readText(StandardCharsets.UTF_8)
        return ExtractionResult(
            text = text.trim(),
            pageCount = null,
            metadata = mapOf("format" to "TXT", "fileSize" to file.length().toString())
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