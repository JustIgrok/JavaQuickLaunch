package dev.justigrok.javaquicklaunch

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

private const val ZALITH_PACKAGE = "com.movtery.zalithlauncher.v2"
private const val PREFS = "quicklaunch"
private const val KEY_TARGET = "target_profile"
private const val KEY_SERVICE_DIAG = "service_diagnostic"
private const val RETRY_INTERVAL_MS = 900L

class ZalithAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var polling = false
    private var lastAttemptAt = 0L
    private var lastDiagnostic = ""
    private var lastEventSignature = ""

    override fun onServiceConnected() {
        super.onServiceConnected()
        record("Служба подключена Android.")
        startPolling()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val eventPackage = event.packageName?.toString().orEmpty()
        val signature = eventPackage + " / event=" + event.eventType
        if (signature != lastEventSignature) {
            lastEventSignature = signature
            record("Accessibility event: " + signature)
        }
        if (eventPackage == ZALITH_PACKAGE) {
            val target = pendingTarget()
            if (target.isNotBlank()) {
                record("Получено событие Zalith: type=${event.eventType}. Ищу «$target».")
                tryLaunchTarget(target)
                startPolling()
            }
        }
    }

    private fun pendingTarget(): String =
        getSharedPreferences(PREFS, MODE_PRIVATE)
            .getString(KEY_TARGET, null)
            ?.trim()
            .orEmpty()

    private fun record(message: String) {
        if (message == lastDiagnostic) return
        lastDiagnostic = message
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val oldHistory = prefs.getString(KEY_SERVICE_DIAG, "").orEmpty()
        val entry = System.currentTimeMillis().toString() + ": " + message
        val history = (oldHistory.split("\n").filter { it.isNotBlank() } + entry)
            .takeLast(20).joinToString("\n")
        prefs.edit().putString(KEY_SERVICE_DIAG, history).apply()
    }

    private fun startPolling() {
        if (polling || pendingTarget().isBlank()) return
        polling = true
        handler.removeCallbacks(retryRunnable)
        handler.post(retryRunnable)
    }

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

    private fun tryLaunchTarget(target: String) {
        if (target.isBlank()) return
        val now = System.currentTimeMillis()
        if (now - lastAttemptAt < 700L) return
        lastAttemptAt = now

        val root = rootInActiveWindow
        if (root == null) {
            record("Ожидаю окно Zalith: rootInActiveWindow=null.")
            return
        }
        val rootPackage = root.packageName?.toString().orEmpty()
        if (rootPackage != ZALITH_PACKAGE) {
            record("Активное окно принадлежит «$rootPackage», а не Zalith.")
            return
        }

        val match = findProfileNode(root, target)
        if (match == null) {
            record("Окно Zalith доступно, но профиль «$target» не найден в дереве доступности.")
            return
        }

        val launchButton = findLaunchButtonNear(match)
        if (launchButton == null) {
            record("Профиль «$target» найден, но кнопка запуска рядом с ним не найдена.")
            return
        }

        val clicked = launchButton.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        record("Профиль «$target» найден. Нажатие кнопки запуска: $clicked.")
        if (clicked) {
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .remove(KEY_TARGET)
                .apply()
            handler.removeCallbacks(retryRunnable)
            polling = false
        }
    }

    private fun findProfileNode(root: AccessibilityNodeInfo, target: String): AccessibilityNodeInfo? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        val normalizedTarget = target.trim().lowercase()
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            val labels = listOfNotNull(
                node.text?.toString()?.trim(),
                node.contentDescription?.toString()?.trim()
            ).map { it.lowercase() }

            if (labels.any { it == normalizedTarget }) return node
            if (normalizedTarget.length >= 3 &&
                labels.any { it.contains(normalizedTarget) || normalizedTarget.contains(it) && it.length >= 3 }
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
                for (i in 0 until 4) {
                    val candidate = parent ?: break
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
        record("Служба прервана Android.")
    }

    override fun onDestroy() {
        handler.removeCallbacks(retryRunnable)
        super.onDestroy()
    }
}
