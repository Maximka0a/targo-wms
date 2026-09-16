plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "ru.targo.wms.core.network"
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
    // api: DocumentStatus/DocumentType — часть публичной сигнатуры DocumentNetworkDataSource.
    api(project(":core:domain"))

    // api: FirestoreDocumentDataSource принимает FirebaseFirestore в публичном конструкторе.
    api(platform(libs.firebase.bom))
    api(libs.firebase.firestore)

    implementation(libs.kotlinx.coroutines.play.services)

    testImplementation(libs.junit)
}
