package com.eduardo.freio

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class DayBar(val label: String, val attempts: Int, val gaveUp: Int, val today: Boolean)

@Composable
fun HistoricoScreen(db: Db, key: Int) {
    var month by rememberSaveable { mutableStateOf(false) }
    val days = if (month) 30 else 7

    val bars = remember(key, month) {
        val fmt = SimpleDateFormat("EEE", Locale("pt", "BR"))
        (days - 1 downTo 0).map { i ->
            val f = Ui.startOfDay(i)
            DayBar(
                label = fmt.format(Date(f)).replace(".", "").take(3).replaceFirstChar { it.uppercase() },
                attempts = db.count(Events.ATTEMPT, f, f + DAY_MS),
                gaveUp = db.count(Events.GAVE_UP, f, f + DAY_MS),
                today = i == 0,
            )
        }
    }
    val from = Ui.startOfDay(days - 1)
    val to = Ui.startOfDay() + DAY_MS
    val prevFrom = from - days * DAY_MS
    val period = remember(key, month) { db.stats(from, to) }
    val prev = remember(key, month) { db.stats(prevFrom, from) }
    val reasons = remember(key, month) { db.reasonCounts(from, to) }

    val rate = if (period.attempts > 0) period.gaveUp * 100 / period.attempts else 0
    val prevRate = if (prev.attempts > 0) prev.gaveUp * 100 / prev.attempts else -1
    val maxAttempts = (bars.maxOfOrNull { it.attempts } ?: 0).coerceAtLeast(1)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 28.dp)) {
            Text("Histórico", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = C.Text, modifier = Modifier.weight(1f))
            Row(
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(C.Card)
                    .padding(4.dp),
            ) {
                Segment("Semana", !month) { month = false }
                Segment("Mês", month) { month = true }
            }
        }

        Spacer(Modifier.height(20.dp))
        Panel(Modifier.fillMaxWidth(), radius = 24.dp, padding = PaddingValues(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text("Taxa de desistência", fontSize = 12.sp, color = C.Muted)
                    Text("$rate%", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = C.Text)
                }
                if (prevRate >= 0 && period.attempts > 0) {
                    val diff = rate - prevRate
                    val label = if (month) "mês passado" else "semana passada"
                    Text(
                        if (diff >= 0) "↑ $diff pts vs $label" else "↓ ${-diff} pts vs $label",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (diff >= 0) C.Green else C.Muted,
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth().height(140.dp).padding(top = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                val barW = if (month) 6.dp else 26.dp
                bars.forEach { b ->
                    Box(Modifier.width(barW).fillMaxHeight()) {
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .fillMaxHeight(b.attempts.toFloat() / maxAttempts)
                                .clip(RoundedCornerShape(if (month) 3.dp else 8.dp))
                                .background(C.Track),
                        )
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .fillMaxHeight(b.gaveUp.toFloat() / maxAttempts)
                                .clip(RoundedCornerShape(if (month) 3.dp else 8.dp))
                                .background(if (b.today) C.Green else C.GreenDim),
                        )
                    }
                }
            }
            if (!month) {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    bars.forEach { b ->
                        Text(
                            b.label,
                            fontSize = 12.sp,
                            color = if (b.today) C.Text else C.Muted,
                            fontWeight = if (b.today) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.width(34.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
            } else {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Text("30 dias atrás", fontSize = 12.sp, color = C.Muted, modifier = Modifier.weight(1f))
                    Text("Hoje", fontSize = 12.sp, color = C.Text)
                }
            }
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Legend(C.GreenDim, "Desistências")
                Legend(C.Track, "Tentativas")
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Média de pickups/dia", "${period.pickups / days}x", Modifier.weight(1f))
            StatCard(if (month) "Maior sessão do mês" else "Maior sessão da semana", Ui.duration(period.longest), Modifier.weight(1f))
        }

        Spacer(Modifier.height(14.dp))
        Panel(Modifier.fillMaxWidth(), radius = 24.dp) {
            Text("Por que você abre", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = C.Text)
            val total = reasons.sumOf { it.second }
            if (total == 0) {
                Text(
                    "Ainda sem dados. Toda vez que você escolher \"abrir mesmo assim\", o motivo aparece aqui.",
                    fontSize = 14.sp,
                    color = C.Muted,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            reasons.forEach { (reason, n) ->
                val p = n * 100 / total
                Column(Modifier.padding(top = 12.dp)) {
                    Row {
                        Text(reason, fontSize = 14.sp, color = C.Text, modifier = Modifier.weight(1f))
                        Text("$p%", fontSize = 14.sp, color = C.Muted)
                    }
                    Box(
                        Modifier
                            .padding(top = 6.dp)
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(C.Track),
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(n.toFloat() / total)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(99.dp))
                                .background(C.Bright),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Segment(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) C.Chip else C.Card)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) C.Text else C.Muted,
        )
    }
}

@Composable
private fun Legend(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Text(label, fontSize = 12.sp, color = C.Muted)
    }
}
