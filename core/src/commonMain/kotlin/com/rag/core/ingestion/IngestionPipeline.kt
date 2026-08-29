package com.rag.core.ingestion

import com.rag.core.db.AppDatabase
import com.rag.core.db.ChunkRepository
import com.rag.core.db.Document
import com.rag.core.db.DocumentRepository
import com.rag.core.db.Document_chunk
import com.rag.core.db.SettingsRepository
import com.rag.core.embedding.EmbeddingService
import com.rag.core.embedding.createEmbeddingService
import com.rag.core.extraction.ExtractionResult
import com.rag.core.extraction.TextExtractor
import com.rag.core.extraction.createTextExtractor
import com.rag.core.tokenizer.ChunkingConfig
import com.rag.core.tokenizer.TextChunk
import com.rag.core.tokenizer.TokenChunker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID

/**
 * High-level ingestion pipeline:
 * Document → Text Extraction → Chunking → Embedding → Persistence
 */
class IngestionPipeline(
    private val db: AppDatabase,
    private val textExtractor: TextExtractor = createTextExtractor(),
    private val chunker: TokenChunker = TokenChunker(),
    private val embeddingService: EmbeddingService = createEmbeddingService(),
    private val config: ChunkingConfig = ChunkingConfig(),
    private val docRepository: DocumentRepository = DocumentRepository(db),
    private val chunkRepository: ChunkRepository = ChunkRepository(db),
    private val settingsRepository: SettingsRepository = SettingsRepository(db)
) {

    /**
     * Converts FloatArray to ByteArray for SQLDelight primitive adapter storage.
     */
    private fun floatArrayToByteArray(floats: FloatArray): ByteArray {
        val buffer = ByteBuffer.allocate(floats.size * 4).order(ByteOrder.LITTLE_ENDIAN)
        floats.forEach { buffer.putFloat(it) }
        return buffer.array()
    }

    /**
     * Ingests a document from its extracted text.
     * Chunks the text, generates embeddings, and stores everything.
     *
     * @param doc Document metadata (id, name, path, type, etc.)
     * @param extractionResult Extracted text and metadata
     * @return Number of chunks created and stored
     */
    suspend fun ingestDocument(
        doc: Document,
        extractionResult: ExtractionResult
    ): Int = withContext(Dispatchers.IO) {
        val text = extractionResult.text
        if (text.isBlank()) return@withContext 0

        // 1. Chunk the text
        val textChunks = chunker.chunk(text)
        if (textChunks.isEmpty()) return@withContext 0

        // 2. Initialize embedding model from settings
        val modelPath = settingsRepository.getModelPath()
            .first() ?: return@withContext 0

        val initialized = embeddingService.init(modelPath)
        if (!initialized) return@withContext 0

        // 3. Generate embeddings for each chunk
        val chunkTexts = textChunks.map { it.text }
        val embeddings = embeddingService.embedBatch(chunkTexts)

        // 4. Build Document_chunk records
        val now = System.currentTimeMillis()
        val docChunks = textChunks.mapIndexed { index, tc ->
            val embeddingBytes = embeddings[index]?.let { floatArrayToByteArray(it) }
            Document_chunk(
                id = UUID.randomUUID().toString(),
                documentId = doc.id,
                chunkIndex = index.toLong(),
                text = tc.text,
                embedding = embeddingBytes,
                startCharIdx = tc.startCharacterIndex.toLong(),
                endCharIdx = tc.endCharacterIndex.toLong(),
                estimatedTokens = tc.estimatedTokens.toLong(),
                createdAt = now
            )
        }

        // 5. Persist chunks
        chunkRepository.addChunks(docChunks)

        docChunks.size
    }

    /**
     * Full ingestion from a platform-specific URI/path.
     * Extracts text, then calls [ingestDocument].
     *
     * @param doc Document metadata
     * @param uri Platform-specific URI (content:// on Android, file:// on Desktop)
     * @param mimeType MIME type of the document
     * @param context Platform-specific context (required on Android)
     * @return Number of chunks created
     */
    suspend fun ingestFromUri(
        doc: Document,
        uri: String,
        mimeType: String,
        context: com.rag.core.extraction.platform.Context? = null
    ): Int {
        val extractionResult = textExtractor.extractText(uri, mimeType, context)
        return ingestDocument(doc, extractionResult)
    }

    /**
     * Re-ingests an existing document (re-chunks and re-embeds).
     * Useful after model change or config change.
     */
    suspend fun reingestDocument(
        doc: Document,
        mimeType: String,
        context: com.rag.core.extraction.platform.Context? = null
    ): Int {
        val extractionResult = textExtractor.extractText(doc.path, mimeType, context)
        chunkRepository.deleteChunksForDocument(doc.id)
        return ingestDocument(doc, extractionResult)
    }

    /**
     * Clears all chunks for a document.
     */
    suspend fun clearDocumentChunks(doc: Document) = chunkRepository.deleteChunksForDocument(doc.id)
}

/**
 * Result of the ingestion pipeline.
 */
data class IngestionResult(
    val documentId: String,
    val chunksCreated: Int,
    val chunksWithEmbeddings: Int,
    val error: String? = null
) {
    val success: Boolean get() = error == null
}