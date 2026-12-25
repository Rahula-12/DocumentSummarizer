package com.rag.core.generation

import com.rag.core.retrieval.RetrievalResult
import kotlinx.coroutines.flow.Flow

/**
 * Service for generating text responses using the local LLM.
 * Backed by LlamaBridge.generate() and generateStream().
 */
expect class GenerationService {

    /**
     * Initializes the generation model.
     * Must be called before generating text.
     *
     * @param modelPath Absolute path to the GGUF model file
     * @return true if initialization succeeded
     */
    suspend fun init(modelPath: String): Boolean

    /**
     * Generates a complete response for the given prompt.
     *
     * @param prompt Full prompt including context and question
     * @param temperature Sampling temperature (0.0–1.0)
     * @param maxTokens Maximum tokens to generate
     * @return Generated text, or null if model not initialized or prompt is blank
     */
    suspend fun generate(
        prompt: String,
        temperature: Double,
        maxTokens: Int
    ): String?

    /**
     * Generates a streaming response for the given prompt.
     * Emits tokens/chunks as they are generated.
     *
     * @param prompt Full prompt including context and question
     * @param temperature Sampling temperature (0.0–1.0)
     * @param maxTokens Maximum tokens to generate
     * @return Flow of generated text chunks
     */
    fun generateStream(
        prompt: String,
        temperature: Double,
        maxTokens: Int
    ): Flow<String>

    /**
     * Shuts down the generation model and releases resources.
     */
    suspend fun shutdown()
}

/**
 * Creates a [GenerationService] instance.
 */
expect fun createGenerationService(): GenerationService


/**
 * Prompt template for RAG.
 *
 * IMPORTANT: LlamaBridge (llamatik) automatically applies the model's chat template
 * from the GGUF metadata via applyChatTemplate. Do NOT add any template tokens here
 * (<start_of_turn>, <|im_start|>, [INST], etc.) — they will be double-wrapped and
 * appear literally in the output.
 *
 * [buildMessages] returns structured role/content pairs for use with applyChatTemplate.
 * [buildPrompt] returns a flat fallback string for platforms that don't support it.
 */
object RagPromptTemplate {

    private const val SYSTEM_INSTRUCTION =
        "You are a helpful assistant. Answer the user's question using ONLY the provided context. " +
        "If the context does not contain enough information, say you don't know. " +
        "Do not make up information. Be concise and accurate."

    /**
     * Builds structured chat messages (role → content) for use with applyChatTemplate.
     * Passes system instruction and user content as separate roles so the model receives
     * them in distinct chat turns, correctly formatted for its architecture.
     */
    fun buildMessages(results: List<RetrievalResult>, query: String): List<Pair<String, String>> {
        val contextBlock = if (results.isEmpty()) {
            "No relevant documents found."
        } else {
            results.mapIndexed { idx, r -> "[Source ${idx + 1}] ${r.chunk.text}" }
                .joinToString("\n\n")
        }

        println("RagPromptTemplate: contextChunks=${results.size} queryLen=${query.length}")
        println("RagPromptTemplate: context preview=${contextBlock.take(200).replace('\n', '↵')}")

        val userContent = buildString {
            appendLine("Context:")
            appendLine(contextBlock)
            appendLine()
            append("Question: ")
            append(query)
        }

        return listOf(
            "system" to SYSTEM_INSTRUCTION,
            "user"   to userContent,
        )
    }

    /**
     * Fallback flat-string prompt for callers that pass a pre-built string,
     * or for platforms where applyChatTemplate is unavailable.
     */
    fun buildPrompt(results: List<RetrievalResult>, query: String): String {
        val contextBlock = if (results.isEmpty()) {
            "No relevant documents found."
        } else {
            results.mapIndexed { idx, r -> "[Source ${idx + 1}] ${r.chunk.text}" }
                .joinToString("\n\n")
        }

        println("RagPromptTemplate: contextChunks=${results.size} queryLen=${query.length}")
        println("RagPromptTemplate: context preview=${contextBlock.take(200).replace('\n', '↵')}")

        return buildString {
            appendLine(SYSTEM_INSTRUCTION)
            appendLine()
            appendLine("Context:")
            appendLine(contextBlock)
            appendLine()
            append("Question: ")
            append(query)
        }
    }
}
