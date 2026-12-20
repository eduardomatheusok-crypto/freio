package com.eduardo.freio

import android.content.Context
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val resumeTick = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = Prefs(this)
        val db = Db(this)
        setContent {
            FreioTheme {
                FreioApp(prefs, db, resumeTick.intValue)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumeTick.intValue++
    }
}

const val DAY_MS = 24 * 60 * 60_000L

fun isServiceEnabled(ctx: Context): Boolean {
    if (FreioService.running) return true
    val enabled = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        ?: return false
    return enabled.contains(ctx.packageName)
}

@Composable
fun FreioApp(prefs: Prefs, db: Db, resumeTick: Int) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var pauseScreen by rememberSaveable { mutableIntStateOf(0) } // 1 = tela "pausar proteção"
    var pulse by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(3000)
            pulse++
        }
    }
    val key = resumeTick * 100_000 + pulse

    BackHandler(enabled = pauseScreen == 1) { pauseScreen = 0 }

    Scaffold(
        containerColor = C.Bg,
        bottomBar = {
            if (pauseScreen == 0) {
                NavigationBar(containerColor = C.Bar) {
                    val colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = C.Text,
                        selectedTextColor = C.Text,
                        indicatorColor = C.Chip,
                        unselectedIconColor = C.Muted,
                        unselectedTextColor = C.Muted,
                    )
                    NavigationBarItem(
                        selected = tab == 0, onClick = { tab = 0 },
                        icon = { Icon(Icons.Outlined.Home, contentDescription = null) },
                        label = { Text("Hoje") }, colors = colors,
                    )
                    NavigationBarItem(
                        selected = tab == 1, onClick = { tab = 1 },
                        icon = { Icon(Icons.Outlined.DateRange, contentDescription = null) },
                        label = { Text("Histórico") }, colors = colors,
                    )
                    NavigationBarItem(
                        selected = tab == 2, onClick = { tab = 2 },
                        icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                        label = { Text("Ajustes") }, colors = colors,
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                pauseScreen == 1 -> PausarScreen(prefs, onBack = { pauseScreen = 0 })
                tab == 0 -> HojeScreen(prefs, db, key)
                tab == 1 -> HistoricoScreen(db, key)
                else -> AjustesScreen(prefs, key, onOpenPause = { pauseScreen = 1 })
            }
        }
    }
}
