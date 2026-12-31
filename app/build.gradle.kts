plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.frostkeys"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.projectxnext"
        minSdk = 26
        targetSdk = 35
        versionCode = 27
        versionName = "27.0"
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

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("org.lsposed.hiddenapibypass:hiddenapibypass:6.1")
}
