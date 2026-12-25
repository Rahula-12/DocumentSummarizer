package com.rag.core.db

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver

actual class DatabaseDriverFactory(private val context: Context) {
    actual fun createDriver(): SqlDriver =
        AndroidSqliteDriver(
            schema   = AppDatabase.Schema,
            context  = context,
            name     = "docmind.db",
            callback = object : AndroidSqliteDriver.Callback(AppDatabase.Schema) {
                override fun onUpgrade(
                    db: SupportSQLiteDatabase,
                    oldVersion: Int,
                    newVersion: Int
                ) {
                    println("DatabaseDriverFactory: onUpgrade $oldVersion → $newVersion — nuking and recreating schema")
                    // Drop all tables (order matters — dependents first due to FKs)
                    db.execSQL("DROP TABLE IF EXISTS document_chunk")
                    db.execSQL("DROP INDEX IF EXISTS document_chunk_doc_idx")
                    db.execSQL("DROP TABLE IF EXISTS message")
                    db.execSQL("DROP INDEX IF EXISTS message_doc_idx")
                    db.execSQL("DROP TABLE IF EXISTS document")
                    db.execSQL("DROP TABLE IF EXISTS app_settings")
                    // Recreate full schema inline (mirrors the .sq files exactly)
                    db.execSQL("""
                        CREATE TABLE app_settings (
                            id                  INTEGER NOT NULL PRIMARY KEY CHECK (id = 0),
                            selectedModelPath   TEXT,
                            embeddingModelPath  TEXT,
                            temperature         REAL    NOT NULL DEFAULT 0.5,
                            maximum_tokens      INTEGER NOT NULL DEFAULT 2048
                        )
                    """.trimIndent())
                    db.execSQL("INSERT OR IGNORE INTO app_settings(id, selectedModelPath, embeddingModelPath, temperature, maximum_tokens) VALUES (0, NULL, NULL, 0.5, 2048)")
                    db.execSQL("""
                        CREATE TABLE document (
                            id        TEXT    NOT NULL PRIMARY KEY,
                            name      TEXT    NOT NULL,
                            path      TEXT    NOT NULL,
                            type      TEXT    NOT NULL,
                            sizeBytes INTEGER NOT NULL,
                            pageCount INTEGER,
                            createdAt INTEGER NOT NULL
                        )
                    """.trimIndent())
                    db.execSQL("""
                        CREATE TABLE document_chunk (
                            id              TEXT    NOT NULL PRIMARY KEY,
                            documentId      TEXT    NOT NULL,
                            chunkIndex      INTEGER NOT NULL,
                            text            TEXT    NOT NULL,
                            embedding       BLOB,
                            startCharIdx    INTEGER NOT NULL,
                            endCharIdx      INTEGER NOT NULL,
                            estimatedTokens INTEGER NOT NULL,
                            createdAt       INTEGER NOT NULL,
                            FOREIGN KEY(documentId) REFERENCES document(id) ON DELETE CASCADE
                        )
                    """.trimIndent())
                    db.execSQL("CREATE INDEX document_chunk_doc_idx ON document_chunk(documentId)")
                    db.execSQL("""
                        CREATE TABLE message (
                            id         INTEGER PRIMARY KEY AUTOINCREMENT,
                            documentId TEXT    NOT NULL,
                            role       TEXT    NOT NULL,
                            content    TEXT    NOT NULL,
                            createdAt  INTEGER NOT NULL,
                            FOREIGN KEY(documentId) REFERENCES document(id) ON DELETE CASCADE
                        )
                    """.trimIndent())
                    db.execSQL("CREATE INDEX message_doc_idx ON message(documentId)")
                }
            }
        )
}