import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.gradle.api.tasks.JavaExec

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {

    implementation(project(":feature"))
    implementation(project(":core"))
    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
}

compose.desktop {
    application {
        mainClass = "org.rag.documentsummarizer.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "org.rag.documentsummarizer"
            packageVersion = "1.0.0"
            modules("java.sql", "java.naming")
        }

        buildTypes.release.proguard {
            configurationFiles.from(project.file("proguard-rules.pro"))
        }
    }
}

// Force CPU-only mode for llama.cpp to avoid Metal GPU SIGABRT on Apple Silicon.
// GGML_NO_METAL=1 is the correct env var; the old GGML_METAL=0 is not recognized.
fun JavaExec.applyNoMetal() {
    environment("GGML_NO_METAL", "1")
    environment("LLAMA_NO_METAL", "1")
    // Also pass as system properties in case llamatik reads them via System.getenv fallback
    jvmArgs("-DGGML_NO_METAL=1", "-DLLAMA_NO_METAL=1")
}

tasks.withType(JavaExec::class.java).configureEach {
    applyNoMetal()
}

afterEvaluate {
    tasks.named("run", JavaExec::class.java).configure { applyNoMetal() }
    tasks.named("hotRun", JavaExec::class.java).configure { applyNoMetal() }
}