package com.example.voiceime

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.inputmethodservice.InputMethodService
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.localbroadcastmanager.content.LocalBroadcastManager

class VoiceInputMethodService : InputMethodService() {

    private enum class UiState { IDLE, LISTENING, ERROR, DISABLED }

    private lateinit var btnMic: ImageButton
    private lateinit var tvStatus: TextView
    private lateinit var tvPartial: TextView

    private var recognitionManager: VoiceRecognitionManager? = null
    private var currentState = UiState.IDLE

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

    // Task 2.1: onCreateInputView
    override fun onCreateInputView(): View {
        val view = layoutInflater.inflate(R.layout.voice_keyboard, null)
        btnMic = view.findViewById(R.id.btn_mic)
        tvStatus = view.findViewById(R.id.tv_status)
        tvPartial = view.findViewById(R.id.tv_partial)

        btnMic.setOnClickListener { onMicClick() }
        return view
    }

    // Task 2.2: lifecycle
    override fun onStartInputView(info: android.view.inputmethod.EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        LocalBroadcastManager.getInstance(this).registerReceiver(
            permissionReceiver,
            IntentFilter(PermissionActivity.ACTION_PERMISSION_RESULT)
        )
        recognitionManager = VoiceRecognitionManager(
            context = this,
            onPartial = { text ->
                tvPartial.post { tvPartial.text = text }
            },
            onResult = { text ->
                commitText(text)
                tvPartial.post {
                    tvPartial.text = ""
                    updateUiState(UiState.IDLE)
                }
            },
            onError = { message ->
                tvStatus.post {
                    tvPartial.text = ""
                    updateUiState(UiState.ERROR)
                    tvStatus.text = message
                }
            }
        )

        // Task 3.4: check ASR availability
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

    // Task 2.3: commitText
    private fun commitText(text: String) {
        currentInputConnection?.commitText("$text ", 1)
    }

    // Task 5.4: mic button logic
    private fun onMicClick() {
        when (currentState) {
            UiState.IDLE, UiState.ERROR -> {
                if (hasAudioPermission()) {
                    startRecognition()
                } else {
                    requestAudioPermission()
                }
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

    // Task 3.2 + 3.3: UI state management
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
                // tvStatus set by caller with specific message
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

    // Task 4.3: request permission via transparent Activity
    private fun requestAudioPermission() {
        val intent = Intent(this, PermissionActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }
}
