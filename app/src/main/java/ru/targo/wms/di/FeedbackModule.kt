package ru.targo.wms.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import ru.targo.wms.core.feedback.api.FeedbackPlayer
import ru.targo.wms.core.feedback.impl.AndroidFeedbackPlayer
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FeedbackModule {

    @Provides
    @Singleton
    fun provideFeedbackPlayer(@ApplicationContext context: Context): FeedbackPlayer =
        AndroidFeedbackPlayer(context)
}
