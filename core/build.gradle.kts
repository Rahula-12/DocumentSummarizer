plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.androidLint)
    alias(libs.plugins.sqldelight)
    alias(libs.plugins.kotlinx.serialization)
}

kotlin {

    // Target declarations - add or remove as needed below. These define
    // which platforms this KMP module supports.
    // See: https://kotlinlang.org/docs/multiplatform-discover-project.html#targets
    androidLibrary {
        namespace = "com.rag.core"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        withHostTestBuilder {
        }

        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }

    jvm()

    // Source set declarations.
    // Declaring a target automatically creates a source set with the same name. By default, the
    // Kotlin Gradle Plugin creates additional source sets that depend on each other, since it is
    // common to share sources between related targets.
    // See: https://kotlinlang.org/docs/multiplatform-hierarchy.html
    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation(libs.kotlin.stdlib)

                // ── On-device LLM inference (Llamatik / llama.cpp) ──────────────
                // Provides LlamaBridge.initGenerateModel, .generate, .embed, etc.
                implementation(libs.llamatik.library)

                // ── Local persistence (SQLDelight) ───────────────────────────────
                // Shared runtime + coroutine Flow extensions
                implementation(libs.sqldelight.runtime)
                implementation(libs.sqldelight.coroutines)
                // Type adapters for primitive columns (e.g. FloatArray for embeddings)
                implementation(libs.sqldelight.primitive.adapters)

                // ── Serialization (kotlinx.serialization) ────────────────────────
                // Used for JSON marshalling of document metadata / embeddings
                implementation(libs.kotlinx.serialization.json)

                // ── Coroutines ────────────────────────────────────────────────────
                implementation(libs.kotlinx.coroutines.core)

                implementation("com.llamatik:library:1.7.0")
            }
            // Ensure SQLDelight generated sources are included
            kotlin.srcDir(file("build/generated/sqldelight/code/AppDatabase/commonMain"))
        }

        commonTest {
            dependencies {
                implementation(libs.kotlin.test)
            }
        }

        androidMain {
            dependencies {
                // Android-specific SQLDelight driver (uses Android SQLite)
                implementation(libs.sqldelight.android.driver)
                // Text extraction — PDF (PDFBox) / DOCX (POI)
                implementation(libs.pdfbox)
                implementation(libs.poi)
            }
        }

        jvmMain {
            dependencies {
                // Desktop (JVM) SQLDelight driver (uses bundled sqlite-jdbc)
                implementation(libs.sqldelight.jvm.driver)
                // Text extraction — PDF (PDFBox) / DOCX (POI)
                implementation(libs.pdfbox)
                implementation(libs.poi)
            }
        }

        getByName("androidDeviceTest") {
            dependencies {
                implementation(libs.androidx.core)
                implementation(libs.androidx.runner)
                implementation(libs.androidx.testExt.junit)
            }
        }
    }

}

// ── SQLDelight database configuration ────────────────────────────────────────
sqldelight {
    databases {
        create("AppDatabase") {
            packageName.set("com.rag.core.db")
            // .sq schema files go in:
            //   core/src/commonMain/sqldelight/com/rag/core/db/
        }
    }
}