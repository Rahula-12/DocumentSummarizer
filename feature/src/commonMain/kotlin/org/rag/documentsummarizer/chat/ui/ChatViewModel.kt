package org.rag.documentsummarizer.chat.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rag.core.db.ChatRepository
import com.rag.core.db.Message
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ChatViewModel(private val chatRepository: ChatRepository): ViewModel() {

    private var documentId: String = ""

    val chatMessages:StateFlow<List<Message>> = chatRepository.observeMessages(documentId).stateIn(
        initialValue = emptyList(),
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000)
    )

    fun insertMessage(documentId:String,role:String,content:String) {
        viewModelScope.launch {
            // adding dummy data just for testing purposes
            chatRepository.addMessage(documentId,role,content)
        }

    }

    fun setDocumentId(documentId:String) {
        this.documentId=documentId
    }

}