plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.epf.poc.bindid"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.epf.poc.bindid"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        // Scheme the redirect-session flow listens for — mirrors the iOS POC's
        // ASWebAuthenticationSession callback scheme (Config.callbackURLScheme).
        manifestPlaceholders["redirectScheme"] = "epfbindidpoc"
        manifestPlaceholders["redirectHost"] = "callback"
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

    buildFeatures {
        compose = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // Chrome Custom Tabs — analog to SFSafariViewController (shares Chrome's
    // session/cookie/passkey state).
    implementation("androidx.browser:browser:1.8.0")

    // CameraX + ML Kit barcode scanning for the QR scanner.
    implementation("androidx.camera:camera-core:1.3.4")
    implementation("androidx.camera:camera-camera2:1.3.4")
    implementation("androidx.camera:camera-lifecycle:1.3.4")
    implementation("androidx.camera:camera-view:1.3.4")
    implementation("com.google.mlkit:barcode-scanning:17.3.0")
}
