package org.rag.documentsummarizer.settings.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rag.core.db.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val settingsRepository: SettingsRepository): ViewModel() {

    // Backed by MutableStateFlow so the UI updates immediately on write,
    // without relying on SQLDelight's JVM query-invalidation notification chain.
    private val _modelPath = MutableStateFlow<String?>(null)
    val modelPath: StateFlow<String?> = _modelPath.asStateFlow()

    private val _embeddingModelPath = MutableStateFlow<String?>(null)
    val embeddingModelPath: StateFlow<String?> = _embeddingModelPath.asStateFlow()

    val temperature: StateFlow<Double> = settingsRepository.getTemperature().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0.5
    )

    val maxTokens: StateFlow<Long> = settingsRepository.getMaxTokens().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 2048
    )

    init {
        // Load persisted paths from DB on startup.
        viewModelScope.launch {
            settingsRepository.getModelPath().collect { path ->
                _modelPath.value = path
            }
        }
        viewModelScope.launch {
            settingsRepository.getEmbeddingModelPath().collect { path ->
                _embeddingModelPath.value = path
            }
        }
    }

    fun updateMaximumTokens(maxTokens: Long) = viewModelScope.launch {
        settingsRepository.updateMaximumTokens(maxTokens)
    }

    fun updateTemperature(temperature: Double) = viewModelScope.launch {
        settingsRepository.updateTemperature(temperature)
    }

    fun setSelectedModel(path: String) = viewModelScope.launch {
        _modelPath.value = path
        settingsRepository.setSelectedModel(path)
    }

    fun setEmbeddingModel(path: String) = viewModelScope.launch {
        _embeddingModelPath.value = path
        settingsRepository.setEmbeddingModelPath(path)
    }

    fun clearAllData() = viewModelScope.launch {
        settingsRepository.clearAllData()
    }

    fun clearDocumentCache() = viewModelScope.launch {
        settingsRepository.clearDocumentCache()
    }
}