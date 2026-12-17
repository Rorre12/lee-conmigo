plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.leeconmigo.app"
    compileSdk { version = release(37) }

    defaultConfig {
        applicationId = "com.leeconmigo.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 14
        versionName = "0.9.2"
        // Teléfonos actuales, teléfonos viejos de 32 bits y el emulador.
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildTypes {
        release {
            // Se firma con la llave de pruebas: sirve para instalar, no para publicar.
            // Sin recortar código (plan 3.3, regla 7): Vosk y JNA buscan sus clases por nombre y fallarían.
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    // El revisor "lint" no está en esta PC y pediría internet. Quitar esta línea cuando se pueda descargar.
    lint { checkReleaseBuilds = false }
    buildFeatures { compose = true }
    androidResources { noCompress += listOf("ogg", "ttf") }
    testOptions { unitTests.isReturnDefaultValues = true }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation("com.alphacephei:vosk-android:0.3.75@aar")
    implementation("net.java.dev.jna:jna:5.18.1@aar")
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
