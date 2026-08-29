package com.rag.core.db.di

import com.rag.core.db.AppDatabase
import com.rag.core.db.ChatRepository
import com.rag.core.db.DatabaseDriverFactory
import com.rag.core.db.DocumentRepository
import com.rag.core.db.SettingsRepository
import com.rag.core.db.createDatabase

object ServiceLocator {

    private lateinit var db: AppDatabase

    fun init(factory: DatabaseDriverFactory) {
        db= createDatabase(factory)
    }

     val appRepository by lazy {
         DocumentRepository(db)
     }

     val chatRepository by lazy { ChatRepository(db) }

     val settingsRepository by lazy { SettingsRepository(db) }

}