package com.hg.chessanalyzer.ui

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.bhlangonijr.chesslib.Side
import com.hg.chessanalyzer.AppViewModel
import com.hg.chessanalyzer.Screen
import com.hg.chessanalyzer.analysis.MoveEval
import com.hg.chessanalyzer.analysis.PosEval
import com.hg.chessanalyzer.chess.Chess
import com.hg.chessanalyzer.tr

private fun shareText(ctx: Context, text: String) {
    val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }
    ctx.startActivity(Intent.createChooser(i, null))
}

@Composable
fun AnalysisScreen(vm: AppViewModel) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val game = vm.game
    val ply = vm.ply
    val fen = game.fens[ply]
    val board = remember(game, ply) { Chess.boardAt(game, ply) }
    val sel = vm.selected
    val targets = remember(board, sel) {
        if (sel == null) emptySet() else board.legalMoves().filter { it.from.name == sel }.map { it.to.name }.toSet()
    }
    val lastMove = if (ply > 0) game.ucis[ply - 1].let { it.substring(0, 2).uppercase() to it.substring(2, 4).uppercase() } else null
    val checkSq = if (board.isKingAttacked) Chess.kingSquare(board, board.sideToMove) else null
    val pe: PosEval? = vm.evalCache[fen]
    val score = pe?.lines?.firstOrNull()?.score
    val status = remember(board) { Chess.status(board) }
    val banner = when (status) {
        Chess.Status.CHECKMATE -> tr(
            "Chiếu hết! ${if (board.sideToMove == Side.WHITE) "Đen" else "Trắng"} thắng.",
            "Checkmate! ${if (board.sideToMove == Side.WHITE) "Black" else "White"} wins.")
        Chess.Status.STALEMATE -> tr("Hòa — hết nước đi hợp lệ (stalemate).", "Draw — stalemate.")
        Chess.Status.DRAW -> tr("Hòa (lặp thế, luật 50 nước hoặc thiếu quân).", "Draw (repetition, 50-move rule or insufficient material).")
        Chess.Status.ONGOING -> if (board.isKingAttacked) tr("Chiếu!", "Check!") else null
    }

    var menu by remember { mutableStateOf(false) }
    var dlgPgn by remember { mutableStateOf(false) }
    var dlgFen by remember { mutableStateOf(false) }
    var exportText by remember { mutableStateOf("") }
    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/x-chess-pgn")) { uri ->
        if (uri != null) runCatching { ctx.contentResolver.openOutputStream(uri)?.use { it.write(exportText.toByteArray()) } }
            .onSuccess { vm.message = tr("Đã lưu file PGN.", "PGN file saved.") }
            .onFailure { vm.message = it.message }
    }

    Column(Modifier.fillMaxSize()) {
        TopBar(tr("Phân tích", "Analysis"), onBack = { vm.back() }) {
            IconButton(onClick = { vm.flipped = !vm.flipped }) { Icon(Icons.Filled.Refresh, tr("Lật bàn cờ", "Flip board")) }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, null) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(tr("Ván mới", "New game")) }, onClick = { menu = false; vm.newGame() })
                    DropdownMenuItem(text = { Text(tr("Nhập PGN", "Import PGN")) }, onClick = { menu = false; dlgPgn = true })
                    DropdownMenuItem(text = { Text(tr("Mở thế cờ FEN", "Open FEN position")) }, onClick = { menu = false; dlgFen = true })
                    DropdownMenuItem(text = { Text(tr("Chia sẻ PGN", "Share PGN")) }, onClick = { menu = false; shareText(ctx, vm.exportPgn()) })
                    DropdownMenuItem(text = { Text(tr("Lưu PGN ra file", "Save PGN to file")) }, onClick = {
                        menu = false; exportText = vm.exportPgn(); saver.launch("game.pgn")
                    })
                    DropdownMenuItem(text = { Text(tr("Sao chép PGN", "Copy PGN")) }, onClick = {
                        menu = false; clipboard.setText(AnnotatedString(vm.exportPgn())); vm.message = tr("Đã sao chép PGN.", "PGN copied.")
                    })
                    DropdownMenuItem(text = { Text(tr("Sao chép FEN", "Copy FEN")) }, onClick = {
                        menu = false; clipboard.setText(AnnotatedString(fen)); vm.message = tr("Đã sao chép FEN.", "FEN copied.")
                    })
                }
            }
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // board + eval bar
            BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                val barW = 24.dp
                val gap = 8.dp
                val total = if (maxWidth > 620.dp) 620.dp else maxWidth
                val boardSize = total - barW - gap
                Row(Modifier.width(total), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    EvalBar(score?.winPct() ?: 50.0, score?.shortLabel() ?: "", vm.flipped, Modifier.width(barW).size(barW, boardSize))
                    BoardView(
                        fen = fen, flipped = vm.flipped, selected = sel, targets = targets, lastMove = lastMove,
                        checkSquare = checkSq, arrow = vm.bestArrow, theme = BoardThemes[vm.settings.boardTheme.coerceIn(0, BoardThemes.lastIndex)],
                        showLegal = vm.settings.showLegal, onTap = { vm.onSquareTap(it) }, modifier = Modifier.size(boardSize),
                    )
                }
            }

            banner?.let {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.primary.copy(alpha = 0.22f)).padding(12.dp)) {
                    Text(it, fontWeight = FontWeight.Bold)
                }
            }

            // navigation
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NavButton("«", ply > 0, Modifier.weight(1f)) { vm.setPly(0) }
                NavButton("‹", ply > 0, Modifier.weight(1f)) { vm.setPly(ply - 1) }
                NavButton("›", ply < game.size, Modifier.weight(1f)) { vm.setPly(ply + 1) }
                NavButton("»", ply < game.size, Modifier.weight(1f)) { vm.setPly(game.size) }
            }

            // actions
            if (vm.analyzing) {
                HGCard {
                    Text(tr("Đang phân tích bằng Stockfish… ${(vm.progress * 100).toInt()}%", "Analysing with Stockfish… ${(vm.progress * 100).toInt()}%"), fontWeight = FontWeight.SemiBold)
                    LinearProgressIndicator(progress = { vm.progress }, modifier = Modifier.fillMaxWidth())
                    OutlineButton(tr("Hủy", "Cancel"), Modifier.fillMaxWidth()) { vm.cancelAnalysis() }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GradientButton(tr("Analyze", "Analyze"), Modifier.weight(1f), Icons.Filled.PlayArrow) { vm.analyze() }
                    OutlineButton(if (vm.thinking) "…" else "Best Move", Modifier.weight(1f), Icons.Filled.Search, enabled = !vm.thinking) { vm.showBest() }
                }
                if (vm.bestArrow != null) {
                    OutlineButton(tr("Đi nước tốt nhất", "Play best move"), Modifier.fillMaxWidth()) { vm.playBest() }
                }
                if (vm.review != null) {
                    OutlineButton(tr("Tổng kết ván đấu (Game Review)", "Game Review"), Modifier.fillMaxWidth(), Icons.Filled.Star) { vm.go(Screen.REVIEW) }
                }
            }

            vm.engineError?.let {
                HGCard { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 14.sp) }
            }

            EvalCard(vm, fen, pe)

            if (ply > 0) {
                val me = vm.review?.moves?.getOrNull(ply - 1)
                if (me != null) MoveCard(me) else HGCard {
                    Text(tr("Nước vừa đi: ${game.sans[ply - 1]}", "Last move: ${game.sans[ply - 1]}"), fontWeight = FontWeight.SemiBold)
                    Text(tr("Nhấn Analyze để đánh giá chất lượng từng nước đi.", "Press Analyze to rate every move."), color = p.muted, fontSize = 13.sp)
                }
            }

            if (game.size > 0) MoveStrip(game, vm.review, ply) { vm.setPly(it) }
            Box(Modifier.size(8.dp))
        }
    }

    if (dlgPgn) PgnImportDialog(onDismiss = { dlgPgn = false }, onImport = { vm.importPgn(it) })
    if (dlgFen) FenDialog(initial = fen, onDismiss = { dlgFen = false }, onOpen = { vm.openPosition(it) })
    if (vm.pendingPromotion != null) PromotionDialog { vm.promote(it) }
}

