plugins {
    id("com.android.application")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.example.noteprovider"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.example.noteprovider"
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

    packaging {
        // Static app_functions_v2.xml in src/main/assets takes precedence; drop KSP-generated copy.
        resources.excludes += "assets/app_functions_v2.xml"
    }
}

ksp {
    arg("room.generateKotlin", "true")
    arg("appfunctions:aggregateAppFunctions", "true")
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")

    // Room
    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // RecyclerView for notes list
    implementation("androidx.recyclerview:recyclerview:1.3.2")

    // App Functions Jetpack library (alpha09: PlatformAppFunctionService, no AEL required)
    implementation("androidx.appfunctions:appfunctions:1.0.0-alpha09")
    implementation("androidx.appfunctions:appfunctions-service:1.0.0-alpha09")
    ksp("androidx.appfunctions:appfunctions-compiler:1.0.0-alpha09")

}
