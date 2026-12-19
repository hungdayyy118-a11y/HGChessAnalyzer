package com.hg.chessanalyzer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** In-app language switch (Vietnamese / English). Reading [Lang.vi] inside a composable makes it recompose on change. */
object Lang {
    var vi by mutableStateOf(true)
}

fun tr(vi: String, en: String): String = if (Lang.vi) vi else en
