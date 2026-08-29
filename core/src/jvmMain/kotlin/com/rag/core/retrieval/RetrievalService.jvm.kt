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
        val queryEmbedding = embeddingService.embed(query) ?: return@withContext emptyList()

        val chunkRepository = ChunkRepository(db)
        val chunksWithEmbeddings = chunkRepository.observeChunksAll()
            .first()
            .filter { it.embedding != null }
            .map { chunk ->
                val embedding = VectorSimilarity.byteArrayToFloatArray(chunk.embedding)
                chunk to embedding
            }
            .filter { (_, emb) -> emb != null }
            .map { (chunk, emb) -> chunk to emb!! }

        chunksWithEmbeddings
            .map { (chunk, emb) ->
                val score = VectorSimilarity.cosineSimilarity(queryEmbedding, emb)
                RetrievalResult(chunk, score)
            }
            .filter { it.score >= minScore }
            .sortedByDescending { it.score }
            .take(topK)
    }

    actual suspend fun retrieveInDocument(
        query: String,
        documentId: String,
        embeddingService: EmbeddingService,
        db: AppDatabase,
        topK: Int,
        minScore: Double
    ): List<RetrievalResult> = withContext(Dispatchers.IO) {
        val queryEmbedding = embeddingService.embed(query) ?: return@withContext emptyList()

        val chunkRepository = ChunkRepository(db)
        val chunksWithEmbeddings = chunkRepository.observeChunks(documentId)
            .first()
            .filter { it.embedding != null }
            .map { chunk ->
                val embedding = VectorSimilarity.byteArrayToFloatArray(chunk.embedding)
                chunk to embedding
            }
            .filter { (_, emb) -> emb != null }
            .map { (chunk, emb) -> chunk to emb!! }

        chunksWithEmbeddings
            .map { (chunk, emb) ->
                val score = VectorSimilarity.cosineSimilarity(queryEmbedding, emb)
                RetrievalResult(chunk, score)
            }
            .filter { it.score >= minScore }
            .sortedByDescending { it.score }
            .take(topK)
    }
}

actual fun createRetrievalService(): RetrievalService = RetrievalService()