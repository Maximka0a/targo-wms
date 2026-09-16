plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "ru.targo.wms.core.data"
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
    // api: типы обоих модулей — часть публичных сигнатур репозиториев и мапперов.
    api(project(":core:domain"))
    api(project(":core:database"))

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
