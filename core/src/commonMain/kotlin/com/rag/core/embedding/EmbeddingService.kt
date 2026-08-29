package com.rag.core.embedding

/**
 * Service for generating text embeddings using the local LLM.
 * Backed by LlamaBridge.embed() which returns FloatArray.
 */
expect class EmbeddingService {

    /**
     * Initializes the embedding model.
     * Must be called before generating embeddings.
     *
     * @param modelPath Absolute path to the GGUF model file
     * @return true if initialization succeeded
     */
    suspend fun init(modelPath: String): Boolean

    /**
     * Generates an embedding for the given text.
     *
     * @param text Text to embed
     * @return FloatArray embedding vector, or null if model not initialized or text is blank
     */
    suspend fun embed(text: String): FloatArray?

    /**
     * Generates embeddings for multiple texts in batch.
     *
     * @param texts List of texts to embed
     * @return List of embedding vectors (null for failed/blank texts)
     */
    suspend fun embedBatch(texts: List<String>): List<FloatArray?>

    /**
     * Shuts down the embedding model and releases resources.
     */
    suspend fun shutdown()
}

/**
 * Creates an [EmbeddingService] instance.
 */
expect fun createEmbeddingService(): EmbeddingService