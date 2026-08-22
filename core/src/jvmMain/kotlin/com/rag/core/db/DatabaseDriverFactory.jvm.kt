package com.rag.core.db

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.io.File

actual class DatabaseDriverFactory {
    actual fun createDriver(): SqlDriver {
        val dbFile = File(System.getProperty("user.home"), ".docmind/docmind.db")
            .also { it.parentFile?.mkdirs() }
        val driver = JdbcSqliteDriver("jdbc:sqlite:${dbFile.absolutePath}")
        // JDBC driver doesn't auto-create schema — do it once if absent
        if (!dbFile.exists() || dbFile.length() == 0L) {
            AppDatabase.Schema.create(driver)
        }
        return driver
    }
}