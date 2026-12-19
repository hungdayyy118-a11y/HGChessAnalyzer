package com.hg.chessanalyzer.chess

import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.Piece
import com.github.bhlangonijr.chesslib.PieceType
import com.github.bhlangonijr.chesslib.Side
import com.github.bhlangonijr.chesslib.Square
import com.github.bhlangonijr.chesslib.move.Move
import com.hg.chessanalyzer.analysis.Score
import com.hg.chessanalyzer.tr
import kotlin.math.abs

/** Immutable main line of a game. fens[0] = start position, fens[i] = position after move i. */
data class GameData(
    val startFen: String = Chess.START_FEN,
    val ucis: List<String> = emptyList(),
    val sans: List<String> = emptyList(),
    val fens: List<String> = listOf(startFen),
    val headers: Map<String, String> = emptyMap(),
    val result: String = "*",
) {
    val size: Int get() = ucis.size
}

/** Thin helpers over chesslib (rules: check, mate, stalemate, castling, en passant, promotion). */
object Chess {
    const val START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
    val SQUARES: List<Square> = Square.values().filter { it != Square.NONE }

    enum class Status { ONGOING, CHECKMATE, STALEMATE, DRAW }

    fun boardOf(fen: String): Board = Board().also { it.loadFromFen(fen) }

    /** Replays the game from its start position so repetition detection has real history. */
    fun boardAt(game: GameData, ply: Int): Board {
        val b = boardOf(game.startFen)
        for (i in 0 until minOf(ply, game.ucis.size)) {
            val m = parseUci(b, game.ucis[i]) ?: break
            b.doMove(m)
        }
        return b
    }

    fun key(fen: String): String = fen.trim().split(" ").take(4).joinToString(" ")
    fun squareName(file: Int, rank: Int): String = "${"ABCDEFGH"[file]}${rank + 1}"
    fun sideWhite(fen: String): Boolean = fen.trim().split(" ").getOrElse(1) { "w" } == "w"
    fun fullmove(fen: String): Int = fen.trim().split(" ").getOrNull(5)?.toIntOrNull() ?: 1

    /** Move number and colour of the i-th half-move (0-based) of a game starting at [startFen]. */
    fun numberAt(startFen: String, i: Int): Pair<Int, Boolean> {
        val startWhite = sideWhite(startFen)
        val fm0 = fullmove(startFen)
        val isWhite = (i % 2 == 0) == startWhite
        val number = fm0 + (i + (if (startWhite) 0 else 1)) / 2
        return number to isWhite
    }

    fun placement(fen: String): Map<String, Char> {
        val res = HashMap<String, Char>()
        val rows = fen.substringBefore(' ').split('/')
        for ((i, row) in rows.withIndex()) {
            var file = 0
            val rank = 7 - i
            for (c in row) {
                if (c.isDigit()) file += c.digitToInt() else {
                    res[squareName(file, rank)] = c
                    file++
                }
            }
        }
        return res
    }

    fun isPromo(m: Move): Boolean = m.promotion != null && m.promotion != Piece.NONE

    fun uci(m: Move): String {
        val promo = if (isPromo(m)) promoChar(m.promotion.pieceType) else ""
        return m.from.name.lowercase() + m.to.name.lowercase() + promo
    }

    private fun promoChar(t: PieceType): String = when (t) {
        PieceType.QUEEN -> "q"
        PieceType.ROOK -> "r"
        PieceType.BISHOP -> "b"
        PieceType.KNIGHT -> "n"
        else -> ""
    }

    fun parseUci(b: Board, s: String): Move? = b.legalMoves().firstOrNull { uci(it) == s }

    private fun letter(t: PieceType): String = when (t) {
        PieceType.KNIGHT -> "N"
        PieceType.BISHOP -> "B"
        PieceType.ROOK -> "R"
        PieceType.QUEEN -> "Q"
        PieceType.KING -> "K"
        else -> ""
    }

    /** Standard algebraic notation of a legal move [m] in position [b]. */
    fun san(b: Board, m: Move, legal: List<Move> = b.legalMoves(), suffix: Boolean = true): String {
        val type = b.getPiece(m.from).pieceType
        val ff = m.from.name[0].lowercaseChar()
        val fr = m.from.name[1]
        val to = m.to.name.lowercase()
        val capture = b.getPiece(m.to) != Piece.NONE ||
            (type == PieceType.PAWN && m.from.name[0] != m.to.name[0])
        val sb = StringBuilder()
        if (type == PieceType.KING && abs(m.to.name[0] - m.from.name[0]) == 2) {
            sb.append(if (m.to.name[0] > m.from.name[0]) "O-O" else "O-O-O")
        } else if (type == PieceType.PAWN) {
            if (capture) sb.append(ff).append('x')
            sb.append(to)
            if (isPromo(m)) sb.append('=').append(letter(m.promotion.pieceType))
        } else {
            sb.append(letter(type))
            val others = legal.filter {
                it != m && it.to == m.to && b.getPiece(it.from).pieceType == type
            }
            if (others.isNotEmpty()) {
                when {
                    others.none { it.from.name[0] == m.from.name[0] } -> sb.append(ff)
                    others.none { it.from.name[1] == m.from.name[1] } -> sb.append(fr)
                    else -> sb.append(ff).append(fr)
                }
            }
            if (capture) sb.append('x')
            sb.append(to)
        }
        if (suffix) {
            b.doMove(m)
            if (b.isMated) sb.append('#') else if (b.isKingAttacked) sb.append('+')
            b.undoMove()
        }
        return sb.toString()
    }

