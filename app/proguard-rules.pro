# Preserve attributes and source line numbers for clean crash stack traces
-keepattributes *Annotation*, InnerClasses, Signature, SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile

# Kotlinx Serialization
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep @kotlinx.serialization.Serializable class ** { *; }
-keepclassmembers class ** {
    @kotlinx.serialization.SerialName <fields>;
}
-keepnames enum com.moc.calendar.**

# Keep Room entities, DAOs, database & AppCompat/WorkManager/Receivers/Widgets
-keep class com.moc.calendar.data.local.** { *; }
-keep class * extends androidx.room.RoomDatabase
-keep class * extends android.content.BroadcastReceiver
-keep class * extends androidx.work.ListenableWorker
-keep class * extends android.appwidget.AppWidgetProvider
-keepclassmembers class * extends android.appwidget.AppWidgetProvider { *; }
