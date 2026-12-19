package com.hg.chessanalyzer.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hg.chessanalyzer.analysis.MoveEval
import com.hg.chessanalyzer.analysis.Quality
import com.hg.chessanalyzer.analysis.Review
import com.hg.chessanalyzer.chess.Chess
import com.hg.chessanalyzer.chess.GameData
import kotlin.math.roundToInt

// ---------------------------------------------------------------- basic building blocks

@Composable
fun HGCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPalette.current
    Column(
        modifier.fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(p.surface)
            .border(BorderStroke(1.dp, p.muted.copy(alpha = 0.15f)), RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
fun GradientButton(
    text: String, modifier: Modifier = Modifier, icon: ImageVector? = null,
    enabled: Boolean = true, onClick: () -> Unit,
) {
    val p = LocalPalette.current
    Box(
        modifier.height(50.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.horizontalGradient(listOf(p.primary, p.secondary)), alpha = if (enabled) 1f else 0.35f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (icon != null) Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
            Text(text, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
fun OutlineButton(
    text: String, modifier: Modifier = Modifier, icon: ImageVector? = null,
    enabled: Boolean = true, onClick: () -> Unit,
) {
    val p = LocalPalette.current
    val c = if (enabled) p.secondary else p.muted
    Box(
        modifier.height(50.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(BorderStroke(1.5.dp, c.copy(alpha = 0.7f)), RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (icon != null) Icon(icon, null, tint = c, modifier = Modifier.size(20.dp))
            Text(text, color = c, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
fun TopBar(title: String, onBack: (() -> Unit)?, actions: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
        else Box(Modifier.size(12.dp))
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
        actions()
    }
}

@Composable
fun QualityBadge(q: Quality, size: Dp = 22.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(q.color), contentAlignment = Alignment.Center) {
        Text(q.symbol, color = Color(0xFF10151F), fontWeight = FontWeight.ExtraBold, fontSize = (size.value * 0.46f).sp)
    }
}

@Composable
fun NavButton(label: String, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(
        modifier.height(46.dp).clip(RoundedCornerShape(14.dp)).background(p.surface2)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = if (enabled) p.text else p.muted.copy(alpha = 0.4f))
    }
}

// ---------------------------------------------------------------- eval bar & chart

@Composable
fun EvalBar(whitePct: Double, label: String, flipped: Boolean, modifier: Modifier = Modifier) {
    val a by animateFloatAsState((whitePct / 100.0).toFloat(), tween(450), label = "evalbar")
    val whiteEnd = if (!flipped) Alignment.BottomCenter else Alignment.TopCenter
    val blackEnd = if (!flipped) Alignment.TopCenter else Alignment.BottomCenter
    Box(modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFF2B2B35))) {
        Canvas(Modifier.fillMaxSize()) {
            val h = size.height * a
            if (!flipped) drawRect(Color(0xFFF2F2F6), Offset(0f, size.height - h), Size(size.width, h))
            else drawRect(Color(0xFFF2F2F6), Offset.Zero, Size(size.width, h))
            drawLine(Color(0xFF8B5CF6), Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth = 2f)
        }
        val whiteAhead = whitePct >= 50.0
        Text(
            label, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1,
            color = if (whiteAhead) Color(0xFF20202A) else Color(0xFFF2F2F6),
            modifier = Modifier.align(if (whiteAhead) whiteEnd else blackEnd).padding(vertical = 3.dp),
        )
    }
}

/** Win-probability curve of the whole game. [values] = White win% per position; tap to jump. */
@Composable
fun EvalChart(
    values: List<Double>, marks: Map<Int, Quality>, current: Int,
    onSelect: (Int) -> Unit, modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    val tap by rememberUpdatedState(onSelect)
    Canvas(
        modifier.clip(RoundedCornerShape(14.dp)).background(Color(0xFF23232D))
            .pointerInput(values.size) {
                detectTapGestures { off ->
                    if (values.size > 1) tap(((off.x / size.width) * (values.size - 1)).roundToInt().coerceIn(0, values.size - 1))
                }
            },
    ) {
        val n = values.size
        if (n < 2) return@Canvas
        val w = size.width
        val h = size.height
        fun x(i: Int) = w * i / (n - 1)
        fun y(v: Double) = (h * (1 - v / 100.0)).toFloat()
        val area = Path().apply {
            moveTo(0f, h)
            for (i in 0 until n) lineTo(x(i), y(values[i]))
            lineTo(w, h)
            close()
        }
        drawPath(area, Color(0xFFE6E9F2).copy(alpha = 0.92f))
        val line = Path().apply {
            moveTo(x(0), y(values[0]))
            for (i in 1 until n) lineTo(x(i), y(values[i]))
        }
        drawPath(line, p.secondary, style = Stroke(width = 3f, join = StrokeJoin.Round))
        drawLine(
            Color.Gray.copy(alpha = 0.7f), Offset(0f, h / 2), Offset(w, h / 2), strokeWidth = 1.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)),
        )
        marks.forEach { (pos, q) -> if (pos in 0 until n) drawCircle(q.color, 6f, Offset(x(pos), y(values[pos]))) }
        if (current in 0 until n) drawLine(p.primary, Offset(x(current), 0f), Offset(x(current), h), strokeWidth = 3f)
    }
}

/** Horizontal strip of all half-moves; the current one is highlighted and kept in view. */
@Composable
fun MoveStrip(game: GameData, review: Review?, ply: Int, onSelect: (Int) -> Unit) {
    val p = LocalPalette.current
    val state = rememberLazyListState()
    LaunchedEffect(ply, game.size) {
        if (game.size > 0) state.animateScrollToItem((ply - 1).coerceIn(0, game.size - 1))
    }
    LazyRow(state = state, horizontalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(horizontal = 2.dp)) {
        itemsIndexed(game.sans) { i, san ->
            val (n, white) = Chess.numberAt(game.startFen, i)
            val label = if (white) "$n. $san" else if (i == 0) "$n... $san" else san
            val sel = ply == i + 1
            val q = review?.moves?.getOrNull(i)?.quality
            Row(
                Modifier.clip(RoundedCornerShape(10.dp))
                    .background(if (sel) p.primary else p.surface2)
                    .clickable { onSelect(i + 1) }
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(label, fontSize = 14.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, color = if (sel) Color.White else p.text)
                if (q != null) Box(Modifier.size(9.dp).clip(CircleShape).background(q.color))
            }
        }
    }
}

// ---------------------------------------------------------------- the chess board

private fun glyph(c: Char): String = when (c.lowercaseChar()) {
    'k' -> "\u265A"; 'q' -> "\u265B"; 'r' -> "\u265C"; 'b' -> "\u265D"; 'n' -> "\u265E"; else -> "\u265F"
} + "\uFE0E" // U+FE0E forces text (not emoji) presentation

@Composable
fun BoardView(
    fen: String,
    flipped: Boolean,
    selected: String?,
    targets: Set<String>,
    lastMove: Pair<String, String>?,
    checkSquare: String?,
    arrow: Pair<String, String>?,
    theme: BoardTheme,
    showLegal: Boolean,
    onTap: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer(cacheSize = 64)
    val pieces = remember(fen) { Chess.placement(fen) }
    val slide = remember { Animatable(1f) }
    LaunchedEffect(fen, lastMove) {
        if (lastMove != null) {
            slide.snapTo(0f)
            slide.animateTo(1f, tween(200, easing = FastOutSlowInEasing))
        } else slide.snapTo(1f)
    }
    val tap by rememberUpdatedState(onTap)
    val accent = LocalPalette.current.primary
    val cyan = LocalPalette.current.secondary

    Canvas(
        modifier.clip(RoundedCornerShape(10.dp)).pointerInput(flipped) {
            detectTapGestures(onTap = { off ->
                val sq = size.width / 8f
                val c = (off.x / sq).toInt().coerceIn(0, 7)
                val r = (off.y / sq).toInt().coerceIn(0, 7)
                val file = if (flipped) 7 - c else c
                val rank = if (flipped) r else 7 - r
                tap(Chess.squareName(file, rank))
            })
        },
    ) {
        val sq = size.width / 8f
        fun tl(name: String): Offset {
            val f = name[0] - 'A'
            val r = name[1] - '1'
            val c = if (flipped) 7 - f else f
            val row = if (flipped) r else 7 - r
            return Offset(c * sq, row * sq)
        }

        // squares
        for (f in 0..7) for (r in 0..7) {
            val light = (f + r) % 2 == 1
            drawRect(if (light) theme.light else theme.dark, tl(Chess.squareName(f, r)), Size(sq, sq))
        }
        // last move
        lastMove?.let { (a, b) ->
            for (s in listOf(a, b)) drawRect(Color(0xFFFFEB3B).copy(alpha = 0.38f), tl(s), Size(sq, sq))
        }
        // selection
        selected?.let { drawRect(accent.copy(alpha = 0.55f), tl(it), Size(sq, sq)) }
        // check
        checkSquare?.let {
            val c = tl(it) + Offset(sq / 2, sq / 2)
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFFFF2D2D).copy(alpha = 0.85f), Color.Transparent), center = c, radius = sq * 0.62f),
                radius = sq * 0.62f, center = c,
            )
        }
        // coordinates
        val coordSize = (sq * 0.17f).toSp()
        for (c in 0..7) {
            val file = if (flipped) 7 - c else c
            val light = (file + (if (flipped) 7 else 0)) % 2 == 1
            val col = if (light) theme.dark else theme.light
            drawText(measurer, "abcdefgh"[file].toString(), Offset(c * sq + sq * 0.80f, 7 * sq + sq * 0.72f),
                TextStyle(fontSize = coordSize, color = col, fontWeight = FontWeight.Bold))
        }
        for (rr in 0..7) {
            val rank = if (flipped) rr else 7 - rr
            val file = if (flipped) 7 else 0
            val light = (file + rank) % 2 == 1
            val col = if (light) theme.dark else theme.light
            drawText(measurer, (rank + 1).toString(), Offset(sq * 0.06f, rr * sq + sq * 0.03f),
                TextStyle(fontSize = coordSize, color = col, fontWeight = FontWeight.Bold))
        }
        // legal targets
        if (showLegal) for (t in targets) {
            val c = tl(t) + Offset(sq / 2, sq / 2)
            if (pieces.containsKey(t)) drawCircle(Color.Black.copy(alpha = 0.28f), sq * 0.46f, c, style = Stroke(width = sq * 0.09f))
            else drawCircle(Color.Black.copy(alpha = 0.24f), sq * 0.16f, c)
        }
        // pieces
        fun drawPiece(ch: Char, topLeft: Offset) {
            val white = ch.isUpperCase()
            val fs = (sq * 0.80f).toSp()
            val g = glyph(ch)
            val outline = measurer.measure(
                g,
                TextStyle(
                    fontSize = fs, color = if (white) Color(0xFF16161E) else Color(0xFFD8D8E2),
                    drawStyle = Stroke(width = sq * 0.05f, join = StrokeJoin.Round),
                ),
            )
            val fill = measurer.measure(g, TextStyle(fontSize = fs, color = if (white) Color.White else Color(0xFF14141C)))
            val off = Offset(topLeft.x + (sq - fill.size.width) / 2f, topLeft.y + (sq - fill.size.height) / 2f + sq * 0.02f)
            drawText(outline, topLeft = off)
            drawText(fill, topLeft = off)
        }
        val moving = lastMove?.second
        for ((name, ch) in pieces) if (name != moving) drawPiece(ch, tl(name))
        if (lastMove != null) pieces[lastMove.second]?.let { ch ->
            val k = 1f - slide.value
            val d = (tl(lastMove.first) - tl(lastMove.second)) * k
            drawPiece(ch, tl(lastMove.second) + d)
        }
        // best-move arrow
        arrow?.let { (a, b) ->
            val s0 = tl(a) + Offset(sq / 2, sq / 2)
            val e0 = tl(b) + Offset(sq / 2, sq / 2)
            val dir = e0 - s0
            val len = dir.getDistance()
            if (len > 0f) {
                val u = dir / len
                val nrm = Offset(-u.y, u.x)
                val head = sq * 0.36f
                val tip = e0 - u * (sq * 0.05f)
                val base = tip - u * head
                val col = cyan.copy(alpha = 0.88f)
                drawLine(col, s0 + u * (sq * 0.25f), base, strokeWidth = sq * 0.15f, cap = StrokeCap.Round)
                drawPath(Path().apply {
                    moveTo(tip.x, tip.y)
                    lineTo(base.x + nrm.x * head * 0.55f, base.y + nrm.y * head * 0.55f)
                    lineTo(base.x - nrm.x * head * 0.55f, base.y - nrm.y * head * 0.55f)
                    close()
                }, col)
            }
        }
    }
}
