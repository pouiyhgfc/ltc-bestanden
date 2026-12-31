package nl.ltc.bestanden.speler

import android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
import android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
import android.content.res.Configuration
import androidx.activity.compose.LocalActivity
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import kotlinx.coroutines.delay
import nl.ltc.bestanden.R
import nl.ltc.bestanden.kern.duurTekst
import nl.ltc.bestanden.ui.HoofdKnop
import nl.ltc.bestanden.ui.Knop
import nl.ltc.bestanden.ui.theme.LtcKleuren

private const val SPRONG_MS = 10_000L
private val SNELHEDEN = listOf(0.5f to "0,5×", 1f to "1×", 1.25f to "1,25×", 1.5f to "1,5×", 2f to "2×")

/** Wat het scherm van de speler moet weten, bijgewerkt als er iets verandert. */
private class SpelerStaat(private val speler: ExoPlayer) : Player.Listener {
    var wilSpelen by mutableStateOf(true)
    var speelt by mutableStateOf(false)
    var laadt by mutableStateOf(true)
    var klaar by mutableStateOf(false)
    var fout by mutableStateOf<String?>(null)
    var liggend by mutableStateOf<Boolean?>(null)
    var duur by mutableLongStateOf(0L)

    override fun onEvents(player: Player, events: Player.Events) = lees()

    fun lees() {
        klaar = speler.playbackState == Player.STATE_ENDED
        wilSpelen = speler.playWhenReady && !klaar
        speelt = speler.isPlaying
        laadt = speler.playbackState == Player.STATE_BUFFERING
        fout = speler.foutTekst()
        duur = speler.duration.coerceAtLeast(0)
        speler.videoSize.let { if (it.width > 0) liggend = it.width > it.height }
    }

    fun speelOfPauze() {
        if (klaar) speler.seekTo(0)
        if (wilSpelen) speler.pause() else speler.play()
    }

    fun spring(ms: Long) = speler.seekTo((speler.currentPosition + ms).coerceIn(0, if (duur > 0) duur else Long.MAX_VALUE))
}

@OptIn(UnstableApi::class)
@Composable
internal fun SpelerScherm(speler: ExoPlayer, titel: String, gingVerder: Boolean, onTerug: () -> Unit, onAndereApp: () -> Unit) {
    val staat = remember(speler) { SpelerStaat(speler) }
    DisposableEffect(speler) {
        speler.addListener(staat)
        staat.lees()
        onDispose { speler.removeListener(staat) }
    }
    var bediening by remember { mutableStateOf(true) }
    var sleept by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var aanraking by remember { mutableIntStateOf(0) }
    var snelheid by remember { mutableFloatStateOf(1f) }
    var houdtVast by remember { mutableStateOf(false) }
    var vullen by remember { mutableStateOf(false) }
    var melding by remember { mutableStateOf("") }
    val zichtbaar = bediening || !staat.wilSpelen || staat.fout != null

    // laden telt niet mee: je ziet altijd even welke video het is en of je verdergaat
    LaunchedEffect(zichtbaar, staat.speelt, sleept, menuOpen, aanraking) {
        if (zichtbaar && staat.speelt && !sleept && !menuOpen) {
            delay(3_000)
            bediening = false
        }
    }
    LaunchedEffect(melding, aanraking) {
        delay(700)
        melding = ""
    }
    LaunchedEffect(snelheid, houdtVast) { speler.setPlaybackSpeed(if (houdtVast) 2f else snelheid) }
    Scherm(aan = staat.speelt, balken = zichtbaar, liggend = staat.liggend)

    fun spring(ms: Long) {
        staat.spring(ms)
        melding = if (ms > 0) "+10 s" else "−10 s"
        aanraking++
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize().background(Color.Black).pointerInput(speler) {
            detectTapGestures(
                onPress = {
                    tryAwaitRelease()
                    houdtVast = false
                },
                onLongPress = { if (staat.speelt) houdtVast = true },
                onDoubleTap = { plek ->
                    when {
                        plek.x < size.width / 3 -> spring(-SPRONG_MS)
                        plek.x > size.width * 2 / 3 -> spring(SPRONG_MS)
                        else -> staat.speelOfPauze()
                    }
                },
                onTap = { if (staat.wilSpelen) bediening = !bediening },
            )
        },
    ) {
        // TextureView, net als in LTC Galerij: daar bewezen op de telefoon
        val meetActivity = LocalActivity.current
        val vlakSoort = meetActivity?.intent?.getIntExtra("vlak", SURFACE_TYPE_TEXTURE_VIEW) ?: SURFACE_TYPE_TEXTURE_VIEW
        ContentFrame(speler, Modifier.fillMaxSize(), vlakSoort, contentScale = if (vullen) ContentScale.Crop else ContentScale.Fit, shutter = {
            DisposableEffect(Unit) {
                android.util.Log.i("LTCMEET", "gordijn dicht")
                onDispose { android.util.Log.i("LTCMEET", "gordijn open") }
            }
            Box(Modifier.fillMaxSize().background(Color(0xFF300030)))
        })
        LaunchedEffect(Unit) {
            fun zoek(v: android.view.View): android.view.TextureView? = when (v) {
                is android.view.TextureView -> v
                is android.view.ViewGroup -> (0 until v.childCount).firstNotNullOfOrNull { zoek(v.getChildAt(it)) }
                else -> null
            }
            while (true) {
                delay(1000)
                val t = meetActivity?.window?.decorView?.let(::zoek)
                val b = t?.getBitmap(8, 8)
                val fel = b?.let { m -> (0 until 64).count { i -> val p = m.getPixel(i % 8, i / 8); val k = listOf(p shr 16 and 255, p shr 8 and 255, p and 255); k.max() - k.min() > 120 } }
                android.util.Log.i("LTCMEET", "plek ${speler.currentPosition} spelend ${speler.isPlaying} fel $fel/64 vlak ${t?.width}x${t?.height} beschikbaar ${t?.isAvailable} zichtbaar ${t?.isShown} bediening $zichtbaar getekend ${speler.videoDecoderCounters?.renderedOutputBufferCount} overgeslagen ${speler.videoDecoderCounters?.droppedBufferCount}")
            }
        }
        if (staat.laadt && staat.fout == null) CircularProgressIndicator(color = LtcKleuren.accent)
        val kort = if (houdtVast) "2× snelheid" else melding
        if (kort.isNotEmpty()) {
            Text(
                kort,
                style = MaterialTheme.typography.titleSmall,
                color = LtcKleuren.tekst,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 96.dp).background(Color.Black.copy(alpha = 0.6f), CircleShape).padding(horizontal = 18.dp, vertical = 9.dp),
            )
        }
        staat.fout?.let { fout ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.padding(36.dp)) {
                Text(fout, style = MaterialTheme.typography.bodyLarge, color = LtcKleuren.tekst, textAlign = TextAlign.Center)
                HoofdKnop("Probeer een andere app", onAndereApp)
            }
        }
        AnimatedVisibility(zichtbaar && !houdtVast, enter = fadeIn(tween(120)), exit = fadeOut(tween(180))) {
            Bediening(
                speler, staat, titel, gingVerder, snelheid, vullen, sleept, menuOpen,
                onTerug = onTerug,
                onAndereApp = onAndereApp,
                onSnelheid = { snelheid = it },
                onMenu = { menuOpen = it },
                onVullen = { vullen = !vullen },
                onSpring = ::spring,
                onSleept = { sleept = it },
                onRaak = { aanraking++ },
            )
        }
    }
}

