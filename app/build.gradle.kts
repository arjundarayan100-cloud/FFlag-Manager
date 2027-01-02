plugins {
    id("com.android.application")
}

android {
    buildFeatures {
        aidl = true
    }

    namespace = "com.fflagmanager.mobile"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.fflagmanager.mobile"
        minSdk = 24
        targetSdk = 36
        versionCode = 103
        versionName = "1.2.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("androidx.webkit:webkit:1.18.0")
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
}
