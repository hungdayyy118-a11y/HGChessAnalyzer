package com.hg.chessanalyzer

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.github.bhlangonijr.chesslib.Piece
import com.github.bhlangonijr.chesslib.PieceType
import com.github.bhlangonijr.chesslib.Square
import com.github.bhlangonijr.chesslib.move.Move
import com.hg.chessanalyzer.analysis.Analyzer
import com.hg.chessanalyzer.analysis.Line
import com.hg.chessanalyzer.analysis.PosEval
import com.hg.chessanalyzer.analysis.Review
import com.hg.chessanalyzer.analysis.Score
import com.hg.chessanalyzer.audio.Sfx
import com.hg.chessanalyzer.chess.Chess
import com.hg.chessanalyzer.chess.GameData
import com.hg.chessanalyzer.chess.Pgn
import com.hg.chessanalyzer.data.HistoryItem
import com.hg.chessanalyzer.data.HistoryStore
import com.hg.chessanalyzer.data.Settings
import com.hg.chessanalyzer.engine.Engine
import com.hg.chessanalyzer.engine.EngineException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class Screen { HOME, ANALYSIS, REVIEW, HISTORY, SETTINGS }

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx = app.applicationContext
    private val engine = Engine(ctx)
    private val sfx = Sfx()

    var settings by mutableStateOf(Settings.load(ctx)); private set
    val stack = mutableStateListOf(Screen.HOME)
    val screen: Screen get() = stack.last()

    var game by mutableStateOf(GameData()); private set
    var ply by mutableStateOf(0); private set
    var selected by mutableStateOf<String?>(null); private set
    var flipped by mutableStateOf(false)
    var pendingPromotion by mutableStateOf<Pair<String, String>?>(null); private set
    val evalCache = mutableStateMapOf<String, PosEval>()
    var review by mutableStateOf<Review?>(null); private set
    var analyzing by mutableStateOf(false); private set
    var progress by mutableFloatStateOf(0f); private set
    var thinking by mutableStateOf(false); private set
    var engineName by mutableStateOf<String?>(null); private set
    var engineError by mutableStateOf<String?>(null); private set
    var bestArrow by mutableStateOf<Pair<String, String>?>(null); private set
    var message by mutableStateOf<String?>(null)
    var testing by mutableStateOf(false); private set
    var testResult by mutableStateOf<String?>(null); private set
    val history = mutableStateListOf<HistoryItem>()

    private var analysisJob: Job? = null
    private var liveJob: Job? = null
    private var currentId = UUID.randomUUID().toString()

    init {
        Lang.vi = settings.vi
        sfx.enabled = settings.sound
        viewModelScope.launch {
            val items = withContext(Dispatchers.IO) { HistoryStore.load(ctx) }
            history.addAll(items)
        }
    }

    // ---------- navigation ----------
    fun go(s: Screen) { if (stack.last() != s) stack.add(s) }
    fun back(): Boolean {
        if (stack.size > 1) { stack.removeAt(stack.lastIndex); return true }
        return false
    }

    // ---------- settings ----------
    fun updateSettings(s: Settings) {
        settings = s
        s.save(ctx)
        Lang.vi = s.vi
        sfx.enabled = s.sound
        if (!s.liveEval) liveJob?.cancel() else scheduleLive()
    }

    // ---------- game loading ----------
    private fun resetAnalysisState() {
        analysisJob?.cancel()
        liveJob?.cancel()
        analyzing = false
        review = null
        bestArrow = null
        selected = null
        pendingPromotion = null
    }

    private fun loadGame(g: GameData, startPly: Int = 0) {
        resetAnalysisState()
        game = g
        ply = startPly
        currentId = UUID.randomUUID().toString()
        scheduleLive()
    }

    fun newGame() { loadGame(GameData()); go(Screen.ANALYSIS) }

    /** Returns an error message or null on success. */
    fun openPosition(fen: String): String? {
        Chess.validateFen(fen)?.let { return it }
        loadGame(GameData(startFen = Chess.normalizeFen(fen)))
        go(Screen.ANALYSIS)
        return null
    }

    fun importPgn(text: String): String? = try {
        val g = Pgn.parse(text)
        loadGame(g, 0)
        go(Screen.ANALYSIS)
        val n = Pgn.countGames(text)
        if (n > 1) message = tr("File có $n ván, đã mở ván đầu tiên.", "File has $n games, opened the first one.")
        null
    } catch (e: Exception) {
        e.message ?: tr("PGN không hợp lệ.", "Invalid PGN.")
    }

    fun exportPgn(): String {
        val evals = if (review != null) game.fens.map { evalCache[it] } else null
        return Pgn.export(game, evals)
    }

    // ---------- board interaction ----------
    fun setPly(p: Int) {
        ply = p.coerceIn(0, game.size)
        selected = null
        bestArrow = null
        pendingPromotion = null
        scheduleLive()
    }

    fun onSquareTap(sq: String) {
        if (analyzing) { message = tr("Đang phân tích, hãy đợi hoặc hủy.", "Analysis running — wait or cancel."); return }
        val b = Chess.boardAt(game, ply)
        val sel = selected
        if (sel != null) {
            val cands = b.legalMoves().filter { it.from.name == sel && it.to.name == sq }
            if (cands.isNotEmpty()) {
                if (cands.any { Chess.isPromo(it) }) pendingPromotion = sel to sq else playMove(cands.first())
                return
            }
        }
        val p = b.getPiece(Square.valueOf(sq))
        selected = if (p != Piece.NONE && p.pieceSide == b.sideToMove && sq != sel) sq else null
    }

    fun promote(type: PieceType?) {
        val pp = pendingPromotion ?: return
        pendingPromotion = null
        if (type == null) return
        val b = Chess.boardAt(game, ply)
        b.legalMoves().firstOrNull {
            it.from.name == pp.first && it.to.name == pp.second && Chess.isPromo(it) && it.promotion.pieceType == type
        }?.let { playMove(it) }
    }

    private fun playMove(m: Move) {
        val b = Chess.boardAt(game, ply)
        val uci = Chess.uci(m)
        val san = Chess.san(b, m)
        if (ply < game.size && game.ucis[ply] == uci) {
            ply += 1
        } else {
            b.doMove(m)
            val g = game
            game = g.copy(
                ucis = g.ucis.take(ply) + uci,
                sans = g.sans.take(ply) + san,
                fens = g.fens.take(ply + 1) + b.fen,
                result = "*",
            )
            ply += 1
            review = null
        }
        selected = null
        bestArrow = null
        sfx.play(san.contains('x'), san.endsWith("+") || san.endsWith("#"))
        scheduleLive()
    }

    // ---------- engine ----------
    private suspend fun ensureEval(fen: String, depth: Int): PosEval? {
        evalCache[fen]?.let { if (it.depth >= depth) return it }
        val b = Chess.boardOf(fen)
        val st = Chess.status(b)
        if (st != Chess.Status.ONGOING) {
            val pe = PosEval(Int.MAX_VALUE, listOf(Line(Chess.terminalScore(b, st), emptyList())))
            evalCache[fen] = pe
            return pe
        }
        return try {
            val raw = engine.search(fen, depth, settings.threads, settings.hashMb)
            engineName = engine.name
            engineError = null
            if (raw.isEmpty()) return null
            val sign = if (Chess.sideWhite(fen)) 1 else -1
            val lines = raw.map { Line(Score((it.cp ?: 0) * sign, it.mate?.times(sign)), it.pv) }
            val pe = PosEval(depth, lines)
            evalCache[fen] = pe
            pe
        } catch (e: EngineException) {
            engineError = e.message
            null
        }
    }

    private fun scheduleLive() {
        liveJob?.cancel()
        if (!settings.liveEval || analyzing) return
        val fen = game.fens[ply]
        val depth = minOf(settings.depth, 14)
        val cached = evalCache[fen]
        if (cached != null && cached.depth >= depth) return
        liveJob = viewModelScope.launch {
            delay(350)
            ensureEval(fen, depth)
        }
    }

    fun analyze() {
        if (analyzing) return
        if (game.size == 0) {
            message = tr("Chưa có nước đi để phân tích — hãy đi vài nước hoặc nhập PGN.", "No moves to analyse — play some moves or import a PGN.")
            return
        }
        liveJob?.cancel()
        val g = game
        val depth = settings.depth
        analyzing = true
        progress = 0f
        review = null
        analysisJob = viewModelScope.launch {
            try {
                val total = g.fens.size
                for (i in 0 until total) {
                    progress = i / total.toFloat()
                    if (ensureEval(g.fens[i], depth) == null) {
                        message = engineError ?: tr("Lỗi engine.", "Engine error.")
                        return@launch
                    }
                }
                progress = 1f
                val evals = g.fens.map { evalCache[it]!! }
                val r = withContext(Dispatchers.Default) { Analyzer.review(g, evals, depth) }
                review = r
                saveHistory(g, r)
            } finally {
                analyzing = false
                scheduleLive()
            }
        }
    }

    fun cancelAnalysis() { analysisJob?.cancel() }

    fun showBest() {
        if (analyzing || thinking) return
        val fen = game.fens[ply]
        thinking = true
        viewModelScope.launch {
            try {
                val pe = ensureEval(fen, settings.depth)
                if (pe == null) { message = engineError ?: tr("Lỗi engine.", "Engine error."); return@launch }
                val u = pe.best.pv.firstOrNull()
                if (u == null) { message = tr("Thế cờ đã kết thúc.", "The game is over here."); return@launch }
                bestArrow = u.substring(0, 2).uppercase() to u.substring(2, 4).uppercase()
            } finally {
                thinking = false
            }
        }
    }

    fun playBest() {
        val a = bestArrow ?: return
        val b = Chess.boardAt(game, ply)
        val u = a.first.lowercase() + a.second.lowercase()
        val m = b.legalMoves().firstOrNull { Chess.uci(it).startsWith(u) && (!Chess.isPromo(it) || Chess.uci(it).endsWith("q")) }
        if (m != null) playMove(m)
    }

    fun testEngine() {
        if (testing) return
        testing = true
        testResult = null
        viewModelScope.launch {
            testResult = try {
                val raw = engine.search(Chess.START_FEN, 10, settings.threads, settings.hashMb)
                engineName = engine.name
                engineError = null
                val l = raw.firstOrNull()
                "✔ ${engine.name} · depth 10 · best ${l?.pv?.firstOrNull() ?: "?"} · cp ${l?.cp ?: "-"}"
            } catch (e: EngineException) {
                engineError = e.message
                "✖ ${e.message}"
            } finally {
                testing = false
            }
        }
    }

    // ---------- history ----------
    private fun saveHistory(g: GameData, r: Review) {
        val evals = g.fens.mapNotNull { evalCache[it] }
        if (evals.size != g.fens.size) return
        val item = HistoryItem(
            id = currentId, date = System.currentTimeMillis(),
            white = g.headers["White"]?.takeIf { it != "?" } ?: tr("Trắng", "White"),
            black = g.headers["Black"]?.takeIf { it != "?" } ?: tr("Đen", "Black"),
            result = if (g.result != "*") g.result else Chess.resultOf(Chess.boardAt(g, g.size)),
            pgn = Pgn.export(g, null), depth = r.depth,
            accW = r.white.accuracy ?: -1.0, accB = r.black.accuracy ?: -1.0,
            moves = g.size, evals = evals,
        )
        history.removeAll { it.id == currentId }
        history.add(0, item)
        val copy = history.toList()
        viewModelScope.launch(Dispatchers.IO) { HistoryStore.save(ctx, copy) }
    }

    fun openHistory(item: HistoryItem) {
        val g = try { Pgn.parse(item.pgn) } catch (e: Exception) { message = e.message; return }
        loadGame(g, 0)
        currentId = item.id
        if (item.evals.size == g.fens.size) {
            item.evals.forEachIndexed { i, pe -> evalCache[g.fens[i]] = pe }
            review = Analyzer.review(g, item.evals, item.depth)
        }
        go(Screen.ANALYSIS)
    }

    fun deleteHistory(item: HistoryItem) {
        history.removeAll { it.id == item.id }
        val copy = history.toList()
        viewModelScope.launch(Dispatchers.IO) { HistoryStore.save(ctx, copy) }
    }

    override fun onCleared() {
        engine.shutdown()
        sfx.release()
        super.onCleared()
    }
}
