package ai.venice.aimoverlay

import android.Manifest
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {

    private val projection =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
            val data = r.data ?: return@registerForActivityResult
            if (r.resultCode != RESULT_OK) return@registerForActivityResult
            startForegroundService(Intent(this, CaptureService::class.java).putExtra("data", data))
            startService(Intent(this, OverlayService::class.java))
            packageManager.getLaunchIntentForPackage(GAME)
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                ?.let(::startActivity)
                ?: toast("Brawl Stars not installed")
        }

    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= 33)
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
        }
        status = TextView(this)
        val go = Button(this).apply { text = "Start Stellar Panel" }
        root.addView(status); root.addView(go)
        setContentView(root)

        go.setOnClickListener {
            when {
                !Settings.canDrawOverlays(this) -> startActivity(
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                )
                !tapEnabled() -> startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                else -> projection.launch(
                    getSystemService(MediaProjectionManager::class.java).createScreenCaptureIntent()
                )
            }
        }
        refresh()
    }

    override fun onResume() { super.onResume(); refresh() }

    private fun refresh() {
        status.text = buildString {
            append("Overlay: ").append(if (Settings.canDrawOverlays(this@MainActivity)) "OK" else "MISSING").append('\n')
            append("Accessibility: ").append(if (tapEnabled()) "OK" else "MISSING").append('\n')
            append("Game: ").append(if (gameInstalled()) "found" else "not installed")
        }
    }

    private fun tapEnabled(): Boolean {
        val want = "$packageName/${TapService::class.java.name}"
        val on = Settings.Secure.getString(contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        return on.split(':').any { it.equals(want, true) }
    }

    private fun gameInstalled() = packageManager.getLaunchIntentForPackage(GAME) != null

    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_SHORT).show()

    private companion object { const val GAME = "com.supercell.brawlstars" }
}
