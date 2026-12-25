package org.rag.documentsummarizer.home.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rag.core.db.Document
import com.rag.core.db.DocumentRepository
import com.rag.core.db.SettingsRepository
import com.rag.core.extraction.platform.Context
import com.rag.core.ingestion.IngestionPipeline
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * State for document ingestion progress.
 */
sealed interface IngestionState {
    data class Idle(val message: String? = null) : IngestionState
    data class Extracting(val progress: Float) : IngestionState
    data class Chunking(val chunkCount: Int) : IngestionState
    data class Embedding(val current: Int, val total: Int) : IngestionState
    data class Success(val chunksCreated: Int) : IngestionState
    data class Error(val message: String) : IngestionState
}

class MainViewModel(
    private val documentRepository: DocumentRepository,
    private val settingsRepository: SettingsRepository,
    private val ingestionPipeline: IngestionPipeline
): ViewModel() {

    val documents: StateFlow<List<Document>> = documentRepository.observeDocuments()
        .map { it.sortedByDescending { it.createdAt } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val modelPath: StateFlow<String?> = settingsRepository.getModelPath().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val embeddingModelPath: StateFlow<String?> = settingsRepository.getEmbeddingModelPath().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    // Ingestion state
    private val _ingestionState = kotlinx.coroutines.flow.MutableStateFlow<IngestionState>(IngestionState.Idle())
    val ingestionState: StateFlow<IngestionState> = _ingestionState

    /**
     * Adds a document and triggers full ingestion (extract → chunk → embed → store).
     */
    fun ingestDocument(
        doc: Document,
        uri: String,
        mimeType: String,
        context: Context? = null
    ) = viewModelScope.launch {
        println("MainViewModel: Starting ingestion for document ${doc.id} (${doc.name})")
        _ingestionState.value = IngestionState.Extracting(0f)
        try {
            val chunksCreated = ingestionPipeline.ingestFromUri(doc, uri, mimeType, context)
            println("MainViewModel: Ingestion completed, chunks created: $chunksCreated")
            _ingestionState.value = IngestionState.Success(chunksCreated)
            // Reset to idle after delay
            kotlinx.coroutines.delay(2000)
            _ingestionState.value = IngestionState.Idle()
        } catch (e: Exception) {
            println("MainViewModel: Ingestion failed: ${e.message}")
            e.printStackTrace()
            _ingestionState.value = IngestionState.Error(e.message ?: "Ingestion failed")
        }
    }

    /**
     * Re-ingests an existing document (useful after model/config changes).
     */
    fun reingestDocument(
        doc: Document,
        mimeType: String,
        context: Context? = null
    ) = viewModelScope.launch {
        _ingestionState.value = IngestionState.Extracting(0f)
        try {
            val chunksCreated = ingestionPipeline.reingestDocument(doc, mimeType, context)
            _ingestionState.value = IngestionState.Success(chunksCreated)
            kotlinx.coroutines.delay(2000)
            _ingestionState.value = IngestionState.Idle()
        } catch (e: Exception) {
            _ingestionState.value = IngestionState.Error(e.message ?: "Re-ingestion failed")
        }
    }

    /**
     * Clears all data.
     */
    fun clearAllData() = viewModelScope.launch {
        settingsRepository.clearAllData()
    }

    /**
     * Clears document cache only.
     */
    fun clearDocumentCache() = viewModelScope.launch {
        settingsRepository.clearDocumentCache()
    }
}