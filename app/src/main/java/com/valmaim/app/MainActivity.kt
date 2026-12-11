package com.valmaim.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.valmaim.app.capture.CaptureService
import com.valmaim.app.inject.ShizukuBridge
import com.valmaim.app.overlay.OverlayService
import com.valmaim.app.ui.GuideScreen
import com.valmaim.app.ui.PlayScreen
import com.valmaim.app.ui.SettingsScreen
import com.valmaim.app.ui.Theme
import com.valmaim.app.ui.ValMAimTheme

enum class Tab(val label: String) {
    PLAY("Play"),
    SETTINGS("Settings"),
    GUIDE("Guide")
}

class MainActivity : ComponentActivity() {

    private var requestedTab by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedTab = intent?.getStringExtra(EXTRA_TAB)

        setContent {
            ValMAimTheme {
                val store = ValMAimApp.store
                val settings by store.state.collectAsStateWithLifecycle()
                var tab by remember { mutableStateOf(Tab.PLAY) }
                val context = LocalContext.current

                LaunchedEffect(requestedTab) {
                    if (requestedTab == "settings") {
                        tab = Tab.SETTINGS
                        requestedTab = null
                    }
                }

                val projectionManager = remember {
                    context.getSystemService(MediaProjectionManager::class.java)
                }

                val projectionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                        CaptureService.start(context, result.resultCode, result.data!!)
                    }
                }

                val notificationLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { }

                val overlayLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.StartActivityForResult()
                ) { }

                fun requestOverlay() {
                    overlayLauncher.launch(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:$packageName")
                        )
                    )
                }

                fun requestProjection() {
                    projectionLauncher.launch(projectionManager.createScreenCaptureIntent())
                }

                fun requestNotifications() {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }

                Scaffold(
                    containerColor = Theme.Background,
                    bottomBar = {
                        NavigationBar(containerColor = Theme.Surface, tonalElevation = 0.dp) {
                            Tab.entries.forEach { entry ->
                                NavigationBarItem(
                                    selected = tab == entry,
                                    onClick = { tab = entry },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Theme.Accent,
                                        selectedTextColor = Theme.Accent,
                                        unselectedIconColor = Theme.Muted,
                                        unselectedTextColor = Theme.Muted,
                                        indicatorColor = Color.Transparent
                                    ),
                                    icon = {
                                        Icon(
                                            imageVector = when (entry) {
                                                Tab.PLAY -> Icons.Filled.PlayArrow
                                                Tab.SETTINGS -> Icons.Filled.Tune
                                                Tab.GUIDE -> Icons.Filled.MenuBook
                                            },
                                            contentDescription = entry.label
                                        )
                                    },
                                    label = { Text(entry.label, fontSize = Theme.LabelSmall) }
                                )
                            }
                        }
                    }
                ) { inner ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Theme.Background)
                            .padding(inner)
                    ) {
                        when (tab) {
                            Tab.PLAY -> PlayScreen(
                                settings = settings,
                                onFixShizuku = { ShizukuBridge.requestPermission() },
                                onFixOverlay = ::requestOverlay,
                                onFixCapture = ::requestProjection,
                                onFixNotifications = ::requestNotifications,
                                onStartOverlay = { OverlayService.start(context) },
                                onStopCapture = { CaptureService.stop(context) }
                            )
                            Tab.SETTINGS -> SettingsScreen(store = store, settings = settings)
                            Tab.GUIDE -> GuideScreen()
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        requestedTab = intent.getStringExtra(EXTRA_TAB)
    }

    override fun onResume() {
        super.onResume()
        if (ShizukuBridge.hasPermission()) ShizukuBridge.bind()
    }

    companion object {
        const val EXTRA_TAB = "tab"
    }
}
