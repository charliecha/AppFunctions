package com.example.voiceime

import android.util.Log

sealed class AppFunctionIntent
data class CreateNoteIntent(val title: String) : AppFunctionIntent()

object IntentParser {
    private const val TAG = "VoiceIME_Intent"
    private val CREATE_NOTE_PREFIXES = listOf(
        "创建笔记", "新建笔记", "记笔记",
        // ASR 同音误字容错
        "创见笔记", "创键笔记", "创健笔记"
    )

    fun parse(text: String): AppFunctionIntent? {
        Log.d(TAG, "parse input='$text'")
        for (prefix in CREATE_NOTE_PREFIXES) {
            if (text.startsWith(prefix)) {
                val title = text.removePrefix(prefix).trim()
                if (title.isNotEmpty()) {
                    Log.d(TAG, "matched prefix='$prefix' title='$title'")
                    return CreateNoteIntent(title)
                }
                Log.d(TAG, "matched prefix='$prefix' but title is empty")
            }
        }
        Log.d(TAG, "no prefix matched, returning null")
        return null
    }
}
