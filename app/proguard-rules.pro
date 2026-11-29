# Keep Compose runtime metadata used via reflection
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**

# Keep our model/data classes (parsed via org.json / SharedPreferences)
-keep class com.investgarden.investgarden.model.** { *; }
-keep class com.investgarden.investgarden.BuildConfig { *; }
