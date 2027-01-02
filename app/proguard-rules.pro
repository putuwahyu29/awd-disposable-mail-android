# Targeted R8 keep rules for Awd Disposable Mail.
# AndroidX WorkManager, App Startup, Core, and Compose bundle their own consumer
# ProGuard rules, so only app-specific reflective entry points are kept here.

-keepattributes SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile

# App entry points referenced by AndroidManifest or WorkManager reflection
-keep class com.awd.disposablemail.AwdMailApplication { <init>(); }
-keep class com.awd.disposablemail.MainActivity { <init>(); }
-keep class com.awd.disposablemail.PollWorker {
    <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class com.awd.disposablemail.UpdateWorker {
    <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Optional WorkManager LiveData references not bundled in this app
-dontwarn androidx.lifecycle.MediatorLiveData
-dontwarn androidx.lifecycle.Transformations
