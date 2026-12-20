package com.eduardo.freio

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun PausarScreen(prefs: Prefs, onBack: () -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }
    var req by remember { mutableLongStateOf(prefs.pauseRequestedAt) }
    var until by remember { mutableLongStateOf(prefs.pauseUntil) }
    var phrase by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }

    val waitEnd = req + Prefs.PAUSE_WAIT_MS
    val windowEnd = waitEnd + Prefs.PAUSE_WINDOW_MS

    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 16.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = C.Text)
            }
            Text("Pausar proteção", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = C.Text)
        }
        Spacer(Modifier.height(16.dp))

        Panel(Modifier.fillMaxWidth(), radius = 24.dp) {
            when {
                now < until -> {
                    Text("Pausado até ${Ui.hhmm(until)}", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = C.Text)
                    PrimaryButton("Retomar agora", green = true) {
                        prefs.pauseUntil = 0L
                        until = 0L
                    }
                }

                req == 0L || now > windowEnd -> {
                    Text(
                        "Pausar não é instantâneo de propósito. Você digita a frase, espera 10 minutos " +
                            "e só então pode pausar por 30 min. Se a vontade passar nesse meio tempo, melhor ainda.",
                        fontSize = 14.sp,
                        color = C.Soft,
                    )
                    Text(
                        "Digite: \"${Prefs.PAUSE_PHRASE}\"",
                        fontSize = 14.sp,
                        color = C.Text,
                        modifier = Modifier.padding(top = 14.dp),
                    )
                    OutlinedTextField(
                        value = phrase,
                        onValueChange = { phrase = it; wrong = false },
                        singleLine = true,
                        isError = wrong,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = C.Text,
                            unfocusedBorderColor = C.Off,
                            cursorColor = C.Text,
                            focusedTextColor = C.Text,
                            unfocusedTextColor = C.Text,
                        ),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    )
                    if (wrong) Text("Frase diferente. Digite exatamente.", fontSize = 13.sp, color = C.Muted)
                    PrimaryButton("Começar espera de 10 min") {
                        if (phrase.trim().lowercase() == Prefs.PAUSE_PHRASE) {
                            val t = System.currentTimeMillis()
                            prefs.pauseRequestedAt = t
                            req = t
                            phrase = ""
                        } else {
                            wrong = true
                        }
                    }
                }

                now < waitEnd -> {
                    val left = waitEnd - now
                    Text("Espera em andamento", fontSize = 14.sp, color = C.Muted)
                    Text(
                        String.format("%02d:%02d", left / 60_000, (left / 1000) % 60),
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold,
                        color = C.Text,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Text("Ainda quer mesmo? Vai beber uma água enquanto isso.", fontSize = 14.sp, color = C.Soft)
                    PrimaryButton("Desisti de pausar", green = true) {
                        prefs.pauseRequestedAt = 0L
                        req = 0L
                    }
                }

                else -> {
                    Text("Espera concluída. Você tem até ${Ui.hhmm(windowEnd)} pra confirmar.", fontSize = 15.sp, color = C.Text)
                    PrimaryButton("Não precisa mais", green = true) {
                        prefs.pauseRequestedAt = 0L
                        req = 0L
                    }
                    TextButton(
                        onClick = {
                            val t = System.currentTimeMillis() + Prefs.PAUSE_DURATION_MS
                            prefs.pauseUntil = t
                            prefs.pauseRequestedAt = 0L
                            until = t
                            req = 0L
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Pausar por 30 min", color = C.Muted) }
                }
            }
        }
    }
}

@Composable
private fun PrimaryButton(label: String, green: Boolean = false, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (green) C.GreenBtn else C.Text,
            contentColor = if (green) C.Text else C.Bg,
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp).height(50.dp),
    ) { Text(label, fontWeight = FontWeight.SemiBold) }
}
