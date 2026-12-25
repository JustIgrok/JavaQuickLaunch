package dev.justigrok.javaquicklaunch

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

private const val ZALITH_PACKAGE = "com.movtery.zalithlauncher.v2"
private const val PREFS = "quicklaunch"
private const val KEY_TARGET = "target_profile"
private const val RETRY_INTERVAL_MS = 800L

class ZalithAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var polling = false
    private var lastAttemptAt = 0L

    private val retryRunnable = object : Runnable {
        override fun run() {
            val target = pendingTarget()
            if (target.isBlank()) {
                polling = false
                return
            }

            tryLaunchTarget(target)
            if (pendingTarget().isNotBlank()) {
                handler.postDelayed(this, RETRY_INTERVAL_MS)
            } else {
                polling = false
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        startPolling()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.packageName?.toString() == ZALITH_PACKAGE) {
            tryLaunchTarget(pendingTarget())
            startPolling()
        }
    }

    private fun pendingTarget(): String =
        getSharedPreferences(PREFS, MODE_PRIVATE)
            .getString(KEY_TARGET, null)
            ?.trim()
            .orEmpty()

    private fun startPolling() {
        if (polling || pendingTarget().isBlank()) return
        polling = true
        handler.removeCallbacks(retryRunnable)
        handler.post(retryRunnable)
    }

    private fun tryLaunchTarget(target: String) {
        if (target.isBlank()) return

        val now = System.currentTimeMillis()
        if (now - lastAttemptAt < 350L) return
        lastAttemptAt = now

        val root = rootInActiveWindow ?: return
        if (root.packageName?.toString() != ZALITH_PACKAGE) return

        val match = findExactText(root, target) ?: return
        val launchButton = findLaunchButtonNear(match)
        if (launchButton?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true) {
            getSharedPreferences(PREFS, MODE_PRIVATE)
                .edit()
                .remove(KEY_TARGET)
                .apply()
            handler.removeCallbacks(retryRunnable)
            polling = false
        }
    }

    private fun findExactText(root: AccessibilityNodeInfo, target: String): AccessibilityNodeInfo? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            val text = node.text?.toString()?.trim()
            val description = node.contentDescription?.toString()?.trim()
            if (text.equals(target, ignoreCase = true) ||
                description.equals(target, ignoreCase = true)
            ) return node

            for (i in 0 until node.childCount) {
                node.getChild(i)?.let(queue::addLast)
            }
        }
        return null
    }

    private fun findLaunchButtonNear(match: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var ancestor: AccessibilityNodeInfo? = match
        repeat(12) {
            val current = ancestor ?: return null
            findLaunchControl(current)?.let { return it }
            ancestor = current.parent
        }
        return null
    }

    private fun findLaunchControl(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            val label = listOfNotNull(
                node.text?.toString(),
                node.contentDescription?.toString()
            ).joinToString(" ").trim().lowercase()

            val isLaunch = listOf(
                "launch", "launch game", "play", "start",
                "запустить", "запуск", "играть", "старт"
            ).any { label == it || label.contains(it) }

            if (isLaunch && node.isEnabled) {
                if (node.isClickable) return node
                var parent = node.parent
                repeat(4) {
                    val candidate = parent ?: return@repeat
                    if (candidate.isClickable && candidate.isEnabled) return candidate
                    parent = candidate.parent
                }
            }

            for (i in 0 until node.childCount) {
                node.getChild(i)?.let(queue::addLast)
            }
        }
        return null
    }

    override fun onInterrupt() {
        handler.removeCallbacks(retryRunnable)
        polling = false
    }

    override fun onDestroy() {
        handler.removeCallbacks(retryRunnable)
        super.onDestroy()
    }
}
