package com.rag.core.db

object ServiceLocator {

    private lateinit var db: AppDatabase

    fun init(factory: DatabaseDriverFactory) {
        db=createDatabase(factory)
    }

     val appRepository= DocumentRepository(db)

     val chatRepository= ChatRepository(db)

     val settingsRepository= SettingsRepository(db)

}