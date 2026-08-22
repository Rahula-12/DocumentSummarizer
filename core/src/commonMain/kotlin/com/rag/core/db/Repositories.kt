package com.rag.core.db

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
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
    suspend fun getModelPath(): String? =withContext(Dispatchers.IO) {
        db.appSettingsQueries.selectModelPath().executeAsOne().selectedModelPath
    }
//            .asFlow().mapToOneOrNull(Dispatchers.IO)



    suspend fun setSelectedModel(modelPath: String) = withContext(Dispatchers.IO) {
        db.appSettingsQueries.updateModelPath(modelPath)
    }
}