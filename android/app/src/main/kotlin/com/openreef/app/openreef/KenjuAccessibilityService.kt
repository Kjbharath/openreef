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
import android.os.Build
import android.telephony.TelephonyCallback
import java.util.concurrent.Executor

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
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            telephonyManager.registerTelephonyCallback(mainExecutor, object : TelephonyCallback(), TelephonyCallback.CallStateListener {
                override fun onCallStateChanged(state: Int) {
                    handleCallState(state)
                }
            })
        } else {
            @Suppress("DEPRECATION")
            telephonyManager.listen(object : PhoneStateListener() {
                override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                    handleCallState(state)
                }
            }, PhoneStateListener.LISTEN_CALL_STATE)
        }
    }

    private fun handleCallState(state: Int) {
        when (state) {
            TelephonyManager.CALL_STATE_OFFHOOK -> {
                Log.d(TAG, "Call Started (OFFHOOK)")
                isCallActive = true
                transcriptBuffer.setLength(0)
            }
            TelephonyManager.CALL_STATE_IDLE -> {
                if (isCallActive) {
                    Log.d(TAG, "Call Ended (IDLE)")
                    isCallActive = false
                    sendTranscriptToFlutter()
                }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (!isCallActive) return

        val pkgName = event.packageName?.toString() ?: "unknown"
        Log.d(TAG, "Accessibility Event: type=${event.eventType} package=$pkgName")

        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            
            val currentWindows = windows
            Log.d(TAG, "Searching through ${currentWindows.size} windows")
            
            // Search all windows, not just the active one
            for (window in currentWindows) {
                val rootNode = window.root ?: continue
                findLiveCaptionText(rootNode)
            }
        }
    }

    private fun findLiveCaptionText(node: AccessibilityNodeInfo) {
        val pkgName = node.packageName?.toString() ?: ""
        
        // Listen to known Live Caption providers or specific view IDs
        val viewId = node.viewIdResourceName ?: ""
        val isLiveCaptionProvider = pkgName == "com.google.android.as" || 
                                    pkgName == "com.google.audio.hearing.visualization.accessibility.scribe" ||
                                    pkgName == "com.samsung.android.visionintelligence" ||
                                    viewId.contains("live_caption_text")

        if (isLiveCaptionProvider) {
            val text = node.text?.toString() ?: ""
            val contentDescription = node.contentDescription?.toString() ?: ""
            val hintText = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) node.hintText?.toString() ?: "" else ""
            
            if (text.isNotEmpty() || contentDescription.isNotEmpty() || hintText.isNotEmpty()) {
                Log.d(TAG, "FOUND NODE TEXT: package=$pkgName viewId=$viewId text='$text' desc='$contentDescription' hint='$hintText'")
            }
            
            if (text.isNotBlank()) {
                updateTranscript(text)
            } else if (contentDescription.isNotBlank()) {
                updateTranscript(contentDescription)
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
