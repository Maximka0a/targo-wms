package ru.targo.wms.di

import com.google.firebase.firestore.FirebaseFirestore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.targo.wms.core.network.datasource.DocumentNetworkDataSource
import ru.targo.wms.core.network.datasource.FirestoreDocumentDataSource
import javax.inject.Singleton

/**
 * В проекте пока нет google-services.json (реальный Firebase-проект не подключён), так что
 * FirebaseFirestore.getInstance() упадёт в рантайме, если что-то реально попытается им
 * воспользоваться. Провайдер зарегистрирован заранее — граф Hilt валиден уже сейчас, а сама
 * инициализация Firebase встанет отдельной задачей, когда появится реальный проект.
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideFirestore(): FirebaseFirestore = FirebaseFirestore.getInstance()

    @Provides
    fun provideDocumentNetworkDataSource(firestore: FirebaseFirestore): DocumentNetworkDataSource =
        FirestoreDocumentDataSource(firestore)
}
