// File 3 v3: app/build.gradle.kts (Vosk library ke saath)
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.babu.sara"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.babu.sara"
        minSdk = 26
        targetSdk = 34
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
        versionName = "0.3"
        ndk {
            abiFilters.add("arm64-v8a")
        }
    }

    signingConfigs {
        create("sara") {
            storeFile = file("../keystore/sara.jks")
            storePassword = "sara123456"
            keyAlias = "sara"
            keyPassword = "sara123456"
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("sara")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("com.alphacephei:vosk-android:0.3.75")
}
