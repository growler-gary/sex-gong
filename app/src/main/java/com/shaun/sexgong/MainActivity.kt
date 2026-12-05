package com.shaun.sexgong

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shaun.sexgong.ui.CeremonyOverlay
import com.shaun.sexgong.ui.CircleTab
import com.shaun.sexgong.ui.GongTab
import com.shaun.sexgong.ui.HistoryTab
import com.shaun.sexgong.ui.MainViewModel
import com.shaun.sexgong.ui.OnboardingScreen
import com.shaun.sexgong.ui.StatsTab
import com.shaun.sexgong.ui.theme.GongDeep
import com.shaun.sexgong.ui.theme.GongGold
import com.shaun.sexgong.ui.theme.SexGongTheme

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* optional */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        maybeRequestNotifications()
        handleIntent(intent)

        setContent {
            SexGongTheme {
                val bag by vm.ui.collectAsStateWithLifecycle()
                val snack = remember { SnackbarHostState() }
                var tab by rememberSaveable { mutableIntStateOf(0) }

                LaunchedEffect(bag.statusMessage) {
                    val msg = bag.statusMessage ?: return@LaunchedEffect
                    snack.showSnackbar(msg)
                    vm.clearStatus()
                }

                if (!bag.ready) {
                    OnboardingScreen(
                        onCreate = vm::createCircle,
                        onJoin = vm::joinCircle,
                    )
                } else {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = MaterialTheme.colorScheme.background,
                        snackbarHost = { SnackbarHost(snack) },
                        bottomBar = {
                            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                                val colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = GongGold,
                                    selectedTextColor = GongGold,
                                    indicatorColor = GongDeep,
                                )
                                NavigationBarItem(
                                    selected = tab == 0,
                                    onClick = { tab = 0 },
                                    icon = { Icon(Icons.Default.NotificationsActive, null) },
                                    label = { Text("Gong") },
                                    colors = colors,
                                )
                                NavigationBarItem(
                                    selected = tab == 1,
                                    onClick = { tab = 1 },
                                    icon = { Icon(Icons.Default.History, null) },
                                    label = { Text("History") },
                                    colors = colors,
                                )
                                NavigationBarItem(
                                    selected = tab == 2,
                                    onClick = { tab = 2 },
                                    icon = { Icon(Icons.Default.QueryStats, null) },
                                    label = { Text("Stats") },
                                    colors = colors,
                                )
                                NavigationBarItem(
                                    selected = tab == 3,
                                    onClick = { tab = 3 },
                                    icon = { Icon(Icons.Default.Groups, null) },
                                    label = { Text("Circle") },
                                    colors = colors,
                                )
                            }
                        },
                    ) { padding ->
                        Box(Modifier.fillMaxSize().padding(padding)) {
                            when (tab) {
                                0 -> GongTab(
                                    bag = bag,
                                    onToggleTarget = vm::toggleTarget,
                                    onSelectAll = vm::selectAllOthers,
                                    onPosition = vm::setPosition,
                                    onGong = vm::gong,
                                )
                                1 -> HistoryTab(
                                    gongs = bag.gongs,
                                    onClear = vm::clearHistory,
                                )
                                2 -> StatsTab(stats = bag.stats)
                                else -> CircleTab(
                                    bag = bag,
                                    onSwitchProfile = vm::switchProfile,
                                    onAddFriend = vm::addFriend,
                                    onRefreshInvite = vm::refreshInvite,
                                    onFullScreen = vm::setFullScreen,
                                )
                            }
                            CeremonyOverlay(
                                state = bag.ceremony,
                                onDismiss = vm::dismissCeremony,
                            )
                        }
                    }
                }

                // Widget deep link gong
                LaunchedEffect(Unit) {
                    if (intent?.getBooleanExtra(EXTRA_WIDGET_GONG, false) == true) {
                        intent?.removeExtra(EXTRA_WIDGET_GONG)
                        if (bag.ready) vm.gong()
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(EXTRA_SHOW_CEREMONY, false)) {
            vm.showCeremonyFromIntent(
                intent.getStringExtra(EXTRA_CEREMONY_FROM),
                intent.getStringExtra(EXTRA_CEREMONY_POSITION),
            )
            intent.removeExtra(EXTRA_SHOW_CEREMONY)
        }
        if (intent.getBooleanExtra(EXTRA_WIDGET_GONG, false)) {
            // handled in compose once ready
        }
        val data = intent.data
        if (data != null && data.scheme == "sexgong" && data.host == "join") {
            val code = data.lastPathSegment.orEmpty()
            // User still confirms name on onboarding; pre-fill via status
        }
    }

    private fun maybeRequestNotifications() {
        if (Build.VERSION.SDK_INT >= 33) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    companion object {
        const val EXTRA_SHOW_CEREMONY = "show_ceremony"
        const val EXTRA_CEREMONY_FROM = "ceremony_from"
        const val EXTRA_CEREMONY_POSITION = "ceremony_position"
        const val EXTRA_WIDGET_GONG = "widget_gong"
    }
}
