package com.example.noteprovider

import android.content.Intent
import android.util.Log
import androidx.appfunctions.AppFunctionContext
import androidx.appfunctions.service.AppFunction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class NoteAppFunctionService {

    companion object {
        const val TAG = "NoteProvider_Service"
        const val EXTRA_NOTE_ID = "note_id"
    }

    @AppFunction
    suspend fun openNote(appFunctionContext: AppFunctionContext, noteId: Long) {
        Log.d(TAG, "openNote called noteId=$noteId")
        val intent = Intent(appFunctionContext.context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_NOTE_ID, noteId)
        }
        appFunctionContext.context.startActivity(intent)
    }

    @AppFunction
    suspend fun createNote(appFunctionContext: AppFunctionContext, title: String, content: String? = null): Long {
        Log.d(TAG, "createNote called title='$title' content='$content'")

        if (title.isBlank()) {
            Log.w(TAG, "title is blank, throwing exception")
            throw IllegalArgumentException("title must not be empty")
        }

        return withContext(Dispatchers.IO) {
            try {
                val id = NoteDatabase.get(appFunctionContext.context).noteDao()
                    .insert(Note(title = title, content = content ?: ""))
                Log.d(TAG, "Room insert success id=$id")
                id
            } catch (e: Exception) {
                Log.e(TAG, "Room insert failed", e)
                throw e
            }
        }
    }
}
