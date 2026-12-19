package com.hg.chessanalyzer.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hg.chessanalyzer.AppViewModel
import com.hg.chessanalyzer.Screen
import com.hg.chessanalyzer.chess.Chess
import com.hg.chessanalyzer.tr

@Composable
private fun MenuRow(icon: ImageVector, title: String, subtitle: String, badge: String? = null, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.surface)
            .clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(p.primary.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = p.secondary) }
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            Text(subtitle, color = p.muted, fontSize = 13.sp)
        }
        if (badge != null) {
            Box(Modifier.clip(CircleShape).background(p.primary).padding(horizontal = 9.dp, vertical = 3.dp)) {
                Text(badge, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun HomeScreen(vm: AppViewModel) {
    val p = LocalPalette.current
    var showImport by remember { mutableStateOf(false) }
    var showFen by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val pulse = rememberInfiniteTransition(label = "pulse")
    val glow by pulse.animateFloat(
        0.18f, 0.42f,
        infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "glow",
    )

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().height(360.dp).background(Brush.verticalGradient(listOf(p.primary.copy(alpha = glow), Color.Transparent))))
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.End) {
                IconButton(onClick = { vm.go(Screen.SETTINGS) }) { Icon(Icons.Filled.Settings, tr("Cài đặt", "Settings")) }
            }
            Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(98.dp).clip(RoundedCornerShape(30.dp))
                        .background(Brush.linearGradient(listOf(p.secondary, p.primary))),
                    contentAlignment = Alignment.Center,
                ) { Text("\u265E\uFE0E", fontSize = 58.sp, color = Color.White) }
                Spacer(Modifier.height(14.dp))
                Text(
                    "HG Chess Analyzer",
                    style = TextStyle(
                        brush = Brush.horizontalGradient(listOf(p.secondary, p.primary)),
                        fontSize = 30.sp, fontWeight = FontWeight.ExtraBold,
                    ),
                )
                Text(tr("Phân tích cờ vua bằng Stockfish — ngay trên máy", "Stockfish chess analysis — right on your device"),
                    color = p.muted, fontSize = 14.sp)
            }
            AnimatedVisibility(visible, enter = fadeIn(tween(600)) + slideInVertically(tween(600)) { it / 8 }) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    MenuRow(Icons.Filled.PlayArrow, tr("Phân tích mới", "New Analysis"),
                        tr("Bàn cờ trống — tự đi các nước rồi phân tích", "Fresh board — play moves, then analyse")) { vm.newGame() }
                    MenuRow(Icons.Filled.Add, tr("Nhập PGN", "Import PGN"),
                        tr("Dán PGN hoặc chọn file .pgn", "Paste a PGN or pick a .pgn file")) { showImport = true }
                    MenuRow(Icons.Filled.Create, tr("Thiết lập thế cờ", "Position Setup"),
                        tr("Mở một thế cờ từ FEN", "Open a position from FEN")) { showFen = true }
                    MenuRow(Icons.Filled.DateRange, tr("Lịch sử phân tích", "Analysis History"),
                        tr("Các ván đã phân tích, xem lại offline", "Analysed games, available offline"),
                        badge = vm.history.size.takeIf { it > 0 }?.toString()) { vm.go(Screen.HISTORY) }
                    MenuRow(Icons.Filled.Settings, tr("Cài đặt", "Settings"),
                        tr("Độ sâu, engine, bàn cờ, ngôn ngữ", "Depth, engine, board, language")) { vm.go(Screen.SETTINGS) }
                }
            }
            Spacer(Modifier.height(22.dp))
            Text("v1.0 · Stockfish (GPLv3)", color = p.muted.copy(alpha = 0.7f), fontSize = 12.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(18.dp))
        }
    }
    if (showImport) PgnImportDialog(onDismiss = { showImport = false }, onImport = { vm.importPgn(it) })
    if (showFen) FenDialog(initial = Chess.START_FEN, onDismiss = { showFen = false }, onOpen = { vm.openPosition(it) })
}
