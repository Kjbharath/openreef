package com.openreef.app.openreef

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.telephony.PhoneStateListener
import android.telephony.TelephonyManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.embedding.engine.dart.DartExecutor
import io.flutter.plugin.common.MethodChannel
import android.util.Log

class KenjuAccessibilityService : AccessibilityService() {

    private val TAG = "KenjuAccessibility"
    private val transcriptBuffer = StringBuilder()
    private var isCallActive = false
    private var methodChannel: MethodChannel? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d(TAG, "Service Connected")
        setupTelephonyListener()
        setupFlutterChannel()
    }

    private fun setupFlutterChannel() {
        // We might need to attach to an existing engine or create a background one
        // For simplicity, we'll try to use a static channel or wait for the app to attach
    }

    private fun setupTelephonyListener() {
        val telephonyManager = getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        telephonyManager.listen(object : PhoneStateListener() {
            override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                when (state) {
                    TelephonyManager.CALL_STATE_OFFHOOK -> {
                        Log.d(TAG, "Call Started")
                        isCallActive = true
                        transcriptBuffer.setLength(0)
                    }
                    TelephonyManager.CALL_STATE_IDLE -> {
                        if (isCallActive) {
                            Log.d(TAG, "Call Ended")
                            isCallActive = false
                            sendTranscriptToFlutter()
                        }
                    }
                }
            }
        }, PhoneStateListener.LISTEN_CALL_STATE)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (!isCallActive) return

        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            
            val rootNode = rootInActiveWindow ?: return
            findLiveCaptionText(rootNode)
        }
    }

    private fun findLiveCaptionText(node: AccessibilityNodeInfo) {
        // Live Caption usually has a specific package name or view structure
        // On many devices, it's com.google.android.as
        if (node.packageName == "com.google.android.as") {
            val text = node.text?.toString()
            if (!text.isNullOrBlank()) {
                updateTranscript(text)
            }
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i)
            if (child != null) {
                findLiveCaptionText(child)
            }
        }
    }

    private fun updateTranscript(newText: String) {
        // Basic deduplication/concatenation logic
        // Live Caption often updates the same view with new text
        if (!transcriptBuffer.contains(newText)) {
            transcriptBuffer.append(newText).append(" ")
            Log.d(TAG, "Transcript updated: $newText")
        }
    }

    private fun sendTranscriptToFlutter() {
        val transcript = transcriptBuffer.toString().trim()
        if (transcript.isEmpty()) return

        Log.d(TAG, "Sending transcript: $transcript")
        // In a real implementation, we'd use a Broadcast or a shared MethodChannel
        val intent = Intent("com.openreef.app.CALL_ENDED")
        intent.putExtra("transcript", transcript)
        sendBroadcast(intent)
    }

    override fun onInterrupt() {
        Log.d(TAG, "Service Interrupted")
    }
}
