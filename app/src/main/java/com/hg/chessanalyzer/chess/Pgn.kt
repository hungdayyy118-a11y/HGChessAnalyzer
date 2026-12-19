package com.hg.chessanalyzer.chess

import com.hg.chessanalyzer.analysis.PosEval
import com.hg.chessanalyzer.tr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Own PGN reader/writer: tags, comments, variations (skipped), NAGs, results, SetUp/FEN. */
object Pgn {
    class PgnException(msg: String) : Exception(msg)

    private val RESULTS = setOf("1-0", "0-1", "1/2-1/2", "*")
    private val HEADER = Regex("""\[\s*(\w+)\s+"((?:[^"\\]|\\.)*)"\s*\]""")

    /** Number of games found in a PGN text (only the first one is loaded). */
    fun countGames(raw: String): Int = Regex("""(?m)^\[Event\s""").findAll(raw).count().coerceAtLeast(1)

    fun parse(raw: String): GameData {
        val text = raw.replace("\r", "").trim()
        if (text.isEmpty()) throw PgnException(tr("PGN trống.", "Empty PGN."))
        val first = Regex("""(?m)^\[Event\s""").findAll(text).map { it.range.first }.toList()
        val game = if (first.size >= 2) text.substring(first[0], first[1]) else text

        val headers = LinkedHashMap<String, String>()
        HEADER.findAll(game).forEach { headers[it.groupValues[1]] = it.groupValues[2] }
        var move = HEADER.replace(game, " ")
        move = move.replace(Regex("""\{[^}]*\}"""), " ").replace(Regex(""";[^\n]*"""), " ")
        var prev: String
        do {
            prev = move
            move = move.replace(Regex("""\([^()]*\)"""), " ")
        } while (move != prev)
        move = move.replace(Regex("""[$]\d+"""), " ").replace(Regex("""\d+\.+"""), " ")

        var startFen = Chess.START_FEN
        headers["FEN"]?.let { f ->
            Chess.validateFen(f)?.let { throw PgnException(it) }
            startFen = Chess.normalizeFen(f)
        }

        val board = Chess.boardOf(startFen)
        val ucis = ArrayList<String>()
        val sans = ArrayList<String>()
        val fens = arrayListOf(startFen)
        var result = headers["Result"] ?: "*"
        for (tok in move.split(Regex("\\s+")).filter { it.isNotBlank() }) {
            if (tok in RESULTS) { result = tok; break }
            val want = Chess.normSan(tok)
            if (want.isEmpty()) continue
            val legal = board.legalMoves()
            val m = legal.firstOrNull { Chess.normSan(Chess.san(board, it, legal, false)) == want }
                ?: legal.firstOrNull {
                    Chess.normSan(Chess.san(board, it, legal, false)).replace("x", "") == want.replace("x", "")
                }
                ?: throw PgnException(
                    tr("Nước đi không hợp lệ: \"$tok\" (nước thứ ${ucis.size + 1}).",
                        "Illegal move: \"$tok\" (move #${ucis.size + 1}).")
                )
            sans += Chess.san(board, m, legal, true)
            ucis += Chess.uci(m)
            board.doMove(m)
            fens += board.fen
        }
        return GameData(startFen, ucis, sans, fens, headers, result)
    }

    private fun evalTag(s: com.hg.chessanalyzer.analysis.Score): String =
        if (s.mate != null) "#${s.mate}" else String.format(Locale.US, "%.2f", s.cp / 100.0)

    fun export(game: GameData, evals: List<PosEval?>? = null): String {
        val result = if (game.result != "*") game.result
        else Chess.resultOf(Chess.boardAt(game, game.size))
        val date = SimpleDateFormat("yyyy.MM.dd", Locale.US).format(Date())
        val h = linkedMapOf(
            "Event" to "?", "Site" to "HG Chess Analyzer", "Date" to date,
            "Round" to "?", "White" to "?", "Black" to "?", "Result" to result,
        )
        game.headers.forEach { (k, v) -> if (k != "Result" && k != "SetUp" && k != "FEN") h[k] = v }
        if (game.startFen != Chess.START_FEN) { h["SetUp"] = "1"; h["FEN"] = game.startFen }

        val tokens = ArrayList<String>()
        for (i in game.sans.indices) {
            val (n, white) = Chess.numberAt(game.startFen, i)
            if (white) tokens += "$n." else if (i == 0) tokens += "$n..."
            tokens += game.sans[i]
            val sc = evals?.getOrNull(i + 1)?.lines?.firstOrNull()?.score
            if (sc != null && sc.result == null) tokens += "{ [%eval ${evalTag(sc)}] }"
        }
        tokens += result

        val sb = StringBuilder()
        h.forEach { (k, v) -> sb.append("[$k \"${v.replace("\\", "\\\\").replace("\"", "\\\"")}\"]\n") }
        sb.append('\n')
        var line = 0
        for (t in tokens) {
            if (line + t.length + 1 > 80 && line > 0) { sb.append('\n'); line = 0 }
            if (line > 0) { sb.append(' '); line++ }
            sb.append(t); line += t.length
        }
        sb.append('\n')
        return sb.toString()
    }
}
