package org.rag.documentsummarizer.settings.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rag.core.db.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val settingsRepository: SettingsRepository): ViewModel() {

    val modelPath: StateFlow<String?> = settingsRepository.getModelPath().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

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

    fun updateMaximumTokens(maxTokens: Long) = viewModelScope.launch {
        settingsRepository.updateMaximumTokens(maxTokens)
    }

    fun updateTemperature(temperature: Double) = viewModelScope.launch {
        settingsRepository.updateTemperature(temperature)
    }

    fun setSelectedModel(modelPath: String) = viewModelScope.launch {
        settingsRepository.setSelectedModel(modelPath)
    }

    fun clearAllData() = viewModelScope.launch {
        settingsRepository.clearAllData()
    }

    fun clearDocumentCache() = viewModelScope.launch {
        settingsRepository.clearDocumentCache()
    }
}