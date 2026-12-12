package com.example.sb

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.media.MediaPlayer
import android.net.Uri
import android.os.IBinder
import android.view.*
import android.widget.*

class FloatingService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var panel: LinearLayout
    private lateinit var body: ScrollView
    private lateinit var list: LinearLayout
    private lateinit var title: Button
    private lateinit var lp: WindowManager.LayoutParams
    private lateinit var store: Store
    private var player: MediaPlayer? = null
    private var collapsed = false

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        store = Store(this)
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("sb", "ZAYA", NotificationManager.IMPORTANCE_LOW))
        val n = Notification.Builder(this, "sb")
            .setContentTitle("ZAYA floating chalu")
            .setSmallIcon(android.R.drawable.ic_media_play).build()
        startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)

        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val d = resources.displayMetrics.density

        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xEE222222.toInt())
            setPadding(8, 8, 8, 8)
        }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val handle = TextView(this).apply {
            text = " ≡ "; textSize = 24f; setTextColor(0xFFFFFFFF.toInt())
        }
        title = Button(this).apply {
            isAllCaps = false
            setOnClickListener {
                val b = store.boards()
                store.current = b[(b.indexOf(store.current) + 1) % b.size]
                render()
            }
        }
        val min = Button(this).apply {
            text = "–"
            setOnClickListener {
                collapsed = !collapsed
                body.visibility = if (collapsed) View.GONE else View.VISIBLE
                title.visibility = if (collapsed) View.GONE else View.VISIBLE
                wm.updateViewLayout(panel, lp)
            }
        }
        val close = Button(this).apply { text = "X"; setOnClickListener { stopSelf() } }
        header.addView(handle)
        header.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(min)
        header.addView(close)

        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        body = ScrollView(this).apply { addView(list) }
        panel.addView(header)
        panel.addView(body, LinearLayout.LayoutParams(-1, (300 * d).toInt()))

        lp = WindowManager.LayoutParams(
            (260 * d).toInt(), WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 40; y = 200 }

        handle.setOnTouchListener(object : View.OnTouchListener {
            var x0 = 0; var y0 = 0; var tx = 0f; var ty = 0f
            override fun onTouch(v: View, e: MotionEvent): Boolean {
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> { x0 = lp.x; y0 = lp.y; tx = e.rawX; ty = e.rawY }
                    MotionEvent.ACTION_MOVE -> {
                        lp.x = x0 + (e.rawX - tx).toInt()
                        lp.y = y0 + (e.rawY - ty).toInt()
                        wm.updateViewLayout(panel, lp)
                    }
                }
                return true
            }
        })

        wm.addView(panel, lp)
        render()
    }

    private fun render() {
        title.text = "▼ " + store.current
        list.removeAllViews()
        store.items(store.current).forEach { s ->
            val (u, n) = s.split("\t")
            list.addView(Button(this).apply {
                text = n; isAllCaps = false
                setOnClickListener { play(Uri.parse(u)) }
            })
        }
    }

    private fun play(u: Uri) {
        try {
            player?.release()
            player = MediaPlayer().apply {
                setDataSource(this@FloatingService, u)
                prepare(); start()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    override fun onDestroy() {
        player?.release()
        if (::panel.isInitialized) wm.removeView(panel)
        super.onDestroy()
    }
}
