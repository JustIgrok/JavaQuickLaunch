plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "dev.justigrok.javaquicklaunch"
    compileSdk = 35
    defaultConfig {
        applicationId = "dev.justigrok.javaquicklaunch"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "0.2.2-beta"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
