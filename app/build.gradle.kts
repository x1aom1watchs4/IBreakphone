plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.ibreakphone.game"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.ibreakphone.game"
        minSdk = 23
        targetSdk = 35
        versionCode = 2
        versionName = "2.0-3D"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
