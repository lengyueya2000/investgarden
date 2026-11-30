import java.util.Properties

plugins {
    id("com.android.application")
    // The Flutter Gradle Plugin must be applied after the Android and Kotlin Gradle plugins.
    id("dev.flutter.flutter-gradle-plugin")
}

// 正式签名：keystore 与密码存放于未入库的 local.properties（Flutter 工程根目录）。
// Gradle 的 rootProject 是 android/，Flutter 工程根目录为其上一级。
val flutterRoot = rootProject.file("..").canonicalFile
val localProperties = Properties().apply {
    val f = File(flutterRoot, "local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val relKeystore = localProperties.getProperty("releaseKeystore")
val relStorePass = localProperties.getProperty("releaseStorePassword")
val relAlias = localProperties.getProperty("releaseKeyAlias")
val relKeyPass = localProperties.getProperty("releaseKeyPassword")
val hasReleaseSigning = listOf(relKeystore, relStorePass, relAlias, relKeyPass)
    .all { !it.isNullOrBlank() } && File(flutterRoot, relKeystore).exists()

android {
    namespace = "com.investgarden.investgarden"
    compileSdk = flutter.compileSdkVersion
    ndkVersion = flutter.ndkVersion

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    defaultConfig {
        applicationId = "com.investgarden.investgarden"
        // You can update the following values to match your application needs.
        // For more information, see: https://flutter.dev/to/review-gradle-config.
        minSdk = flutter.minSdkVersion
        targetSdk = flutter.targetSdkVersion
        // Uses the version code from pubspec.yaml. When using split APKs, 1000 * ABI_VERSION
        // is added automatically by Flutter. (https://developer.android.com/studio/build/configure-apk-splits#configure-APK-versions)
        // You can force using the value of versionCode by specifying the `-P force-version-code-ignoring-abi=true`
        // flag during build.
        versionCode = flutter.versionCode
        versionName = flutter.versionName
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = File(flutterRoot, relKeystore)
                storePassword = relStorePass
                keyAlias = relAlias
                keyPassword = relKeyPass
            }
        }
    }

    buildTypes {
        release {
            // 正式密钥；未配置凭据时回退 debug 签名，便于本地/CI 无密钥构建。
            signingConfig = if (hasReleaseSigning) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
    }
}

flutter {
    source = "../.."
}
