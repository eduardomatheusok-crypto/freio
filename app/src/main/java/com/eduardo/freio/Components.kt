package com.eduardo.freio

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    radius: Dp = 20.dp,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(radius))
            .background(C.Card)
            .padding(padding),
        content = content,
    )
}

@Composable
fun ScreenTitle(text: String) {
    Text(
        text,
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold,
        color = C.Text,
        modifier = Modifier.padding(top = 28.dp),
    )
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = C.Muted,
        letterSpacing = 0.6.sp,
        modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
    )
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier, valueColor: Color = C.Text) {
    Panel(modifier, padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
        Text(label, fontSize = 12.sp, color = C.Muted)
        Text(
            value,
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** Anel de progresso: trilha cinza, arco verde. */
@Composable
fun Ring(fraction: Float, size: Dp, stroke: Dp = 16.dp) {
    val animated by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(900), label = "ring")
    Canvas(Modifier.size(size)) {
        val w = stroke.toPx()
        val topLeft = Offset(w / 2, w / 2)
        val arc = Size(this.size.width - w, this.size.height - w)
        drawArc(C.Track, 0f, 360f, false, topLeft, arc, style = Stroke(w))
        if (animated > 0f) {
            drawArc(C.Green, -90f, 360f * animated, false, topLeft, arc, style = Stroke(w, cap = StrokeCap.Round))
        }
    }
}

@Composable
fun monoSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = C.Bg,
    checkedTrackColor = C.Text,
    checkedBorderColor = C.Text,
    uncheckedThumbColor = C.Dim,
    uncheckedTrackColor = C.Off,
    uncheckedBorderColor = C.Off,
    disabledCheckedThumbColor = C.Bg,
    disabledCheckedTrackColor = C.Dim,
    disabledUncheckedThumbColor = C.Track,
    disabledUncheckedTrackColor = C.Track,
)

@Composable
fun ToggleRow(title: String, subtitle: String?, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, color = if (enabled) C.Text else C.Dim)
            if (subtitle != null) Text(subtitle, fontSize = 13.sp, color = C.Muted, modifier = Modifier.padding(top = 2.dp))
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled, colors = monoSwitchColors())
    }
}

@Composable
fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    unit: String,
    enabled: Boolean,
    onChange: (Float) -> Unit,
    onDone: () -> Unit,
) {
    Column {
        Row(Modifier.fillMaxWidth()) {
            Text(label, fontSize = 15.sp, color = if (enabled) C.Text else C.Dim, modifier = Modifier.weight(1f))
            Text("${value.toInt()} $unit", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = C.Text)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            onValueChangeFinished = onDone,
            valueRange = range,
            steps = steps,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = C.Text,
                activeTrackColor = C.Text,
                inactiveTrackColor = C.Off,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
                disabledThumbColor = C.Dim,
                disabledActiveTrackColor = C.Dim,
                disabledInactiveTrackColor = C.Track,
            ),
        )
    }
}

/** Linha clicável com seta. */
@Composable
fun NavRow(title: String, subtitle: String?, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, color = C.Text)
            if (subtitle != null) Text(subtitle, fontSize = 13.sp, color = C.Muted, modifier = Modifier.padding(top = 2.dp))
        }
        Text("›", fontSize = 24.sp, color = C.Muted)
    }
}

@Composable
fun AppIcon(pkg: String, name: String) {
    val ctx = LocalContext.current
    val bmp: ImageBitmap? = remember(pkg) {
        try {
            ctx.packageManager.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }
    if (bmp != null) {
        Image(bmp, contentDescription = null, modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)))
    } else {
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(C.Track),
            contentAlignment = Alignment.Center,
        ) {
            Text(name.take(1), color = C.Soft, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun StatusPill(enabled: Boolean, paused: Boolean, pauseUntil: Long) {
    val (label, dot) = when {
        !enabled -> "Desligado" to C.Dim
        paused -> "Pausado até ${Ui.hhmm(pauseUntil)}" to C.Dim
        else -> "Ativo" to C.Bright
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xFF1A1D24))
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = C.Bright)
    }
}

@Composable
fun Divider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(C.Line))
}
