package org.rag.documentsummarizer.chat.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rag.core.db.Message
import com.rag.core.db.ChatRepository
import com.rag.core.db.ChunkRepository
import com.rag.core.db.DocumentRepository
import com.rag.core.db.di.ServiceLocator
import kotlinx.coroutines.flow.first
import com.rag.core.rag.RagPipeline
import com.rag.core.retrieval.RetrievalResult
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.rag.core.db.SettingsRepository

/**
 * ViewModel for RAG-based chat functionality.
 * Uses RagPipeline for retrieval + generation.
 */
class RagViewModel(
    private val _ragPipeline: RagPipeline,
    private val chatRepository: ChatRepository,
    private val appSettingsRepository: SettingsRepository
): ViewModel() {

    val ragPipeline: RagPipeline = _ragPipeline

    val temperature=appSettingsRepository.getTemperature().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0.5
    )

    val maxTokens=appSettingsRepository.getMaxTokens().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 2048
    )

    // Current document ID - backed by MutableStateFlow for reactive switching
    private val _currentDocumentId = MutableStateFlow("")
    val currentDocumentId: MutableStateFlow<String> = _currentDocumentId

    // Chat messages from database - switches based on currentDocumentId
    val messages = _currentDocumentId.flatMapLatest { docId ->
        if (docId.isBlank()) {
            kotlinx.coroutines.flow.flowOf(emptyList<Message>())
        } else {
            chatRepository.observeMessages(docId)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Chunk count for the current document — 0 means not yet indexed (stale doc row)
    val chunkCount: StateFlow<Int> = _currentDocumentId.flatMapLatest { docId ->
        if (docId.isBlank()) {
            kotlinx.coroutines.flow.flowOf(0)
        } else {
            ServiceLocator.chunkRepository.observeChunks(docId).map { it.size }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = -1 // -1 = loading, 0 = not indexed, >0 = ready
    )

    // Re-indexing state
    private val _isReindexing = MutableStateFlow(false)
    val isReindexing: StateFlow<Boolean> = _isReindexing

    // Model initialization state — false until initializeGenerationModel() completes
    private val _isModelReady = MutableStateFlow(false)
    val isModelReady: StateFlow<Boolean> = _isModelReady

    fun setModelReady(ready: Boolean) {
        _isModelReady.value = ready
    }

    // Streaming state
    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: MutableStateFlow<Boolean> = _isGenerating

    // Error state
    private val _error = MutableStateFlow<String?>(null)
    val error: MutableStateFlow<String?> = _error

    // Typing indicator for streaming
    private val _streamingText = MutableStateFlow("")
    val streamingText: MutableStateFlow<String> = _streamingText

    fun setDocumentId(documentId: String) {
        _currentDocumentId.value = documentId
    }

    /**
     * Sends a user query and gets a streaming RAG response.
     */
    fun sendQuery(query: String) {
        if (query.isBlank() || _currentDocumentId.value.isBlank()) return

        // Guard: if the document has no chunks it was never indexed (or indexing failed).
        if (chunkCount.value == 0) {
            println("RagViewModel: sendQuery BLOCKED — document has 0 chunks, not indexed")
            _error.value = "This document hasn't been indexed yet. Go back and re-open it from the home screen."
            return
        }

        viewModelScope.launch {
            chatRepository.addMessage(_currentDocumentId.value, "user", query)
        }
        _isGenerating.value = true
        _streamingText.value = ""
        _error.value = null

        // Stream the RAG response scoped to the current document
        viewModelScope.launch {
            println("RagViewModel: sendQuery — docId=${_currentDocumentId.value} query='${query.take(80)}'")
            try {
                val stream = ragPipeline.queryDocumentStream(
                    query = query,
                    documentId = _currentDocumentId.value,
                    topK = 3,
                    minScore = 0.3,
                    temperature = temperature.value,
                    maxTokens = maxTokens.value.toInt()
                )
                val responseBuilder = StringBuilder()
                var tokenCount = 0
                stream.collect { token ->
                    if (!token.contains("<|channel|>")) {
                        responseBuilder.append(token)
                        tokenCount++
                        _streamingText.value = responseBuilder.toString()
                    }
                }
                val fullResponse = responseBuilder.toString()
                println("RagViewModel: stream done — tokenCount=$tokenCount responseLen=${fullResponse.length}")
                if (fullResponse.isNotBlank()) {
                    println("RagViewModel: saving bot response to DB")
                    chatRepository.addMessage(_currentDocumentId.value, "bot", fullResponse)
                } else {
                    println("RagViewModel: ERROR — fullResponse is blank after stream")
                    _error.value = "No response generated. Make sure a model is selected in Settings."
                }
            } catch (e: Exception) {
                println("RagViewModel: EXCEPTION during generation — ${e::class.simpleName}: ${e.message}")
                e.printStackTrace()
                _error.value = e.message ?: "Unknown error during generation."
            } finally {
                println("RagViewModel: sendQuery complete — isGenerating set to false")
                _isGenerating.value = false
                _streamingText.value = ""
            }
        }
    }

    /**
     * Re-ingests the current document using the path already stored in the DB.
     * Used when chunkCount == 0 (document row exists but indexing previously failed).
     */
    fun reindexDocument() {
        val docId = _currentDocumentId.value
        if (docId.isBlank()) return
        if (_isReindexing.value) return

        viewModelScope.launch {
            println("RagViewModel: reindexDocument — docId=$docId")
            _isReindexing.value = true
            _error.value = null
            try {
                val doc = ServiceLocator.appRepository.getDocumentById(docId)
                if (doc == null) {
                    println("RagViewModel: reindexDocument — doc not found in DB")
                    _error.value = "Document record not found. Please re-open it from the home screen."
                    return@launch
                }
                println("RagViewModel: reindexDocument — re-ingesting ${doc.name} from path=${doc.path}")
                val mimeType = when {
                    doc.name.lowercase().endsWith(".pdf")  -> "application/pdf"
                    doc.name.lowercase().endsWith(".docx") -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                    doc.name.lowercase().endsWith(".txt")  -> "text/plain"
                    else -> "application/pdf"
                }
                val chunks = ServiceLocator.ingestionPipeline.reingestDocument(doc, mimeType)
                println("RagViewModel: reindexDocument — complete, chunks=$chunks")
                if (chunks == 0) {
                    _error.value = "Re-indexing produced 0 chunks. Check the file is readable and try again."
                }
            } catch (e: Exception) {
                println("RagViewModel: reindexDocument EXCEPTION — ${e::class.simpleName}: ${e.message}")
                e.printStackTrace()
                _error.value = "Re-indexing failed: ${e.message}"
            } finally {
                _isReindexing.value = false
            }
        }
    }

    /**
     * Clears chat history for current document.
     */
    fun clearChat() = viewModelScope.launch {
        chatRepository.deleteMessagesForDocument(_currentDocumentId.value)
    }
}