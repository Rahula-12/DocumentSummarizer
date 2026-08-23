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

    fun updateMaximumTokens(maxTokens: Long) =viewModelScope.launch{
        settingsRepository.updateMaximumTokens(maxTokens)
    }

    fun updateTemperature(temperature: Double)=viewModelScope.launch {
        settingsRepository.updateTemperature(temperature)
    }

    fun setSelectedModel(modelPath: String) =viewModelScope.launch{
        settingsRepository.setSelectedModel(modelPath)
    }


}