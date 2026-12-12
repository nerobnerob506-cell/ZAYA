package com.example.sb

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.provider.Settings
import android.view.ViewGroup
import android.widget.*

class MainActivity : Activity() {
    private lateinit var list: LinearLayout
    private lateinit var boardBtn: Button
    private lateinit var store: Store
    private var player: MediaPlayer? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        store = Store(this)
        if (Build.VERSION.SDK_INT >= 33)
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 2)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 96, 32, 32)
        }
        boardBtn = Button(this).apply {
            isAllCaps = false
            setOnClickListener {
                val bs = store.boards()
                AlertDialog.Builder(this@MainActivity)
                    .setItems(bs.toTypedArray()) { _, i -> store.current = bs[i]; render() }
                    .show()
            }
        }
        val newBoard = Button(this).apply {
            text = "+ Notun Board"
            setOnClickListener {
                val et = EditText(this@MainActivity)
                AlertDialog.Builder(this@MainActivity).setTitle("Board-er nam")
                    .setView(et)
                    .setPositiveButton("OK") { _, _ ->
                        val n = et.text.toString().trim()
                        if (n.isNotEmpty()) { store.addBoard(n); render() }
                    }.show()
            }
        }
        val delBoard = Button(this).apply {
            text = "Ei Board delete koro"
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Delete: ${store.current}?")
                    .setPositiveButton("Hya") { _, _ -> store.deleteBoard(store.current); render() }
                    .setNegativeButton("Na", null).show()
            }
        }
        val add = Button(this).apply {
            text = "+ MP3 add koro"
            setOnClickListener {
                val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    type = "audio/*"
                    addCategory(Intent.CATEGORY_OPENABLE)
                    addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
                        Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivityForResult(i, 1)
            }
        }
        val float = Button(this).apply {
            text = "Floating window chalu koro"
            setOnClickListener { startFloating() }
        }
        val diag = Button(this).apply {
            text = "Diagnostic (root)"
            setOnClickListener { Diag.run(this@MainActivity) }
        }
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        listOf(boardBtn, newBoard, delBoard, add, float, diag).forEach { root.addView(it) }
        root.addView(ScrollView(this).apply { addView(list) },
            ViewGroup.LayoutParams(-1, -1))
        setContentView(root)
        render()
    }

    private fun startFloating() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "\"Display over other apps\" allow koro, tarpor abar button chapo",
                Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")))
        } else {
            startForegroundService(Intent(this, FloatingService::class.java))
            moveTaskToBack(true)
        }
    }

    override fun onActivityResult(rc: Int, res: Int, d: Intent?) {
        val uri = d?.data ?: return
        if (rc != 1 || res != RESULT_OK) return
        contentResolver.takePersistableUriPermission(
            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        var name = "Sound"
        contentResolver.query(uri, null, null, null, null)?.use {
            if (it.moveToFirst()) {
                val c = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (c >= 0) name = it.getString(c)
            }
        }
        val l = store.items(store.current)
        l.add("$uri\t$name"); store.saveItems(store.current, l); render()
    }

    private fun render() {
        boardBtn.text = "Board: ${store.current}  ▼"
        list.removeAllViews()
        val cur = store.current
        val l = store.items(cur)
        l.forEachIndexed { idx, s ->
            val (u, n) = s.split("\t")
            list.addView(Button(this).apply {
                text = n; isAllCaps = false
                setOnClickListener { play(Uri.parse(u)) }
                setOnLongClickListener {
                    l.removeAt(idx); store.saveItems(cur, l); render(); true
                }
            })
        }
    }

    private fun play(u: Uri) {
        try {
            player?.release()
            player = MediaPlayer().apply {
                setDataSource(this@MainActivity, u)
                prepare(); start()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}
