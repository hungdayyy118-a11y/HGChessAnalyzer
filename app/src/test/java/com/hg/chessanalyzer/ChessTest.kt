package com.hg.chessanalyzer

import com.github.bhlangonijr.chesslib.Board
import com.hg.chessanalyzer.analysis.Analyzer
import com.hg.chessanalyzer.analysis.Line
import com.hg.chessanalyzer.analysis.PosEval
import com.hg.chessanalyzer.analysis.Quality
import com.hg.chessanalyzer.analysis.Score
import com.hg.chessanalyzer.chess.Chess
import com.hg.chessanalyzer.chess.Pgn
import com.hg.chessanalyzer.engine.Engine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessTest {
    private fun perft(b: Board, d: Int): Long {
        if (d == 0) return 1
        var n = 0L
        for (m in b.legalMoves()) { b.doMove(m); n += perft(b, d - 1); b.undoMove() }
        return n
    }

    @Test fun perftStart() = assertEquals(8902L, perft(Chess.boardOf(Chess.START_FEN), 3))
    @Test fun perftKiwipete() =
        assertEquals(2039L, perft(Chess.boardOf("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1"), 2))
    @Test fun perftEnPassantEndgame() =
        assertEquals(2812L, perft(Chess.boardOf("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1"), 3))
    @Test fun perftPromotions() =
        assertEquals(264L, perft(Chess.boardOf("r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1 w kq - 0 1"), 2))

    @Test fun scholarsMateIsCheckmate() {
        val g = Pgn.parse("1. e4 e5 2. Bc4 Nc6 3. Qh5 Nf6 4. Qxf7# 1-0")
        assertEquals(8, g.size)
        assertEquals("Qxf7#", g.sans.last())
        assertEquals(Chess.Status.CHECKMATE, Chess.status(Chess.boardAt(g, g.size)))
        assertEquals("1-0", g.result)
    }

    @Test fun pgnRoundTripWithCastlingAndComments() {
        val g = Pgn.parse("[White \"A\"]\n[Black \"B\"]\n\n1. e4 {best} e5 2. Nf3 (2. f4) Nc6 3. Bb5 a6 4. Ba4 Nf6 5. O-O *")
        assertEquals(9, g.size)
        val g2 = Pgn.parse(Pgn.export(g))
        assertEquals(g.ucis, g2.ucis)
        assertEquals("A", g2.headers["White"])
    }

    @Test fun illegalMoveRejected() {
        try { Pgn.parse("1. e4 e5 2. Ke3"); throw AssertionError("should fail") } catch (e: Pgn.PgnException) { assertNotNull(e.message) }
    }

    @Test fun promotionSan() {
        val b = Chess.boardOf("8/P6k/8/8/8/8/8/K7 w - - 0 1")
        val m = Chess.parseUci(b, "a7a8q")!!
        assertEquals("a8=Q", Chess.san(b, m))
    }

    @Test fun fenValidation() {
        assertNull(Chess.validateFen(Chess.START_FEN))
        assertNotNull(Chess.validateFen("8/8/8/8/8/8/8/8 w - - 0 1"))
    }

    @Test fun parseUciInfo() {
        val r = Engine.parseInfo("info depth 12 seldepth 18 multipv 2 score cp -35 nodes 1000 pv e7e5 g1f3")!!
        assertEquals(2, r.multipv); assertEquals(-35, r.cp); assertEquals(listOf("e7e5", "g1f3"), r.pv)
        val m = Engine.parseInfo("info depth 5 multipv 1 score mate 3 pv d1h5")!!
        assertEquals(3, m.mate)
    }

    @Test fun winPctAndBlunderClassification() {
        assertEquals(50.0, Score(0).winPct(), 0.01)
        val g = Pgn.parse("1. h4 *")
        val evals = listOf(
            PosEval(10, listOf(Line(Score(30), listOf("e2e4")))),
            PosEval(10, listOf(Line(Score(-250), listOf("e7e5")))),
        )
        val r = Analyzer.review(g, evals, 10)
        assertEquals(Quality.BLUNDER, r.moves[0].quality)
        assertTrue(r.white.accuracy!! < 50.0)
    }

    @Test fun bestMoveIsBest() {
        val g = Pgn.parse("1. h3 *")
        val evals = listOf(
            PosEval(10, listOf(Line(Score(10), listOf("h2h3")))),
            PosEval(10, listOf(Line(Score(10), listOf("e7e5")))),
        )
        assertEquals(Quality.BEST, Analyzer.review(g, evals, 10).moves[0].quality)
    }
}
