package com.rag.core.embedding

import com.llamatik.library.platform.LlamaBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

actual class EmbeddingService {

    private var initialized = false

    actual suspend fun init(modelPath: String): Boolean = withContext(Dispatchers.IO) {
        initialized = LlamaBridge.initEmbedModel(modelPath)
        initialized
    }

    actual suspend fun embed(text: String): FloatArray? = withContext(Dispatchers.IO) {
        if (!initialized || text.isBlank()) return@withContext null
        try {
            LlamaBridge.embed(text)
        } catch (e: Exception) {
            null
        }
    }

    actual suspend fun embedBatch(texts: List<String>): List<FloatArray?> = withContext(Dispatchers.IO) {
        texts.map { embed(it) }
    }

    actual suspend fun shutdown() = withContext(Dispatchers.IO) {
        if (initialized) {
            LlamaBridge.shutdown()
            initialized = false
        }
    }
}

actual fun createEmbeddingService(): EmbeddingService = EmbeddingService()