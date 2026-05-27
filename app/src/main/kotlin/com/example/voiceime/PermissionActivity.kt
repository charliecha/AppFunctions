package com.example.voiceime

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.app.Activity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.localbroadcastmanager.content.LocalBroadcastManager

class PermissionActivity : Activity() {

    companion object {
        const val ACTION_PERMISSION_RESULT = "com.example.voiceime.PERMISSION_RESULT"
        const val EXTRA_GRANTED = "granted"
        private const val REQUEST_CODE = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED
        ) {
            broadcast(true)
            finish()
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                REQUEST_CODE
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        if (requestCode == REQUEST_CODE) {
            val granted = grantResults.isNotEmpty() &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED
            broadcast(granted)
        }
        finish()
    }

    private fun broadcast(granted: Boolean) {
        val intent = Intent(ACTION_PERMISSION_RESULT).putExtra(EXTRA_GRANTED, granted)
        LocalBroadcastManager.getInstance(this).sendBroadcast(intent)
    }
}
