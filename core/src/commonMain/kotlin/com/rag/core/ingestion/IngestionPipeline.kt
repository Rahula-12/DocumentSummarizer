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
        println("═══ INGESTION START ═══ doc=${doc.name} id=${doc.id} type=${doc.type} size=${doc.sizeBytes}B")

        // 1. Check extracted text
        val text = extractionResult.text
        println("IngestionPipeline [1/6] Text extraction — length=${text.length} chars, pageCount=${extractionResult.pageCount}")
        if (text.isBlank()) {
            println("IngestionPipeline [1/6] ERROR: Extracted text is blank — aborting ingestion")
            return@withContext 0
        }

        // 2. Persist document metadata
        println("IngestionPipeline [2/6] Persisting document metadata...")
        docRepository.addDocument(doc)
        println("IngestionPipeline [2/6] Document metadata saved")

        // 3. Chunk the text
        println("IngestionPipeline [3/6] Chunking text (maxTokens=${config.maxTokens}, overlap=${config.overlapTokens})...")
        val textChunks = chunker.chunk(text)
        println("IngestionPipeline [3/6] Chunking complete — ${textChunks.size} chunks produced")
        if (textChunks.isEmpty()) {
            println("IngestionPipeline [3/6] ERROR: No chunks generated — aborting ingestion")
            return@withContext 0
        }
        textChunks.take(3).forEachIndexed { i, c ->
            println("IngestionPipeline [3/6]   chunk[$i] tokens≈${c.estimatedTokens} chars=${c.text.length} preview='${c.text.take(60).replace('\n', ' ')}…'")
        }
        if (textChunks.size > 3) println("IngestionPipeline [3/6]   … and ${textChunks.size - 3} more chunks")

        // 4. Generate embeddings using the dedicated embedding model if one is configured.
        // IMPORTANT: Never use the generation model path here — LlamaBridge is a singleton
        // and mixing initEmbedModel + initGenerateModel causes a native SIGSEGV.
        println("IngestionPipeline [4/6] Reading embedding model path from settings...")
        val embeddingPath = settingsRepository.getEmbeddingModelPath().first()
        println("IngestionPipeline [4/6] Embedding model path: ${embeddingPath ?: "<not set>"}")

        val embeddings: List<FloatArray?> = if (!embeddingPath.isNullOrBlank()) {
            println("IngestionPipeline [4/6] Initializing embedding model...")
            val initialized = embeddingService.init(embeddingPath)
            println("IngestionPipeline [4/6] Embedding model init result: $initialized")
            if (initialized) {
                println("IngestionPipeline [4/6] Generating embeddings for ${textChunks.size} chunks...")
                val embs = embeddingService.embedBatch(textChunks.map { it.text })
                val withEmbedding = embs.count { it != null }
                println("IngestionPipeline [4/6] Embedding complete — $withEmbedding/${textChunks.size} chunks have embeddings")
                embs
            } else {
                println("IngestionPipeline [4/6] WARNING: Embedding model failed to initialise — storing chunks without embeddings")
                textChunks.map { null }
            }
        } else {
            println("IngestionPipeline [4/6] No embedding model configured — storing chunks without embeddings")
            textChunks.map { null }
        }

        // 5. Build Document_chunk records
        println("IngestionPipeline [5/6] Building Document_chunk records...")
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
        val withEmbedCount = docChunks.count { it.embedding != null }
        println("IngestionPipeline [5/6] ${docChunks.size} records built ($withEmbedCount with embeddings, ${docChunks.size - withEmbedCount} without)")

        // 6. Persist chunks
        println("IngestionPipeline [6/6] Persisting chunks to DB...")
        chunkRepository.addChunks(docChunks)
        println("IngestionPipeline [6/6] Chunks persisted successfully")

        println("═══ INGESTION COMPLETE ═══ doc=${doc.name} totalChunks=${docChunks.size}")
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
        println("IngestionPipeline: ingestFromUri — uri=$uri mimeType=$mimeType")
        val extractionResult = textExtractor.extractText(uri, mimeType, context)
        println("IngestionPipeline: Text extraction done — text=${extractionResult.text.length} chars pageCount=${extractionResult.pageCount}")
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