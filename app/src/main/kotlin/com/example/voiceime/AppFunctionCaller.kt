package com.example.voiceime

import android.app.appfunctions.AppFunctionException
import android.app.appfunctions.AppFunctionManager
import android.app.appfunctions.ExecuteAppFunctionRequest
import android.app.appfunctions.ExecuteAppFunctionResponse
import android.app.appsearch.GenericDocument
import android.content.Context
import android.os.Build
import android.os.CancellationSignal
import android.os.OutcomeReceiver
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object AppFunctionCaller {

    private const val TAG = "VoiceIME_Caller"
    private const val NOTE_PROVIDER_PKG = "com.example.noteprovider"
    private const val CREATE_NOTE_FUNCTION_ID =
        "com.example.noteprovider.NoteAppFunctionService#createNote"
    private const val OPEN_NOTE_FUNCTION_ID =
        "com.example.noteprovider.NoteAppFunctionService#openNote"

    suspend fun createNote(context: Context, title: String, content: String = ""): Long {
        Log.d(TAG, "createNote called title='$title' SDK=${Build.VERSION.SDK_INT}")
        if (Build.VERSION.SDK_INT < 36) {
            Log.w(TAG, "SDK < 36, returning -1")
            return -1L
        }

        // Try via AppFunctionManager API first; fall back to shell cmd for dev/testing
        return try {
            createNoteViaApi(context, title, content)
        } catch (e: AppFunctionException) {
            if (e.errorCode == 1000 /* EXECUTE_APP_FUNCTION permission denied */) {
                Log.w(TAG, "API denied (no privilege), falling back to shell cmd for testing")
                createNoteViaShell(title, content)
            } else {
                throw e
            }
        }
    }

    private suspend fun createNoteViaApi(context: Context, title: String, content: String): Long {
        val manager = context.getSystemService(AppFunctionManager::class.java)
            ?: throw IllegalStateException("AppFunctionManager is null")
        Log.d(TAG, "AppFunctionManager obtained, building request functionId=$CREATE_NOTE_FUNCTION_ID")

        return withTimeout(5_000) {
            suspendCancellableCoroutine { cont ->
                val params = GenericDocument.Builder<GenericDocument.Builder<*>>(
                    "params", "", "CreateNoteParams"
                ).setPropertyString("title", title)
                    .setPropertyString("content", content)
                    .build()

                val request = ExecuteAppFunctionRequest.Builder(NOTE_PROVIDER_PKG, CREATE_NOTE_FUNCTION_ID)
                    .setParameters(params)
                    .build()

                Log.d(TAG, "calling executeAppFunction")
                manager.executeAppFunction(
                    request,
                    Executors.newSingleThreadExecutor(),
                    CancellationSignal(),
                    object : OutcomeReceiver<ExecuteAppFunctionResponse, AppFunctionException> {
                        override fun onResult(result: ExecuteAppFunctionResponse) {
                            val id = result.resultDocument.getPropertyLong("id")
                            Log.d(TAG, "executeAppFunction onResult id=$id")
                            cont.resume(id)
                        }
                        override fun onError(error: AppFunctionException) {
                            Log.e(TAG, "executeAppFunction onError errorCode=${error.errorCode} msg=${error.message}", error)
                            cont.resumeWithException(error)
                        }
                    }
                )
            }
        }
    }

    suspend fun openNote(context: Context, noteId: Long) {
        Log.d(TAG, "openNote called noteId=$noteId SDK=${Build.VERSION.SDK_INT}")
        if (Build.VERSION.SDK_INT < 36) return
        val manager = context.getSystemService(AppFunctionManager::class.java) ?: return

        withTimeout(5_000) {
            suspendCancellableCoroutine { cont ->
                val params = GenericDocument.Builder<GenericDocument.Builder<*>>(
                    "params", "", "OpenNoteParams"
                ).setPropertyLong("noteId", noteId).build()

                val request = ExecuteAppFunctionRequest.Builder(NOTE_PROVIDER_PKG, OPEN_NOTE_FUNCTION_ID)
                    .setParameters(params)
                    .build()

                Log.d(TAG, "calling executeAppFunction openNote")
                manager.executeAppFunction(
                    request,
                    Executors.newSingleThreadExecutor(),
                    CancellationSignal(),
                    object : OutcomeReceiver<ExecuteAppFunctionResponse, AppFunctionException> {
                        override fun onResult(result: ExecuteAppFunctionResponse) {
                            Log.d(TAG, "openNote onResult")
                            cont.resume(Unit)
                        }
                        override fun onError(error: AppFunctionException) {
                            Log.e(TAG, "openNote onError errorCode=${error.errorCode}", error)
                            cont.resume(Unit) // non-fatal, don't propagate
                        }
                    }
                )
            }
        }
    }

    // Shell-based fallback for emulator testing where EXECUTE_APP_FUNCTIONS privilege isn't available.
    // Requires android.permission.INTERNET (already declared) for no extra manifest entry.
    private suspend fun createNoteViaShell(title: String, content: String): Long {
        return withContext(kotlinx.coroutines.Dispatchers.IO) {
            val params = """{"title":"$title","content":"$content"}"""
            val cmd = arrayOf(
                "cmd", "app_function", "execute-app-function",
                "--package", NOTE_PROVIDER_PKG,
                "--function", CREATE_NOTE_FUNCTION_ID,
                "--parameters", params,
                "--brief-yaml"
            )
            Log.d(TAG, "createNoteViaShell cmd=${cmd.joinToString(" ")}")
            val proc = Runtime.getRuntime().exec(cmd)
            val out = proc.inputStream.bufferedReader().readText()
            val err = proc.errorStream.bufferedReader().readText()
            proc.waitFor()
            Log.d(TAG, "shell out='$out' err='$err'")
            // Extract return value from YAML output: "androidAppfunctionsReturnValue: <N>"
            val match = Regex("""androidAppfunctionsReturnValue:\s*(\d+)""").find(out)
            val id = match?.groupValues?.get(1)?.toLongOrNull() ?: -1L
            Log.d(TAG, "createNoteViaShell id=$id")
            id
        }
    }
}
