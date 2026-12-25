package com.rag.core.db

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.io.File

actual class DatabaseDriverFactory {
    actual fun createDriver(): SqlDriver {
        val dbFile = File(System.getProperty("user.home"), ".docmind/docmind.db")
            .also { it.parentFile?.mkdirs() }
        val isNew = !dbFile.exists() || dbFile.length() == 0L
        val driver = JdbcSqliteDriver("jdbc:sqlite:${dbFile.absolutePath}")
        if (isNew) {
            // Brand-new DB: create full schema from scratch.
            AppDatabase.Schema.create(driver)
        } else {
            // Existing DB: run any missing column migrations so we stay in sync
            // with schema changes added after the DB was first created.
            runMigrations(driver)
        }
        return driver
    }

    /**
     * Incremental migrations for schema changes added after the initial release.
     * Each ALTER TABLE is guarded by a column-existence check so it's safe to
     * run on every startup — SQLite will never have a duplicate-column error.
     */
    private fun runMigrations(driver: SqlDriver) {
        // Migration 1: add embeddingModelPath to app_settings (added in v2)
        val hasEmbeddingCol = driver.executeQuery(
            identifier = null,
            sql = "PRAGMA table_info(app_settings)",
            mapper = { cursor ->
                var found = false
                while (cursor.next().value) {
                    // Column 1 of PRAGMA table_info is the column name.
                    if (cursor.getString(1) == "embeddingModelPath") {
                        found = true
                        break
                    }
                }
                QueryResult.Value(found)
            },
            parameters = 0,
            binders = null
        ).value
        if (!hasEmbeddingCol) {
            println("DatabaseDriverFactory: migrating — adding embeddingModelPath column")
            driver.execute(null, "ALTER TABLE app_settings ADD COLUMN embeddingModelPath TEXT", 0, null)
        }
    }
}