/** Het scherm blijft aan zolang de video speelt, en ligt of staat zoals de video. */
@Composable
private fun Scherm(aan: Boolean, balken: Boolean, liggend: Boolean?) {
    val vlak = LocalView.current
    val activity = LocalActivity.current
    DisposableEffect(vlak, aan) {
        vlak.keepScreenOn = aan
        onDispose { vlak.keepScreenOn = false }
    }
    LaunchedEffect(liggend) {
        if (liggend != null) activity?.requestedOrientation = if (liggend) SCREEN_ORIENTATION_SENSOR_LANDSCAPE else SCREEN_ORIENTATION_SENSOR_PORTRAIT
    }
    LaunchedEffect(balken) {
        val venster = activity?.window ?: return@LaunchedEffect
        val regelaar = WindowCompat.getInsetsController(venster, vlak)
        regelaar.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (balken) regelaar.show(WindowInsetsCompat.Type.systemBars()) else regelaar.hide(WindowInsetsCompat.Type.systemBars())
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Bediening(
    speler: ExoPlayer,
    staat: SpelerStaat,
    titel: String,
    gingVerder: Boolean,
    snelheid: Float,
    vullen: Boolean,
    sleept: Boolean,
    menuOpen: Boolean,
    onTerug: () -> Unit,
    onAndereApp: () -> Unit,
    onSnelheid: (Float) -> Unit,
    onMenu: (Boolean) -> Unit,
    onVullen: () -> Unit,
    onSpring: (Long) -> Unit,
    onSleept: (Boolean) -> Unit,
    onRaak: () -> Unit,
) {
    val activity = LocalActivity.current
    val ligt = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    var vanafBegin by remember { mutableStateOf(gingVerder) }
    // vaste ruimte voor de balken, zodat er niets verspringt als ze verdwijnen
    val randen = WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.displayCutout)
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.7f), 0.3f to Color.Transparent, 0.65f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.8f))),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().windowInsetsPadding(randen).padding(horizontal = 6.dp)) {
            Knop(R.drawable.ic_terug, "Terug", onTerug)
            Text(titel, style = MaterialTheme.typography.titleSmall, color = LtcKleuren.tekst, maxLines = 1, overflow = TextOverflow.MiddleEllipsis, modifier = Modifier.weight(1f).padding(horizontal = 6.dp))
            if (staat.fout == null) {
                Box {
                    TextButton(onClick = { onMenu(true) }) {
                        Text(SNELHEDEN.first { it.first == snelheid }.second, style = MaterialTheme.typography.titleSmall, color = if (snelheid == 1f) LtcKleuren.tekst else LtcKleuren.accent)
                    }
                    DropdownMenu(menuOpen, { onMenu(false) }, containerColor = LtcKleuren.vlak3) {
                        for ((waarde, naam) in SNELHEDEN) {
                            DropdownMenuItem(
                                text = { Text(naam, style = MaterialTheme.typography.titleSmall, color = if (waarde == snelheid) LtcKleuren.accent else LtcKleuren.tekst) },
                                onClick = { onSnelheid(waarde); onMenu(false) },
                            )
                        }
                    }
                }
                Knop(R.drawable.ic_vullen, "Scherm vullen", { onVullen(); onRaak() }, if (vullen) LtcKleuren.accent else LtcKleuren.tekst)
                Knop(R.drawable.ic_draaien, "Draaien", {
                    activity?.requestedOrientation = if (ligt) SCREEN_ORIENTATION_SENSOR_PORTRAIT else SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    onRaak()
                })
                Knop(R.drawable.ic_meer, "Andere app", onAndereApp)
            }
        }
        if (staat.fout != null) return@Box
        // tijdens slepen wil je het beeld zien
        if (!sleept) Row(horizontalArrangement = Arrangement.spacedBy(30.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.align(Alignment.Center)) {
            Sprong("−10", "10 seconden terug") { onSpring(-SPRONG_MS) }
            IconButton(onClick = { staat.speelOfPauze(); onRaak() }, modifier = Modifier.size(76.dp).background(Color.Black.copy(alpha = 0.45f), CircleShape)) {
                // tijdens het laden draait hier al een cirkel
                if (!staat.laadt) Icon(painterResource(if (staat.wilSpelen) R.drawable.ic_pauze else R.drawable.ic_afspelen), if (staat.wilSpelen) "Pauzeren" else "Afspelen", tint = LtcKleuren.tekst, modifier = Modifier.size(42.dp))
            }
            Sprong("+10", "10 seconden vooruit") { onSpring(SPRONG_MS) }
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().windowInsetsPadding(randen).padding(horizontal = 10.dp)) {
            if (vanafBegin) {
                TextButton(onClick = { speler.seekTo(0); vanafBegin = false; onRaak() }) {
                    Text("Vanaf het begin", style = MaterialTheme.typography.titleSmall, color = LtcKleuren.accent)
                }
            }
            TijdBalk(speler, staat, onSleept)
        }
    }
}

