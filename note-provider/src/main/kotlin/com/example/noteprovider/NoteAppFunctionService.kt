package com.example.noteprovider

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.util.Log
import androidx.appfunctions.AppFunctionContext
import androidx.appfunctions.service.AppFunction
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class NoteAppFunctionService {

    companion object {
        const val TAG = "NoteProvider_Service"
        const val EXTRA_NOTE_ID = "note_id"
        private const val CHANNEL_ID = "note_actions"
        private const val NOTIF_ID = 1001
    }

    @AppFunction
    suspend fun openNote(appFunctionContext: AppFunctionContext, noteId: Long) {
        Log.d(TAG, "openNote called noteId=$noteId")
        val ctx = appFunctionContext.context

        val intent = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_NOTE_ID, noteId)
        }
        val pi = PendingIntent.getActivity(
            ctx, noteId.toInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "笔记操作", NotificationManager.IMPORTANCE_HIGH)
            )
        }

        val notif = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_edit)
            .setContentTitle("笔记已创建")
            .setContentText("点击查看笔记列表")
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()

        nm.notify(NOTIF_ID, notif)
        Log.d(TAG, "openNote posted notification")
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
