package com.rag.core.db

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class DocumentRepository(private val db: AppDatabase) {
    fun observeDocuments(): Flow<List<Document>> =
        db.documentQueries.selectAllDocuments()
            .asFlow().mapToList(Dispatchers.IO)

    suspend fun addDocument(doc: Document) = withContext(Dispatchers.IO) {
        println("DocumentRepository: Inserting document ${doc.id} (${doc.name})")
        db.documentQueries.insertDocument(
            doc.id, doc.name, doc.path, doc.type,
            doc.sizeBytes, doc.pageCount, doc.createdAt
        )
        println("DocumentRepository: Document inserted")
    }

    suspend fun getDocumentById(id: String): Document? = withContext(Dispatchers.IO) {
        db.documentQueries.selectDocumentById(id).executeAsOneOrNull()
    }
}

class ChunkRepository(private val db: AppDatabase) {

    fun observeChunks(documentId: String): Flow<List<Document_chunk>> =
        db.documentChunkQueries.selectChunksByDocument(documentId)
            .asFlow().mapToList(Dispatchers.IO)

    fun observeChunksAll(): Flow<List<Document_chunk>> =
        db.documentChunkQueries.selectAllChunks()
            .asFlow().mapToList(Dispatchers.IO)

    suspend fun addChunk(chunk: Document_chunk) = withContext(Dispatchers.IO) {
        db.documentChunkQueries.insertChunk(
            chunk.id, chunk.documentId, chunk.chunkIndex,
            chunk.text, chunk.embedding, chunk.startCharIdx,
            chunk.endCharIdx, chunk.estimatedTokens, chunk.createdAt
        )
    }

    suspend fun addChunks(chunks: List<Document_chunk>) = withContext(Dispatchers.IO) {
        chunks.forEach { c ->
            db.documentChunkQueries.insertChunk(
                c.id, c.documentId, c.chunkIndex,
                c.text, c.embedding, c.startCharIdx,
                c.endCharIdx, c.estimatedTokens, c.createdAt
            )
        }
    }

    suspend fun deleteChunksForDocument(documentId: String) = withContext(Dispatchers.IO) {
        db.documentChunkQueries.deleteChunksForDocument(documentId)
    }

    suspend fun deleteAllChunks() = withContext(Dispatchers.IO) {
        db.documentChunkQueries.deleteAllChunks()
    }
}

class ChatRepository(private val db: AppDatabase) {
    fun observeMessages(documentId: String): Flow<List<Message>> =
        db.messageQueries.selectMessagesForDocument(documentId)
            .asFlow().mapToList(Dispatchers.IO)

    suspend fun addMessage(documentId: String, role: String, content: String) =
        withContext(Dispatchers.IO) {
            db.messageQueries.insertMessage(documentId, role, content, System.currentTimeMillis())
        }

    suspend fun deleteMessagesForDocument(documentId: String) = withContext(Dispatchers.IO) {
        db.messageQueries.deleteMessagesForDocument(documentId)
    }
}
class SettingsRepository(private val db: AppDatabase) {
    fun getModelPath(): Flow<String?> {
        return db.appSettingsQueries.selectModelSettings().asFlow().map {
            val result = it.executeAsOne().selectedModelPath
            println("Model selected: $result")
            result
        }.flowOn(Dispatchers.IO)
    }

    fun getEmbeddingModelPath(): Flow<String?> {
        return db.appSettingsQueries.selectModelSettings().asFlow().map {
            val result = it.executeAsOne().embeddingModelPath
            println("Embedding model selected: $result")
            result
        }.flowOn(Dispatchers.IO)
    }

    fun getTemperature(): Flow<Double> {
        return db.appSettingsQueries.selectModelSettings().asFlow().map { it.executeAsOne().temperature }.flowOn(Dispatchers.IO)
    }

    fun getMaxTokens(): Flow<Long> {
        return db.appSettingsQueries.selectModelSettings().asFlow().map { it -> it.executeAsOne().maximum_tokens }.flowOn(Dispatchers.IO)
    }

    suspend fun setSelectedModel(modelPath: String) = withContext(Dispatchers.IO) {
        db.appSettingsQueries.updateModelPath(modelPath)
    }

    suspend fun setEmbeddingModelPath(modelPath: String) = withContext(Dispatchers.IO) {
        db.appSettingsQueries.updateEmbeddingModelPath(modelPath)
    }

    suspend fun updateTemperature(temperature: Double) = withContext(Dispatchers.IO) {
        db.appSettingsQueries.updateTemperature(temperature)
    }

    suspend fun updateMaximumTokens(maxTokens: Long) = withContext(Dispatchers.IO) {
        db.appSettingsQueries.updateMaximumTokens(maxTokens)
    }

    suspend fun clearAllData() = withContext(Dispatchers.IO) {
        clearDocumentCache()
        db.messageQueries.deleteAllMessages()
    }

    suspend fun clearDocumentCache() = withContext(Dispatchers.IO) {
        db.documentQueries.deleteAllDocuments()
        db.documentChunkQueries.deleteAllChunks()
    }
}