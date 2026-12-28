package dev.vesper

import android.graphics.Bitmap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

object CorePool {
    val pool: ExecutorService = Executors.newCachedThreadPool()
}

const val SEARCH_TIMEOUT_MS = 20_000
const val SEARCH_WAIT = SEARCH_TIMEOUT_MS + 5_000L

fun isLiveType(type: String): Boolean = type.lowercase() in setOf("tv", "live", "sport", "sports", "event", "events")

fun readyStreams(answers: Array<List<Stream>?>, allowGaps: Boolean): List<Stream> =
    (if (allowGaps) answers.asList() else answers.takeWhile { it != null }).flatMap { it.orEmpty() }

val GPU_BITMAP: Bitmap.Config = if (android.os.Build.VERSION.SDK_INT >= 26) Bitmap.Config.HARDWARE else Bitmap.Config.ARGB_8888
fun Bitmap.onGpu(): Boolean = android.os.Build.VERSION.SDK_INT >= 26 && config == Bitmap.Config.HARDWARE
fun Bitmap.toGpu(): Bitmap =
    if (android.os.Build.VERSION.SDK_INT >= 26) copy(Bitmap.Config.HARDWARE, false)?.also { recycle() } ?: this else this
