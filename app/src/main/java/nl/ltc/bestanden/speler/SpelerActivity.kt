package nl.ltc.bestanden.speler

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import nl.ltc.bestanden.inHetNederlands
import nl.ltc.bestanden.openen.openBestand
import nl.ltc.bestanden.ui.theme.LtcTheme

/** Speelt één video: uit LTC Bestanden zelf, of via "Openen met" uit een andere app. */
class SpelerActivity : ComponentActivity() {
    private var speler: ExoPlayer? = null
    private lateinit var video: Uri
    private val geheugen by lazy { KijkGeheugen(this) }

    override fun attachBaseContext(basis: Context) {
        super.attachBaseContext(basis)
        inHetNederlands()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        video = intent.data ?: return finish()
        val donker = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = donker, navigationBarStyle = donker)
        window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS }
        val verder = geheugen.plek(video.toString())
        val s = maakSpeler(this).apply {
            setMediaItem(MediaItem.fromUri(video), verder)
            prepare()
            play()
        }
        speler = s
        setContent {
            val titel by produceState("") { value = withContext(Dispatchers.IO) { naam() } }
            LtcTheme { SpelerScherm(s, titel, verder > 0, onTerug = ::finish, onAndereApp = ::andereApp) }
        }
    }

    /** Al hier, en niet pas bij afsluiten: daarna kan Android de app zonder waarschuwing weghalen. */
    override fun onPause() {
        super.onPause()
        speler?.let { geheugen.onthoud(video.toString(), it.currentPosition, it.duration) }
    }

    override fun onStop() {
        super.onStop()
        speler?.pause()
    }

    override fun onDestroy() {
        super.onDestroy()
        speler?.release()
        speler = null
    }

    private fun naam(): String {
        if (video.scheme == "file") return video.lastPathSegment.orEmpty()
        return try {
            contentResolver.query(video, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
        } catch (_: RuntimeException) {
            null // de andere app bepaalt wat er terugkomt; zonder naam speelt hij ook
        }.orEmpty()
    }

    private fun andereApp() {
        speler?.pause()
        val pad = video.path
        if (video.scheme == "file" && pad != null) return openBestand(pad, kies = true)
        val vraag = Intent(Intent.ACTION_VIEW).setDataAndType(video, intent.type ?: "video/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            startActivity(Intent.createChooser(vraag, null).putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(ComponentName(this, SpelerActivity::class.java))))
        } catch (_: SecurityException) {
            Toast.makeText(this, "De app waar deze video vandaan komt, staat doorgeven niet toe", Toast.LENGTH_LONG).show()
        }
    }
}
