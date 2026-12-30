plugins {
    id("com.android.application")
}

android {
    namespace = "com.fflagmanager.mobile"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.fflagmanager.mobile"
        minSdk = 24
        targetSdk = 36
        versionCode = 101
        versionName = "1.0.1"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("androidx.webkit:webkit:1.18.0")
}
