plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.uberassistant.hk"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.uberassistant.hk"
        minSdk = 26
        targetSdk = 33
        versionCode = 1
        versionName = "1.0-test"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
