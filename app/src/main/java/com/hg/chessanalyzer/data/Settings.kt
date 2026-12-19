package com.hg.chessanalyzer.data

import android.content.Context

data class Settings(
    val depth: Int = 14,
    val threads: Int = minOf(2, Runtime.getRuntime().availableProcessors()),
    val hashMb: Int = 64,
    val boardTheme: Int = 0,
    val appTheme: Int = 0,
    val sound: Boolean = true,
    val vi: Boolean = true,
    val showLegal: Boolean = true,
    val liveEval: Boolean = true,
) {
    fun save(ctx: Context) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putInt("depth", depth).putInt("threads", threads).putInt("hash", hashMb)
            .putInt("board", boardTheme).putInt("theme", appTheme)
            .putBoolean("sound", sound).putBoolean("vi", vi)
            .putBoolean("legal", showLegal).putBoolean("live", liveEval)
            .apply()
    }

    companion object {
        private const val FILE = "hg_settings"
        fun load(ctx: Context): Settings {
            val p = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            val d = Settings()
            return Settings(
                depth = p.getInt("depth", d.depth), threads = p.getInt("threads", d.threads),
                hashMb = p.getInt("hash", d.hashMb), boardTheme = p.getInt("board", d.boardTheme),
                appTheme = p.getInt("theme", d.appTheme), sound = p.getBoolean("sound", d.sound),
                vi = p.getBoolean("vi", d.vi), showLegal = p.getBoolean("legal", d.showLegal),
                liveEval = p.getBoolean("live", d.liveEval),
            )
        }
    }
}
