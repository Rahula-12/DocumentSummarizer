package com.rag.core.retrieval

import com.rag.core.db.AppDatabase
import com.rag.core.db.ChunkRepository
import com.rag.core.db.Document_chunk
import com.rag.core.embedding.EmbeddingService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

actual class RetrievalService {

    actual suspend fun retrieve(
        query: String,
        embeddingService: EmbeddingService,
        db: AppDatabase,
        topK: Int,
        minScore: Double
    ): List<RetrievalResult> = withContext(Dispatchers.IO) {
        val chunkRepository = ChunkRepository(db)
        val allChunks = chunkRepository.observeChunksAll().first()

        val queryEmbedding = embeddingService.embed(query)
        if (queryEmbedding != null) {
            allChunks
                .filter { it.embedding != null }
                .mapNotNull { chunk ->
                    val emb = VectorSimilarity.byteArrayToFloatArray(chunk.embedding) ?: return@mapNotNull null
                    val score = VectorSimilarity.cosineSimilarity(queryEmbedding, emb)
                    RetrievalResult(chunk, score)
                }
                .filter { it.score >= minScore }
                .sortedByDescending { it.score }
                .take(topK)
        } else {
            allChunks.sortedBy { it.chunkIndex }.take(topK).map { RetrievalResult(it, 1.0) }
        }
    }

    actual suspend fun retrieveInDocument(
        query: String,
        documentId: String,
        embeddingService: EmbeddingService,
        db: AppDatabase,
        topK: Int,
        minScore: Double
    ): List<RetrievalResult> = withContext(Dispatchers.IO) {
        val chunkRepository = ChunkRepository(db)
        val docChunks = chunkRepository.observeChunks(documentId).first()

        val queryEmbedding = embeddingService.embed(query)
        if (queryEmbedding != null) {
            docChunks
                .filter { it.embedding != null }
                .mapNotNull { chunk ->
                    val emb = VectorSimilarity.byteArrayToFloatArray(chunk.embedding) ?: return@mapNotNull null
                    val score = VectorSimilarity.cosineSimilarity(queryEmbedding, emb)
                    RetrievalResult(chunk, score)
                }
                .filter { it.score >= minScore }
                .sortedByDescending { it.score }
                .take(topK)
        } else {
            docChunks.sortedBy { it.chunkIndex }.take(topK).map { RetrievalResult(it, 1.0) }
        }
    }
}

actual fun createRetrievalService(): RetrievalService = RetrievalService()