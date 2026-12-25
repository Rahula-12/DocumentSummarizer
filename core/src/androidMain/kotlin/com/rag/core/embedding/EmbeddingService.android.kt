package com.rag.core.embedding

import com.rag.llmengine.EmbeddingEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

actual class EmbeddingService {

    actual suspend fun init(modelPath: String): Boolean {
        println("EmbeddingService [llama.cpp]: init — $modelPath")
        val ok = EmbeddingEngine.loadModel(modelPath)
        println("EmbeddingService [llama.cpp]: init result=$ok")
        return ok
    }

    actual suspend fun embed(text: String): FloatArray? = withContext(Dispatchers.IO) {
        if (text.isBlank()) return@withContext null
        EmbeddingEngine.embed(text)
    }

    actual suspend fun embedBatch(texts: List<String>): List<FloatArray?> = withContext(Dispatchers.IO) {
        texts.map { EmbeddingEngine.embed(it) }
    }

    actual suspend fun shutdown() = withContext(Dispatchers.IO) {
        println("EmbeddingService [llama.cpp]: shutdown")
        EmbeddingEngine.unloadModel()
    }
}

actual fun createEmbeddingService(): EmbeddingService = EmbeddingService()
