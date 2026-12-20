// File 3 v2: app/build.gradle.kts (pakka signing key aur badhta version)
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
        versionName = "0.2"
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
