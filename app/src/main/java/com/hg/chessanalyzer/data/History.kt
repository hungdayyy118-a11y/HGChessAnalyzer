package com.hg.chessanalyzer.data

import android.content.Context
import com.hg.chessanalyzer.analysis.Line
import com.hg.chessanalyzer.analysis.PosEval
import com.hg.chessanalyzer.analysis.Score
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** A finished analysis: PGN + engine evaluations of every position (aligned with the game's FENs). */
data class HistoryItem(
    val id: String,
    val date: Long,
    val white: String,
    val black: String,
    val result: String,
    val pgn: String,
    val depth: Int,
    val accW: Double,   // -1 when unknown
    val accB: Double,
    val moves: Int,
    val evals: List<PosEval>,
)

object HistoryStore {
    private fun file(ctx: Context) = File(ctx.filesDir, "history.json")

    private fun Line.toJson(): JSONObject = JSONObject().put("cp", score.cp)
        .apply { score.mate?.let { put("m", it) }; score.result?.let { put("r", it) } }
        .put("pv", JSONArray(pv))

    private fun lineOf(o: JSONObject): Line {
        val pvA = o.getJSONArray("pv")
        return Line(
            Score(o.getInt("cp"), if (o.has("m")) o.getInt("m") else null, if (o.has("r")) o.getString("r") else null),
            (0 until pvA.length()).map { pvA.getString(it) },
        )
    }

    fun save(ctx: Context, items: List<HistoryItem>) {
        val arr = JSONArray()
        for (it in items) {
            arr.put(
                JSONObject().put("id", it.id).put("date", it.date).put("white", it.white).put("black", it.black)
                    .put("result", it.result).put("pgn", it.pgn).put("depth", it.depth)
                    .put("accW", it.accW).put("accB", it.accB).put("moves", it.moves)
                    .put("evals", JSONArray().also { a ->
                        it.evals.forEach { e ->
                            a.put(JSONObject().put("d", e.depth).put("l", JSONArray().also { la -> e.lines.forEach { l -> la.put(l.toJson()) } }))
                        }
                    })
            )
        }
        runCatching { file(ctx).writeText(arr.toString()) }
    }

    fun load(ctx: Context): List<HistoryItem> {
        val f = file(ctx)
        if (!f.exists()) return emptyList()
        return try {
            val arr = JSONArray(f.readText())
            (0 until arr.length()).map { idx ->
                val o = arr.getJSONObject(idx)
                val ev = o.getJSONArray("evals")
                HistoryItem(
                    id = o.getString("id"), date = o.getLong("date"), white = o.getString("white"),
                    black = o.getString("black"), result = o.getString("result"), pgn = o.getString("pgn"),
                    depth = o.getInt("depth"), accW = o.getDouble("accW"), accB = o.getDouble("accB"),
                    moves = o.getInt("moves"),
                    evals = (0 until ev.length()).map { i ->
                        val e = ev.getJSONObject(i)
                        val la = e.getJSONArray("l")
                        PosEval(e.getInt("d"), (0 until la.length()).map { lineOf(la.getJSONObject(it)) })
                    },
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
