// app/build.gradle.kts : Kotlin 1.9.20 + AGP 8.13.2
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// ---- قيم التوقيع: متغيرات بيئة أولاً، ثم keystore.properties المحلي (غير مرفوع) ----
val keystoreProps = Properties()
rootProject.file("keystore.properties").takeIf { it.isFile }?.inputStream()?.use { keystoreProps.load(it) }

fun signingValue(name: String): String? =
    (System.getenv(name) ?: keystoreProps.getProperty(name))?.trim()?.takeIf { it.isNotEmpty() }

val releaseKeystorePath = signingValue("KEYSTORE_PATH")
val releaseKeystorePassword = signingValue("KEYSTORE_PASSWORD")
val releaseKeyAlias = signingValue("KEY_ALIAS")
val releaseKeyPassword = signingValue("KEY_PASSWORD")

val missingSigningValues = buildList {
    if (releaseKeystorePath == null) add("KEYSTORE_PATH")
    if (releaseKeystorePassword == null) add("KEYSTORE_PASSWORD")
    if (releaseKeyAlias == null) add("KEY_ALIAS")
    if (releaseKeyPassword == null) add("KEY_PASSWORD")
}
val releaseKeystoreFile = releaseKeystorePath?.let { rootProject.file(it) }
val signingProblem: String? = when {
    missingSigningValues.isNotEmpty() ->
        "missing ${missingSigningValues.joinToString(", ")}"
    releaseKeystoreFile?.isFile != true ->
        "KEYSTORE_PATH does not point to an existing file ($releaseKeystorePath)"
    else -> null
}

// ---- الإصدار: متغيرات اختيارية يضبطها سير العمل من الوسم ----
val releaseVersionName = System.getenv("VERSION_NAME")?.trim()?.takeIf { it.isNotEmpty() } ?: "1.0"
val releaseVersionCode = System.getenv("VERSION_CODE")?.trim()?.toIntOrNull() ?: 1

android {
    namespace = "com.velo"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.velo"
        minSdk = 26
        targetSdk = 34
        versionCode = releaseVersionCode
        versionName = releaseVersionName
    }
    buildFeatures { compose = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.4" }   // يطابق Kotlin 1.9.20
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    signingConfigs {
        if (signingProblem == null) {
            create("release") {
                storeFile = releaseKeystoreFile
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (signingProblem == null) signingConfig = signingConfigs.getByName("release")
        }
    }
}

// Debug لا يتأثر بغياب قيم التوقيع؛ release يفشل برسالة واضحة.
// بعد التجميع يُعاد تسمية APK إلى Velo-<versionName>.apk
tasks.matching { it.name == "assembleRelease" }.configureEach {
    doFirst {
        signingProblem?.let { problem ->
            throw GradleException(
                "Release signing is not configured ($problem). " +
                    "Provide KEYSTORE_PATH, KEYSTORE_PASSWORD, KEY_ALIAS, and KEY_PASSWORD " +
                    "as environment variables or in keystore.properties at the project root.",
            )
        }
    }
    doLast {
        val apkDir = layout.buildDirectory.dir("outputs/apk/release").get().asFile
        val defaultApk = apkDir.resolve("app-release.apk")
        val namedApk = apkDir.resolve("Velo-$releaseVersionName.apk")
        if (defaultApk.isFile) {
            namedApk.delete()
            if (!defaultApk.renameTo(namedApk)) {
                throw GradleException("Could not rename ${defaultApk.name} to ${namedApk.name}")
            }
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.02.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.activity:activity-compose:1.8.2")
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.7.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0")
    implementation("androidx.savedstate:savedstate-ktx:1.2.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.0")
    implementation("androidx.datastore:datastore-preferences:1.0.0")

    testImplementation("junit:junit:4.13.2")
}
