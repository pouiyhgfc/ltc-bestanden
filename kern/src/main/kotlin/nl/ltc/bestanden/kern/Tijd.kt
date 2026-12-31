package nl.ltc.bestanden.kern

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val MAAND = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("nl-NL"))

/** Nieuwste eerst, onder kopjes die een mens ook zou gebruiken. */
fun perTijdvak(items: List<Item>, vandaag: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()): List<Pair<String, List<Item>>> =
    items.sortedByDescending { it.gewijzigd }.groupBy { item ->
        val dag = Instant.ofEpochMilli(item.gewijzigd).atZone(zone).toLocalDate()
        when {
            dag >= vandaag -> "Vandaag" // ook als de klok van een ander apparaat voorliep
            dag == vandaag.minusDays(1) -> "Gisteren"
            dag > vandaag.minusDays(7) -> "Afgelopen week"
            else -> MAAND.format(dag).replaceFirstChar { it.uppercase() }
        }
    }.toList()

/** 1:05 of 2:03:04 */
fun duurTekst(ms: Long): String {
    val seconden = (ms / 1000).coerceAtLeast(0)
    val eind = "%02d".format(seconden % 60)
    return if (seconden < 3600) "${seconden / 60}:$eind" else "${seconden / 3600}:${"%02d".format(seconden / 60 % 60)}:$eind"
}

/** Waar een video verder moet gaan: 0 als hij kort is, net begonnen was of bijna klaar. */
fun verderVanaf(plek: Long, duur: Long): Long = if (duur >= 3 * 60_000 && plek >= 10_000 && plek < duur * 95 / 100) plek else 0
