package dev.vesper
import dev.vesper.mobile.R
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import dev.vesper.ui.setupEdgeToEdgeDark
import java.util.Locale

class SettingsActivity : androidx.appcompat.app.AppCompatActivity() {
    @androidx.compose.material3.ExperimentalMaterial3Api
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupEdgeToEdgeDark()
        dev.vesper.ui.initVesperNetworkAndCache(this)
        setContent {
            dev.vesper.ui.VesperTheme {
                androidx.compose.material3.Scaffold(
                    containerColor = dev.vesper.ui.VesperColors.Base,
                    topBar = {
                        androidx.compose.material3.TopAppBar(
                            title = { androidx.compose.material3.Text(getString(R.string.menu_settings)) },
                            navigationIcon = {
                                androidx.compose.material3.IconButton(onClick = ::finish) {
                                    androidx.compose.material3.Icon(
                                        Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = getString(R.string.key_back),
                                    )
                                }
                            },
                            colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                                containerColor = dev.vesper.ui.VesperColors.Base,
                                titleContentColor = dev.vesper.ui.VesperColors.TextPrimary,
                            ),
                        )
                    },
                ) { padding ->
                    dev.vesper.ui.SettingsScreen(contentPadding = padding)
                }
            }
        }
    }
}
