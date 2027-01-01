package ai.venice.aimoverlay

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private var panel: View? = null
    private var stats: TextView? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WindowManager::class.java)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xCC101018.toInt())
            setPadding(24, 24, 24, 24)
        }
        stats = TextView(this).apply {
            setTextColor(0xFFB9C7FF.toInt())
            text = "STELLAR\nfps --\nlag --"
        }
        root.addView(stats)

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 40; y = 120 }

        var ox = 0
        var oy = 0
        var downX = 0f
        var downY = 0f
        root.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX; downY = e.rawY; ox = lp.x; oy = lp.y; true
                }
                MotionEvent.ACTION_MOVE -> {
                    lp.x = ox + (e.rawX - downX).toInt()
                    lp.y = oy + (e.rawY - downY).toInt()
                    wm.updateViewLayout(root, lp); true
                }
                else -> false
            }
        }

        panel = root
        wm.addView(root, lp)

        CaptureService.onStats = { fps, lag ->
            stats?.post { stats?.text = "STELLAR\nfps $fps\nlag ${lag}ms" }
        }
    }

    override fun onDestroy() {
        CaptureService.onStats = null
        panel?.let { runCatching { wm.removeView(it) } }
        super.onDestroy()
    }
}
