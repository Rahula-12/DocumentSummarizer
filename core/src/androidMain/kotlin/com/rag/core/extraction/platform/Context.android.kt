package com.rag.core.extraction.platform

import android.content.Context as AndroidContext

/**
 * Android-specific wrapper around android.content.Context.
 */
actual class Context internal constructor(val androidContext: AndroidContext) {
    companion object {
        fun wrap(androidContext: AndroidContext): Context = Context(androidContext)
    }
}