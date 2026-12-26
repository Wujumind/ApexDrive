plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.apexdrive.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.apexdrive.app"
        minSdk = 26
        targetSdk = 35
        val propCode = project.findProperty("appVersionCode")?.toString()?.toIntOrNull() ?: 2
        val propName = project.findProperty("appVersionName")?.toString() ?: "1.0.1"
        versionCode = propCode
        versionName = propName

        buildConfigField("String", "GITHUB_REPO", "\"Wujumind/ApexDrive\"")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("ota") {
            storeFile = file("apexdrive-ota.keystore")
            storePassword = System.getenv("APEXDRIVE_STORE_PASSWORD") ?: "apexdrive_ota_2026"
            keyAlias = System.getenv("APEXDRIVE_KEY_ALIAS") ?: "apexdrive"
            keyPassword = System.getenv("APEXDRIVE_KEY_PASSWORD") ?: "apexdrive_ota_2026"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("ota")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("ota")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.8.2")

    // Lifecycle & ViewModel
    implementation("androidx.lifecycle:lifecycle-runtime-ktx-android:2.9.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose-android:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose-android:2.9.4")

    // Jetpack Compose (Material 3 + Icons)
    implementation("androidx.compose.ui:ui-android:1.10.4")
    implementation("androidx.compose.ui:ui-graphics-android:1.10.4")
    implementation("androidx.compose.ui:ui-tooling-preview-android:1.10.4")
    implementation("androidx.compose.foundation:foundation-android:1.10.4")
    implementation("androidx.compose.animation:animation-android:1.10.4")
    implementation("androidx.compose.material3:material3-android:1.4.0")
    implementation("androidx.compose.material:material-icons-core-android:1.7.8")
    implementation("androidx.compose.material:material-icons-extended-android:1.7.8")

    // Coroutines, Networking (Smartcar API), JSON
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.google.code.gson:gson:2.11.0")

    // Android Auto (Jetpack Car App Library)
    implementation("androidx.car.app:app:1.7.0")
    implementation("androidx.car.app:app-projected:1.7.0")

    debugImplementation("androidx.compose.ui:ui-tooling-android:1.10.4")
    debugImplementation("androidx.compose.ui:ui-test-manifest:1.10.4")

    testImplementation("junit:junit:4.13.2")
}
