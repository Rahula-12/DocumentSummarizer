package com.rag.core.extraction

import com.rag.core.extraction.platform.Context

/**
 * Result of text extraction from a document.
 *
 * @param text Extracted plain text content
 * @param pageCount Number of pages (for PDF/DOCX), or null for TXT
 * @param metadata Additional format-specific metadata
 */
data class ExtractionResult(
    val text: String,
    val pageCount: Int?,
    val metadata: Map<String, String> = emptyMap()
)

/**
 * Platform-agnostic text extractor for supported document formats.
 * Implementations provided per-platform via expect/actual.
 */
expect class TextExtractor {
    /**
     * Extracts text from a document file.
     *
     * @param path Absolute file path (JVM) or content:// URI (Android)
     * @param mimeType MIME type of the document
     * @param context Platform-specific context (Android Context on Android, ignored on JVM)
     * @return ExtractionResult with text, page count, and metadata
     * @throws ExtractionException if the file cannot be read or parsed
     */
    fun extractText(path: String, mimeType: String, context: Context?): ExtractionResult

    /**
     * Checks if the given MIME type is supported.
     */
    fun supports(mimeType: String): Boolean
}

/**
 * Creates a platform-specific [TextExtractor] instance.
 */
expect fun createTextExtractor(): TextExtractor

/**
 * Exception thrown when text extraction fails.
 */
class ExtractionException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Supported MIME types.
 */
object SupportedMimeTypes {
    const val PDF = "application/pdf"
    const val DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    const val TXT = "text/plain"

    val ALL = setOf(PDF, DOCX, TXT)

    fun isSupported(mimeType: String) = mimeType in ALL
}