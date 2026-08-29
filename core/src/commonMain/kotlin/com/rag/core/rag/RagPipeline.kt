package com.rag.core.rag

import com.rag.core.db.AppDatabase
import com.rag.core.db.Document
import com.rag.core.embedding.EmbeddingService
import com.rag.core.embedding.createEmbeddingService
import com.rag.core.extraction.ExtractionResult
import com.rag.core.extraction.TextExtractor
import com.rag.core.extraction.createTextExtractor
import com.rag.core.generation.GenerationService
import com.rag.core.generation.RagPromptTemplate
import com.rag.core.generation.createGenerationService
import com.rag.core.ingestion.IngestionPipeline
import com.rag.core.retrieval.RetrievalResult
import com.rag.core.retrieval.RetrievalService
import com.rag.core.retrieval.createRetrievalService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * End-to-end RAG pipeline combining ingestion, retrieval, and generation.
 */
class RagPipeline(
    private val db: AppDatabase,
    private val textExtractor: TextExtractor = createTextExtractor(),
    private val ingestionPipeline: IngestionPipeline,
    private val retrievalService: RetrievalService = createRetrievalService(),
    private val embeddingService: EmbeddingService = createEmbeddingService(),
    private val generationService: GenerationService = createGenerationService()
) {

    /**
     * Ingests a document and makes it available for querying.
     */
    suspend fun ingestDocument(
        doc: Document,
        uri: String,
        mimeType: String,
        context: com.rag.core.extraction.platform.Context? = null
    ): Int = ingestionPipeline.ingestFromUri(doc, uri, mimeType, context)

    /**
     * Queries the RAG system: retrieves relevant chunks and generates an answer.
     *
     * @param query User's question
     * @param topK Number of chunks to retrieve
     * @param minScore Minimum similarity threshold
     * @param temperature Generation temperature
     * @param maxTokens Maximum tokens to generate
     * @return Generated answer, or null if generation failed
     */
    suspend fun query(
        query: String,
        topK: Int = 5,
        minScore: Double = 0.3,
        temperature: Double = 0.5,
        maxTokens: Int = 2048
    ): String? = withContext(Dispatchers.IO) {
        // 1. Retrieve relevant chunks
        val results = retrievalService.retrieve(
            query = query,
            embeddingService = embeddingService,
            db = db,
            topK = topK,
            minScore = minScore
        )

        // 2. Build prompt
        val prompt = RagPromptTemplate.buildPrompt(results, query)

        // 3. Initialize generation model if needed
        val modelPath = embeddingService.toString() // placeholder - actually need settings
        // We get model path from settings in generation service init

        // 4. Generate answer
        return@withContext generationService.generate(prompt, temperature, maxTokens)
    }

    /**
     * Queries within a specific document only.
     */
    suspend fun queryDocument(
        query: String,
        documentId: String,
        topK: Int = 5,
        minScore: Double = 0.3,
        temperature: Double = 0.5,
        maxTokens: Int = 2048
    ): String? = withContext(Dispatchers.IO) {
        val results = retrievalService.retrieveInDocument(
            query = query,
            documentId = documentId,
            embeddingService = embeddingService,
            db = db,
            topK = topK,
            minScore = minScore
        )
        val prompt = RagPromptTemplate.buildPrompt(results, query)
        generationService.generate(prompt, temperature, maxTokens)
    }

    /**
     * Streaming query - emits tokens as they are generated.
     * Retrieves context first, then streams the generation.
     */
    suspend fun queryStream(
        query: String,
        topK: Int = 5,
        minScore: Double = 0.3,
        temperature: Double = 0.5,
        maxTokens: Int = 2048
    ): Flow<String> {
        // First retrieve (suspend), then stream generation
        val results = retrievalService.retrieve(
            query = query,
            embeddingService = embeddingService,
            db = db,
            topK = topK,
            minScore = minScore
        )
        val prompt = RagPromptTemplate.buildPrompt(results, query)
        return generationService.generateStream(prompt, temperature, maxTokens)
    }

    /**
     * Initializes both embedding and generation models from settings.
     * Should be called on app startup or when model changes.
     */
    suspend fun initializeModels(modelPath: String): Boolean = withContext(Dispatchers.IO) {
        val embInit = embeddingService.init(modelPath)
        val genInit = generationService.init(modelPath)
        embInit && genInit
    }

    /**
     * Shuts down both embedding and generation models.
     */
    suspend fun shutdown() = withContext(Dispatchers.IO) {
        embeddingService.shutdown()
        generationService.shutdown()
    }
}

/**
 * Result of a RAG query.
 */
data class RagQueryResult(
    val query: String,
    val answer: String?,
    val sources: List<RetrievalResult>,
    val error: String? = null
) {
    val success: Boolean get() = answer != null && error == null
}