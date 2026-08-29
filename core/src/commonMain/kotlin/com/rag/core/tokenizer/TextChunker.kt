package com.rag.core.tokenizer

/**
 * Configuration for text chunking.
 *
 * @param maxTokens Maximum tokens per chunk (default: 512). A token is
 *   estimated heuristically (~4 characters per token, the standard estimate
 *   for English text) because the bundled llama.cpp binding does not expose a
 *   public tokenizer API.
 * @param overlapTokens Number of overlapping tokens between adjacent chunks (default: 50)
 * @param minChunkTokens Minimum tokens for a chunk to be kept (default: 50)
 */
data class ChunkingConfig(
    val maxTokens: Int = 512,
    val overlapTokens: Int = 50,
    val minChunkTokens: Int = 50
) {
    init {
        require(maxTokens > overlapTokens) { "maxTokens must be greater than overlapTokens" }
        require(overlapTokens >= 0) { "overlapTokens must be non-negative" }
        require(minChunkTokens > 0) { "minChunkTokens must be positive" }
    }
}

/**
 * Represents a single text chunk.
 *
 * @param text The text content of the chunk
 * @param startCharacterIndex Starting character index in the original text
 * @param endCharacterIndex Ending character index (exclusive) in the original text
 * @param estimatedTokens Estimated token count for this chunk
 * @param chunkIndex Sequential index of this chunk
 */
data class TextChunk(
    val text: String,
    val startCharacterIndex: Int,
    val endCharacterIndex: Int,
    val estimatedTokens: Int,
    val chunkIndex: Int
)

/**
 * Heuristic token estimator. llama.cpp bindings in this project do not expose a
 * public tokenize() API, so we approximate token counts using the widely used
 * ~4 characters-per-token heuristic. Accurate enough for chunk-boundary sizing.
 */
object TokenEstimator {

    /** Default average characters per token for English text. */
    const val DEFAULT_CHARS_PER_TOKEN: Int = 4

    private val cachedCharsPerToken = DEFAULT_CHARS_PER_TOKEN

    /**
     * Estimates the number of tokens for [text].
     */
    fun estimate(text: String): Int {
        if (text.isEmpty()) return 0
        // A token roughly corresponds to 4 characters for English. Non-whitespace
        // density varies slightly; the heuristic is intentionally simple and robust.
        return (text.length / cachedCharsPerToken).coerceAtLeast(1)
    }

    /**
     * Estimates the number of tokens per N characters.
     */
    fun tokensForChars(characterCount: Int): Int =
        (characterCount / cachedCharsPerToken).coerceAtLeast(1)
}

/**
 * Splits text into overlapping token-estimated chunks.
 *
 * Because the underlying llama.cpp binding has no public tokenizer, chunk
 * boundaries are computed from a heuristic token estimate (~4 chars/token).
 * This keeps chunk sizes stable across platforms and independent of the LLM.
 */
class TokenChunker(
    private val config: ChunkingConfig = ChunkingConfig()
) {

    /** Maximum characters per chunk derived from the token budget. */
    private val maxChars: Int = config.maxTokens * TokenEstimator.DEFAULT_CHARS_PER_TOKEN

    /** Overlap in characters derived from the overlap token budget. */
    private val overlapChars: Int = config.overlapTokens * TokenEstimator.DEFAULT_CHARS_PER_TOKEN

    /** Minimum accepted soft-boundary advance in characters (a full word). */
    private val minChars: Int = TokenEstimator.DEFAULT_CHARS_PER_TOKEN

    /**
     * Splits [text] into overlapping chunks. Chunk boundaries are placed at
     * newlines or sentence/whitespace boundaries when possible to avoid cutting
     * in the middle of words, falling back to hard cuts when a single line
     * exceeds the budget.
     *
     * @return List of [TextChunk]
     */
    fun chunk(text: String): List<TextChunk> {
        if (text.isBlank()) return emptyList()

        val chunks = mutableListOf<TextChunk>()
        var start = 0
        var chunkIndex = 0

        while (start < text.length) {
            // Determine the hard end boundary for this chunk.
            val hardEnd = minOf(start + maxChars, text.length)

            // If the entire remaining text fits within the chunk budget, take it
            // all as a single chunk — no need to hunt for a soft boundary.
            val fitsCompletely = hardEnd >= text.length

            // Prefer a soft boundary (paragraph/newline/sentence) before hardEnd,
            // but only accept it when it gives a meaningful advance so we never
            // create tiny fragments mid-word.
            val soft = findSoftBoundary(text, start, hardEnd)
            val end = if (!fitsCompletely && soft != null && (soft - start) >= minChars) soft else hardEnd

            val slice = text.substring(start, end).trim()
            if (slice.isNotEmpty()) {
                chunks.add(
                    TextChunk(
                        text = slice,
                        startCharacterIndex = start,
                        endCharacterIndex = end,
                        estimatedTokens = TokenEstimator.estimate(slice),
                        chunkIndex = chunkIndex
                    )
                )
                chunkIndex++
            }

            if (end >= text.length) break

            // Advance past the chunk, rewind by an overlap that is at most half
            // the emitted chunk. Capping overlap guarantees start strictly
            // increases each iteration (no infinite loop) while still carrying
            // context across boundaries.
            val chunkLen = end - start
            val overlap = overlapChars.coerceAtMost(chunkLen / 2)
            start = end - overlap
            if (start >= text.length) break
        }

        return chunks
    }

    /**
     * Finds the best boundary index within (start, maxEnd). Prefers, in order:
     * 1. A blank line (paragraph break) -> start of next non-blank line.
     * 2. A newline.
     * 3. A sentence terminator followed by whitespace.
     * 4. A space (word boundary).
     * Returns null if no suitable boundary is found before maxEnd.
     */
    private fun findSoftBoundary(text: String, start: Int, maxEnd: Int): Int? {
        var i = start
        while (i < maxEnd) {
            // Paragraph break: two consecutive newlines.
            if (i + 1 < text.length && text[i] == '\n' && text[i + 1] == '\n') {
                return i + 2
            }
            i++
        }

        // Newline
        val newline = text.indexOf('\n', start).let { it.takeIf { b -> b in (start + 1) until maxEnd } }
        if (newline != null && newline <= maxEnd) return newline

        // Sentence boundary (.?! followed by space)
        var j = start
        while (j < maxEnd) {
            val c = text[j]
            if ((c == '.' || c == '?' || c == '!') && j + 1 < text.length && text[j + 1].isWhitespace()) {
                return j + 1
            }
            j++
        }

        // Word boundary (last space before maxEnd)
        val space = text.lastIndexOf(' ', maxEnd - 1).let { it.takeIf { b -> b > start } }
        if (space != null) return space + 1

        return null
    }

    /**
     * Splits text into chunks and returns only the text content.
     */
    fun chunkToText(text: String): List<String> = chunk(text).map { it.text }

    /**
     * Estimates the number of chunks for [text] without actually chunking.
     */
    fun estimateChunkCount(text: String): Int {
        val tokenCount = TokenEstimator.estimate(text)
        if (tokenCount == 0) return 0
        val effectiveChunkSize = config.maxTokens - config.overlapTokens
        return (tokenCount + effectiveChunkSize - 1) / effectiveChunkSize
    }
}

/**
 * Convenience function that chunks [text] with the default configuration and
 * returns only the chunk texts.
 */
fun chunkText(text: String): List<String> = TokenChunker().chunkToText(text)