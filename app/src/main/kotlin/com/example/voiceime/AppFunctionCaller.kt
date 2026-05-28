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
import androidx.appfunctions.AppFunctionSearchSpec
import androidx.appfunctions.metadata.AppFunctionMetadata
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object AppFunctionCaller {

    private const val TAG = "VoiceIME_Caller"
    private const val SCHEMA_CREATE_NOTE = "actions.intent.CREATE_NOTE"
    private const val SCHEMA_OPEN_NOTE = "actions.intent.OPEN_NOTE"

    /** Generic executor: resolves function by schemaType, builds params from map, executes. */
    suspend fun executeFunction(context: Context, schemaType: String, params: Map<String, Any>): Boolean {
        Log.d(TAG, "executeFunction schemaType='$schemaType' params=$params SDK=${Build.VERSION.SDK_INT}")
        if (Build.VERSION.SDK_INT < 36) return false

        val fn = resolveFunction(context, schemaType) ?: return false

        return try {
            val docBuilder = GenericDocument.Builder<GenericDocument.Builder<*>>("params", "", "${schemaType.substringAfterLast('.')}Params")
            for ((key, value) in params) {
                when (value) {
                    is String -> docBuilder.setPropertyString(key, value)
                    is Long -> docBuilder.setPropertyLong(key, value)
                    is Int -> docBuilder.setPropertyLong(key, value.toLong())
                    is Double -> docBuilder.setPropertyDouble(key, value)
                    is Boolean -> docBuilder.setPropertyBoolean(key, value)
                    // org.json returns Integer for small numbers — handle explicitly
                    else -> if (value.javaClass.name == "java.lang.Integer") {
                        docBuilder.setPropertyLong(key, (value as Number).toLong())
                    } else {
                        docBuilder.setPropertyString(key, value.toString())
                    }
                }
            }
            val request = ExecuteAppFunctionRequest.Builder(fn.packageName, fn.id)
                .setParameters(docBuilder.build())
                .build()
            val manager = context.getSystemService(AppFunctionManager::class.java) ?: return false
            val response = withTimeout(5_000) {
                suspendCancellableCoroutine<ExecuteAppFunctionResponse> { cont ->
                    manager.executeAppFunction(
                        request,
                        Executors.newSingleThreadExecutor(),
                        CancellationSignal(),
                        object : OutcomeReceiver<ExecuteAppFunctionResponse, AppFunctionException> {
                            override fun onResult(result: ExecuteAppFunctionResponse) {
                                cont.resume(result)
                            }
                            override fun onError(error: AppFunctionException) {
                                cont.resumeWithException(error)
                            }
                        }
                    )
                }
            }
            // After CREATE_NOTE, refresh the note list. The response id is always 0 due to
            // hidden API restrictions on ExecuteAppFunctionResponse, so pass -1 to openNote
            // to trigger a list refresh without highlighting a wrong entry.
            if (schemaType == SCHEMA_CREATE_NOTE) {
                Log.d(TAG, "executeFunction CREATE_NOTE done, opening note list")
                openNote(context, -1L)
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "executeFunction failed for $schemaType", e)
            false
        }
    }

    suspend fun createNote(context: Context, title: String, content: String = ""): Long {
        Log.d(TAG, "createNote title='$title' SDK=${Build.VERSION.SDK_INT}")
        if (Build.VERSION.SDK_INT < 36) return -1L

        val fn = resolveFunction(context, SCHEMA_CREATE_NOTE) ?: return -1L

        return try {
            val params = GenericDocument.Builder<GenericDocument.Builder<*>>(
                "params", "", "CreateNoteParams"
            ).setPropertyString("title", title)
                .setPropertyString("content", content)
                .build()
            val request = ExecuteAppFunctionRequest.Builder(fn.packageName, fn.id)
                .setParameters(params)
                .build()
            val manager = context.getSystemService(AppFunctionManager::class.java)
                ?: return -1L
            val id = withTimeout(5_000) {
                suspendCancellableCoroutine { cont ->
                    manager.executeAppFunction(
                        request,
                        Executors.newSingleThreadExecutor(),
                        CancellationSignal(),
                        object : OutcomeReceiver<ExecuteAppFunctionResponse, AppFunctionException> {
                            override fun onResult(result: ExecuteAppFunctionResponse) {
                                cont.resume(result.resultDocument.getPropertyLong("id"))
                            }
                            override fun onError(error: AppFunctionException) {
                                cont.resumeWithException(error)
                            }
                        }
                    )
                }
            }
            Log.d(TAG, "createNote id=$id")
            id
        } catch (e: Exception) {
            Log.e(TAG, "createNote failed", e)
            -1L
        }
    }

    suspend fun openNote(context: Context, noteId: Long) {
        Log.d(TAG, "openNote noteId=$noteId SDK=${Build.VERSION.SDK_INT}")
        if (Build.VERSION.SDK_INT < 36) return

        val fn = resolveFunction(context, SCHEMA_OPEN_NOTE) ?: return

        try {
            val params = GenericDocument.Builder<GenericDocument.Builder<*>>(
                "params", "", "OpenNoteParams"
            ).setPropertyLong("noteId", noteId).build()
            val request = ExecuteAppFunctionRequest.Builder(fn.packageName, fn.id)
                .setParameters(params)
                .build()
            val manager = context.getSystemService(AppFunctionManager::class.java) ?: return
            withTimeout(5_000) {
                suspendCancellableCoroutine<Unit> { cont ->
                    manager.executeAppFunction(
                        request,
                        Executors.newSingleThreadExecutor(),
                        CancellationSignal(),
                        object : OutcomeReceiver<ExecuteAppFunctionResponse, AppFunctionException> {
                            override fun onResult(result: ExecuteAppFunctionResponse) {
                                cont.resume(Unit)
                            }
                            override fun onError(error: AppFunctionException) {
                                cont.resume(Unit) // non-fatal
                            }
                        }
                    )
                }
            }
            Log.d(TAG, "openNote done")
        } catch (e: Exception) {
            Log.e(TAG, "openNote failed", e)
        }
    }

    private suspend fun resolveFunction(context: Context, schemaType: String): AppFunctionMetadata? {
        // schemaType = "actions.intent.CREATE_NOTE" → category="actions.intent", name="CREATE_NOTE"
        val dot = schemaType.lastIndexOf('.')
        val category = schemaType.substring(0, dot)
        val name = schemaType.substring(dot + 1)
        val spec = AppFunctionSearchSpec(schemaCategory = category, schemaName = name)
        val manager = androidx.appfunctions.AppFunctionManager.getInstance(context)
            ?: return null
        return try {
            withTimeout(5_000) {
                manager.observeAppFunctions(spec)
                    .first()
                    .flatMap { it.appFunctions }
                    .firstOrNull()
            }.also { fn ->
                if (fn == null) Log.w(TAG, "resolveFunction: no provider for $schemaType")
                else Log.d(TAG, "resolveFunction: ${fn.packageName}#${fn.id}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "resolveFunction failed for $schemaType", e)
            null
        }
    }
}
