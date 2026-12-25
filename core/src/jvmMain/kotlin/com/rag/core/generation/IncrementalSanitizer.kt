package com.rag.core.generation

private val CHANNEL_PREFIX_REGEX = Regex("""<\|?channel\|>\s*\w*""", RegexOption.IGNORE_CASE)
private val CHANNEL_MARKER_REGEX = Regex("""<\|?channel\|>""", RegexOption.IGNORE_CASE)
private val SPECIAL_TOKEN_REGEX  = Regex("""<\|[^>]+>""")
private val THOUGHT_LINE_REGEX   = Regex("""^thought\s*$""", RegexOption.MULTILINE)

/** Strips control markers (channel tags, special tokens, thinking artifacts) the model may emit. */
private fun sanitizeModelOutput(text: String): String =
    text
        .replace(CHANNEL_PREFIX_REGEX, "")
        .replace(CHANNEL_MARKER_REGEX, "")
        .replace(SPECIAL_TOKEN_REGEX, "")
        .replace(THOUGHT_LINE_REGEX, "")
        .trimStart()

/**
 * Converts a raw token stream into a stream of clean tokens by re-sanitizing the whole
 * accumulated buffer on every chunk and emitting only the newly revealed suffix. This ensures
 * correctness even when a control marker spans multiple incoming chunks.
 */
internal class IncrementalSanitizer {
    private var raw = ""
    private var emittedCleanLength = 0

    /** Returns the newly-clean text to emit for [chunk], or an empty string if nothing new is visible yet. */
    fun accept(chunk: String): String {
        raw += chunk
        val cleaned = sanitizeModelOutput(raw)
        if (cleaned.length <= emittedCleanLength) return ""
        val newSuffix = cleaned.substring(emittedCleanLength)
        emittedCleanLength = cleaned.length
        return newSuffix
    }
}
