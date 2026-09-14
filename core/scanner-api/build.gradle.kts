plugins {
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    // api: SharedFlow/StateFlow из этой библиотеки — часть публичной сигнатуры BarcodeScanner.
    api(libs.kotlinx.coroutines.core)
}

kotlin {
    jvmToolchain(11)
}
