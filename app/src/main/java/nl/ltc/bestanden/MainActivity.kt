package nl.ltc.bestanden

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import java.util.Locale
import nl.ltc.bestanden.ui.LtcApp
import nl.ltc.bestanden.ui.theme.LtcTheme

/** De app is Nederlands, ook op een telefoon in een andere taal. Anders staan er Engelse maanden tussen. */
val NEDERLANDS: Locale = Locale.forLanguageTag("nl-NL")

/** Alleen de taal: wie hier de hele Configuration meegeeft, zet ook staand of liggend vast. */
fun ComponentActivity.inHetNederlands() = applyOverrideConfiguration(Configuration().apply { setLocale(NEDERLANDS) })

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(basis: Context) {
        super.attachBaseContext(basis)
        inHetNederlands()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // altijd lichte klok en batterij: de app is altijd zwart, ook als de telefoon op licht staat
        val donker = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = donker, navigationBarStyle = donker)
        setContent { LtcTheme { LtcApp() } }
    }
}
