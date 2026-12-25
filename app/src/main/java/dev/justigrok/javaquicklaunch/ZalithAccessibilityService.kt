package dev.justigrok.javaquicklaunch

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

private const val ZALITH_PACKAGE = "com.movtery.zalithlauncher.v2"
private const val PREFS = "quicklaunch"
private const val KEY_TARGET = "target_profile"

class ZalithAccessibilityService : AccessibilityService() {
    private var lastAttemptAt = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.packageName?.toString() != ZALITH_PACKAGE) return
        val now = System.currentTimeMillis()
        if (now - lastAttemptAt < 700) return
        lastAttemptAt = now

        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val target = prefs.getString(KEY_TARGET, null)?.trim().orEmpty()
        if (target.isBlank()) return

        val root = rootInActiveWindow ?: return
        val match = findExactText(root, target) ?: return
        val launchButton = findLaunchButtonNear(match)
        if (launchButton?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true) {
            prefs.edit().remove(KEY_TARGET).apply()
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
                description.equals(target, ignoreCase = true)) return node
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let(queue::addLast)
            }
        }
        return null
    }

    private fun findLaunchButtonNear(match: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var ancestor: AccessibilityNodeInfo? = match
        repeat(7) {
            val current = ancestor ?: return null
            findClickableLaunch(current)?.let { return it }
            ancestor = current.parent
        }
        return null
    }

    private fun findClickableLaunch(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            val label = listOfNotNull(
                node.text?.toString(),
                node.contentDescription?.toString()
            ).joinToString(" ").lowercase()
            val isLaunch = label == "launch" || label.contains("запустить") ||
                label.contains("играть") || label.contains("launch game")
            if (isLaunch && node.isEnabled && node.isClickable) return node
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let(queue::addLast)
            }
        }
        return null
    }

    override fun onInterrupt() = Unit
}