package com.rag.core.generation

import com.rag.llmengine.LlmEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.transformWhile
import kotlinx.coroutines.withContext

actual class GenerationService {

    companion object {
        // Kept for API compatibility with EmbeddingService.android.kt.
        @Volatile var embedModeActive: Boolean = false
    }

    actual suspend fun init(modelPath: String): Boolean {
        println("GenerationService [llama.cpp]: init — $modelPath")
        val ok = LlmEngine.loadModel(modelPath)
        println("GenerationService [llama.cpp]: init result=$ok")
        return ok
    }

    actual suspend fun generate(
        prompt: String,
        temperature: Double,
        maxTokens: Int
    ): String? = withContext(Dispatchers.IO) {
        println("GenerationService [llama.cpp]: generate — promptLen=${prompt.length}")
        if (!LlmEngine.modelLoaded) {
            println("GenerationService [llama.cpp]: generate SKIPPED — model not loaded")
            return@withContext null
        }
        if (prompt.isBlank()) return@withContext null

        val sb = StringBuilder()
        LlmEngine.generateStream(
            prompt      = prompt,
            temperature = temperature.toFloat(),
            maxTokens   = maxTokens.coerceAtMost(512),
            topP        = 0.9f,
            topK        = 40,
        ).filterThinkBlocks()
         .collect { token -> sb.append(token) }

        val result = sb.toString().trim()
        println("GenerationService [llama.cpp]: generate done — ${result.length} chars")
        result.ifBlank { null }
    }

    actual fun generateStream(
        prompt: String,
        temperature: Double,
        maxTokens: Int
    ): Flow<String> {
        println("GenerationService [llama.cpp]: generateStream START — promptLen=${prompt.length}")
        return LlmEngine.generateStream(
            prompt      = prompt,
            temperature = temperature.toFloat(),
            maxTokens   = maxTokens.coerceAtMost(512),
            topP        = 0.9f,
            topK        = 40,
        ).filterThinkBlocks()
         .onEach { }
         .onCompletion { println("GenerationService [llama.cpp]: generateStream COMPLETE") }
    }

    actual suspend fun shutdown() = withContext(Dispatchers.IO) {
        println("GenerationService [llama.cpp]: shutdown")
        LlmEngine.unloadModel()
    }
}

actual fun createGenerationService(): GenerationService = GenerationService()

// ── Think-block filter ────────────────────────────────────────────────────────
// Strips <|channel|>thought … </thought> reasoning blocks from the token stream.

private val thinkOpenTags  = listOf("<|channel|>thought", "<think>", "<thinking>", "<thought>")
private val thinkCloseTags = listOf("</thought>", "</think>", "</thinking>")
private const val TAG_WINDOW = 32

private fun Flow<String>.filterThinkBlocks(): Flow<String> {
    var insideThink = false
    val buf = StringBuilder()
    return transformWhile { token ->
        buf.append(token)
        if (buf.length > TAG_WINDOW * 2) buf.delete(0, buf.length - TAG_WINDOW)
        val window = buf.toString()

        if (!insideThink && thinkOpenTags.any { window.contains(it) }) {
            insideThink = true
        } else if (insideThink && thinkCloseTags.any { window.contains(it) }) {
            insideThink = false
        } else if (!insideThink) {
            emit(token)
        }
        true
    }
}
