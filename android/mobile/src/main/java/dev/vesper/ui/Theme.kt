package dev.vesper.ui

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.net.http.HttpResponseCache
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.vesper.Http
import dev.vesper.Settings
import dev.vesper.Updates
import java.io.File
import java.util.Locale

object VesperColors {
    var oledEnabled by mutableStateOf(false)
    var uiScalePercent by mutableIntStateOf(100)

    val Base: Color get() = if (oledEnabled) Color(0xFF000000) else Color(0xFF0E0C0A)
    val Surface: Color get() = if (oledEnabled) Color(0xFF000000) else Color(0xFF171411)
    val SurfaceElevated: Color get() = if (oledEnabled) Color(0xFF0C0C0C) else Color(0xFF211D18)
    val SurfaceHighlight: Color get() = if (oledEnabled) Color(0xFF181818) else Color(0xFF2C2721)
    val Tungsten = Color(0xFFF3D9B1)
    val TungstenMuted = Color(0xFFC9A87A)
    val Sage = Color(0xFF8FA39A)
    val TextPrimary = Color(0xFFF3EEE6)
    val TextSecondary = Color(0xFFB5AEA3)
    val TextTertiary = Color(0xFF7D766D)
    val Error = Color(0xFFE06C75)
    val Outline = Color(0xFF332D26)
}

private var cachedSerif: FontFamily? = null
private var cachedSans: FontFamily? = null

fun vesperSerifFont(context: Context): FontFamily =
    cachedSerif ?: runCatching {
        FontFamily(Font("fonts/instrument_serif.ttf", context.assets))
    }.getOrDefault(FontFamily.Serif).also { cachedSerif = it }

fun vesperSansFont(context: Context): FontFamily =
    cachedSans ?: runCatching {
        FontFamily(Font("fonts/inter.ttf", context.assets))
    }.getOrDefault(FontFamily.SansSerif).also { cachedSans = it }

@Composable
fun VesperTheme(
    context: Context = androidx.compose.ui.platform.LocalContext.current,
    oledMode: Boolean = Settings.oledMode(context),
    maxScalePercent: Int = 225,
    content: @Composable () -> Unit,
) {
    LaunchedEffect(oledMode) {
        VesperColors.oledEnabled = oledMode
    }
    LaunchedEffect(context) {
        VesperColors.uiScalePercent = Settings.uiScalePercent(context)
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        val prevOled = Settings.onOledChanged
        val prevScale = Settings.onUiScaleChanged
        Settings.onOledChanged = { on -> VesperColors.oledEnabled = on }
        Settings.onUiScaleChanged = { pct -> VesperColors.uiScalePercent = pct }
        onDispose {
            Settings.onOledChanged = prevOled
            Settings.onUiScaleChanged = prevScale
        }
    }
    val baseDensity = LocalDensity.current
    val effectiveScale = Settings.normalizeUiScale(VesperColors.uiScalePercent).coerceAtMost(maxScalePercent) / 100f
    val serif = vesperSerifFont(context)
    val sans = vesperSansFont(context)
    val scheme = darkColorScheme(
        primary = VesperColors.Tungsten,
        onPrimary = VesperColors.Base,
        primaryContainer = VesperColors.SurfaceHighlight,
        onPrimaryContainer = VesperColors.Tungsten,
        secondary = VesperColors.Sage,
        onSecondary = VesperColors.Base,
        secondaryContainer = VesperColors.SurfaceElevated,
        onSecondaryContainer = VesperColors.TextPrimary,
        background = VesperColors.Base,
        onBackground = VesperColors.TextPrimary,
        surface = VesperColors.Surface,
        onSurface = VesperColors.TextPrimary,
        surfaceVariant = VesperColors.SurfaceElevated,
        onSurfaceVariant = VesperColors.TextSecondary,
        outline = VesperColors.Outline,
        error = VesperColors.Error,
        onError = VesperColors.Base,
    )
    val typography = Typography(
        displaySmall = TextStyle(fontFamily = serif, fontSize = 34.sp, lineHeight = 40.sp, color = VesperColors.TextPrimary),
        headlineMedium = TextStyle(fontFamily = serif, fontSize = 28.sp, lineHeight = 34.sp, color = VesperColors.TextPrimary),
        headlineSmall = TextStyle(fontFamily = serif, fontSize = 24.sp, lineHeight = 30.sp, color = VesperColors.TextPrimary),
        titleLarge = TextStyle(fontFamily = sans, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
        titleMedium = TextStyle(fontFamily = sans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
        titleSmall = TextStyle(fontFamily = sans, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
        bodyLarge = TextStyle(fontFamily = sans, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
        bodyMedium = TextStyle(fontFamily = sans, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontFamily = sans, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
        labelLarge = TextStyle(fontFamily = sans, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
        labelMedium = TextStyle(fontFamily = sans, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp),
        labelSmall = TextStyle(fontFamily = sans, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, lineHeight = 14.sp, letterSpacing = 0.8.sp),
    )
    CompositionLocalProvider(
        LocalDensity provides Density(
            density = baseDensity.density * effectiveScale,
            fontScale = baseDensity.fontScale,
        ),
        androidx.compose.material3.LocalContentColor provides VesperColors.TextPrimary,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typography,
            content = content,
        )
    }
}

fun ComponentActivity.setupEdgeToEdgeDark() {
    val oled = Settings.oledMode(this)
    VesperColors.oledEnabled = oled
    VesperColors.uiScalePercent = Settings.uiScalePercent(this)
    window.decorView.setBackgroundColor(if (oled) AndroidColor.BLACK else 0xFF0E0C0A.toInt())
    enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
    )
}

fun initVesperNetworkAndCache(context: Context) {
    if (Http.saved != null) return
    System.setProperty("http.maxConnections", "16")
    runCatching { HttpResponseCache.install(File(context.cacheDir, "http"), 250L * 1024 * 1024) }
    Http.saved = File(context.cacheDir, "answers")
    Http.userAgent = "Vesper/${Updates.mine(context)} (Android ${Build.VERSION.RELEASE}; ${Build.MODEL})"
}

fun applyAppLocaleContext(newBase: Context): Context {
    if (Build.VERSION.SDK_INT >= 33) return newBase
    val lang = Settings.appLanguage(newBase)
    if (lang.isEmpty()) return newBase
    val config = Configuration(newBase.resources.configuration)
    val locale = Locale.forLanguageTag(lang)
    Locale.setDefault(locale)
    config.setLocale(locale)
    return newBase.createConfigurationContext(config)
}
