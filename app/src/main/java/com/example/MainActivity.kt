package com.example

import android.Manifest
import android.app.UiModeManager
import android.content.res.Configuration
import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.example.ui.tvFocus
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.DisposableEffect
import com.example.ui.BrowserScreen
import com.example.ui.HomeScreen
import com.example.ui.SettingsScreen
import com.example.ui.StorageAnalysisScreen
import com.example.ui.TransfersScreen
import com.example.ui.items
import com.example.ui.theme.OnSurfaceVariant
import com.example.ui.theme.Primary
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.XFilesTheme
import com.example.viewmodel.XFilesViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val isTv = getSystemService(UiModeManager::class.java).currentModeType == Configuration.UI_MODE_TYPE_TELEVISION || packageManager.hasSystemFeature("android.software.leanback")
        if (isTv) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        setContent {
            XFilesTheme {
                val viewModel: XFilesViewModel = viewModel()

                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) viewModel.refresh()
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    arrayOf(
                        Manifest.permission.READ_MEDIA_IMAGES,
                        Manifest.permission.READ_MEDIA_VIDEO,
                        Manifest.permission.READ_MEDIA_AUDIO
                    )
                } else {
                    arrayOf(
                        Manifest.permission.READ_EXTERNAL_STORAGE,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                    )
                }

                val permissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions()
                ) { _ ->
                    viewModel.refresh()
                }

                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        if (!Environment.isExternalStorageManager()) {
                            val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                Uri.parse("package:$packageName"))
                            try { startActivity(intent) } catch (_: Exception) {
                                startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                            }
                        }
                    } else {
                        permissionLauncher.launch(permissions)
                    }
                }

                var currentRoute by remember { mutableStateOf("home") }

                BackHandler(enabled = currentRoute != "home") {
                    currentRoute = "home"
                }

                Row(Modifier.fillMaxSize()) {
                    if (isTv) {
                        NavigationRail(
                            containerColor = SurfaceContainer
                        ) {
                            items.forEach { screen ->
                                val selected = currentRoute == screen.route
                                NavigationRailItem(
                                    icon = { Icon(screen.icon, contentDescription = screen.title) },
                                    label = { Text(screen.title) },
                                    selected = selected,
                                    onClick = { currentRoute = screen.route },
                                    modifier = Modifier.tvFocus(),
                                    colors = androidx.compose.material3.NavigationRailItemDefaults.colors()
                                )
                            }
                        }
                    }
                    Scaffold(Modifier.weight(1f), bottomBar = {
                        if (!isTv) {
                            NavigationBar(containerColor = SurfaceContainer) {
                                items.forEach { screen ->
                                    NavigationBarItem(
                                        icon = { Icon(screen.icon, contentDescription = screen.title) },
                                        label = { Text(screen.title) },
                                        selected = currentRoute == screen.route,
                                        onClick = { currentRoute = screen.route }
                                    )
                                }
                            }
                        }
                    }) { innerPadding ->
                    when (currentRoute) {
                        "home" -> HomeScreen(
                            modifier = Modifier.padding(innerPadding),
                            viewModel = viewModel,
                            onNavigateToFiles = { path ->
                                viewModel.navigateToPath(path)
                                currentRoute = "files"
                            },
                            onNavigateToAnalysis = {
                                currentRoute = "analysis"
                            }
                        )
                        "files" -> {
                            val path by viewModel.currentPath.collectAsState()
                            BrowserScreen(
                                startPath = path,
                                modifier = Modifier.padding(innerPadding),
                                viewModel = viewModel
                            )
                        }
                        "transfers" -> TransfersScreen(
                            modifier = Modifier.padding(innerPadding),
                            viewModel = viewModel
                        )
                        "settings" -> SettingsScreen(
                            modifier = Modifier.padding(innerPadding),
                            viewModel = viewModel,
                            onNavigateToAnalysis = {
                                currentRoute = "analysis"
                            }
                        )
                        "analysis" -> StorageAnalysisScreen(
                            modifier = Modifier.padding(innerPadding),
                            viewModel = viewModel,
                            onBack = { currentRoute = "home" }
                        )
                        else -> HomeScreen(
                            modifier = Modifier.padding(innerPadding),
                            viewModel = viewModel,
                            onNavigateToFiles = { path ->
                                viewModel.navigateToPath(path)
                                currentRoute = "files"
                            },
                            onNavigateToAnalysis = {
                                currentRoute = "analysis"
                            }
                        )
                    }
                    }
                }
            }
        }
    }
}
