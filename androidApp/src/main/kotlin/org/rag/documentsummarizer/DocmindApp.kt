package org.rag.documentsummarizer

import android.app.Application
import com.rag.core.db.DatabaseDriverFactory
import com.rag.core.db.di.ServiceLocator

class DocmindApp: Application() {

    override fun onCreate() {
        super.onCreate()
        ServiceLocator.init(DatabaseDriverFactory(applicationContext))
    }

}