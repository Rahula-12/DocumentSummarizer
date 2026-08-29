package com.rag.core.extraction.platform

/**
 * Platform-specific context for text extraction.
 * On Android this wraps android.content.Context, on JVM it's a no-op marker.
 */
expect class Context