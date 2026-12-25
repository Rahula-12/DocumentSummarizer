<div align="center">

# DocumentSummarizer

**Offline, privacy-first RAG document assistant for Android & Desktop**

[![Kotlin Multiplatform](https://img.shields.io/badge/Kotlin-Multiplatform-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/docs/multiplatform.html)
[![Compose Multiplatform](https://img.shields.io/badge/Compose-Multiplatform-4285F4?logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![Platform](https://img.shields.io/badge/Platform-Android%20%7C%20macOS%20(JVM)-lightgrey)](#downloads)
[![Inference](https://img.shields.io/badge/LLM-llama.cpp%20%7C%20Llamatik-orange)](#architecture)

Ask questions, summarize, and chat with your **PDF**, **DOCX**, and **TXT** documents completely offline using local GGUF models.

</div>

---

## Features

- **100% Local & Private** — All text extraction, chunking, embeddings, and LLM inference run on-device. No data leaves your machine.
- **Multi-Format Document Ingestion** — Extracts text from PDF (PDFBox), DOCX (Apache POI), and plain-text files.
- **Hybrid RAG Retrieval** — Uses local GGUF vector embeddings (cosine similarity) with a fast in-memory **BM25** lexical fallback.
- **Streaming Responses** — Real-time token streaming with model chat-template formatting and configurable `temperature` and `maxTokens`.
- **Cross-Platform UI** — Shared Compose Multiplatform interface across Android and Desktop (JVM).

---

## Downloads

Pre-built binaries are available on the [Releases](../../releases) page:

| Platform | Package | Size | Notes |
| --- | --- | --- | --- |
| **macOS (Desktop)** | [`DocumentSummarizer.dmg`](../../releases/latest) | `142 MB` | Bundled JVM runtime |
| **Android** | [`app-debug.apk`](../../releases/latest) | `—` | Min SDK 26 (Android 8.0+) |

> **Setup after installing:** Open **Settings** in the app and select a local `.gguf` chat model (e.g., Llama 3.2, Qwen, Gemma) and optionally an embedding `.gguf` model (e.g., `nomic-embed-text`).

---

## Screenshots

### Desktop (macOS)

| Home & Document Library | RAG Chat | Settings |
| :---: | :---: | :---: |
| ![Desktop Home](docs/screenshots/desktop-home.png) | ![Desktop Chat](docs/screenshots/desktop-chat.png) | ![Desktop Settings](docs/screenshots/desktop-settings.png) |

### Android

| Home & Document Library | RAG Chat | Settings |
| :---: | :---: | :---: |
| <img src="docs/screenshots/android-home.png" width="240" alt="Android Home" /> | <img src="docs/screenshots/android-chat.png" width="240" alt="Android Chat" /> | <img src="docs/screenshots/android-settings.png" width="240" alt="Android Settings" /> |

*(Add your screenshots under `docs/screenshots/` or update the image paths above.)*

---

## Architecture

```mermaid
flowchart LR
    Doc["PDF / DOCX / TXT"] --> Extract["TextExtractor"]
    Extract --> Chunk["TokenChunker"]
    Chunk --> Embed["EmbeddingService (GGUF)"]
    Embed --> DB[("SQLDelight DB")]

    Query["User Question"] --> Retrieve["RetrievalService (Cosine / BM25)"]
    DB --> Retrieve
    Retrieve --> Prompt["RagPromptTemplate"]
    Prompt --> Gen["GenerationService (llama.cpp / Llamatik)"]
    Gen --> UI["Compose UI (Streaming)"]
```

### Project Modules

| Module | Description |
| --- | --- |
| `core` | Shared KMP logic: SQLDelight DB, `IngestionPipeline`, `RagPipeline`, `TokenChunker`, `expect/actual` extraction, embedding, retrieval, and generation services |
| `feature` | Shared Compose Multiplatform UI, navigation (`Main`, `Chat`, `Settings`), and ViewModels (`MainViewModel`, `RagViewModel`, `SettingsViewModel`) |
| `androidApp` | Android application entry point (`DocmindApp`, `MainActivity`) |
| `desktopApp` | Compose Desktop (JVM) entry point (`MainKt`) and native packaging config |
| `llm-engine` | Native `llama.cpp` JNI bindings used on Android |

---

## Building & Running

### Prerequisites
- JDK 17+
- Android SDK (for Android builds)

### Run & Package

```bash
# Desktop (run)
./gradlew :desktopApp:run

# Desktop (hot reload)
./gradlew :desktopApp:hotRun --auto

# Desktop (package macOS DMG)
./gradlew :desktopApp:packageDmg

# Android (debug APK)
./gradlew :androidApp:assembleDebug
```

### Tests & Verification

```bash
# Android Lint
./gradlew lint

# Verify SQLDelight migrations
./gradlew :core:verifySqlDelightMigration

# Run all unit tests
./gradlew allTests

# Platform-specific tests
./gradlew :core:jvmTest :feature:jvmTest
./gradlew :core:testAndroidHostTest :feature:testAndroidHostTest
```
