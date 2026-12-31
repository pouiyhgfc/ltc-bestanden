package nl.ltc.bestanden.speler

import android.content.Context
import androidx.annotation.OptIn
import androidx.core.content.edit
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import nl.ltc.bestanden.kern.verderVanaf

/**
 * Dezelfde speler als in LTC Galerij. Andere muziek stopt zolang de video speelt, en de video stopt bij een telefoontje
 * of als je je oordopjes losmaakt. Werkt de snelle decoder niet, dan probeert hij een andere.
 */
@OptIn(UnstableApi::class)
internal fun maakSpeler(context: Context): ExoPlayer =
    ExoPlayer.Builder(context)
        .setRenderersFactory(DefaultRenderersFactory(context).setEnableDecoderFallback(true))
        .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(), true)
        .setHandleAudioBecomingNoisy(true)
        .build()

/**
 * Waarom een video niet speelt, of null als hij gewoon speelt. Kan de telefoon het beeld niet aan (vaak 4K op een
 * goedkoper toestel), dan geeft de speler soms geen fout maar alleen geluid; dat telt dus ook.
 */
@OptIn(UnstableApi::class)
internal fun Player.foutTekst(): String? {
    val fout = playerError
    val nietTeTonen = currentTracks.containsType(C.TRACK_TYPE_VIDEO) && !currentTracks.isTypeSupported(C.TRACK_TYPE_VIDEO, true)
    return when {
        nietTeTonen || fout?.errorCode in DECODER_FOUTEN -> "Deze telefoon kan deze video niet aan."
        fout != null -> "Deze video kan niet worden afgespeeld. Misschien is hij beschadigd of nog niet helemaal gedownload."
        else -> null
    }
}

private val DECODER_FOUTEN = PlaybackException.ERROR_CODE_DECODER_INIT_FAILED..PlaybackException.ERROR_CODE_DECODING_RESOURCES_RECLAIMED

/** Onthoudt van lange video's waar je was. */
internal class KijkGeheugen(context: Context) {
    private val bewaard = context.getSharedPreferences("speler", Context.MODE_PRIVATE)

    fun plek(video: String): Long = bewaard.getLong(video, 0)

    fun onthoud(video: String, plek: Long, duur: Long) = bewaard.edit {
        val verder = verderVanaf(plek, duur)
        // genoeg voor wat iemand tegelijk kijkt, en zo groeit het nooit door
        if (verder > 0 && video !in bewaard && bewaard.all.size >= MEESTE) clear()
        if (verder > 0) putLong(video, verder) else remove(video)
    }

    private companion object {
        const val MEESTE = 200
    }
}
