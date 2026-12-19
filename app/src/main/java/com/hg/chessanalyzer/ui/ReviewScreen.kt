package com.hg.chessanalyzer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hg.chessanalyzer.AppViewModel
import com.hg.chessanalyzer.analysis.Quality
import com.hg.chessanalyzer.analysis.SideStats
import com.hg.chessanalyzer.chess.Chess
import com.hg.chessanalyzer.tr
import java.util.Locale

@Composable
private fun AccuracyCard(name: String, stats: SideStats, modifier: Modifier) {
    val p = LocalPalette.current
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(p.surface).padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(name, color = p.muted, fontSize = 13.sp, maxLines = 1)
        Text(
            stats.accuracy?.let { String.format(Locale.US, "%.1f", it) } ?: "—",
            fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = p.secondary,
        )
        Text("Accuracy %", color = p.muted, fontSize = 12.sp)
    }
}

@Composable
fun ReviewScreen(vm: AppViewModel) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val r = vm.review
    val game = vm.game
    Column(Modifier.fillMaxSize()) {
        TopBar("Game Review", onBack = { vm.back() }) {
            IconButton(onClick = {
                val i = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"; putExtra(android.content.Intent.EXTRA_TEXT, vm.exportPgn())
                }
                ctx.startActivity(android.content.Intent.createChooser(i, null))
            }) { Icon(Icons.Filled.Share, tr("Xuất PGN", "Export PGN")) }
        }
        if (r == null) {
            Text(tr("Chưa có kết quả phân tích. Hãy nhấn Analyze trên màn hình phân tích.", "No analysis yet. Press Analyze on the analysis screen."),
                modifier = Modifier.padding(20.dp), color = p.muted)
            return@Column
        }
        val whiteName = game.headers["White"]?.takeIf { it != "?" } ?: tr("Trắng", "White")
        val blackName = game.headers["Black"]?.takeIf { it != "?" } ?: tr("Đen", "Black")
        val values = remember(game, vm.evalCache.size) {
            game.fens.map { vm.evalCache[it]?.lines?.firstOrNull()?.score?.winPct() ?: 50.0 }
        }
        val marks = r.moves.filter { it.quality == Quality.BLUNDER || it.quality == Quality.MISTAKE || it.quality == Quality.BRILLIANT || it.quality == Quality.GREAT }
            .associate { it.ply to it.quality }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AccuracyCard(whiteName, r.white, Modifier.weight(1f))
                AccuracyCard(blackName, r.black, Modifier.weight(1f))
            }
            HGCard {
                val res = if (game.result != "*") game.result else Chess.resultOf(Chess.boardAt(game, game.size))
                Text("${tr("Kết quả", "Result")}: $res · ${game.size} ${tr("nửa nước", "plies")} · depth ${r.depth}", fontSize = 14.sp)
                r.opening?.let { Text("${tr("Khai cuộc", "Opening")}: $it", fontSize = 14.sp, color = p.secondary, fontWeight = FontWeight.SemiBold) }
            }
            HGCard {
                Row(Modifier.fillMaxWidth()) {
                    Text(tr("Loại nước đi", "Move type"), Modifier.weight(1f), color = p.muted, fontSize = 12.sp)
                    Text(whiteName.take(8), Modifier.padding(end = 4.dp).weight(0.45f), color = p.muted, fontSize = 12.sp, textAlign = TextAlign.Center)
                    Text(blackName.take(8), Modifier.weight(0.45f), color = p.muted, fontSize = 12.sp, textAlign = TextAlign.Center)
                }
                Quality.values().forEach { q ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            QualityBadge(q, 22.dp)
                            Text(q.label, fontSize = 15.sp)
                        }
                        Text("${r.white.counts[q] ?: 0}", Modifier.weight(0.45f), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, color = q.color)
                        Text("${r.black.counts[q] ?: 0}", Modifier.weight(0.45f), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, color = q.color)
                    }
                }
            }
            HGCard {
                Text(tr("Biểu đồ đánh giá toàn ván", "Evaluation graph"), fontWeight = FontWeight.SemiBold)
                EvalChart(values, marks, vm.ply, { vm.setPly(it); vm.back() }, Modifier.fillMaxWidth().height(140.dp))
                Text(tr("Chạm vào biểu đồ để nhảy tới nước đi đó.", "Tap the graph to jump to that move."), color = p.muted, fontSize = 12.sp)
            }
            val critical = r.moves.filter { it.quality == Quality.BLUNDER || it.quality == Quality.MISTAKE }
                .sortedByDescending { it.winLoss }.take(5)
            if (critical.isNotEmpty()) HGCard {
                Text(tr("Khoảnh khắc quyết định", "Critical moments"), fontWeight = FontWeight.SemiBold)
                critical.forEach { me ->
                    val (n, white) = Chess.numberAt(game.startFen, me.ply - 1)
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { vm.setPly(me.ply); vm.back() }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        QualityBadge(me.quality, 24.dp)
                        Text("${if (white) "$n." else "$n..."} ${me.san}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(
                            me.bestSan?.let { tr("tốt hơn: $it", "better: $it") } ?: "",
                            color = p.muted, fontSize = 13.sp,
                        )
                    }
                }
            }
            Text(
                tr("Accuracy tính theo công thức Lichess từ xác suất thắng của Stockfish; phân loại Brilliant/Great là heuristic.",
                    "Accuracy uses Lichess' formula on Stockfish win probability; Brilliant/Great are heuristics."),
                color = p.muted, fontSize = 11.sp,
            )
            Row(Modifier.height(12.dp)) {}
        }
    }
}
