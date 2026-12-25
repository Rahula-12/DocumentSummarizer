package com.rag.core.db.di

import com.rag.core.db.AppDatabase
import com.rag.core.db.ChatRepository
import com.rag.core.db.ChunkRepository
import com.rag.core.db.DatabaseDriverFactory
import com.rag.core.db.DocumentRepository
import com.rag.core.db.SettingsRepository
import com.rag.core.db.createDatabase
import com.rag.core.embedding.EmbeddingService
import com.rag.core.embedding.createEmbeddingService
import com.rag.core.extraction.TextExtractor
import com.rag.core.extraction.createTextExtractor
import com.rag.core.generation.GenerationService
import com.rag.core.generation.createGenerationService
import com.rag.core.ingestion.IngestionPipeline
import com.rag.core.rag.RagPipeline
import com.rag.core.retrieval.RetrievalService
import com.rag.core.retrieval.createRetrievalService
import com.rag.core.tokenizer.TokenChunker

object ServiceLocator {

    private lateinit var db: AppDatabase

    fun init(factory: DatabaseDriverFactory) {
        db= createDatabase(factory)
    }

     val appRepository by lazy {
        DocumentRepository(db)
    }

     val chunkRepository by lazy {
        ChunkRepository(db)
    }

     val chatRepository by lazy { ChatRepository(db) }

     val settingsRepository by lazy { SettingsRepository(db) }

     val textExtractor by lazy { createTextExtractor() }

     val ingestionPipeline by lazy {
        IngestionPipeline(
            db = db,
            textExtractor = textExtractor,
            chunker = TokenChunker(),
            embeddingService = embeddingService,
            docRepository = appRepository,
            chunkRepository = chunkRepository,
            settingsRepository = settingsRepository
        )
    }

     val embeddingService by lazy { createEmbeddingService() }

     val retrievalService by lazy { createRetrievalService() }

     val generationService by lazy { createGenerationService() }

     val ragPipeline by lazy {
        RagPipeline(
            db = db,
            textExtractor = textExtractor,
            ingestionPipeline = ingestionPipeline,
            retrievalService = retrievalService,
            embeddingService = embeddingService,
            generationService = generationService
        )
    }

}