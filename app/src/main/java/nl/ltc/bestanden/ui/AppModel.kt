package nl.ltc.bestanden.ui

import android.app.Application
import android.content.Context
import android.os.Environment
import android.os.SystemClock
import android.util.Log
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nl.ltc.bestanden.kern.Boom
import nl.ltc.bestanden.kern.BoomRij
import nl.ltc.bestanden.kern.Conflict
import nl.ltc.bestanden.kern.Item
import nl.ltc.bestanden.kern.Keuze
import nl.ltc.bestanden.kern.MapInhoud
import nl.ltc.bestanden.kern.MapLezer
import nl.ltc.bestanden.kern.Opdracht
import nl.ltc.bestanden.kern.Plan
import nl.ltc.bestanden.kern.RijSoort
import nl.ltc.bestanden.kern.Soort
import nl.ltc.bestanden.kern.Sortering
import nl.ltc.bestanden.kern.Verkenning
import nl.ltc.bestanden.kern.Weergave
import nl.ltc.bestanden.kern.ligtIn
import nl.ltc.bestanden.ltc
import nl.ltc.bestanden.openen.BestandSoort
import nl.ltc.bestanden.openen.soortVan
import nl.ltc.bestanden.veranderingenIn

/** Wat er over de tabs heen ligt. */
sealed interface Venster {
    data class Doel(val soort: Soort, val bronnen: List<String>) : Venster
    data class Conflicten(val opdracht: Opdracht, val conflicten: List<Conflict>) : Venster
    data class NieuweMap(val ouder: String, val inDoel: Doel? = null) : Venster
    data class Hernoem(val pad: String) : Venster
    data class Eigenschappen(val paden: List<String>) : Venster
    data class ZipBestand(val pad: String) : Venster
    data object Prullenbak : Venster
    data object Instellingen : Venster
}

/** Eén van de twee panelen. */
class Paneel(val nummer: Int, private val scope: CoroutineScope, private val bewaard: android.content.SharedPreferences, weergave: Weergave) : Selectie() {
    val boom = Boom(MapLezer(), weergave)

    /** Hierheen springen zodra de lijst in beeld is. */
    var scrolNaar by mutableStateOf<String?>(null)

    suspend fun begin(app: nl.ltc.bestanden.BestandenApp) {
        val open = bewaard.getString("open$nummer", "").orEmpty().split('\u0000').filter { it.isNotEmpty() }
        boom.begin(app.opslagen.alle(), open, bewaard.getString("huidig$nummer", null))
        // verder waar je was, niet bovenaan
        boom.staat.value.let { nu -> if (nu.rijen.none { it.huidig && it.soort == RijSoort.OPSLAG }) scrolNaar = nu.huidigeMap }
        scope.launch {
            boom.staat.collect {
                // meteen, want Android kan de app sluiten zonder het te zeggen; gelijke waarden schrijft hij niet opnieuw
                bewaar(it.huidigeMap)
                beperkTot(it.rijen.map(BoomRij::pad))
            }
        }
        scope.launch {
            boom.staat.map { it.huidigeMap }.distinctUntilChanged().collectLatest { map ->
                if (map.isNotEmpty()) veranderingenIn(map).collect { boom.ververs(listOf(map)) }
            }
        }
    }

    private fun bewaar(huidig: String) = bewaard.edit {
        putString("open$nummer", boom.openMappen().joinToString("\u0000"))
        putString("huidig$nummer", huidig)
    }

    override fun alles(): List<String> = boom.staat.value.let { staat ->
        staat.rijen.filter { it.soort != RijSoort.MELDING && it.pad.substringBeforeLast('/') == staat.huidigeMap }.map { it.pad }
    }

    override fun alleenBestanden(paden: List<String>) = boom.staat.value.rijen.filter { it.pad in paden }.all { it.soort == RijSoort.BESTAND }
}

/** De downloadmap als lijst. */
class Downloads(private val lezer: MapLezer = MapLezer()) : Selectie() {
    val map: String = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).path

    /** null zolang er nog niet gelezen is */
    var items by mutableStateOf<List<Item>?>(null)
        private set
    var soort by mutableStateOf<BestandSoort?>(null)
        private set
    var grootsteEerst by mutableStateOf(false)
    val soorten by derivedStateOf { items.orEmpty().mapNotNullTo(HashSet()) { if (it.isMap) null else soortVan(it.naam) } }
    val getoond by derivedStateOf { items.orEmpty().filter { soort == null || (!it.isMap && soortVan(it.naam) == soort) } }

    suspend fun ververs(weergave: Weergave) {
        items = withContext(Dispatchers.IO) { (lezer.lees(File(map), weergave) as? MapInhoud.Goed)?.items.orEmpty() }
        toonSoort(soort.takeIf { it in soorten })
    }

    fun toonSoort(nieuw: BestandSoort?) {
        soort = nieuw
        beperkTot(alles())
    }

    override fun alles() = getoond.map { it.pad }

    override fun alleenBestanden(paden: List<String>) = getoond.filter { it.pad in paden }.none { it.isMap }
}

class AppModel(app: Application) : AndroidViewModel(app) {
    private val ltc = app.ltc
    val motor = ltc.motor
    val opslagen = ltc.opslagen
    private val bewaard = app.getSharedPreferences("ltc", Context.MODE_PRIVATE)

