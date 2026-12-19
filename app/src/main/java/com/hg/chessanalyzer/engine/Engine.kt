package com.hg.chessanalyzer.engine

import android.content.Context
import com.hg.chessanalyzer.tr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.BufferedWriter
import java.io.File
import java.io.IOException
import kotlin.concurrent.thread

class EngineException(msg: String) : Exception(msg)

/** One "info ... multipv" line, score from the side-to-move's point of view. */
data class RawLine(val multipv: Int, val depth: Int, val cp: Int?, val mate: Int?, val pv: List<String>)

/**
 * Runs the real Stockfish binary (libstockfish.so in nativeLibraryDir) as a child process and talks UCI over stdin/stdout.
 * One search at a time (mutex). Cancelling a search sends "stop".
 */
class Engine(private val ctx: Context) {
    private var proc: Process? = null
    private var out: BufferedWriter? = null
    private var inbox = Channel<String>(Channel.UNLIMITED)
    private val mutex = Mutex()
    private var curThreads = -1
    private var curHash = -1

    @Volatile
    var name: String = "Stockfish"
        private set

    private fun binary() = File(ctx.applicationInfo.nativeLibraryDir, "libstockfish.so")

    private fun send(cmd: String) {
        try {
            val w = out ?: throw EngineException(tr("Engine chưa chạy.", "Engine is not running."))
            synchronized(this) { w.write(cmd); w.newLine(); w.flush() }
        } catch (e: IOException) {
            proc = null
            throw EngineException(tr("Engine không phản hồi (đã dừng).", "Engine stopped responding."))
        }
    }

    private suspend fun waitFor(token: String, ms: Long) {
        withTimeout(ms) {
            while (true) {
                val l = inbox.receive()
                if (l == EOF) throw EngineException(tr("Engine đã thoát.", "Engine exited."))
                if (l == token) break
            }
        }
    }

    private suspend fun start() {
        val bin = binary()
        if (!bin.exists()) throw EngineException(
            tr("Không tìm thấy Stockfish (libstockfish.so). Bản APK này không chứa engine ARM64 hoặc thiết bị không phải ARM64.",
                "Stockfish (libstockfish.so) not found. This APK has no ARM64 engine or the device is not ARM64.")
        )
        val p = try {
            ProcessBuilder(bin.absolutePath).redirectErrorStream(true).start()
        } catch (e: IOException) {
            throw EngineException(tr("Không chạy được Stockfish: ${e.message}", "Could not start Stockfish: ${e.message}"))
        }
        val ch = Channel<String>(Channel.UNLIMITED)
        inbox = ch
        proc = p
        out = p.outputStream.bufferedWriter()
        thread(name = "stockfish-reader", isDaemon = true) {
            try { p.inputStream.bufferedReader().forEachLine { ch.trySend(it) } } catch (_: Exception) {}
            ch.trySend(EOF)
        }
        send("uci")
        withTimeout(10_000) {
            while (true) {
                val l = ch.receive()
                if (l == EOF) throw EngineException(tr("Engine đã thoát khi khởi động.", "Engine exited during startup."))
                if (l.startsWith("id name ")) name = l.removePrefix("id name ").trim()
                if (l == "uciok") break
            }
        }
        send("setoption name MultiPV value 2")
        curThreads = -1
        curHash = -1
    }

    private suspend fun ensure(threads: Int, hash: Int) {
        if (proc?.isAlive != true) start()
        if (threads != curThreads || hash != curHash) {
            send("setoption name Threads value $threads")
            send("setoption name Hash value $hash")
            send("isready")
            waitFor("readyok", 15_000)
            curThreads = threads
            curHash = hash
        }
    }

    /** Searches [fen] to [depth]; returns up to [multiPv] lines (score = side to move's view). */
    suspend fun search(fen: String, depth: Int, threads: Int, hash: Int, multiPv: Int = 2): List<RawLine> =
        mutex.withLock {
            withContext(Dispatchers.IO) {
                ensure(threads, hash)
                while (inbox.tryReceive().isSuccess) { /* drop stale output */ }
                send("position fen $fen")
                send("go depth $depth")
                val best = HashMap<Int, RawLine>()
                try {
                    while (true) {
                        val l = inbox.receive()
                        if (l == EOF) throw EngineException(tr("Engine đã thoát.", "Engine exited."))
                        if (l.startsWith("bestmove")) break
                        parseInfo(l)?.let { if (it.multipv <= multiPv) best[it.multipv] = it }
                    }
                } catch (e: CancellationException) {
                    withContext(NonCancellable) {
                        runCatching {
                            send("stop")
                            withTimeout(3_000) {
                                while (true) {
                                    val l = inbox.receive()
                                    if (l.startsWith("bestmove") || l == EOF) break
                                }
                            }
                        }
                    }
                    throw e
                }
                best.values.sortedBy { it.multipv }
            }
        }

    fun shutdown() {
        runCatching { send("quit") }
        runCatching { proc?.destroy() }
        proc = null
    }

    companion object {
        private const val EOF = "<<eof>>"

        fun parseInfo(l: String): RawLine? {
            if (!l.startsWith("info") || " score " !in l || " pv " !in l) return null
            if ("lowerbound" in l || "upperbound" in l) return null
            val t = l.split(' ')
            var depth = 0
            var mpv = 1
            var cp: Int? = null
            var mate: Int? = null
            var pv: List<String> = emptyList()
            var i = 0
            loop@ while (i < t.size) {
                when (t[i]) {
                    "depth" -> depth = t.getOrNull(i + 1)?.toIntOrNull() ?: depth
                    "multipv" -> mpv = t.getOrNull(i + 1)?.toIntOrNull() ?: mpv
                    "score" -> {
                        val v = t.getOrNull(i + 2)?.toIntOrNull()
                        if (t.getOrNull(i + 1) == "cp") cp = v else if (t.getOrNull(i + 1) == "mate") mate = v
                    }
                    "pv" -> { pv = t.drop(i + 1); break@loop }
                }
                i++
            }
            if (cp == null && mate == null) return null
            return RawLine(mpv, depth, cp, mate, pv)
        }
    }
}
