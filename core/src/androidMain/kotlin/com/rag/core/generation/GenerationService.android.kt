package com.rag.core.generation

import com.llamatik.library.platform.GenStream
import com.llamatik.library.platform.LlamaBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

actual class GenerationService {

    private var initialized = false

    actual suspend fun init(modelPath: String): Boolean = withContext(Dispatchers.IO) {
        initialized = LlamaBridge.initGenerateModel(modelPath)
        initialized
    }

    actual suspend fun generate(
        prompt: String,
        temperature: Double,
        maxTokens: Int
    ): String? = withContext(Dispatchers.IO) {
        if (!initialized || prompt.isBlank()) return@withContext null
        try {
            LlamaBridge.updateGenerateParams(
                temperature.toFloat(), 1,
                0.9f, 1,
                1.1f, 64,
                maxTokens,
                true, false,
                1, 0
            )
            LlamaBridge.generate(prompt)
        } catch (e: Exception) {
            null
        }
    }

    actual fun generateStream(
        prompt: String,
        temperature: Double,
        maxTokens: Int
    ): Flow<String> = channelFlow<String> {
        if (!initialized || prompt.isBlank()) {
            close()
            return@channelFlow
        }
        val channel = Channel<String>(Channel.UNLIMITED)
        LlamaBridge.updateGenerateParams(
            temperature.toFloat(), 1,
            0.9f, 1,
            1.1f, 64,
            maxTokens,
            true, false,
            1, 0
        )
        val genStream = object : GenStream {
            override fun onDelta(token: String) {
                channel.trySend(token)
            }
            override fun onComplete() {
                channel.close()
            }
            override fun onError(error: String) {
                channel.close(Exception(error))
            }
        }
        LlamaBridge.generateStream(prompt, genStream)
        awaitClose { channel.close() }
    }.flowOn(Dispatchers.IO)

    actual suspend fun shutdown() = withContext(Dispatchers.IO) {
        if (initialized) {
            LlamaBridge.shutdown()
            initialized = false
        }
    }
}

actual fun createGenerationService(): GenerationService = GenerationService()