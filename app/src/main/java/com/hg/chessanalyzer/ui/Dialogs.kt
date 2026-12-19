package com.hg.chessanalyzer.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.bhlangonijr.chesslib.PieceType
import com.hg.chessanalyzer.chess.Chess
import com.hg.chessanalyzer.tr

@Composable
fun PgnImportDialog(onDismiss: () -> Unit, onImport: (String) -> String?) {
    val ctx = LocalContext.current
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { ctx.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() } }
                .onSuccess { text = it; error = null }
                .onFailure { error = it.message }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LocalPalette.current.surface2,
        title = { Text(tr("Nhập PGN", "Import PGN")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text, onValueChange = { text = it; error = null },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp, max = 260.dp),
                    placeholder = { Text("[White \"...\"]\n1. e4 e5 2. Nf3 ...") },
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
                TextButton(onClick = { picker.launch(arrayOf("*/*")) }) { Text(tr("Chọn file .pgn", "Choose .pgn file")) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val e = onImport(text)
                if (e == null) onDismiss() else error = e
            }) { Text(tr("Mở & phân tích", "Open"), fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Hủy", "Cancel")) } },
    )
}

@Composable
fun FenDialog(initial: String, onDismiss: () -> Unit, onOpen: (String) -> String?) {
    var text by remember { mutableStateOf(initial) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LocalPalette.current.surface2,
        title = { Text(tr("Thiết lập thế cờ (FEN)", "Position setup (FEN)")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text, onValueChange = { text = it; error = null },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp, max = 200.dp),
                    placeholder = { Text("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1") },
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
                TextButton(onClick = { text = Chess.START_FEN; error = null }) { Text(tr("Thế cờ ban đầu", "Standard start")) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val e = onOpen(text)
                if (e == null) onDismiss() else error = e
            }) { Text(tr("Mở thế cờ", "Open position"), fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Hủy", "Cancel")) } },
    )
}

@Composable
fun PromotionDialog(onPick: (PieceType?) -> Unit) {
    AlertDialog(
        onDismissRequest = { onPick(null) },
        containerColor = LocalPalette.current.surface2,
        title = { Text(tr("Phong cấp thành", "Promote to")) },
        text = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf(
                    PieceType.QUEEN to "\u265B", PieceType.ROOK to "\u265C",
                    PieceType.BISHOP to "\u265D", PieceType.KNIGHT to "\u265E",
                ).forEach { (t, g) ->
                    TextButton(onClick = { onPick(t) }) { Text(g + "\uFE0E", fontSize = 40.sp) }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = { onPick(null) }) { Text(tr("Hủy", "Cancel")) } },
    )
}
