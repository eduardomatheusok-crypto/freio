package com.eduardo.freio

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AjustesScreen(prefs: Prefs, key: Int, onOpenPause: () -> Unit) {
    val ctx = LocalContext.current
    val editable = remember(key) { prefs.canEditRules() }

    var targets by remember { mutableStateOf(prefs.targets) }
    var pauseSec by remember { mutableFloatStateOf(prefs.pauseSeconds.toFloat()) }
    var limitMin by remember { mutableFloatStateOf(prefs.sessionLimitMin.toFloat()) }
    var cooldownMin by remember { mutableFloatStateOf(prefs.cooldownMin.toFloat()) }
    var shorts by remember { mutableStateOf(prefs.blockShortForm) }
    var gray by remember { mutableStateOf(prefs.grayscale) }
    var grayStart by remember { mutableStateOf(prefs.grayscaleFromStart) }
    var armored by remember { mutableStateOf(prefs.armored) }
    val paused = remember(key) { prefs.isPaused() }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp),
    ) {
        ScreenTitle("Ajustes")
        if (!editable) {
            Text(
                "🔒 Modo blindado: as regras estão travadas. Pause a proteção para mudar.",
                fontSize = 13.sp,
                color = C.Muted,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        SectionLabel("Apps com pausa")
        Panel(Modifier.fillMaxWidth(), radius = 24.dp, padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
            val entries = Apps.KNOWN.entries.toList()
            entries.forEachIndexed { i, (pkg, name) ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 10.dp)) {
                    AppIcon(pkg, name)
                    Spacer(Modifier.width(12.dp))
                    Text(name, fontSize = 15.sp, color = if (editable) C.Text else C.Dim, modifier = Modifier.weight(1f))
                    Switch(
                        checked = pkg in targets,
                        enabled = editable,
                        colors = monoSwitchColors(),
                        onCheckedChange = { on ->
                            val set = prefs.targets.toMutableSet()
                            if (on) set += pkg else set -= pkg
                            prefs.targets = set
                            targets = set
                        },
                    )
                }
                if (i < entries.lastIndex) Divider()
            }
        }

        SectionLabel("Regras")
        Panel(Modifier.fillMaxWidth(), radius = 24.dp, padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
            SliderRow("Respiração antes de abrir", pauseSec, 0f..30f, 29, "s", editable,
                onChange = { pauseSec = it }, onDone = { prefs.pauseSeconds = pauseSec.toInt() })
            Spacer(Modifier.height(8.dp))
            SliderRow("Limite por sessão", limitMin, 1f..60f, 58, "min", editable,
                onChange = { limitMin = it }, onDone = { prefs.sessionLimitMin = limitMin.toInt() })
            Spacer(Modifier.height(8.dp))
            SliderRow("Bloqueio depois do limite", cooldownMin, 5f..120f, 22, "min", editable,
                onChange = { cooldownMin = it }, onDone = { prefs.cooldownMin = cooldownMin.toInt() })
        }

        SectionLabel("Filtros")
        Panel(Modifier.fillMaxWidth(), radius = 24.dp, padding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)) {
            ToggleRow("Bloquear Reels e Shorts", "Te tira do feed de vídeo curto", shorts, editable) {
                shorts = it; prefs.blockShortForm = it
            }
            Spacer(Modifier.height(16.dp))
            ToggleRow("Tela preto e branco", "Durante a sessão nos apps com pausa", gray, editable) {
                gray = it; prefs.grayscale = it
            }
            if (gray) {
                Spacer(Modifier.height(16.dp))
                ToggleRow("Desde o início da sessão", "Desligado: só da metade em diante", grayStart, editable) {
                    grayStart = it; prefs.grayscaleFromStart = it
                }
            }
        }

        SectionLabel("Proteção")
        Panel(Modifier.fillMaxWidth(), radius = 24.dp, padding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)) {
            // ligar o blindado é sempre permitido; desligar, só com a proteção pausada
            ToggleRow(
                "Modo blindado",
                if (armored && !paused) "Pra desligar, pause a proteção antes" else "Impede desligar o Freio num impulso",
                armored,
                enabled = !armored || paused,
            ) { armored = it; prefs.armored = it }
            Spacer(Modifier.height(14.dp))
            AdminRow(ctx)
            Spacer(Modifier.height(10.dp))
            NavRow("Pausar proteção", "Frase + espera de 10 min", onOpenPause)
        }

        SectionLabel("Preto e branco automático")
        GrayscalePanel(ctx)

        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun AdminRow(ctx: Context) {
    val dpm = ctx.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    val admin = ComponentName(ctx, AdminReceiver::class.java)
    if (dpm.isAdminActive(admin)) {
        Column {
            Text("Proteção contra desinstalar", fontSize = 15.sp, color = C.Text)
            Text("Ativa", fontSize = 13.sp, color = C.Muted, modifier = Modifier.padding(top = 2.dp))
        }
    } else {
        NavRow("Proteção contra desinstalar", "Toque para ativar (administrador do dispositivo)") {
            ctx.startActivity(
                Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                    .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
                    .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Assim o Freio não pode ser desinstalado num impulso.")
            )
        }
    }
}

@Composable
private fun GrayscalePanel(ctx: Context) {
    val scope = rememberCoroutineScope()
    val granted = remember { Grayscale.hasPermission(ctx) }
    Panel(Modifier.fillMaxWidth(), radius = 24.dp, padding = PaddingValues(16.dp)) {
        if (granted) {
            Text("Liberado ✓", fontSize = 15.sp, color = C.Text)
            OutlinedButton(
                onClick = {
                    Grayscale.set(ctx, true)
                    scope.launch {
                        delay(5000)
                        Grayscale.set(ctx, false)
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = C.Text),
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(46.dp),
            ) { Text("Testar por 5 segundos") }
        } else {
            Text(
                "Precisa liberar uma vez pelo computador (ADB, com depuração USB ligada):",
                fontSize = 14.sp,
                color = C.Soft,
            )
            SelectionContainer {
                Text(
                    "adb shell pm grant ${ctx.packageName} android.permission.WRITE_SECURE_SETTINGS",
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = C.Text,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}
