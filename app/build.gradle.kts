plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.easyhome.launcher"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.easyhome.launcher"
        minSdk = 24
        // WifiManager.setWifiEnabled is refused for an app process when targetSdk is 29
        // or higher. `cmd wifi` only works as the shell user, so this app stays on 28
        // and calls setWifiEnabled itself. Do not raise this or the toggle dies, and
        // do not open a Wi-Fi panel instead. Keep in step with WifiEnable.MAX_TARGET_SDK.
        targetSdk = 28
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    testImplementation("junit:junit:4.13.2")
}
