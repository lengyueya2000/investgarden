# Flutter 官方推荐的 R8/ProGuard 规则
# 保留 Flutter 引擎与插件的 JNI 回调类，避免反射/原生调用被混淆移除
-keep class io.flutter.app.** { *; }
-keep class io.flutter.plugin.** { *; }
-keep class io.flutter.util.** { *; }
-keep class io.flutter.view.** { *; }
-keep class io.flutter.** { *; }
-keep class io.flutter.plugins.** { *; }

# 保留原生到 Dart 的 MethodChannel 相关类
-keep class com.investgarden.investgarden.** { *; }

# 忽略缺失的类/方法警告（部分可选依赖）
-dontwarn io.flutter.**
-dontwarn kotlin.**