@Composable
private fun Sprong(tekst: String, uitleg: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.size(64.dp).background(Color.Black.copy(alpha = 0.45f), CircleShape)) {
        Text(tekst, style = MaterialTheme.typography.titleSmall, color = LtcKleuren.tekst, maxLines = 1, softWrap = false, modifier = Modifier.semantics { contentDescription = uitleg })
    }
}

/** Slepen laat het beeld meteen meelopen; loslaten zet hem precies goed. Uit LTC Galerij. */
@OptIn(UnstableApi::class)
@Composable
private fun TijdBalk(speler: ExoPlayer, staat: SpelerStaat, onSleept: (Boolean) -> Unit) {
    var plek by remember { mutableLongStateOf(speler.currentPosition) }
    var sleep by remember { mutableStateOf<Long?>(null) }
    var speeldeVoorSlepen by remember { mutableStateOf(false) }
    LaunchedEffect(speler) {
        while (true) {
            plek = speler.currentPosition
            delay(200)
        }
    }
    DisposableEffect(speler) {
        onDispose {
            if (sleep != null) {
                speler.setScrubbingModeEnabled(false)
                onSleept(false)
            }
        }
    }
    val duur = staat.duur
    val nu = sleep ?: plek
    Row(verticalAlignment = Alignment.CenterVertically) {
        Tijd(duurTekst(nu))
        Slider(
            value = if (duur > 0) (nu.toFloat() / duur).coerceIn(0f, 1f) else 0f,
            onValueChange = {
                if (sleep == null) {
                    speeldeVoorSlepen = speler.playWhenReady
                    onSleept(true)
                    speler.pause()
                    speler.setScrubbingModeEnabled(true)
                }
                sleep = (it * duur).toLong()
                speler.seekTo((it * duur).toLong())
            },
            onValueChangeFinished = {
                speler.setScrubbingModeEnabled(false)
                sleep?.let {
                    speler.setSeekParameters(SeekParameters.EXACT)
                    speler.seekTo(it)
                    plek = it
                }
                sleep = null
                onSleept(false)
                if (speeldeVoorSlepen) speler.play()
            },
            enabled = duur > 0,
            colors = SliderDefaults.colors(thumbColor = LtcKleuren.accent, activeTrackColor = LtcKleuren.accent, inactiveTrackColor = LtcKleuren.neutraal.copy(alpha = 0.5f)),
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
        )
        Tijd(duurTekst(duur))
    }
}

@Composable
private fun Tijd(tekst: String) {
    Text(tekst, style = MaterialTheme.typography.labelMedium, color = LtcKleuren.tekst, textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 44.dp))
}
