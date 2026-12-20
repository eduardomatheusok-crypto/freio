package com.eduardo.freio

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DayStats(
    val attempts: Int,
    val gaveUp: Int,
    val opened: Int,
    val pickups: Int,
    val longest: Long,
    val total: Long,
    val limits: Int,
    val shorts: Int,
    val topReason: String?,
)

fun Db.stats(from: Long, to: Long) = DayStats(
    attempts = count(Events.ATTEMPT, from, to),
    gaveUp = count(Events.GAVE_UP, from, to),
    opened = count(Events.OPENED, from, to),
    pickups = count(Events.PICKUP, from, to),
    longest = longestSession(from, to),
    total = totalSession(from, to),
    limits = count(Events.LIMIT_HIT, from, to),
    shorts = count(Events.SHORTS_BLOCKED, from, to),
    topReason = topReason(from, to),
)

@Composable
fun HojeScreen(prefs: Prefs, db: Db, key: Int) {
    val ctx = LocalContext.current
    val from = Ui.startOfDay()
    val s = remember(key) { db.stats(from, from + DAY_MS) }
    val enabled = remember(key) { isServiceEnabled(ctx) }
    val paused = remember(key) { prefs.isPaused() }
    val date = remember {
        SimpleDateFormat("EEEE, d 'de' MMMM", Locale("pt", "BR")).format(Date())
            .replaceFirstChar { it.uppercase() }
    }
    val pct = if (s.attempts > 0) s.gaveUp.toFloat() / s.attempts else 0f

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 28.dp)) {
            Text("Freio", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = C.Text, modifier = Modifier.weight(1f))
            StatusPill(enabled, paused, prefs.pauseUntil)
        }
        Text(date, fontSize = 14.sp, color = C.Muted, modifier = Modifier.padding(top = 6.dp))

        if (!enabled) {
            Spacer(Modifier.height(16.dp))
            ActivateCard()
        }

        Spacer(Modifier.height(22.dp))
        Panel(Modifier.fillMaxWidth(), radius = 28.dp, padding = PaddingValues(vertical = 26.dp, horizontal = 20.dp)) {
            Box(Modifier.align(Alignment.CenterHorizontally), contentAlignment = Alignment.Center) {
                Ring(pct, 200.dp)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${s.gaveUp}", fontSize = 56.sp, fontWeight = FontWeight.Bold, color = C.Text)
                    Text(if (s.gaveUp == 1) "desistência" else "desistências", fontSize = 14.sp, color = C.Soft)
                }
            }
            val line = if (s.attempts == 0) {
                buildAnnotatedString { append("Nenhuma tentativa ainda hoje") }
            } else {
                buildAnnotatedString {
                    append("Você deixou pra lá ")
                    withStyle(SpanStyle(color = C.Green, fontWeight = FontWeight.Bold)) { append("${(pct * 100).toInt()}%") }
                    append(" das ${s.attempts} tentativas")
                }
            }
            Text(
                line,
                fontSize = 15.sp,
                color = C.Bright,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            )
        }

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Pegou o celular", "${s.pickups}x", Modifier.weight(1f))
            StatCard("Maior sessão", Ui.duration(s.longest), Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Tempo em sessões", Ui.duration(s.total), Modifier.weight(1f))
            StatCard("Motivo mais comum", s.topReason ?: "—", Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Panel(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
            Row {
                Text("Reels/Shorts barrados  ", fontSize = 14.sp, color = C.Soft)
                Text("${s.shorts}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = C.Text, modifier = Modifier.weight(1f))
                Text("Limites estourados  ", fontSize = 14.sp, color = C.Soft)
                Text("${s.limits}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = C.Text)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ActivateCard() {
    val ctx = LocalContext.current
    Panel(Modifier.fillMaxWidth(), radius = 20.dp) {
        Text("A proteção está desligada", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = C.Text)
        Text(
            "Ative em Configurações → Acessibilidade → Apps instalados → Freio.\n\n" +
                "Se aparecer \"configuração restrita\": Configurações → Apps → Freio → ⋮ → " +
                "Permitir configurações restritas, e tente de novo.",
            fontSize = 14.sp,
            color = C.Soft,
            modifier = Modifier.padding(top = 6.dp),
        )
        Button(
            onClick = { ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
            colors = ButtonDefaults.buttonColors(containerColor = C.Text, contentColor = C.Bg),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(48.dp),
        ) { Text("Abrir Acessibilidade", fontWeight = FontWeight.SemiBold) }
        TextButton(
            onClick = {
                ctx.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(Uri.parse("package:${ctx.packageName}"))
                )
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Abrir informações do app", color = C.Soft) }
    }
}
