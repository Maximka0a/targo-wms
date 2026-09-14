plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "ru.targo.wms.core.scanner.hw"
    compileSdk {
        version = release(37)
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
    // api: HardwareBarcodeScanner реализует BarcodeScanner и возвращает типы из scanner-api.
    api(project(":core:scanner-api"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
}
