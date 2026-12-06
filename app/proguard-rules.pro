# App entry points and BuildConfig
-keep public class com.readawake.reader.MainActivity { *; }
-keep public class com.readawake.reader.ReadAwakeApp { *; }
-keep public class com.readawake.reader.AppContainer { *; }
-keep public class com.readawake.reader.BuildConfig { *; }

# ViewModels and ViewModelProvider.Factory constructors
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keep class * implements androidx.lifecycle.ViewModelProvider$Factory {
    <init>(...);
    public androidx.lifecycle.ViewModel create(...);
}

# Room entities, DAOs, converters, and generated database implementations
-keep class com.readawake.reader.data.local.** { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase { *; }
-keepclassmembers class * implements com.readawake.reader.data.local.BookDao { *; }
-keepclassmembers class * implements com.readawake.reader.data.local.ReadingSessionDao { *; }
-keepclassmembers class * implements com.readawake.reader.data.local.BookmarkDao { *; }
-keepclassmembers class * implements com.readawake.reader.data.local.HighlightDao { *; }
-keepclassmembers class * implements com.readawake.reader.data.local.PdfAnnotationDao { *; }
-keepclassmembers class * implements com.readawake.reader.data.local.FlashcardDao { *; }
-keepclassmembers class * implements com.readawake.reader.data.local.CoverPageDao { *; }

# DataStore Preferences
-keep class androidx.datastore.** { *; }
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite { *; }

# AndroidX Biometric
-keep class androidx.biometric.** { *; }
-dontwarn androidx.biometric.**

# Backup, export & domain models
-keep class com.readawake.reader.data.backup.** { *; }
-keep class com.readawake.reader.domain.PdfFitMode { *; }
-keep class com.readawake.reader.domain.PdfScrollMode { *; }
-keep class com.readawake.reader.domain.PdfRotation { *; }
-keep class com.readawake.reader.domain.PdfViewingState { *; }

# PDFBox-Android (pure Java PDF text extraction)
-keep class com.tom_roush.pdfbox.** { *; }
-keep class org.apache.pdfbox.** { *; }
-keepattributes Signature,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations
-dontwarn com.tom_roush.pdfbox.**
-dontwarn org.apache.pdfbox.**
-dontwarn org.apache.fontbox.**
-dontwarn com.gemalto.jp2.**
-dontwarn org.bouncycastle.**
-dontwarn org.apache.commons.**
-dontwarn org.apache.avalon.framework.logger.**
-dontwarn org.apache.log.**
-dontwarn java.awt.**
-dontwarn javax.imageio.**
-dontwarn javax.xml.bind.**
