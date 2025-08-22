package com.mcortesdev.doomscrollrescuer.ui

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class ReelBlockerService : AccessibilityService() {

    private val TAG = "ReelBlockerService"
    private lateinit var prefs: SharedPreferences
    private val handler = Handler(Looper.getMainLooper())
    @Volatile private var backPending = false
    private var backRunnable: Runnable? = null
    private val BACK_COOLDOWN_MS = 1000L

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = getSharedPreferences("blocker_prefs", Context.MODE_PRIVATE)
        Log.d(TAG, "Servicio conectado (detector mínimo).")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return

        // Only care about Instagram, YouTube and TikTok
        if (pkg !in listOf("com.instagram.android", "com.google.android.youtube", "com.zhiliaoapp.musically", "com.ss.android.ugc.trill")) return

        val shouldBlock = when (pkg) {
            "com.instagram.android" -> prefs.getBoolean("block_instagram", false)
            "com.google.android.youtube" -> prefs.getBoolean("block_youtube", false)
            "com.zhiliaoapp.musically", "com.ss.android.ugc.trill" -> prefs.getBoolean("block_tiktok", false)
            else -> false
        }
        if (!shouldBlock) return

        val root = rootInActiveWindow ?: return

        when (pkg) {
            "com.instagram.android" -> {
                // Detect Reels by SeekBar presence
                val evClass = event.className?.toString() ?: ""
                val source = event.source
                val seekBarDetected = evClass.contains("SeekBar", ignoreCase = true)
                        || source?.className?.toString()?.contains("SeekBar", true) == true
                        || containsSeekBarInTree(root)

                if (seekBarDetected) {
                    Log.i(TAG, "SeekBar detectado en Instagram -> probable Reels. Ejecutando BACK en 500ms.")
                    tryPerformBack(100L, immediate = false)
                }
            }
            "com.google.android.youtube" -> {
                // Keep the simple existing detection for Shorts
                val hasShorts = root.findAccessibilityNodeInfosByViewId("com.google.android.youtube:id/shorts_player").isNotEmpty()
                        || root.findAccessibilityNodeInfosByViewId("com.google.android.youtube:id/reel_watch_player").isNotEmpty()
                if (hasShorts) {
                    Log.i(TAG, "Detectado Shorts en YouTube -> realizando BACK inmediato.")
                    tryPerformBack(100L, immediate = true)
                }
            }
            "com.zhiliaoapp.musically", "com.ss.android.ugc.trill" -> {
                // Keep the simple TikTok detection (tabs 'Para ti'/'Siguiendo')
                val forYou = root.findAccessibilityNodeInfosByText("Para ti").any { it.isSelected }
                val following = root.findAccessibilityNodeInfosByText("Siguiendo").any { it.isSelected }
                if (forYou || following) {
                    Log.i(TAG, "Detectado feed de TikTok -> intentando redirigir a Bandeja de entrada.")
                    performTikTokRedirect(root)
                }
            }
        }
    }

    private fun containsSeekBarInTree(node: AccessibilityNodeInfo?): Boolean {
        if (node == null) return false
        try {
            if (node.className?.toString()?.contains("SeekBar", true) == true) return true
            for (i in 0 until node.childCount) {
                val c = node.getChild(i) ?: continue
                val found = containsSeekBarInTree(c)
                c.recycle()
                if (found) return true
            }
        } catch (_: Exception) {}
        return false
    }

    private fun performTikTokRedirect(root: AccessibilityNodeInfo) {
        val inbox = root.findAccessibilityNodeInfosByText("Bandeja de entrada")
            .firstOrNull { it.isClickable }
        if (inbox != null) {
            inbox.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            Log.i(TAG, "Pulsado botón Bandeja de entrada en TikTok.")
        } else {
            Log.i(TAG, "No se encontró Bandeja de entrada -> BACK inmediato.")
            tryPerformBack(0L, immediate = true)
        }
    }

    private fun tryPerformBack(delayMs: Long, immediate: Boolean) {
        // If a back is already pending/in cooldown, skip
        if (backPending) {
            Log.d(TAG, "Back already pending; skipping request")
            return
        }
        backPending = true

        // Define runnable that performs the back and schedules cooldown end
        backRunnable = Runnable {
            try {
                performGlobalAction(GLOBAL_ACTION_BACK)
                Log.i(TAG, "BACK ejecutado")
            } catch (e: Exception) {
                Log.w(TAG, "Error BACK: ${e.message}")
            }
            // keep backPending true for cooldown period after execution
            handler.postDelayed({
                backPending = false
                Log.d(TAG, "Back cooldown ended")
            }, BACK_COOLDOWN_MS)
        }

        if (immediate || delayMs <= 0L) {
            handler.post(backRunnable!!)
        } else {
            handler.postDelayed(backRunnable!!, delayMs)
        }
    }

    override fun onInterrupt() { Log.w(TAG, "Servicio de accesibilidad interrumpido") }
}