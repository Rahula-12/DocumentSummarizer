# ProGuard / R8 rules for DocumentSummarizer Android app

# Keep line numbers for crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Native JNI methods (llm-engine llama.cpp bindings)
-keepclasseswithmembernames class * {
    native <methods>;
}
-keep class com.rag.llmengine.** { *; }

# SQLDelight generated database, queries, and models
-keep class app.cash.sqldelight.** { *; }
-keep class com.rag.core.db.** { *; }

# kotlinx.serialization
-keepattributes *Annotation*,InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.rag.core.**$$serializer { *; }
-keepclassmembers class com.rag.core.** {
    *** Companion;
}
-keepclasseswithmembers class com.rag.core.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# PDFBox-Android & Apache POI (DOCX extraction)
-keep class com.tom_roush.pdfbox.** { *; }
-keep class org.apache.poi.** { *; }
-keep class org.apache.xmlbeans.** { *; }
-keep class org.openxmlformats.schemas.** { *; }
-dontwarn com.tom_roush.pdfbox.**
-dontwarn org.apache.poi.**
-dontwarn org.apache.xmlbeans.**
-dontwarn org.openxmlformats.schemas.**
-dontwarn java.awt.**
-dontwarn javax.imageio.**
-dontwarn javax.xml.stream.**

-dontwarn aQute.bnd.annotation.baseline.BaselineIgnore
-dontwarn aQute.bnd.annotation.spi.ServiceConsumer
-dontwarn aQute.bnd.annotation.spi.ServiceProvider
-dontwarn edu.umd.cs.findbugs.annotations.Nullable
-dontwarn edu.umd.cs.findbugs.annotations.SuppressFBWarnings
-dontwarn org.osgi.framework.Bundle
-dontwarn org.osgi.framework.BundleContext
-dontwarn org.osgi.framework.FrameworkUtil
-dontwarn org.osgi.framework.ServiceReference