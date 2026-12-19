package com.hg.chessanalyzer.analysis

import androidx.compose.ui.graphics.Color
import com.github.bhlangonijr.chesslib.Side
import com.hg.chessanalyzer.chess.Chess
import com.hg.chessanalyzer.chess.GameData
import com.hg.chessanalyzer.chess.OpeningBook
import java.util.Locale
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

/** Engine score from White's point of view. [mate] > 0: White mates, < 0: Black mates. [result] set for finished games. */
data class Score(val cp: Int = 0, val mate: Int? = null, val result: String? = null) {
    /** Win probability of White in percent (Lichess curve). */
    fun winPct(): Double {
        if (mate != null) return if (mate > 0) 100.0 else 0.0
        val c = cp.coerceIn(-1500, 1500).toDouble()
        return 50.0 + 50.0 * (2.0 / (1.0 + exp(-0.00368208 * c)) - 1.0)
    }

    fun label(): String = when {
        result != null -> if (result == "1-0" || result == "0-1") result else "½-½"
        mate != null -> if (mate > 0) "M$mate" else "-M${-mate}"
        else -> String.format(Locale.US, "%+.2f", cp / 100.0)
    }

    fun shortLabel(): String = when {
        result != null || mate != null -> label()
        else -> String.format(Locale.US, "%+.1f", cp / 100.0)
    }
}

data class Line(val score: Score, val pv: List<String>)

/** Engine result for one position: lines sorted by MultiPV rank (1 or 2 lines, or 1 terminal line without PV). */
data class PosEval(val depth: Int, val lines: List<Line>) {
    val best: Line get() = lines.first()
}

enum class Quality(val symbol: String, val color: Color) {
    BRILLIANT("!!", Color(0xFF26C9C3)),
    GREAT("!", Color(0xFF5B9BD5)),
    BEST("★", Color(0xFF7BC043)),
    EXCELLENT("✓", Color(0xFFA3D977)),
    GOOD("●", Color(0xFFB5C99A)),
    BOOK("B", Color(0xFFA88865)),
    INACCURACY("?!", Color(0xFFF7C631)),
    MISTAKE("?", Color(0xFFFFA459)),
    BLUNDER("??", Color(0xFFFA412D));

    val label: String get() = name.lowercase().replaceFirstChar { it.uppercase() }
}

data class MoveEval(
    val ply: Int,               // 1-based
    val whiteMoved: Boolean,
    val san: String,
    val uci: String,
    val quality: Quality,
    val before: Score,
    val after: Score,
    val bestUci: String?,
    val bestSan: String?,
    val pvText: String,         // engine main line from the position before the move
    val winLoss: Double,        // win-probability points lost by the mover
    val accuracy: Double,
)

data class SideStats(val accuracy: Double?, val counts: Map<Quality, Int>)

data class Review(
    val moves: List<MoveEval>,
    val white: SideStats,
    val black: SideStats,
    val opening: String?,
    val depth: Int,
)

object Analyzer {
    fun accuracyOf(loss: Double): Double = (103.1668 * exp(-0.04354 * loss) - 3.1669).coerceIn(0.0, 100.0)

    private fun pov(whitePct: Double, white: Boolean) = if (white) whitePct else 100.0 - whitePct

    /** Material the mover gives up over the engine's main reply line (4 plies). >= 3 means a piece sacrifice. */
    private fun netMaterialLoss(fenBefore: String, played: String, replyPv: List<String>): Int {
        val b = Chess.boardOf(fenBefore)
        val whiteMoved = b.sideToMove == Side.WHITE
        val before = Chess.material(b, whiteMoved)
        val mv = Chess.parseUci(b, played) ?: return 0
        b.doMove(mv)
        val n = min(4, replyPv.size - replyPv.size % 2)
        if (n <= 0) return 0
        for (k in 0 until n) {
            val m = Chess.parseUci(b, replyPv[k]) ?: return 0
            b.doMove(m)
        }
        return before - Chess.material(b, whiteMoved)
    }

    /**
     * Classifies every move from engine evaluations of consecutive positions.
     * evals[i] is the evaluation of position i (before move i+1); evals has size moves+1.
     */
    fun review(game: GameData, evals: List<PosEval>, depth: Int): Review {
        val out = ArrayList<MoveEval>()
        var opening: String? = null
        for (i in game.ucis.indices) {
            val fenB = game.fens[i]
            val whiteMoved = Chess.sideWhite(fenB)
            val eb = evals[i]
            val ea = evals[i + 1]
            val sb = eb.best.score
            val sa = ea.best.score
            val moverBefore = pov(sb.winPct(), whiteMoved)
            val moverAfter = pov(sa.winPct(), whiteMoved)
            val played = game.ucis[i]
            val bestUci = eb.best.pv.firstOrNull()
            val isBest = bestUci == played
            val loss = if (isBest) 0.0 else max(0.0, moverBefore - moverAfter)

            val bookName = OpeningBook.nameFor(game.fens[i + 1])
            if (bookName != null) opening = bookName

            val quality = when {
                bookName != null -> Quality.BOOK
                loss <= 2.0 && moverBefore < 85.0 && moverAfter >= 45.0 &&
                    netMaterialLoss(fenB, played, ea.best.pv) >= 3 -> Quality.BRILLIANT
                isBest || loss <= 0.1 -> {
                    val second = eb.lines.getOrNull(1)?.let { pov(it.score.winPct(), whiteMoved) }
                    if (second != null && moverBefore - second >= 12.0 && moverBefore >= 30.0) Quality.GREAT
                    else Quality.BEST
                }
                loss <= 2.0 -> Quality.EXCELLENT
                loss <= 5.0 -> Quality.GOOD
                loss <= 10.0 -> Quality.INACCURACY
                loss <= 20.0 -> Quality.MISTAKE
                else -> Quality.BLUNDER
            }

            val board = Chess.boardOf(fenB)
            val bestSan = bestUci?.let { Chess.parseUci(board, it) }?.let { Chess.san(board, it) }
            out += MoveEval(
                ply = i + 1, whiteMoved = whiteMoved, san = game.sans[i], uci = played,
                quality = quality, before = sb, after = sa, bestUci = bestUci, bestSan = bestSan,
                pvText = Chess.pvText(fenB, eb.best.pv, 8), winLoss = loss, accuracy = accuracyOf(loss),
            )
        }
        fun stats(white: Boolean): SideStats {
            val mine = out.filter { it.whiteMoved == white }
            val counts = Quality.values().associateWith { q -> mine.count { it.quality == q } }
            return SideStats(if (mine.isEmpty()) null else mine.map { it.accuracy }.average(), counts)
        }
        return Review(out, stats(true), stats(false), opening, depth)
    }
}