    fun normSan(s: String): String =
        s.replace("e.p.", "").replace('0', 'O').filter { it !in "+#!?=" }

    fun status(b: Board): Status = when {
        b.isMated -> Status.CHECKMATE
        b.isStaleMate -> Status.STALEMATE
        b.isDraw -> Status.DRAW
        else -> Status.ONGOING
    }

    fun resultOf(b: Board): String = when (status(b)) {
        Status.CHECKMATE -> if (b.sideToMove == Side.WHITE) "0-1" else "1-0"
        Status.STALEMATE, Status.DRAW -> "1/2-1/2"
        Status.ONGOING -> "*"
    }

    /** Evaluation (White's point of view) of a finished game position. */
    fun terminalScore(b: Board, st: Status): Score = when (st) {
        Status.CHECKMATE ->
            if (b.sideToMove == Side.WHITE) Score(0, -1, "0-1") else Score(0, 1, "1-0")
        else -> Score(0, null, "1/2-1/2")
    }

    fun kingSquare(b: Board, side: Side): String? = SQUARES.firstOrNull {
        val p = b.getPiece(it)
        p != Piece.NONE && p.pieceType == PieceType.KING && p.pieceSide == side
    }?.name

    /** Material balance in pawns from the mover's point of view (P1 N3 B3 R5 Q9). */
    fun material(b: Board, forWhite: Boolean): Int {
        var d = 0
        for (sq in SQUARES) {
            val p = b.getPiece(sq)
            if (p == Piece.NONE) continue
            val v = when (p.pieceType) {
                PieceType.PAWN -> 1
                PieceType.KNIGHT, PieceType.BISHOP -> 3
                PieceType.ROOK -> 5
                PieceType.QUEEN -> 9
                else -> 0
            }
            d += if ((p.pieceSide == Side.WHITE) == forWhite) v else -v
        }
        return d
    }

    fun pvSan(fen: String, pv: List<String>, max: Int = 10): List<String> {
        val b = boardOf(fen)
        val out = ArrayList<String>()
        for (u in pv.take(max)) {
            val m = parseUci(b, u) ?: break
            out += san(b, m)
            b.doMove(m)
        }
        return out
    }

    fun pvText(fen: String, pv: List<String>, max: Int = 10): String {
        val sans = pvSan(fen, pv, max)
        val sb = StringBuilder()
        var white = sideWhite(fen)
        var n = fullmove(fen)
        for ((i, s) in sans.withIndex()) {
            if (white) sb.append("$n. ") else if (i == 0) sb.append("$n... ")
            sb.append(s).append(' ')
            if (!white) n++
            white = !white
        }
        return sb.toString().trim()
    }

    fun normalizeFen(raw: String): String {
        val p = raw.trim().split(Regex("\\s+")).toMutableList()
        if (p.size == 4) { p.add("0"); p.add("1") }
        return p.joinToString(" ")
    }

    /** Returns an error message, or null when the FEN is a legal, playable position. */
    fun validateFen(raw: String): String? {
        val fen = normalizeFen(raw)
        val p = fen.split(" ")
        if (p.size != 6) return tr("FEN cần 6 trường (hoặc 4 trường đầu).", "FEN needs 6 fields (or the first 4).")
        val rows = p[0].split("/")
        if (rows.size != 8) return tr("FEN phải có 8 hàng.", "FEN must have 8 ranks.")
        var wk = 0
        var bk = 0
        for ((i, row) in rows.withIndex()) {
            var n = 0
            for (c in row) {
                if (c in '1'..'8') n += c - '0'
                else if (c in "pnbrqkPNBRQK") {
                    n++
                    if (c == 'K') wk++
                    if (c == 'k') bk++
                    if ((c == 'p' || c == 'P') && (i == 0 || i == 7))
                        return tr("Tốt không thể ở hàng 1 hoặc 8.", "Pawns cannot be on rank 1 or 8.")
                } else return tr("Ký tự không hợp lệ trong FEN: '$c'", "Invalid FEN character: '$c'")
            }
            if (n != 8) return tr("Hàng ${8 - i} không đủ 8 ô.", "Rank ${8 - i} does not have 8 squares.")
        }
        if (wk != 1 || bk != 1) return tr("Mỗi bên phải có đúng 1 vua.", "Each side needs exactly one king.")
        if (p[1] != "w" && p[1] != "b") return tr("Lượt đi phải là w hoặc b.", "Side to move must be w or b.")
        try {
            boardOf(fen)
            val other = listOf(p[0], if (p[1] == "w") "b" else "w", "-", "-", p[4], p[5]).joinToString(" ")
            if (boardOf(other).isKingAttacked)
                return tr("Vị trí không hợp lệ: vua bên không có lượt đang bị chiếu.", "Illegal position: the side not to move is in check.")
        } catch (e: Exception) {
            return tr("FEN không hợp lệ: ${e.message}", "Invalid FEN: ${e.message}")
        }
        return null
    }
}
