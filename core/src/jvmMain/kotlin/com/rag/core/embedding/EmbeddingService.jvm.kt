package com.rag.core.embedding

import com.llamatik.library.platform.LlamaBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

actual class EmbeddingService {

    private var initialized = false

    actual suspend fun init(modelPath: String): Boolean = withContext(Dispatchers.IO) {
        println("EmbeddingService: init — path=$modelPath")
        val result = LlamaBridge.initEmbedModel(modelPath)
        initialized = result
        if (result) {
            // Tell GenerationService that it must shutdown+reinit before next generation.
            com.rag.core.generation.GenerationService.embedModeActive = true
        }
        println("EmbeddingService: init result=$result (LlamaBridge now in embed mode, embedModeActive=true)")
        result
    }

    actual suspend fun embed(text: String): FloatArray? = withContext(Dispatchers.Default) {
        if (!initialized) {
            println("EmbeddingService: embed skipped — not initialized")
            return@withContext null
        }
        if (!com.rag.core.generation.GenerationService.embedModeActive) {
            // LlamaBridge is currently in generate mode; avoid JNI call & model reload thrashing.
            println("EmbeddingService: embed skipped — LlamaBridge is in generate mode")
            return@withContext null
        }
        if (text.isBlank()) {
            println("EmbeddingService: embed skipped — blank text")
            return@withContext null
        }
        // Do NOT set embedModeActive here — it was already set when initEmbedModel() was called.
        // Setting it unconditionally here causes GenerationService to do a full model reload
        // on every query, even when LlamaBridge is already in generate mode and this embed()
        // call will just return null (wrong mode). The flag is only meaningful when we
        // actually switched the bridge into embed mode via initEmbedModel().
        try {
            val result = LlamaBridge.embed(text)
            if (result != null) {
                println("EmbeddingService: embed OK — dims=${result.size} preview='${text.take(40).replace('\n', ' ')}…'")
            } else {
                println("EmbeddingService: embed returned null for text='${text.take(40).replace('\n', ' ')}…'")
            }
            result
        } catch (e: Exception) {
            println("EmbeddingService: embed EXCEPTION — ${e::class.simpleName}: ${e.message}")
            e.printStackTrace()
            null
        }
    }

    actual suspend fun embedBatch(texts: List<String>): List<FloatArray?> = withContext(Dispatchers.Default) {
        println("EmbeddingService: embedBatch — ${texts.size} texts")
        val results = texts.mapIndexed { i, t ->
            val emb = embed(t)
            if (i % 10 == 0) println("EmbeddingService: embedBatch progress ${i + 1}/${texts.size}")
            emb
        }
        val ok = results.count { it != null }
        println("EmbeddingService: embedBatch complete — $ok/${texts.size} succeeded")
        results
    }

    actual suspend fun shutdown() = withContext(Dispatchers.IO) {
        if (initialized) {
            println("EmbeddingService: shutdown")
            LlamaBridge.shutdown()
            initialized = false
        }
    }
}

actual fun createEmbeddingService(): EmbeddingService = EmbeddingService()