package nl.ltc.bestanden

import android.os.FileObserver
import java.io.File
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.debounce

/** Meldt zich als er iets in deze map verandert. Wacht even, want apps schrijven vaak veel bestanden achter elkaar. */
@OptIn(FlowPreview::class)
fun veranderingenIn(map: String): Flow<Unit> = callbackFlow {
    val wat = FileObserver.CREATE or FileObserver.DELETE or FileObserver.MOVED_FROM or FileObserver.MOVED_TO or FileObserver.CLOSE_WRITE
    val kijker = object : FileObserver(File(map), wat) {
        override fun onEvent(event: Int, path: String?) {
            trySend(Unit)
        }
    }
    kijker.startWatching()
    awaitClose { kijker.stopWatching() }
}.conflate().debounce(500)
