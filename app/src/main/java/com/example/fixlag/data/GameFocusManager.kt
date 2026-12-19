package com.example.fixlag.data

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings

/**
 * Real Android Do Not Disturb (Game Focus) controller.
 * Uses official NotificationManager policy APIs with zero overlays during gameplay.
 */
object GameFocusManager {

    private var previousFilter: Int? = null

    fun hasPolicyAccess(context: Context): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        return nm.isNotificationPolicyAccessGranted
    }

    fun openPolicySettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    /**
     * Enables Do Not Disturb (priority-only) silently before launching the game.
     * Remembers the user's previous filter so it can be restored cleanly on disconnect.
     */
    fun enableDndIfPermitted(context: Context): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        if (!nm.isNotificationPolicyAccessGranted) return false
        return runCatching {
            if (previousFilter == null) {
                previousFilter = nm.currentInterruptionFilter
            }
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
            true
        }.getOrDefault(false)
    }

    /**
     * Restores the interruption filter that was active before Game Focus enabled DND.
     */
    fun restorePreviousFilter(context: Context) {
        val prev = previousFilter ?: return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (!nm.isNotificationPolicyAccessGranted) {
            previousFilter = null
            return
        }
        runCatching {
            nm.setInterruptionFilter(prev)
        }
        previousFilter = null
    }
}
