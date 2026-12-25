package org.rag.documentsummarizer

import android.app.Application
import android.content.Context
import com.rag.core.db.DatabaseDriverFactory
import com.rag.core.db.di.ServiceLocator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DocmindApp: Application() {

    private val _factory: MutableStateFlow<DatabaseDriverFactory?> = MutableStateFlow(null)
    val factory: StateFlow<DatabaseDriverFactory?> = _factory.asStateFlow()

    private val _isDbInitialized: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val isDbInitialized: StateFlow<Boolean> = _isDbInitialized.asStateFlow()

    @OptIn(DelicateCoroutinesApi::class)
    override fun onCreate() {
        super.onCreate()
        val f = DatabaseDriverFactory(this)
        _factory.value = f
        GlobalScope.launch(Dispatchers.IO) {
            ServiceLocator.init(f)
            _isDbInitialized.value = true
        }
    }
}