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
        db.documentQueries.insertDocument(
            doc.id, doc.name, doc.path, doc.type,
            doc.sizeBytes, doc.pageCount, doc.createdAt
        )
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
}
class SettingsRepository(private val db: AppDatabase) {
    fun getModelPath(): Flow<String?> {
        return db.appSettingsQueries.selectModelSettings().asFlow().map {
            val result=it.executeAsOne().selectedModelPath
            println("Model selected: $result")
            result
        }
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

    suspend fun updateTemperature(temperature: Double) = withContext(Dispatchers.IO) {
        db.appSettingsQueries.updateTemperature(temperature)
    }

    suspend fun updateMaximumTokens(maxTokens: Long) = withContext(Dispatchers.IO) {
        db.appSettingsQueries.updateMaximumTokens(maxTokens)
    }

    suspend fun clearAllData() = withContext(Dispatchers.IO) {
        db.documentQueries.deleteAllDocuments()
        db.messageQueries.deleteAllMessages()
    }

    suspend fun clearDocumentCache() = withContext(Dispatchers.IO) {
        db.documentQueries.deleteAllDocuments()
    }
}