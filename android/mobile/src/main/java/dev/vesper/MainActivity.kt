package dev.vesper

import dev.vesper.mobile.R

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import dev.vesper.ui.VesperColors
import dev.vesper.ui.VesperTheme
import dev.vesper.ui.HomeScreen
import dev.vesper.ui.LibraryScreen
import dev.vesper.ui.SettingsScreen
import dev.vesper.ui.initVesperNetworkAndCache
import dev.vesper.ui.setupEdgeToEdgeDark

private enum class MainTab(val labelRes: Int, val icon: ImageVector) {
    HOME(R.string.nav_home, Icons.Rounded.Home),
    LIBRARY(R.string.nav_library, Icons.Rounded.VideoLibrary),
    SEARCH(R.string.nav_search, Icons.Rounded.Search),
    SETTINGS(R.string.nav_settings, Icons.Rounded.Settings),
}

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupEdgeToEdgeDark()
        initVesperNetworkAndCache(this)

        val profile = Profiles.active(this)
        if (profile == null) {
            startActivity(Intent(this, ProfilesActivity::class.java))
            finish()
            return
        }

        setContent {
            VesperTheme {
                MainMobileShell(authKey = profile.authKey)
            }
        }
    }
}

@Composable
private fun MainMobileShell(authKey: String) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = MainTab.entries

    Scaffold(
        containerColor = VesperColors.Base,
        bottomBar = {
            NavigationBar(
                containerColor = VesperColors.Surface,
                contentColor = VesperColors.TextPrimary,
            ) {
                tabs.forEachIndexed { index, tab ->
                    val label = stringResource(tab.labelRes)
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(tab.icon, contentDescription = label) },
                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = VesperColors.Base,
                            selectedTextColor = VesperColors.Tungsten,
                            indicatorColor = VesperColors.Tungsten,
                            unselectedIconColor = VesperColors.TextSecondary,
                            unselectedTextColor = VesperColors.TextSecondary,
                        ),
                    )
                }
            }
        },
        modifier = Modifier.fillMaxSize(),
    ) { innerPadding ->
        when (tabs[selectedTab]) {
            MainTab.HOME -> HomeScreen(authKey = authKey, contentPadding = innerPadding)
            MainTab.LIBRARY -> LibraryScreen(authKey = authKey, contentPadding = innerPadding)
            MainTab.SEARCH -> SearchScreen(authKey = authKey, contentPadding = innerPadding)
            MainTab.SETTINGS -> SettingsScreen(contentPadding = innerPadding)
        }
    }
}
