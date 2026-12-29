package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.example.MainActivity
import com.example.data.model.LockMode

/**
 * In-process lock enforcement bridge updated by TaskLockRepository whenever lock state,
 * lock mode, or selected apps change. Never reads screen content or collects personal data.
 */
object LockEnforcementState {
    @Volatile
    var isLocked: Boolean = true

    @Volatile
    var lockMode: LockMode = LockMode.ALL_APPS

    @Volatile
    var blockedPackages: Set<String> = emptySet()

    @Volatile
    var lastRedirectMillis: Long = 0L
}

class TaskLockAccessibilityService : AccessibilityService() {

    private val systemExemptPrefixes = listOf(
        "com.android.systemui",
        "com.android.settings",
        "com.android.phone",
        "com.android.dialer",
        "com.google.android.dialer",
        "com.android.emergency",
        "com.android.inputmethod",
        "com.google.android.inputmethod",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
    )

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        if (!LockEnforcementState.isLocked) return

        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return
        if (isSystemOrEmergencyPackage(pkg)) return
        if (isHomeLauncher(pkg)) return

        val shouldBlock = when (LockEnforcementState.lockMode) {
            LockMode.ALL_APPS -> true
            LockMode.SELECTED_APPS -> pkg in LockEnforcementState.blockedPackages
        }
        if (!shouldBlock) return

        val now = System.currentTimeMillis()
        if (now - LockEnforcementState.lastRedirectMillis < 750L) return
        LockEnforcementState.lastRedirectMillis = now

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_BLOCKED_PACKAGE, pkg)
        }
        startActivity(intent)
    }

    override fun onInterrupt() = Unit

    private fun isSystemOrEmergencyPackage(pkg: String): Boolean {
        return systemExemptPrefixes.any { pkg.startsWith(it) }
    }

    private fun isHomeLauncher(pkg: String): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolveInfo = packageManager.resolveActivity(intent, 0)
        return resolveInfo?.activityInfo?.packageName == pkg
    }

    companion object {
        const val EXTRA_BLOCKED_PACKAGE = "extra_blocked_package"
    }
}
