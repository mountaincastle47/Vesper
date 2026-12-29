package dev.vesper

/**
 * Shared title, season, episode, and stream metadata formatting helpers for Android TV & Mobile.
 */
object DetailsLogic {
    fun formatEpisodeCode(season: Int, episode: Int): String = "S%02dE%02d".format(season, episode)

    fun distinctSeasons(videos: List<Video>): List<Int> =
        videos.map { it.season }.filter { it > 0 }.distinct().sorted()

    fun episodesInSeason(videos: List<Video>, season: Int): List<Video> =
        videos.filter { it.season == season }.sortedBy { it.episode }

    fun formatFileSize(bytes: Long?): String {
        if (bytes == null || bytes <= 0L) return ""
        val gb = bytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
        return if (gb >= 1.0) "%.2f GB".format(java.util.Locale.US, gb)
        else "%.0f MB".format(java.util.Locale.US, bytes.toDouble() / (1024.0 * 1024.0))
    }

    fun isValidPin(pin: String): Boolean = pin.length == 4 && pin.all { it.isDigit() }

    fun normalizeSearchQuery(raw: String): String = raw.trim().replace(Regex("\\s+"), " ")
}
