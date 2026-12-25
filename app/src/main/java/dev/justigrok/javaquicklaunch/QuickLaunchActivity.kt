package dev.justigrok.javaquicklaunch

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast

private const val ZALITH_PACKAGE = "com.movtery.zalithlauncher.v2"
private const val PREFS = "quicklaunch"
private const val KEY_TARGET = "target_profile"

class QuickLaunchActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val target = intent.getStringExtra(KEY_TARGET)?.trim().orEmpty()
        if (target.isNotBlank()) {
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(KEY_TARGET, target).apply()
        }
        val launch = packageManager.getLaunchIntentForPackage(ZALITH_PACKAGE)
        if (launch == null) {
            Toast.makeText(this, "Zalith Launcher 2 не найден", Toast.LENGTH_LONG).show()
        } else {
            startActivity(launch)
            Toast.makeText(this, "Ищу сборку: $target", Toast.LENGTH_SHORT).show()
        }
        finish()
    }
}