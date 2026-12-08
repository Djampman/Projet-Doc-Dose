plugins {
    id("com.android.application")
}

android {
    namespace = "tn.docanddose"
    compileSdk { version = release(37) }

    defaultConfig {
        applicationId = "tn.docanddose"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "0.1"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation("androidx.recyclerview:recyclerview:1.4.0")
}
