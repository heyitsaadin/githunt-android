package com.githunt.android.crash

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.githunt.android.GitHuntApp
import com.githunt.android.MainActivity
import com.githunt.android.data.settings.AppearanceSkin

/**
 * Shown instead of the app after a crash. Plain Android views on purpose (no Compose, no Glasmio),
 * so this screen can't be taken down by whatever just crashed.
 */
class CrashReportActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val report = CrashLog.pending(this)
        if (report == null) {
            openApp()
            return
        }

        val pad = (16 * resources.displayMetrics.density).toInt()
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            fitsSystemWindows = true
            setPadding(pad, pad, pad, pad)
        }

        fun button(label: String, onClick: () -> Unit) {
            column.addView(
                Button(this).apply {
                    text = label
                    setOnClickListener { onClick() }
                },
            )
        }

        column.addView(
            TextView(this).apply {
                text = "GitHunt crashed last time"
                textSize = 20f
            },
        )
        button("Copy crash log") {
            getSystemService(ClipboardManager::class.java)
                .setPrimaryClip(ClipData.newPlainText("GitHunt crash log", report))
            Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show()
        }
        button("Share crash log") {
            val send = Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, report)
            startActivity(Intent.createChooser(send, "Share crash log"))
        }
        button("Open app") {
            CrashLog.clear(this)
            openApp()
        }
        // Way out of a crash loop without clearing the app's storage.
        button("Open with Android appearance") {
            (application as GitHuntApp).container.appPreferences.setAppearanceSkin(AppearanceSkin.Android)
            CrashLog.clear(this)
            openApp()
        }
        column.addView(
            ScrollView(this).apply {
                addView(
                    TextView(this@CrashReportActivity).apply {
                        text = report
                        textSize = 11f
                        typeface = Typeface.MONOSPACE
                        setTextIsSelectable(true)
                    },
                )
            },
        )
        setContentView(column)
    }

    private fun openApp() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
