plugins {
    id("com.android.application")
}

android {
    namespace = "com.example.voiceime"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.voiceime"
        minSdk = 21
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        jvmToolchain(17)
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.localbroadcastmanager:localbroadcastmanager:1.1.0")
    // App Functions caller uses framework android.app.appfunctions API directly
}
