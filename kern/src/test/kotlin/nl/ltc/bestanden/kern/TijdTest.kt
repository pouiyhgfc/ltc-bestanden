package nl.ltc.bestanden.kern

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class TijdTest {
    private val zone = ZoneId.of("Asia/Taipei")
    private fun item(naam: String, wanneer: String) = Item("/d/$naam", naam, false, 1, LocalDateTime.parse(wanneer).atZone(zone).toInstant().toEpochMilli())

    @Test fun downloadsPerTijdvakNieuwsteEerst() {
        val groepen = perTijdvak(
            listOf(
                item("oud", "2025-12-31T10:00"), item("gisteren", "2026-12-31T23:59"), item("ochtend", "2027-01-01T00:01"), item("avond", "2027-01-01T20:00"),
                item("week", "2026-12-26T12:00"), item("maand", "2026-12-25T12:00"), item("toekomst", "2027-01-03T12:00"),
            ),
            LocalDate.of(2027, 1, 1), zone,
        )
        assertEquals(
            listOf("Vandaag" to listOf("toekomst", "avond", "ochtend"), "Gisteren" to listOf("gisteren"), "Afgelopen week" to listOf("week"), "December 2026" to listOf("maand"), "December 2025" to listOf("oud")),
            groepen.map { (kop, items) -> kop to items.map { it.naam } },
        )
    }

    @Test fun duurIsLeesbaar() {
        assertEquals("0:00", duurTekst(-5))
        assertEquals("1:05", duurTekst(65_900))
        assertEquals("2:03:04", duurTekst(7_384_000))
    }

    @Test fun verderKijkenAlleenAlsHetZinHeeft() {
        val uur = 3_600_000L
        assertEquals(600_000L, verderVanaf(600_000, uur))
        assertEquals("net begonnen", 0L, verderVanaf(9_000, uur))
        assertEquals("bijna klaar", 0L, verderVanaf(uur * 97 / 100, uur))
        assertEquals("kort filmpje", 0L, verderVanaf(40_000, 60_000))
        assertEquals("duur onbekend", 0L, verderVanaf(600_000, -1))
    }
}
