plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "ru.targo.wms.core.scanner.camerax"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    // api, а не implementation: типы этих зависимостей входят в публичную сигнатуру
    // CameraXBarcodeScanner (BarcodeScanner, LifecycleOwner, Preview.SurfaceProvider).
    api(project(":core:scanner-api"))
    api(libs.androidx.camera.core)
    api(libs.androidx.lifecycle.runtime.ktx)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.mlkit.barcode.scanning)
}
