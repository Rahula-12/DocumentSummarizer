package org.rag.documentsummarizer.home.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rag.core.db.Document
import com.rag.core.db.DocumentRepository
import com.rag.core.db.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val documentRepository: DocumentRepository,
    private val settingsRepository: SettingsRepository
): ViewModel() {

    val documents:StateFlow<List<Document>> = documentRepository.observeDocuments().map { it.sortedBy { it1->-it1.createdAt } }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val modelPath: StateFlow<String?> = settingsRepository.getModelPath().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    fun addDocument(doc: Document)=viewModelScope.launch {
        documentRepository.addDocument(doc)
    }

}