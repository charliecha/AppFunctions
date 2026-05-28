package com.example.voiceime

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.util.Log
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class VoiceInputMethodService : InputMethodService() {

    private companion object {
        const val TAG = "VoiceIME_Service"
    }

    private enum class UiState { IDLE, LISTENING, ERROR, DISABLED }

    private lateinit var btnMic: ImageButton
    private lateinit var tvStatus: TextView
    private lateinit var tvPartial: TextView

    private var llmResolver: LlmIntentResolver? = null
    private var recognitionManager: VoiceRecognitionManager? = null
    private var currentState = UiState.IDLE
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val permissionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val granted = intent.getBooleanExtra(PermissionActivity.EXTRA_GRANTED, false)
            if (granted) {
                startRecognition()
            } else {
                updateUiState(UiState.ERROR)
                tvStatus.text = "需要麦克风权限才能使用语音输入"
            }
        }
    }

    override fun onEvaluateInputViewShown(): Boolean = true

    override fun onCreateInputView(): View {
        val view = layoutInflater.inflate(R.layout.voice_keyboard, null)
        btnMic = view.findViewById(R.id.btn_mic)
        tvStatus = view.findViewById(R.id.tv_status)
        tvPartial = view.findViewById(R.id.tv_partial)
        btnMic.setOnClickListener { onMicClick() }
        return view
    }

    override fun onStartInputView(info: android.view.inputmethod.EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        LocalBroadcastManager.getInstance(this).registerReceiver(
            permissionReceiver,
            IntentFilter(PermissionActivity.ACTION_PERMISSION_RESULT)
        )
        if (llmResolver == null) llmResolver = LlmIntentResolver(this)
        recognitionManager = VoiceRecognitionManager(
            context = this,
            onPartial = { text ->
                tvPartial.post { tvPartial.text = text }
            },
            onResult = { text ->
                // Task 5.4: try App Function first, fall back to commitText
                tvPartial.post { tvPartial.text = "" }
                handleRecognitionResult(text)
            },
            onError = { message ->
                tvStatus.post {
                    tvPartial.text = ""
                    updateUiState(UiState.ERROR)
                    tvStatus.text = message
                }
            }
        )
        if (recognitionManager?.isAvailable == false) {
            updateUiState(UiState.DISABLED)
            tvStatus.text = "设备不支持语音识别"
        } else {
            updateUiState(UiState.IDLE)
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        LocalBroadcastManager.getInstance(this).unregisterReceiver(permissionReceiver)
        recognitionManager?.destroy()
        recognitionManager = null
        super.onFinishInputView(finishingInput)
    }

    private fun handleRecognitionResult(text: String) {
        Log.d(TAG, "handleRecognitionResult text='$text' SDK=${Build.VERSION.SDK_INT}")
        scope.launch {
            val intent = llmResolver?.resolve(text)
            Log.d(TAG, "LLM intent=$intent")
            try {
                when (intent) {
                    is AppFunctionIntent.CreateNote -> {
                        Log.d(TAG, "calling AppFunctionCaller.createNote title='${intent.title}'")
                        val id = AppFunctionCaller.createNote(
                            this@VoiceInputMethodService,
                            title = intent.title,
                            content = intent.content,
                        )
                        Log.d(TAG, "createNote returned id=$id")
                        if (id >= 0) {
                            AppFunctionCaller.openNote(this@VoiceInputMethodService, id)
                        } else {
                            Log.w(TAG, "createNote returned negative id, falling back to commitText")
                            commitText(text)
                        }
                    }
                    is AppFunctionIntent.OpenNote -> {
                        Log.d(TAG, "calling AppFunctionCaller.openNote noteId=${intent.noteId}")
                        AppFunctionCaller.openNote(this@VoiceInputMethodService, intent.noteId)
                    }
                    is AppFunctionIntent.None, null -> {
                        Log.d(TAG, "no intent, committing text")
                        commitText(text)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "AppFunction call failed, falling back to commitText", e)
                commitText(text)
            } finally {
                updateUiState(UiState.IDLE)
            }
        }
    }

    private fun commitText(text: String) {
        currentInputConnection?.commitText("$text ", 1)
    }

    private fun onMicClick() {
        // HARDCODE for emulator testing — remove before release
        handleRecognitionResult("创见笔记今天的会议记录")
        return

        when (currentState) {
            UiState.IDLE, UiState.ERROR -> {
                if (hasAudioPermission()) startRecognition() else requestAudioPermission()
            }
            UiState.LISTENING -> {
                recognitionManager?.stop()
                tvPartial.text = ""
                updateUiState(UiState.IDLE)
            }
            UiState.DISABLED -> { /* no-op */ }
        }
    }

    private fun startRecognition() {
        updateUiState(UiState.LISTENING)
        recognitionManager?.start()
    }

    private fun updateUiState(state: UiState) {
        currentState = state
        when (state) {
            UiState.IDLE -> {
                btnMic.isEnabled = true
                btnMic.alpha = 1f
                tvStatus.text = "点击麦克风开始语音输入"
            }
            UiState.LISTENING -> {
                btnMic.isEnabled = true
                btnMic.alpha = 1f
                tvStatus.text = "聆听中…  再次点击取消"
            }
            UiState.ERROR -> {
                btnMic.isEnabled = true
                btnMic.alpha = 1f
            }
            UiState.DISABLED -> {
                btnMic.isEnabled = false
                btnMic.alpha = 0.4f
            }
        }
    }

    private fun hasAudioPermission() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED

    private fun requestAudioPermission() {
        startActivity(Intent(this, PermissionActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }
}
