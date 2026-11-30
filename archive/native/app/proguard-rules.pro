# Compose ships consumer rules in its AARs; a blanket -keep on androidx.compose.**
# would disable R8 entirely (retaining thousands of unused icons from
# material-icons-extended) and is unnecessary. Keep only our own reflective classes.

# Keep our model/data classes (parsed via org.json / SharedPreferences)
-keep class com.investgarden.investgarden.model.** { *; }
-keep class com.investgarden.investgarden.BuildConfig { *; }
