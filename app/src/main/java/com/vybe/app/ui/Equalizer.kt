package com.vybe.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vybe.app.playback.Fx
import com.vybe.app.ui.theme.Brand
import java.util.Locale

private val bandLabels = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")

@Composable
private fun FxCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Brand.Surface),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) { Column(Modifier.padding(16.dp), content = content) }
}

@Composable
private fun switchColors() = SwitchDefaults.colors(checkedTrackColor = Brand.Lime, checkedThumbColor = Brand.Bg)

@Composable
private fun sliderColors() = SliderDefaults.colors(
    thumbColor = Brand.Lime, activeTrackColor = Brand.Lime, inactiveTrackColor = Brand.Deep
)

@Composable
fun EqualizerScreen(vm: MainViewModel) {
    var askGain by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) { detectTapGestures(onTap = {}) }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.showEq = false }) { Icon(Icons.Rounded.ArrowBack, "Back", tint = Brand.Mint) }
            Text("Audio effects", color = Brand.Mint, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!Fx.attached) {
                Text("Effects are applied to the audio as soon as playback starts.", color = Brand.Muted, fontSize = 12.sp)
            }

            FxCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Equalizer", color = Brand.Mint, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Switch(
                        checked = Fx.eqEnabled, onCheckedChange = { Fx.eqEnabled = it; Fx.commit() },
                        enabled = Fx.eqAvail, colors = switchColors()
                    )
                }
                if (!Fx.eqAvail) Text("Not supported on this device.", color = Brand.Muted, fontSize = 12.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                    items(Fx.presets) { p ->
                        FilterChip(
                            selected = Fx.preset == p,
                            onClick = { Fx.applyPreset(p) },
                            label = { Text(p) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Brand.Deep, selectedLabelColor = Brand.Lime,
                                labelColor = Brand.Muted
                            )
                        )
                    }
                }
                bandLabels.forEachIndexed { i, label ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(label, color = Brand.Muted, fontSize = 12.sp, modifier = Modifier.width(60.dp))
                        Slider(
                            value = Fx.levels[i] / 100f,
                            onValueChange = { Fx.levels[i] = (it * 100).toInt(); Fx.preset = "Custom"; Fx.commit() },
                            valueRange = -15f..15f,
                            enabled = Fx.eqEnabled && Fx.eqAvail,
                            colors = sliderColors(),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            String.format(Locale.ROOT, "%+d dB", Fx.levels[i] / 100),
                            color = Brand.Mint, fontSize = 12.sp, modifier = Modifier.width(52.dp)
                        )
                    }
                }
            }

            FxCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Bass boost", color = Brand.Mint, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Switch(
                        checked = Fx.bassEnabled, onCheckedChange = { Fx.bassEnabled = it; Fx.commit() },
                        enabled = Fx.bassAvail, colors = switchColors()
                    )
                }
                if (!Fx.bassAvail) Text("Not supported on this device.", color = Brand.Muted, fontSize = 12.sp)
                Slider(
                    value = Fx.bassStrength / 1000f,
                    onValueChange = { Fx.bassStrength = (it * 1000).toInt(); Fx.commit() },
                    enabled = Fx.bassEnabled && Fx.bassAvail,
                    colors = sliderColors()
                )
                Text("${Fx.bassStrength / 10}%", color = Brand.Muted, fontSize = 12.sp)
            }

            FxCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Extra volume", color = Brand.Mint, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Switch(
                        checked = Fx.gainEnabled,
                        onCheckedChange = { if (it) askGain = true else { Fx.gainEnabled = false; Fx.commit() } },
                        enabled = Fx.gainAvail, colors = switchColors()
                    )
                }
                if (!Fx.gainAvail) Text("Not supported on this device.", color = Brand.Muted, fontSize = 12.sp)
                Slider(
                    value = Fx.gainMb.toFloat(),
                    onValueChange = { Fx.gainMb = it.toInt(); Fx.commit() },
                    valueRange = 0f..Fx.MAX_GAIN_MB.toFloat(),
                    enabled = Fx.gainEnabled && Fx.gainAvail,
                    colors = sliderColors()
                )
                Text(
                    String.format(Locale.ROOT, "+%.1f dB (max +%d dB)", Fx.gainMb / 100f, Fx.MAX_GAIN_MB / 100),
                    color = Brand.Muted, fontSize = 12.sp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Loud audio can distort and damage your hearing. Keep the system volume moderate. " +
                        "Vybe never bypasses Android's own volume safety warnings.",
                    color = if (Fx.gainEnabled && Fx.gainMb > 300) Brand.Lime else Brand.Muted,
                    fontSize = 12.sp
                )
            }
        }
    }

    if (askGain) {
        AlertDialog(
            onDismissRequest = { askGain = false },
            title = { Text("Hearing safety") },
            text = { Text("Extra volume amplifies the signal and can cause distortion and hearing damage. Start low and increase slowly. The boost is capped at +6 dB.") },
            confirmButton = {
                TextButton(onClick = { Fx.gainEnabled = true; Fx.commit(); askGain = false }) { Text("Enable", color = Brand.Lime) }
            },
            dismissButton = { TextButton(onClick = { askGain = false }) { Text("Cancel", color = Brand.Muted) } }
        )
    }
}
