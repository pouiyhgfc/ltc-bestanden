package nl.ltc.bestanden.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Wat er aangevinkt is in een lijst. */
abstract class Selectie {
    var gekozen by mutableStateOf(emptySet<String>())
        private set

    fun kies(pad: String) {
        gekozen = if (pad in gekozen) gekozen - pad else gekozen + pad
    }

    fun kiesNiets() {
        gekozen = emptySet()
    }

    /** Alles in de map of lijst waar je nu naar kijkt. */
    fun kiesAlles() {
        gekozen = gekozen + alles()
    }

    /** Wat er niet meer is of niet meer in beeld kan komen, blijft niet ongezien gekozen. */
    protected fun beperkTot(paden: Iterable<String>) {
        if (gekozen.isEmpty()) return
        val over = paden.filterTo(HashSet()) { it in gekozen }
        if (over.size != gekozen.size) gekozen = over
    }

    protected abstract fun alles(): List<String>

    abstract fun alleenBestanden(paden: List<String>): Boolean
}