@Composable
private fun EvalCard(vm: AppViewModel, fen: String, pe: PosEval?) {
    val p = LocalPalette.current
    HGCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(pe?.best?.score?.label() ?: "—", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = p.secondary)
            Column(Modifier.weight(1f)) {
                Text(tr("Điểm theo góc nhìn Trắng", "Score from White's view"), fontSize = 12.sp, color = p.muted)
                val d = pe?.depth
                Text(
                    when {
                        pe == null && vm.settings.liveEval && vm.engineError == null -> tr("Đang đánh giá…", "Evaluating…")
                        pe == null -> tr("Chưa có đánh giá", "No evaluation yet")
                        d == Int.MAX_VALUE -> tr("Ván đã kết thúc", "Game finished")
                        else -> "${vm.engineName ?: "Stockfish"} · depth $d"
                    },
                    fontSize = 13.sp,
                )
            }
            if (pe == null && vm.settings.liveEval && vm.engineError == null) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        }
        pe?.lines?.forEachIndexed { i, l ->
            if (l.pv.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${i + 1}) ${l.score.shortLabel()}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = p.primary, modifier = Modifier.widthIn(min = 56.dp))
                    Text(Chess.pvText(fen, l.pv, 8), fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun MoveCard(me: MoveEval) {
    val p = LocalPalette.current
    HGCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QualityBadge(me.quality, 34.dp)
            Column {
                Text("${me.san} — ${me.quality.label}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = me.quality.color)
                Text(
                    tr("Mất ${"%.1f".format(me.winLoss)}% xác suất thắng · Accuracy ${"%.0f".format(me.accuracy)}%",
                        "Lost ${"%.1f".format(me.winLoss)}% win chance · Accuracy ${"%.0f".format(me.accuracy)}%"),
                    fontSize = 12.sp, color = p.muted,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(tr("Trước:", "Before:"), color = p.muted, fontSize = 13.sp)
            Text(me.before.label(), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text("→", color = p.muted)
            Text(tr("Sau:", "After:"), color = p.muted, fontSize = 13.sp)
            Text(me.after.label(), fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
        if (me.bestUci != null && me.bestUci != me.uci && me.bestSan != null) {
            Text(tr("Nước tốt nhất của engine: ${me.bestSan}", "Engine's best move: ${me.bestSan}"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        } else if (me.bestUci == me.uci) {
            Text(tr("Đây là nước đi tốt nhất của engine.", "This is the engine's top move."), fontSize = 14.sp)
        }
        if (me.pvText.isNotEmpty()) {
            Text(tr("Biến chính: ${me.pvText}", "Main line: ${me.pvText}"), fontSize = 13.sp, color = p.muted)
        }
    }
}
