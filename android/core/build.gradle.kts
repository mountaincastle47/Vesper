import java.net.URI
import java.security.MessageDigest

plugins {
    id("com.android.library")
}

android {
    namespace = "dev.vesper.core"
    compileSdk = 36

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        minSdk = 23
        val tmdbKey = providers.gradleProperty("TMDB_API_KEY")
            .orElse(providers.environmentVariable("TMDB_API_KEY"))
            .orElse("")
            .get()
            .trim()
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
        buildConfigField("String", "TMDB_API_KEY", "\"$tmdbKey\"")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

val media3 = "1.9.0"
val torrentEngineVersion = "0.1.6"
val torrentEngineFile = "nuvio-engine-android-$torrentEngineVersion.aar"
val torrentEngine = tasks.register("downloadTorrentEngine") {
    val artifact = rootProject.layout.buildDirectory.file("dependencies/$torrentEngineFile")
    val sha256 = "66b049a3625bfdc39c3b5d25a0af9bbc127c530512617e9f57cd988c019d33d6"
    inputs.property("sha256", sha256)
    outputs.file(artifact)
    doLast {
        val file = artifact.get().asFile
        fun matches(bytes: ByteArray) =
            MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) } == sha256
        if (file.isFile && matches(file.readBytes())) return@doLast
        check(!gradle.startParameter.isOffline) { "Build online once to download $torrentEngineFile." }
        val url = "https://github.com/NuvioMedia/nuvio-engine/releases/download/v$torrentEngineVersion/$torrentEngineFile"
        val connection = URI(url).toURL().openConnection().apply {
            connectTimeout = 20_000
            readTimeout = 30_000
        }
        val bytes = connection.getInputStream().use { it.readBytes() }
        check(matches(bytes)) { "$torrentEngineFile failed SHA-256 verification." }
        file.parentFile.mkdirs()
        file.writeBytes(bytes)
    }
}

tasks.named("preBuild") { dependsOn(torrentEngine) }

dependencies {
    compileOnly(files(rootProject.layout.buildDirectory.file("dependencies/$torrentEngineFile")))
    api("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    api("androidx.appcompat:appcompat:1.7.0")
    api("androidx.media3:media3-exoplayer:$media3")
    api("androidx.media3:media3-exoplayer-hls:$media3")
    api("androidx.media3:media3-ui:$media3")
    api("androidx.media3:media3-session:$media3")
    testImplementation(files(rootProject.layout.buildDirectory.file("dependencies/$torrentEngineFile")))
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