    var weergave by mutableStateOf(
        Weergave(
            sortering = Sortering.entries.getOrElse(bewaard.getInt("sortering", 0)) { Sortering.NAAM },
            oplopend = bewaard.getBoolean("oplopend", true),
            metVerborgen = bewaard.getBoolean("verborgen", false),
        ),
    )
        private set
    val panelen = List(2) { Paneel(it, viewModelScope, bewaard, weergave) }
    var actief by mutableIntStateOf(bewaard.getInt("actief", 0))
        private set
    var tab by mutableStateOf(Tab.MAPPEN)
        private set
    var venster by mutableStateOf<Venster?>(null)
    var favorieten by mutableStateOf(bewaard.getString("favorieten", "").orEmpty().split('\u0000').filter { it.isNotEmpty() })
        private set
    var klaar by mutableStateOf(false)
        private set
    private var begonnen: Job? = null

    val downloads = Downloads()

    /** De lijst waar je nu in kiest. */
    val selectie: Selectie get() = if (tab == Tab.DOWNLOADS) downloads else paneel

    val paneel: Paneel get() = panelen[actief]

    /** Waar kopiëren en verplaatsen als eerste heen wijst. */
    val voorstel: String get() = (if (tab == Tab.DOWNLOADS) paneel else panelen[1 - actief]).boom.staat.value.huidigeMap

    /** Pas als er toegang is. */
    fun begin() {
        if (begonnen != null) return
        begonnen = viewModelScope.launch {
            motor.begin().join()
            opslagen.ververs()
            panelen.forEach { it.begin(ltc) }
            klaar = true
            launch { opslagen.lijst.collect { lijst -> panelen.forEach { it.boom.zetOpslagen(lijst) } } }
            launch { motor.gewijzigd.collect { mappen -> panelen.forEach { it.boom.ververs(mappen) } } }
            launch {
                motor.bericht.collectLatest { bericht ->
                    // met problemen erbij blijft hij staan tot je hem wegtikt
                    if (bericht == null || bericht.problemen.isNotEmpty()) return@collectLatest
                    delay(if (bericht.prullenbak.isEmpty()) 5_000 else 12_000)
                    motor.berichtWeg(bericht.nummer)
                }
            }
        }
    }

    /** Terug in de app: een andere app kan iets veranderd hebben. */
    suspend fun inBeeld() {
        begonnen?.join()
        panelen.forEach { it.boom.ververs() }
        while (true) {
            delay(3_000)
            withContext(Dispatchers.IO) { opslagen.ververs() }
        }
    }

    fun wordActief(nummer: Int) {
        if (nummer == actief) return
        actief = nummer
        bewaard.edit { putInt("actief", nummer) }
    }

    fun gaNaar(nieuw: Tab) {
        tab = nieuw
    }

    fun tik(rij: BoomRij, open: (String) -> Unit) {
        val p = paneel
        when {
            rij.soort == RijSoort.MELDING -> Unit
            p.gekozen.isNotEmpty() && rij.soort == RijSoort.BESTAND -> p.kies(rij.pad)
            rij.soort != RijSoort.BESTAND -> viewModelScope.launch {
                val start = SystemClock.elapsedRealtime()
                p.boom.tik(rij.pad)
                val duur = SystemClock.elapsedRealtime() - start
                if (duur > 100) Log.i("LTC", "map geopend in $duur ms")
            }
            else -> tikBestand(rij.pad, open)
        }
    }

    fun tikBestand(pad: String, open: (String) -> Unit) {
        if (soortVan(pad) == BestandSoort.ZIP) venster = Venster.ZipBestand(pad) else open(pad)
    }

    fun toonInMappen(pad: String) {
        tab = Tab.MAPPEN
        venster = null
        val p = paneel
        viewModelScope.launch {
            p.boom.toon(pad)
            p.scrolNaar = pad
        }
    }

    /** Zonder dingen die al in een gekozen map zitten. */
    fun gekozenPaden(): List<String> = selectie.gekozen.let { alles -> alles.filter { pad -> alles.none { it != pad && pad.ligtIn(it) } } }

    fun verwijderGekozen() {
        motor.verwijder(gekozenPaden())
        selectie.kiesNiets()
    }

    fun vraagDoel(soort: Soort) {
        venster = Venster.Doel(soort, gekozenPaden())
    }

    /** @return uitleg als het niet kan */
    suspend fun voerUit(soort: Soort, bronnen: List<String>, doel: String): String? {
        val opdracht = Opdracht.nieuw(soort, bronnen, doel)
        when (val uitkomst = motor.verken(opdracht)) {
            is Verkenning.Geweigerd -> return uitkomst.uitleg
            is Verkenning.Goed ->
                if (uitkomst.conflicten.all { !it.magOverschrijven && it.standaard == Keuze.BEIDE }) {
                    start(opdracht, emptyMap(), uitkomst.plan)
                } else {
                    venster = Venster.Conflicten(opdracht, uitkomst.conflicten)
                }
        }
        return null
    }

    fun start(opdracht: Opdracht, keuzes: Map<Conflict, Keuze>, plan: Plan? = null) {
        motor.start(opdracht, keuzes, plan)
        selectie.kiesNiets()
        venster = null
    }

    fun zetWeergave(nieuw: Weergave) {
        weergave = nieuw
        bewaard.edit {
            putInt("sortering", nieuw.sortering.ordinal)
            putBoolean("oplopend", nieuw.oplopend)
            putBoolean("verborgen", nieuw.metVerborgen)
        }
        viewModelScope.launch { panelen.forEach { it.boom.zetWeergave(nieuw) } }
    }

    fun wisselFavoriet(pad: String) {
        favorieten = if (pad in favorieten) favorieten - pad else favorieten + pad
        bewaard.edit { putString("favorieten", favorieten.joinToString("\u0000")) }
    }
}
