package ru.targo.wms.core.feedback.api

enum class FeedbackType {
    SUCCESS,
    ERROR,
    WARNING
}

interface FeedbackPlayer {
    fun play(type: FeedbackType)
    fun release()
}
