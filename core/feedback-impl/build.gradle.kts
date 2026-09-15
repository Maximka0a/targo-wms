plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "ru.targo.wms.core.feedback.impl"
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
    // api: AndroidFeedbackPlayer реализует FeedbackPlayer из этой библиотеки.
    api(project(":core:feedback-api"))

    implementation(libs.androidx.core.ktx)
}
