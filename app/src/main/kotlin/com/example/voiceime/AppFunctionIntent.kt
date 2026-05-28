package com.example.voiceime

sealed class AppFunctionIntent {
    /** LLM decided to invoke a specific AppFunction with the given params. */
    data class Execute(val schemaType: String, val params: Map<String, Any>) : AppFunctionIntent()
    /** LLM decided no AppFunction matches — fall back to commitText. */
    object None : AppFunctionIntent()
}
