import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

val secretsPropertiesFile = rootProject.file("secrets.properties")
val secretsProperties = Properties()
if (secretsPropertiesFile.exists()) {
    secretsProperties.load(FileInputStream(secretsPropertiesFile))
}

android {
    namespace = "com.alexvt.tabletclockscreen"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.alexvt.tabletclockscreen"
        minSdk = 33
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        // Blank if not defined
        buildConfigField("String", "OPEN_WEATHER_MAP_API_KEY", secretsProperties["OPEN_WEATHER_MAP_API_KEY"]?.let { "\"$it\"" } ?: "\"\"")
        buildConfigField("String", "WEATHER_LATITUDE", secretsProperties["WEATHER_LATITUDE"]?.let { "\"$it\"" } ?: "\"\"")
        buildConfigField("String", "WEATHER_LONGITUDE", secretsProperties["WEATHER_LONGITUDE"]?.let { "\"$it\"" } ?: "\"\"")
    }

    signingConfigs {
        create("release") {
            storeFile =
                if (secretsPropertiesFile.exists()) rootProject.file(secretsProperties["SIGNING_KEYSTORE_LOCATION"] as String) else null
            storePassword = secretsProperties["SIGNING_KEYSTORE_PASSWORD"] as String
            keyAlias = secretsProperties["SIGNING_KEY_ALIAS"] as String
            keyPassword = secretsProperties["SIGNING_KEY_PASSWORD"] as String
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs["release"]
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
        }
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.ktx)
}
