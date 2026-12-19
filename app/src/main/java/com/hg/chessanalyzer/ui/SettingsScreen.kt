package com.hg.chessanalyzer.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hg.chessanalyzer.AppViewModel
import com.hg.chessanalyzer.tr

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(
        Modifier.clip(RoundedCornerShape(12.dp))
            .background(if (selected) p.primary else p.surface2)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 9.dp),
    ) { Text(label, color = if (selected) Color.White else p.text, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, fontSize = 14.sp) }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val p = LocalPalette.current
    val s = vm.settings
    val cores = Runtime.getRuntime().availableProcessors().coerceIn(1, 8)
    Column(Modifier.fillMaxSize()) {
        TopBar(tr("Cài đặt", "Settings"), onBack = { vm.back() })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            HGCard {
                Text(tr("Engine Stockfish", "Stockfish engine"), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("${tr("Độ sâu phân tích", "Analysis depth")}: ${s.depth}", fontSize = 14.sp)
                Slider(value = s.depth.toFloat(), onValueChange = { vm.updateSettings(s.copy(depth = it.toInt())) }, valueRange = 6f..24f, steps = 17)
                Text(tr("Càng sâu càng chính xác nhưng càng chậm (khuyến nghị 12–16 trên điện thoại).", "Deeper = more accurate but slower (12–16 recommended on phones)."), color = p.muted, fontSize = 12.sp)
                Text("${tr("Số luồng CPU", "CPU threads")}: ${s.threads.coerceAtMost(cores)}", fontSize = 14.sp)
                if (cores > 1) Slider(
                    value = s.threads.coerceAtMost(cores).toFloat(), onValueChange = { vm.updateSettings(s.copy(threads = it.toInt())) },
                    valueRange = 1f..cores.toFloat(), steps = (cores - 2).coerceAtLeast(0),
                )
                Text("${tr("Bộ nhớ băm", "Hash memory")} (MB)", fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(16, 32, 64, 128, 256).forEach { Chip("$it", s.hashMb == it) { vm.updateSettings(s.copy(hashMb = it)) } }
                }
                SwitchRow(tr("Tự đánh giá thế cờ hiện tại", "Auto-evaluate current position"), s.liveEval) { vm.updateSettings(s.copy(liveEval = it)) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.weight(1f)) { OutlineButton(if (vm.testing) "…" else tr("Kiểm tra engine", "Test engine"), Modifier.fillMaxWidth(), enabled = !vm.testing) { vm.testEngine() } }
                }
                vm.testResult?.let { Text(it, fontSize = 13.sp) }
            }
            HGCard {
                Text(tr("Bàn cờ", "Board"), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BoardThemes.forEachIndexed { i, t ->
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                .border(BorderStroke(2.dp, if (s.boardTheme == i) p.secondary else Color.Transparent), RoundedCornerShape(12.dp))
                                .clickable { vm.updateSettings(s.copy(boardTheme = i)) }.padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Row { Box(Modifier.size(22.dp).background(t.light)); Box(Modifier.size(22.dp).background(t.dark)) }
                            Row { Box(Modifier.size(22.dp).background(t.dark)); Box(Modifier.size(22.dp).background(t.light)) }
                            Text(t.name, fontSize = 11.sp)
                        }
                    }
                }
                SwitchRow(tr("Hiện nước đi hợp lệ", "Show legal moves"), s.showLegal) { vm.updateSettings(s.copy(showLegal = it)) }
            }
            HGCard {
                Text(tr("Giao diện", "Appearance"), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Palettes.forEachIndexed { i, pal -> Chip(pal.name, s.appTheme == i) { vm.updateSettings(s.copy(appTheme = i)) } }
                }
                SwitchRow(tr("Âm thanh nước đi", "Move sounds"), s.sound) { vm.updateSettings(s.copy(sound = it)) }
                Text(tr("Ngôn ngữ", "Language"), fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("Tiếng Việt", s.vi) { vm.updateSettings(s.copy(vi = true)) }
                    Chip("English", !s.vi) { vm.updateSettings(s.copy(vi = false)) }
                }
            }
            Text("HG Chess Analyzer 1.0 · Stockfish (GPLv3) · chesslib (Apache-2.0)", color = p.muted, fontSize = 12.sp)
            Box(Modifier.size(10.dp))
        }
    }
}
