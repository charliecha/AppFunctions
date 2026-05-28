package com.example.voiceime

sealed class AppFunctionIntent {
    data class CreateNote(val title: String, val content: String = "") : AppFunctionIntent()
    data class OpenNote(val noteId: Long) : AppFunctionIntent()
    object None : AppFunctionIntent()
}
