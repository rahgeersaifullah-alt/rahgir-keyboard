package com.rahgir.keyboard

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast

// صرف مائیک کی اجازت مانگنے کے لیے (کی بورڈ خود اجازت نہیں مانگ سکتا)
class VoiceActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        val ok = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
        Toast.makeText(this, if (ok) "اجازت مل گئی، اب مائیک دوبارہ دبائیں" else "اجازت نہیں ملی", Toast.LENGTH_LONG).show()
        finish()
    }
}
