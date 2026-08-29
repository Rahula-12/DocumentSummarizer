package com.rag.core.retrieval

import com.rag.core.db.AppDatabase
import com.rag.core.db.Document_chunk
import com.rag.core.embedding.EmbeddingService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Result of a retrieval query.
 *
 * @param chunk The retrieved document chunk
 * @param score Cosine similarity score (0.0 to 1.0, higher = more similar)
 */
data class RetrievalResult(
    val chunk: Document_chunk,
    val score: Double
)

/**
 * Service for retrieving relevant chunks using vector similarity search.
 */
expect class RetrievalService {

    /**
     * Finds the top-K chunks most similar to the query.
     *
     * @param query User's query text
     * @param embeddingService Service to embed the query
     * @param db Database to read chunks from
     * @param topK Maximum number of results to return
     * @param minScore Minimum cosine similarity threshold (default 0.0)
     * @return List of RetrievalResult sorted by score descending
     */
    suspend fun retrieve(
        query: String,
        embeddingService: EmbeddingService,
        db: AppDatabase,
        topK: Int,
        minScore: Double
    ): List<RetrievalResult>

    /**
     * Retrieves relevant chunks for a specific document only.
     */
    suspend fun retrieveInDocument(
        query: String,
        documentId: String,
        embeddingService: EmbeddingService,
        db: AppDatabase,
        topK: Int,
        minScore: Double
    ): List<RetrievalResult>
}

/**
 * Creates a [RetrievalService] instance.
 */
expect fun createRetrievalService(): RetrievalService


/**
 * Utility for cosine similarity between two FloatArrays.
 */
object VectorSimilarity {

    /**
     * Computes cosine similarity between two vectors.
     * Returns 0.0 if either vector is empty or has zero magnitude.
     */
    fun cosineSimilarity(a: FloatArray, b: FloatArray): Double {
        if (a.size != b.size || a.isEmpty()) return 0.0

        var dot = 0.0
        var normA = 0.0
        var normB = 0.0
        for (i in 0 until a.size) {
            val ai = a[i].toDouble()
            val bi = b[i].toDouble()
            dot += ai * bi
            normA += ai * ai
            normB += bi * bi
        }
        val denom = Math.sqrt(normA) * Math.sqrt(normB)
        return if (denom == 0.0) 0.0 else dot / denom
    }

    /**
     * Converts SQLDelight ByteArray BLOB back to FloatArray.
     */
    fun byteArrayToFloatArray(bytes: ByteArray?): FloatArray? {
        return bytes?.let { byteArray ->
            val buffer = ByteBuffer.wrap(byteArray).order(ByteOrder.LITTLE_ENDIAN)
            val floats = FloatArray(buffer.remaining() / 4)
            for (i in 0 until floats.size) {
                floats[i] = buffer.getFloat()
            }
            floats
        }
    }
}