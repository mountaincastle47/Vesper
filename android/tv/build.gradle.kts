import java.util.Properties
import java.net.URI
import java.security.MessageDigest

plugins {
    id("com.android.application")
}

android {
    namespace = "dev.vesper.tv"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.mountaincastle47.vesper.tv"
        minSdk = 23
        targetSdk = 36
        versionCode = 4
        versionName = "1.2.0"
        ndk { abiFilters += listOf("armeabi-v7a", "arm64-v8a") }
    }

    val keys = rootProject.file("keystore.properties").takeIf { it.exists() }
        ?.let { f -> Properties().apply { f.inputStream().use { load(it) } } }
    val releaseStorePath = keys?.getProperty("storeFile")?.trim()?.takeIf { it.isNotEmpty() }
        ?: System.getenv("ANDROID_KEYSTORE_PATH")?.trim()?.takeIf { it.isNotEmpty() }
    val releaseStorePassword = keys?.getProperty("storePassword")?.takeIf { it.isNotEmpty() }
        ?: System.getenv("ANDROID_KEYSTORE_PASSWORD")?.takeIf { it.isNotEmpty() }
    val releaseKeyAlias = keys?.getProperty("keyAlias")?.takeIf { it.isNotEmpty() }
        ?: System.getenv("ANDROID_KEY_ALIAS")?.takeIf { it.isNotEmpty() }
    val releaseKeyPassword = keys?.getProperty("keyPassword")?.takeIf { it.isNotEmpty() }
        ?: System.getenv("ANDROID_KEY_PASSWORD")?.takeIf { it.isNotEmpty() }
    val releaseStoreFile = releaseStorePath?.let { path ->
        file(path).takeIf { it.exists() } ?: rootProject.file(path).takeIf { it.exists() }
    }
    val hasReleaseSigning = releaseStoreFile != null &&
        releaseStorePassword != null &&
        releaseKeyAlias != null &&
        releaseKeyPassword != null

    signingConfigs {
        getByName("debug") {
            enableV1Signing = true
            enableV2Signing = true
        }
        if (hasReleaseSigning) create("release") {
            storeFile = releaseStoreFile
            storePassword = releaseStorePassword
            keyAlias = releaseKeyAlias
            keyPassword = releaseKeyPassword
            enableV1Signing = true
            enableV2Signing = true
        }
    }

    buildTypes {
        debug { signingConfigs.findByName("release")?.let { signingConfig = it } }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = when {
                project.hasProperty("debugKey") -> signingConfigs.getByName("debug").also {
                    logger.warn("Using debug signing key for :tv release build (-PdebugKey).")
                }
                hasReleaseSigning -> signingConfigs.getByName("release")
                else -> null
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

gradle.taskGraph.whenReady {
    val wantsRelease = allTasks.any { t ->
        t.project.path == project.path &&
            (t.name.contains("Release") && (t.name.startsWith("assemble") || t.name.startsWith("bundle") || t.name.startsWith("package")))
    }
    val hasReleaseSigning = android.signingConfigs.findByName("release") != null
    if (wantsRelease && !hasReleaseSigning && !project.hasProperty("debugKey")) {
        throw org.gradle.api.GradleException(
            "Release signing is not configured for :tv. Provide android/keystore.properties or " +
                "ANDROID_KEYSTORE_PATH/ANDROID_KEYSTORE_PASSWORD/ANDROID_KEY_ALIAS/ANDROID_KEY_PASSWORD, " +
                "or pass -PdebugKey for local debug-signed release testing."
        )
    }
}

abstract class ChangelogAsset : DefaultTask() {
    @get:InputFile abstract val changelog: RegularFileProperty
    @get:OutputDirectory abstract val outputDir: DirectoryProperty

    @TaskAction fun copy() {
        changelog.get().asFile.copyTo(outputDir.get().file("CHANGELOG.md").asFile, overwrite = true)
    }
}

val changelogAsset = tasks.register<ChangelogAsset>("changelogAsset") {
    changelog.set(rootProject.layout.projectDirectory.file("../CHANGELOG.md"))
}

androidComponents {
    onVariants { variant -> variant.sources.assets?.addGeneratedSourceDirectory(changelogAsset, ChangelogAsset::outputDir) }
}

val media3 = "1.9.0"
val torrentEngineVersion = "0.1.6"
val torrentEngineFile = "nuvio-engine-android-$torrentEngineVersion.aar"

tasks.matching { it.name == "preBuild" || (it.name.startsWith("collect") && it.name.endsWith("Dependencies")) }.configureEach {
    dependsOn(":core:downloadTorrentEngine")
}

dependencies {
    implementation(project(":core"))
    implementation(files(rootProject.layout.buildDirectory.file("dependencies/$torrentEngineFile")))
    implementation("org.jellyfin.media3:media3-ffmpeg-decoder:$media3+1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
