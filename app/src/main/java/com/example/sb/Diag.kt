package com.example.sb

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

object Diag {
    private val cmds = listOf(
        "getprop ro.product.model",
        "getprop ro.board.platform",
        "getprop ro.build.version.release",
        "getprop ro.build.version.sdk",
        "cat /proc/asound/cards",
        "which tinymix tinycap tinyplay",
        "ls /vendor/etc | grep -i audio",
        "ls /vendor/etc/audio",
        "tinymix 2>&1 | grep -iE 'capture|loopback|tx_|mic|multimedia' | head -120"
    )

    fun run(a: Activity) {
        Toast.makeText(a, "Root permission allow koro...", Toast.LENGTH_LONG).show()
        Thread {
            val sb = StringBuilder()
            for (c in cmds) {
                sb.append("\n### ").append(c).append("\n")
                try {
                    val p = ProcessBuilder("su", "-c", c)
                        .redirectErrorStream(true).start()
                    sb.append(p.inputStream.bufferedReader().readText())
                    p.waitFor()
                } catch (e: Exception) {
                    sb.append("ERR: ").append(e.message).append("\n")
                }
            }
            val out = sb.toString()
            a.runOnUiThread {
                val cm = a.getSystemService(ClipboardManager::class.java)
                cm.setPrimaryClip(ClipData.newPlainText("diag", out))
                val tv = TextView(a).apply { text = out; textSize = 11f; setPadding(24, 24, 24, 24) }
                AlertDialog.Builder(a)
                    .setTitle("Copy hoye gese, chat-e paste koro")
                    .setView(ScrollView(a).apply { addView(tv) })
                    .setPositiveButton("OK", null).show()
            }
        }.start()
    }
}
