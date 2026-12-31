package nl.ltc.bestanden.ui.downloads

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.merge
import nl.ltc.bestanden.R
import nl.ltc.bestanden.kern.Item
import nl.ltc.bestanden.kern.perTijdvak
import nl.ltc.bestanden.openen.BestandSoort
import nl.ltc.bestanden.openen.openBestand
import nl.ltc.bestanden.ui.AppModel
import nl.ltc.bestanden.ui.BestandPlaatje
import nl.ltc.bestanden.ui.Keuzes
import nl.ltc.bestanden.ui.Kop
import nl.ltc.bestanden.ui.Uitleg
import nl.ltc.bestanden.ui.Vinkje
import nl.ltc.bestanden.ui.aantalTekst
import nl.ltc.bestanden.ui.grootteTekst
import nl.ltc.bestanden.ui.momentTekst
import nl.ltc.bestanden.ui.theme.LtcKleuren
import nl.ltc.bestanden.veranderingenIn

private val SOORTEN = listOf(
    BestandSoort.FILM to "Video's", BestandSoort.BEELD to "Foto's", BestandSoort.DOCUMENT to "Documenten", BestandSoort.MUZIEK to "Muziek",
    BestandSoort.APP to "Apps", BestandSoort.ZIP to "Zip", BestandSoort.OVERIG to "Overig",
)

@Composable
fun DownloadsScherm(model: AppModel) {
    val context = LocalContext.current
    val tril = LocalHapticFeedback.current
    val eigenaar = LocalLifecycleOwner.current
    val downloads = model.downloads
    LaunchedEffect(model.weergave.metVerborgen) {
        eigenaar.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            downloads.ververs(model.weergave)
            merge(veranderingenIn(downloads.map), model.motor.gewijzigd.filter { downloads.map in it }).collect { downloads.ververs(model.weergave) }
        }
    }

    val getoond = downloads.getoond
    val groepen = remember(getoond, downloads.grootsteEerst) {
        if (downloads.grootsteEerst) listOf("" to getoond.sortedByDescending { it.grootte }) else perTijdvak(getoond)
    }
    val onKies = remember(downloads) {
        { item: Item ->
            tril.performHapticFeedback(HapticFeedbackType.LongPress)
            downloads.kies(item.pad)
        }
    }
    val onTik = remember(model) {
        { item: Item ->
            when {
                downloads.gekozen.isNotEmpty() -> downloads.kies(item.pad)
                item.isMap -> model.toonInMappen(item.pad)
                else -> model.tikBestand(item.pad) { context.openBestand(it) }
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Kop("Downloads")
        Soorten(downloads.soort, SOORTEN.filter { it.first in downloads.soorten }, downloads::toonSoort)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 18.dp, end = 14.dp, top = 10.dp, bottom = 4.dp)) {
            Uitleg("${aantalTekst(getoond.size)}\n${grootteTekst(getoond.sumOf { it.grootte })}", Modifier.weight(1f))
            Keuzes(listOf(false to "Nieuwste", true to "Grootste"), downloads.grootsteEerst, { downloads.grootsteEerst = it }, Modifier.weight(1.6f))
        }
        if (downloads.items?.isEmpty() == true) Uitleg("Nog niets gedownload.", Modifier.padding(18.dp))
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 84.dp)) {
            for ((kop, items) in groepen) {
                if (kop.isNotEmpty()) {
                    item(key = kop, contentType = "kop") {
                        Text(kop, style = MaterialTheme.typography.titleLarge, color = LtcKleuren.tekst, modifier = Modifier.padding(start = 18.dp, top = 18.dp, bottom = 6.dp))
                    }
                }
                items(items, key = { it.pad }, contentType = { "rij" }) { item -> DownloadRij(item, item.pad in downloads.gekozen, onTik, onKies) }
            }
        }
    }
}

@Composable
private fun Soorten(gekozen: BestandSoort?, soorten: List<Pair<BestandSoort, String>>, onKies: (BestandSoort?) -> Unit) {
    // met maar één soort valt er niets te filteren
    if (soorten.size < 2) return
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
        for ((soort, naam) in listOf(null to "Alles") + soorten) {
            val aan = soort == gekozen
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (aan) LtcKleuren.accent else LtcKleuren.vlak3)
                    .clickable { onKies(if (aan) null else soort) }
                    .semantics { selected = aan }
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 18.dp),
            ) { Text(naam, style = MaterialTheme.typography.labelLarge, color = if (aan) LtcKleuren.vlak0 else LtcKleuren.tekst, maxLines = 1) }
        }
    }
}

@Composable
private fun DownloadRij(item: Item, gekozen: Boolean, onTik: (Item) -> Unit, onKies: (Item) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(if (gekozen) LtcKleuren.vlak3 else Color.Transparent)
            .combinedClickable(onClick = { onTik(item) }, onLongClick = { onKies(item) })
            .heightIn(min = 68.dp)
            .padding(start = 14.dp),
    ) {
        if (item.isMap) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(52.dp)) {
                Icon(painterResource(R.drawable.ic_map), null, tint = LtcKleuren.tekst, modifier = Modifier.size(28.dp))
            }
        } else {
            BestandPlaatje(item.pad, item.naam, item.gewijzigd, item.grootte, maat = 52.dp)
        }
        Column(Modifier.weight(1f).padding(start = 12.dp, top = 8.dp, bottom = 8.dp)) {
            Text(item.naam, style = MaterialTheme.typography.bodyMedium, color = LtcKleuren.tekst, maxLines = 2, overflow = TextOverflow.MiddleEllipsis)
            Text(
                "${if (item.isMap) "Map" else grootteTekst(item.grootte)}  ·  ${momentTekst(item.gewijzigd)}",
                style = MaterialTheme.typography.labelMedium,
                color = LtcKleuren.neutraal,
                maxLines = 1,
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 54.dp, height = 60.dp)
                .clickable { onKies(item) }
                .semantics { selected = gekozen; contentDescription = "${item.naam} kiezen" },
        ) { Vinkje(gekozen) }
    }
}
