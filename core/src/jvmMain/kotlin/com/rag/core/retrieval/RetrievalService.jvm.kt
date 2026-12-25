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
        println("RetrievalService: retrieve — query='${query.take(80)}' topK=$topK minScore=$minScore")
        val chunkRepository = ChunkRepository(db)
        val allChunks = withContext(Dispatchers.IO) { chunkRepository.observeChunksAll().first() }
        println("RetrievalService: retrieve — total chunks in DB=${allChunks.size}")

        val queryEmbedding = embeddingService.embed(query)
        println("RetrievalService: retrieve — queryEmbedding=${if (queryEmbedding != null) "OK dims=${queryEmbedding.size}" else "null (using BM25 lexical fallback)"}")

        withContext(Dispatchers.Default) {
            if (queryEmbedding != null) {
                val chunksWithEmb = allChunks.count { it.embedding != null }
                println("RetrievalService: retrieve — chunks with stored embeddings=$chunksWithEmb/${allChunks.size}")
                val results = allChunks
                    .filter { it.embedding != null }
                    .mapNotNull { chunk ->
                        val emb = VectorSimilarity.byteArrayToFloatArray(chunk.embedding) ?: return@mapNotNull null
                        val score = VectorSimilarity.cosineSimilarity(queryEmbedding, emb)
                        RetrievalResult(chunk, score)
                    }
                    .filter { it.score >= minScore }
                    .sortedByDescending { it.score }
                    .take(topK)
                println("RetrievalService: retrieve — vector search returned ${results.size} results (minScore=$minScore)")
                results.forEachIndexed { i, r -> println("RetrievalService:   result[$i] score=${"%.4f".format(r.score)} chunkIdx=${r.chunk.chunkIndex} preview='${r.chunk.text.take(60).replace('\n', ' ')}…'") }
                results
            } else {
                val results = rankWithBm25(query, allChunks, topK)
                println("RetrievalService: retrieve — BM25 fallback returned ${results.size} chunks")
                results
            }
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
        println("RetrievalService: retrieveInDocument — docId=$documentId query='${query.take(80)}' topK=$topK minScore=$minScore")
        val chunkRepository = ChunkRepository(db)
        val docChunks = chunkRepository.observeChunks(documentId).first()
        println("RetrievalService: retrieveInDocument — chunks for doc=${docChunks.size}")

        val queryEmbedding = embeddingService.embed(query)
        println("RetrievalService: retrieveInDocument — queryEmbedding=${if (queryEmbedding != null) "OK dims=${queryEmbedding.size}" else "null (using BM25 lexical fallback)"}")

        withContext(Dispatchers.Default) {
            if (queryEmbedding != null) {
                val chunksWithEmb = docChunks.count { it.embedding != null }
                println("RetrievalService: retrieveInDocument — chunks with stored embeddings=$chunksWithEmb/${docChunks.size}")
                val results = docChunks
                    .filter { it.embedding != null }
                    .mapNotNull { chunk ->
                        val emb = VectorSimilarity.byteArrayToFloatArray(chunk.embedding) ?: return@mapNotNull null
                        val score = VectorSimilarity.cosineSimilarity(queryEmbedding, emb)
                        RetrievalResult(chunk, score)
                    }
                    .filter { it.score >= minScore }
                    .sortedByDescending { it.score }
                    .take(topK)
                println("RetrievalService: retrieveInDocument — vector search returned ${results.size} results (minScore=$minScore)")
                results.forEachIndexed { i, r -> println("RetrievalService:   result[$i] score=${"%.4f".format(r.score)} chunkIdx=${r.chunk.chunkIndex} preview='${r.chunk.text.take(60).replace('\n', ' ')}…'") }
                results
            } else {
                val results = rankWithBm25(query, docChunks, topK)
                println("RetrievalService: retrieveInDocument — BM25 fallback returned ${results.size} chunks")
                results
            }
        }
    }

    /**
     * Fast in-memory BM25 lexical ranking used when vector embeddings are unavailable
     * or when LlamaBridge is in generate mode (avoiding a full model reload).
     */
    private fun rankWithBm25(
        query: String,
        chunks: List<Document_chunk>,
        topK: Int,
        k1: Double = 1.5,
        b: Double = 0.75
    ): List<RetrievalResult> {
        if (chunks.isEmpty()) return emptyList()
        val queryTerms = tokenize(query)
        if (queryTerms.isEmpty()) {
            return chunks.sortedBy { it.chunkIndex }.take(topK).map { RetrievalResult(it, 1.0) }
        }

        val docTokens = chunks.map { tokenize(it.text) }
        val avgDocLen = docTokens.sumOf { it.size }.toDouble() / chunks.size
        val n = chunks.size.toDouble()

        val docFreq = mutableMapOf<String, Int>()
        for (tokens in docTokens) {
            for (term in tokens.toSet()) {
                docFreq[term] = (docFreq[term] ?: 0) + 1
            }
        }

        val scored = chunks.mapIndexed { idx, chunk ->
            val tokens = docTokens[idx]
            val docLen = tokens.size.toDouble()
            val tfMap = tokens.groupingBy { it }.eachCount()
            var score = 0.0
            for (term in queryTerms) {
                val tf = tfMap[term]?.toDouble() ?: 0.0
                if (tf <= 0.0) continue
                val df = docFreq[term]?.toDouble() ?: 0.0
                val idf = kotlin.math.ln((n - df + 0.5) / (df + 0.5) + 1.0)
                val denom = tf + k1 * (1.0 - b + b * (docLen / avgDocLen.coerceAtLeast(1.0)))
                score += idf * (tf * (k1 + 1.0)) / denom
            }
            RetrievalResult(chunk, score)
        }

        val nonZero = scored.filter { it.score > 0.0 }.sortedByDescending { it.score }.take(topK)
        return nonZero.ifEmpty {
            chunks.sortedBy { it.chunkIndex }.take(topK).map { RetrievalResult(it, 1.0) }
        }
    }

    private fun tokenize(text: String): List<String> =
        text.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 2 }
}

actual fun createRetrievalService(): RetrievalService = RetrievalService()