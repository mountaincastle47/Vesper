package dev.vesper

/**
 * Shared Add-on management logic used by both Android TV and Android Mobile.
 */
object AddonsLogic {
    fun normalizeManifestUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val withScheme = when {
            trimmed.startsWith("stremio://", ignoreCase = true) -> "https://" + trimmed.substring("stremio://".length)
            trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            else -> "https://$trimmed"
        }
        return if (withScheme.endsWith("/manifest.json", ignoreCase = true)) withScheme
        else withScheme.trimEnd('/') + "/manifest.json"
    }

    fun isDuplicateUrl(existingUrls: Collection<String>, candidateUrl: String): Boolean {
        val norm = normalizeManifestUrl(candidateUrl).lowercase()
        return existingUrls.any { normalizeManifestUrl(it).lowercase() == norm }
    }
}
