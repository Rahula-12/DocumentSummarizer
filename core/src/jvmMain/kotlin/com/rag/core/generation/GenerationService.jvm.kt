package com.rag.core.generation

import com.llamatik.library.platform.GenStream
import com.llamatik.library.platform.LlamaBridge
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

actual class GenerationService {

    private var initialized = false
    private var modelPath: String? = null
    private val optimalThreads: Int = Runtime.getRuntime().availableProcessors().coerceIn(2, 8)

    companion object {
        /**
         * Shared flag across all GenerationService + EmbeddingService instances.
         * Set to true by EmbeddingService whenever initEmbedModel is called.
         * Cleared by GenerationService after it calls shutdown + initGenerateModel.
         */
        @Volatile var embedModeActive: Boolean = false
    }

    actual suspend fun init(modelPath: String): Boolean = withContext(Dispatchers.IO) {
        println("GenerationService: init — path=$modelPath")

        // Resolve platform-specific path (e.g. content:// URIs on Android, symlinks on Desktop)
        val resolvedPath = LlamaBridge.getModelPath(modelPath)
        println("GenerationService: resolved path=$resolvedPath")

        // Set params once at load time — Desktop-tuned defaults with full GPU offload
        applyGenerateParams()

        val result = LlamaBridge.initGenerateModel(resolvedPath)
        initialized = result
        if (result) {
            this@GenerationService.modelPath = resolvedPath
            embedModeActive = false
        }
        println("GenerationService: init result=$result")
        result
    }

    /**
     * Re-asserts generate mode on LlamaBridge if EmbeddingService switched it to embed mode.
     * Full shutdown+reinit required — calling initGenerateModel directly after initEmbedModel
     * leaves the native KV-cache context broken, producing only EOS tokens.
     */
    private suspend fun ensureGenerateMode(): Boolean {
        val path = modelPath ?: run {
            println("GenerationService: ensureGenerateMode — no model path stored")
            return false
        }
        if (!embedModeActive) {
            println("GenerationService: ensureGenerateMode — already in generate mode, skipping reload")
            return true
        }
        return withContext(Dispatchers.IO) {
            println("GenerationService: ensureGenerateMode — embed mode was active, shutting down bridge")
            LlamaBridge.shutdown()
            embedModeActive = false
            applyGenerateParams()
            println("GenerationService: ensureGenerateMode — re-initialising in generate mode path=$path")
            val result = LlamaBridge.initGenerateModel(path)
            println("GenerationService: ensureGenerateMode result=$result")
            result
        }
    }

    private fun applyGenerateParams() {
        LlamaBridge.updateGenerateParams(
            temperature    = 0.7f,
            maxTokens      = 1024,
            topP           = 0.95f,
            topK           = 40,
            repeatPenalty  = 1.1f,
            contextLength  = 4096,
            numThreads     = optimalThreads,
            useMmap        = true,
            flashAttention = true,
            batchSize      = 512,
            gpuLayers      = 99,
        )
    }

    actual suspend fun generate(
        prompt: String,
        temperature: Double,
        maxTokens: Int
    ): String? = withContext(Dispatchers.Default) {
        println("GenerationService: generate — initialized=$initialized promptLen=${prompt.length} temp=$temperature maxTokens=$maxTokens")
        if (!initialized) { println("GenerationService: generate SKIPPED — not initialized"); return@withContext null }
        if (prompt.isBlank()) { println("GenerationService: generate SKIPPED — blank prompt"); return@withContext null }
        if (!ensureGenerateMode()) { println("GenerationService: generate SKIPPED — could not assert generate mode"); return@withContext null }

        try {
            val result = StringBuilder()
            val sanitizer = IncrementalSanitizer()
            var tokenCount = 0
            val deferred = CompletableDeferred<String>()

            val genStream = object : GenStream {
                override fun onDelta(token: String) {
                    val clean = sanitizer.accept(token)
                    if (clean.isNotEmpty()) {
                        tokenCount++
                        result.append(clean)
                    }
                }
                override fun onComplete() {
                    println("GenerationService: generate (stream) COMPLETE — tokens=$tokenCount")
                    deferred.complete(result.toString().trim())
                }
                override fun onError(error: String) {
                    println("GenerationService: generate (stream) ERROR — $error")
                    deferred.complete(result.toString().trim())
                }
            }

            // Use chat template if available, otherwise fall back to raw prompt.
            // Pass as a single "user" message — the system instruction is embedded in the
            // prompt string by RagPromptTemplate.buildPrompt(). applyChatTemplate applies
            // the model's own tokenization format from its GGUF metadata.
            val pairs = listOf("user" to prompt)
            val templated = LlamaBridge.applyChatTemplate(pairs, addAssistantPrefix = true)
            if (templated != null) {
                println("GenerationService: generate — using applyChatTemplate (templateLen=${templated.length})")
                LlamaBridge.generateStream(templated, genStream)
            } else {
                println("GenerationService: generate — chat template unavailable, using raw prompt")
                LlamaBridge.generateStream(prompt, genStream)
            }

            val text = deferred.await()
            println("GenerationService: generate complete — responseLen=${text.length}")
            text.ifBlank { null }
        } catch (e: Exception) {
            println("GenerationService: generate EXCEPTION — ${e::class.simpleName}: ${e.message}")
            e.printStackTrace()
            null
        }
    }

    actual fun generateStream(
        prompt: String,
        temperature: Double,
        maxTokens: Int
    ): Flow<String> = callbackFlow {
        println("GenerationService: generateStream START — initialized=$initialized promptLen=${prompt.length} temp=$temperature maxTokens=$maxTokens")
        if (!initialized) {
            println("GenerationService: generateStream SKIPPED — not initialized")
            close(); return@callbackFlow
        }
        if (prompt.isBlank()) {
            println("GenerationService: generateStream SKIPPED — blank prompt")
            close(); return@callbackFlow
        }

        val ready = withContext(Dispatchers.Default) { ensureGenerateMode() }
        if (!ready) {
            println("GenerationService: generateStream SKIPPED — could not assert generate mode")
            close(Exception("Generation model not available"))
            return@callbackFlow
        }

        val sanitizer = IncrementalSanitizer()
        var tokenCount = 0

        val genStream = object : GenStream {
            override fun onDelta(token: String) {
                val clean = sanitizer.accept(token)
                if (clean.isNotEmpty()) {
                    tokenCount++
                    if (tokenCount == 1) println("GenerationService: generateStream — first real token received")
                    if (tokenCount % 50 == 0) println("GenerationService: generateStream — $tokenCount tokens so far")
                    trySend(clean)
                }
            }
            override fun onComplete() {
                println("GenerationService: generateStream COMPLETE — total tokens=$tokenCount")
                close()
            }
            override fun onError(error: String) {
                println("GenerationService: generateStream ERROR — $error (tokens so far=$tokenCount)")
                close(Exception(error))
            }
        }

        // Use chat template if available, otherwise fall back to raw prompt.
        // Pass as a single "user" message — applyChatTemplate applies the model's own
        // tokenization format from its GGUF metadata (Gemma, Llama, Qwen, Mistral, etc.)
        val pairs = listOf("user" to prompt)
        val templated = LlamaBridge.applyChatTemplate(pairs, addAssistantPrefix = true)
        if (templated != null) {
            println("GenerationService: generateStream — using applyChatTemplate (templateLen=${templated.length})")
            LlamaBridge.generateStream(templated, genStream)
        } else {
            println("GenerationService: generateStream — chat template unavailable, using raw prompt")
            LlamaBridge.generateStream(prompt, genStream)
        }

        awaitClose { LlamaBridge.nativeCancelGenerate() }
    }.flowOn(Dispatchers.Default)


    actual suspend fun shutdown() = withContext(Dispatchers.IO) {
        if (initialized) {
            println("GenerationService: shutdown")
            LlamaBridge.shutdown()
            initialized = false
        }
    }
}

actual fun createGenerationService(): GenerationService = GenerationService()
