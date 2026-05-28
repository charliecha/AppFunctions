plugins {
    id("com.android.application")
}

android {
    namespace = "com.example.voiceime"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.example.voiceime"
        minSdk = 36
        targetSdk = 37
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
    implementation("androidx.appfunctions:appfunctions:1.0.0-alpha09")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
}
