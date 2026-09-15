plugins {
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    // api: Flow из этой библиотеки — часть публичной сигнатуры репозиториев.
    api(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
}

kotlin {
    jvmToolchain(11)
}
