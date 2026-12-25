package dev.justigrok.javaquicklaunch

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

private const val ZALITH_PACKAGE = "com.movtery.zalithlauncher.v2"
private const val ZALITH_SPLASH = "com.movtery.zalithlauncher.ui.activities.SplashActivity"

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var profileName: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(32, 48, 32, 32)
        }
        root.addView(TextView(this).apply {
            text = "Java QuickLaunch"
            textSize = 26f
        })
        root.addView(TextView(this).apply {
            text = "Ярлыки для сборок Minecraft Java в Zalith Launcher 2"
            textSize = 16f
            setPadding(0, 16, 0, 24)
        })
        status = TextView(this).apply { textSize = 16f }
        root.addView(status)
        profileName = EditText(this).apply {
            hint = "Название сборки, например SkyBlock"
            setSingleLine(true)
        }
        root.addView(profileName, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        root.addView(Button(this).apply {
            text = "Создать ярлык"
            setOnClickListener { pinLauncherShortcut() }
        })
        root.addView(Button(this).apply {
            text = "Открыть Zalith"
            setOnClickListener { openZalith() }
        })
        root.addView(TextView(this).apply {
            text = "\nВажно: текущий официальный Zalith экспортирует экран запуска, но не предоставляет подтверждённый внешний интерфейс для выбора профиля. Поэтому прототип пока умеет открыть Zalith; автоматический запуск конкретной сборки требует отдельного совместимого интерфейса."
            textSize = 14f
        })
        setContentView(root)
        refreshStatus()
    }

    private fun isZalithInstalled(): Boolean =
        runCatching { packageManager.getPackageInfo(ZALITH_PACKAGE, 0) }.isSuccess

    private fun refreshStatus() {
        status.text = if (isZalithInstalled()) {
            "✓ Zalith Launcher 2 обнаружен"
        } else {
            "✕ Zalith Launcher 2 не найден"
        }
    }

    private fun openZalith() {
        val intent = packageManager.getLaunchIntentForPackage(ZALITH_PACKAGE)
        if (intent == null) {
            Toast.makeText(this, "Сначала установи Zalith Launcher 2", Toast.LENGTH_LONG).show()
        } else {
            startActivity(intent)
        }
    }

    private fun pinLauncherShortcut() {
        val name = profileName.text.toString().trim()
        if (name.isBlank()) {
            profileName.error = "Введи название сборки"
            return
        }
        if (!isZalithInstalled()) {
            Toast.makeText(this, "Zalith Launcher 2 не установлен", Toast.LENGTH_LONG).show()
            return
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            Toast.makeText(this, "Для закрепления ярлыков нужен Android 8 или новее", Toast.LENGTH_LONG).show()
            return
        }
        val manager = getSystemService(ShortcutManager::class.java)
        if (manager == null || !manager.isRequestPinShortcutSupported) {
            Toast.makeText(this, "Рабочий стол не поддерживает закрепление ярлыков", Toast.LENGTH_LONG).show()
            return
        }

        // SplashActivity is exported by Zalith. The profile name is metadata for our
        // shortcut only; current upstream Zalith does not consume an external profile ID.
        val launchIntent = Intent().setComponent(ComponentName(ZALITH_PACKAGE, ZALITH_SPLASH))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra("java_quicklaunch_profile_label", name)

        val shortcut = ShortcutInfo.Builder(this, "zalith_" + name.hashCode().toUInt().toString())
            .setShortLabel(name.take(10))
            .setLongLabel("Открыть Zalith: $name")
            .setIcon(Icon.createWithResource(this, android.R.drawable.ic_media_play))
            .setIntent(launchIntent)
            .build()

        val accepted = manager.requestPinShortcut(shortcut, null)
        Toast.makeText(
            this,
            if (accepted) "Запрос на добавление ярлыка отправлен" else "Не удалось создать ярлык",
            Toast.LENGTH_LONG
        ).show()
    }
}
