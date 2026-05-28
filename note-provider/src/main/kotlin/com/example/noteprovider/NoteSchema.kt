package com.example.noteprovider

import androidx.appfunctions.AppFunctionSchemaDefinition

@AppFunctionSchemaDefinition(
    name = "CREATE_NOTE",
    version = 1,
    category = "actions.intent"
)
interface CreateNoteSchema {
    suspend fun createNote(title: String, content: String?): Long
}

@AppFunctionSchemaDefinition(
    name = "OPEN_NOTE",
    version = 1,
    category = "actions.intent"
)
interface OpenNoteSchema {
    suspend fun openNote(noteId: Long)
}
