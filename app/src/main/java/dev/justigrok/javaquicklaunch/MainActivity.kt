package dev.justigrok.javaquicklaunch

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Activity
import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

private const val ZALITH_PACKAGE = "com.movtery.zalithlauncher.v2"
private const val PREFS = "quicklaunch"
private const val KEY_TARGET = "target_profile"

class MainActivity : Activity() {
    private val bg = Color.rgb(13, 9, 22)
    private val panel = Color.rgb(29, 21, 43)
    private val accent = Color.rgb(174, 87, 255)
    private val muted = Color.rgb(184, 166, 207)
    private lateinit var profileName: EditText
    private lateinit var serviceStatus: TextView
    private lateinit var root: LinearLayout
    private lateinit var shortcutStatus: TextView
    private var lastDiagnostic: String = "Пока нет попыток создания ярлыка."

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = 0
        buildScreen()
    }

    override fun onResume() {
        super.onResume()
        if (::serviceStatus.isInitialized) updateServiceStatus()
    }

    private fun buildScreen() {
        val scroll = ScrollView(this).apply { setBackgroundColor(bg) }
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(30))
        }
        scroll.addView(root)
        setContentView(scroll)

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val mark = TextView(this).apply {
            text = "⚡"
            textSize = 34f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = rounded(accent, 18)
        }
        header.addView(mark, LinearLayout.LayoutParams(dp(62), dp(62)))
        val titles = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), 0, 0, 0)
        }
        titles.addView(label("Java QuickLaunch", 24f, Color.WHITE, true))
        titles.addView(label("Быстрый запуск Minecraft Java", 13f, muted))
        header.addView(titles)
        root.addView(header)
        space(root, 22)

        val hero = card()
        hero.orientation = LinearLayout.VERTICAL
        hero.setPadding(dp(18), dp(20), dp(18), dp(20))
        hero.background = rounded(Color.rgb(54, 22, 91), 22)
        hero.addView(label("ЗАПУСК В ОДНО КАСАНИЕ", 12f, Color.rgb(224, 192, 255), true))
        space(hero, 8)
        hero.addView(label("Твоя сборка. Твой ярлык.", 22f, Color.WHITE, true))
        space(hero, 5)
        hero.addView(label("Создай отдельную иконку для любой установленной сборки в Zalith Launcher 2.", 14f, Color.rgb(232, 218, 247)))
        root.addView(hero)
        space(root, 22)

        root.addView(label("МОИ СБОРКИ", 13f, accent, true))
        space(root, 8)
        val editorCard = card()
        editorCard.setPadding(dp(16), dp(14), dp(16), dp(16))
        editorCard.addView(label("Название профиля в Zalith", 15f, Color.WHITE, true))
        space(editorCard, 6)
        profileName = EditText(this).apply {
            hint = "Например: Entrance to Darkness"
            setHintTextColor(Color.rgb(135, 120, 153))
            setTextColor(Color.WHITE)
            textSize = 15f
            setSingleLine(true)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = rounded(Color.rgb(14, 11, 22), 12, Color.rgb(81, 58, 110))
            setText(getSharedPreferences(PREFS, MODE_PRIVATE).getString(KEY_TARGET, ""))
        }
        editorCard.addView(profileName, matchWrap())
        space(editorCard, 12)
        val create = actionButton("＋  Создать ярлык на рабочем столе")
        create.setOnClickListener { createShortcut() }
        editorCard.addView(create, matchWrap())
        space(editorCard, 10)
        shortcutStatus = label("Здесь появится результат создания ярлыка.", 12f, muted)
        editorCard.addView(shortcutStatus)
        space(editorCard, 8)
        val copyDiagnostic = actionButton("Скопировать диагностику")
        copyDiagnostic.setOnClickListener {
            val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            val serviceDiag = getSharedPreferences(PREFS, MODE_PRIVATE).getString("service_diagnostic", "Служба ещё не записывала события.")\n            val fullDiagnostic = "Java QuickLaunch ${BuildConfig.VERSION_NAME}\\nAndroid SDK: ${Build.VERSION.SDK_INT}\\nПроизводитель: ${Build.MANUFACTURER}\\nМодель: ${Build.MODEL}\\n\\n$lastDiagnostic\\n\\nДиагностика службы: $serviceDiag"\n            clipboard.setPrimaryClip(ClipData.newPlainText("Java QuickLaunch diagnostics", fullDiagnostic))
            toast("Диагностика скопирована")
        }
        editorCard.addView(copyDiagnostic, matchWrap())
        root.addView(editorCard)
        space(root, 18)

        val access = card()
        access.setPadding(dp(16), dp(15), dp(16), dp(15))
        access.addView(label("РАЗРЕШЕНИЕ ДЛЯ АВТОЗАПУСКА", 13f, accent, true))
        space(access, 7)
        access.addView(label("Android не разрешает сторонним приложениям напрямую запускать закрытые экраны Zalith. QuickLaunch использует службу специальных возможностей: она находит нужную сборку в интерфейсе лаунчера и нажимает Launch.", 13f, muted))
        space(access, 10)
        serviceStatus = label("", 13f, Color.WHITE, true)
        access.addView(serviceStatus)
        space(access, 10)
        val enable = actionButton("Открыть настройки специальных возможностей")
        enable.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        access.addView(enable, matchWrap())
        root.addView(access)
        space(root, 18)

        val open = actionButton("Открыть Zalith Launcher 2")
        open.setOnClickListener { openZalith() }
        root.addView(open, matchWrap())
        space(root, 20)
        root.addView(label("Как пользоваться", 17f, Color.WHITE, true))
        space(root, 6)
        root.addView(label("1. Включи службу Java QuickLaunch в настройках Android.\n2. Введи точное название сборки, как оно отображается в Zalith.\n3. Создай ярлык и подтверди добавление на рабочий стол.\n4. Нажми на ярлык — QuickLaunch откроет Zalith и попробует запустить выбранную сборку.", 13f, muted))
        space(root, 18)
        root.addView(label("Java QuickLaunch • ${BuildConfig.VERSION_NAME}", 12f, muted).apply { gravity = Gravity.CENTER })
        updateServiceStatus()
    }

    private fun createShortcut() {
        try {
            val name = profileName.text.toString().trim()
            if (name.isBlank()) {
                profileName.error = "Введи точное название сборки"
                return
            }
            if (!isZalithInstalled()) {
                reportShortcut("ОШИБКА: пакет Zalith Launcher 2 не найден.")
                return
            }
            if (Build.VERSION.SDK_INT < 26) {
                reportShortcut("ОШИБКА: для закрепления ярлыков нужен Android 8 или новее.")
                return
            }
            val manager = getSystemService(ShortcutManager::class.java)
            if (manager == null) {
                reportShortcut("ОШИБКА: Android не вернул ShortcutManager.")
                return
            }
            if (!manager.isRequestPinShortcutSupported) {
                reportShortcut("РАБОЧИЙ СТОЛ НЕ ПОДДЕРЖИВАЕТ ЗАКРЕПЛЕНИЕ ЯРЛЫКОВ. Проверь лаунчер по умолчанию. Разрешения автозапуска на это не влияют.")
                return
            }
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(KEY_TARGET, name).apply()
            val intent = Intent(this, QuickLaunchActivity::class.java).apply {
    action = "dev.justigrok.javaquicklaunch.action.LAUNCH_PROFILE"
    putExtra(KEY_TARGET, name)
}
            val shortcut = ShortcutInfo.Builder(this, "zalith_" + name.hashCode().toUInt().toString())
                .setShortLabel(name.take(10))
                .setLongLabel("Запустить сборку: $name")
                .setIcon(Icon.createWithResource(this, R.mipmap.ic_launcher))
                .setIntent(intent)
                .build()
            val accepted = manager.requestPinShortcut(shortcut, null)
            if (accepted) {
                reportShortcut("Android принял запрос для «$name». Рабочий стол должен показать подтверждение. Если окно не появилось и значка нет, запрос, вероятно, игнорирует лаунчер.")
            } else {
                reportShortcut("Android или рабочий стол отклонил запрос на добавление ярлыка.")
            }
        } catch (e: Exception) {
            reportShortcut("ИСКЛЮЧЕНИЕ ПРИ СОЗДАНИИ ЯРЛЫКА:\\n${e.javaClass.name}: ${e.message ?: "без сообщения"}\\n\\n" + e.stackTraceToString().take(3500))
        }
    }

    private fun reportShortcut(message: String) {
        lastDiagnostic = "Java QuickLaunch ${BuildConfig.VERSION_NAME}\\nAndroid SDK: ${Build.VERSION.SDK_INT}\\nПроизводитель: ${Build.MANUFACTURER}\\nМодель: ${Build.MODEL}\\n\\n$message"
        if (::shortcutStatus.isInitialized) shortcutStatus.text = message
        toast(message.lineSequence().first().take(180))
    }

    private fun openZalith() {
        val intent = packageManager.getLaunchIntentForPackage(ZALITH_PACKAGE)
        if (intent == null) toast("Zalith Launcher 2 не найден") else startActivity(intent)
    }

    private fun isZalithInstalled() =
        runCatching { packageManager.getPackageInfo(ZALITH_PACKAGE, 0) }.isSuccess

    private fun updateServiceStatus() {
        val manager = getSystemService(ACCESSIBILITY_SERVICE) as AccessibilityManager
        val enabled = manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { it.resolveInfo.serviceInfo.packageName == packageName &&
                it.resolveInfo.serviceInfo.name == ZalithAccessibilityService::class.java.name }
        serviceStatus.text = if (enabled) "✓ Служба включена" else "○ Служба выключена — автозапуск пока недоступен"
        serviceStatus.setTextColor(if (enabled) Color.rgb(111, 230, 160) else Color.rgb(255, 190, 110))
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(panel, 18)
    }
    private fun label(text: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            setLineSpacing(dp(2).toFloat(), 1f)
        }
    private fun actionButton(text: String) = Button(this).apply {
        this.text = text
        textSize = 14f
        isAllCaps = false
        setTextColor(Color.WHITE)
        background = rounded(accent, 14)
    }
    private fun rounded(color: Int, radius: Int, stroke: Int? = null) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (stroke != null) setStroke(dp(1), stroke)
        }
    private fun matchWrap() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    )
    private fun space(parent: LinearLayout, height: Int) {
        parent.addView(View(this), LinearLayout.LayoutParams(1, dp(height)))
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()
}