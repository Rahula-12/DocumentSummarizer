package com.rag.core.extraction.platform

/**
 * No-op context marker for JVM/Desktop.
 * Text extraction on JVM uses file paths directly, no Context needed.
 */
actual class Context private constructor() {
    companion object {
        /** Singleton instance for JVM (unused, but satisfies the API). */
        val INSTANCE = Context()
    }
}