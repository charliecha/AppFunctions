package com.example.voiceime

import android.content.Context
import android.util.Log
import androidx.appfunctions.AppFunctionManager
import androidx.appfunctions.AppFunctionSearchSpec
import androidx.appfunctions.metadata.AppFunctionMetadata
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONObject
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class LlmIntentResolver(private val context: Context) {

    private val TAG = "VoiceIME_LLM"

    private data class Config(
        val baseUrl: String,
        val deployment: String,
        val apiVersion: String,
        val apiKey: String,
    )

    private val config: Config? = loadConfig(context)
    private val client = OkHttpClient()

    private fun loadConfig(context: Context): Config? {
        return try {
            val json = context.assets.open("llm_config.json").bufferedReader().readText()
            val obj = JSONObject(json)
            Config(
                baseUrl = obj.getString("baseUrl"),
                deployment = obj.getString("deployment"),
                apiVersion = obj.getString("apiVersion"),
                apiKey = obj.getString("apiKey"),
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load llm_config.json", e)
            null
        }
    }

    suspend fun resolve(text: String): AppFunctionIntent? {
        val cfg = config ?: run {
            Log.w(TAG, "No config, skipping LLM call")
            return null
        }
        return try {
            withTimeout(10_000) {
                val functions = discoverFunctions()
                if (functions.isEmpty()) {
                    Log.w(TAG, "No AppFunctions discovered, skipping LLM call")
                    return@withTimeout null
                }
                callLlm(cfg, text, functions)
            }
        } catch (e: Exception) {
            Log.e(TAG, "LLM call failed", e)
            null
        }
    }

    private suspend fun discoverFunctions(): List<AppFunctionMetadata> {
        val manager = AppFunctionManager.getInstance(context) ?: return emptyList()
        return try {
            withTimeout(5_000) {
                manager.observeAppFunctions(AppFunctionSearchSpec())
                    .first()
                    .flatMap { it.appFunctions }
                    .filter { it.isEnabled }
            }.also { fns ->
                Log.d(TAG, "Discovered ${fns.size} AppFunctions: ${fns.map { "${it.schema?.category}.${it.schema?.name}" }}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "discoverFunctions failed", e)
            emptyList()
        }
    }

    private suspend fun callLlm(
        cfg: Config,
        text: String,
        functions: List<AppFunctionMetadata>,
    ): AppFunctionIntent? {
        val url = "${cfg.baseUrl.trimEnd('/')}/openai/deployments/${cfg.deployment}" +
                "/chat/completions?api-version=${cfg.apiVersion}"

        val systemPrompt = buildSystemPrompt(functions)
        Log.d(TAG, "system prompt:\n$systemPrompt")

        val body = JSONObject().apply {
            put("messages", org.json.JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "system")
                    put("content", systemPrompt)
                })
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", text)
                })
            })
            put("max_completion_tokens", 200)
            put("temperature", 0)
        }.toString()

        val request = Request.Builder()
            .url(url)
            .addHeader("api-key", cfg.apiKey)
            .addHeader("Content-Type", "application/json")
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()

        val responseBody = suspendCancellableCoroutine<String> { cont ->
            val call = client.newCall(request)
            cont.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onResponse(call: Call, response: Response) {
                    val rb = response.body?.string()
                    if (rb != null) cont.resume(rb)
                    else cont.resumeWithException(IOException("Empty response body"))
                }
                override fun onFailure(call: Call, e: IOException) {
                    cont.resumeWithException(e)
                }
            })
        }

        return parseResponse(responseBody, functions)
    }

    private fun buildSystemPrompt(functions: List<AppFunctionMetadata>): String {
        val actionLines = functions.joinToString("\n") { fn ->
            val schemaType = "${fn.schema?.category}.${fn.schema?.name}"
            val paramDesc = fn.parameters.joinToString(", ") { p ->
                val req = if (p.isRequired) "required" else "optional"
                "${p.name} ($req)"
            }
            "- $schemaType: params { $paramDesc }"
        }
        return """
            You are an intent classifier for a voice input method on Android.
            Map the user's speech to one of the available AppFunctions, or "none" if no match.

            Available AppFunctions:
            $actionLines

            Respond ONLY with a JSON object in this format:
            {"action":"<schemaType>","params":{<param key-value pairs>}}
            or {"action":"none"} if no function matches.

            Examples:
            {"action":"actions.intent.CREATE_NOTE","params":{"title":"meeting notes","content":""}}
            {"action":"actions.intent.OPEN_NOTE","params":{"noteId":3}}
            {"action":"none"}
        """.trimIndent()
    }

    private fun parseResponse(
        responseBody: String,
        functions: List<AppFunctionMetadata>,
    ): AppFunctionIntent? {
        return try {
            val root = JSONObject(responseBody)
            val content = root
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
                .trim()
            Log.d(TAG, "LLM content: $content")
            val obj = JSONObject(content)
            val action = obj.getString("action")
            if (action == "none") return null

            // Validate the action is a known discovered function
            val fn = functions.firstOrNull { "${it.schema?.category}.${it.schema?.name}" == action }
            if (fn == null) {
                Log.w(TAG, "LLM returned unknown action '$action', ignoring")
                return null
            }

            val paramsObj = obj.optJSONObject("params") ?: JSONObject()
            val params = mutableMapOf<String, Any>()
            paramsObj.keys().forEach { key ->
                params[key] = paramsObj.get(key)
            }
            AppFunctionIntent.Execute(schemaType = action, params = params)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse LLM response", e)
            null
        }
    }
}
