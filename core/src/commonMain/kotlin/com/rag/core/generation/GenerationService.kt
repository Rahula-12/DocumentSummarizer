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
 */
object RagPromptTemplate {

    /** System instruction for RAG behavior. */
    const val SYSTEM_PROMPT =
        "You are a helpful assistant. Answer the user's question using ONLY the provided context. " +
        "If the context doesn't contain enough information, say you don't know. " +
        "Do not make up information. Be concise and accurate."

    /**
     * Builds a RAG prompt from retrieved chunks and a user query.
     *
     * @param results Retrieved chunks with scores
     * @param query User's question
     * @return Formatted prompt ready for the LLM
     */
    fun buildPrompt(results: List<RetrievalResult>, query: String): String {
        if (results.isEmpty()) {
            return buildPromptEmpty(query)
        }

        val context = results
            .mapIndexed { idx, r ->
                "[Source ${idx + 1}] ${r.chunk.text}"
            }
            .joinToString("\n\n")

        return """
            $SYSTEM_PROMPT

            Context:
            $context

            Question: $query

            Answer:""".trimIndent()
    }

    /**
     * Builds a prompt when no relevant context was found.
     */
    fun buildPromptEmpty(query: String): String {
        return """
            $SYSTEM_PROMPT

            Context: No relevant documents found.

            Question: $query

            Answer: I don't have enough information to answer this question based on the available documents.
            """.trimIndent()
    }
}