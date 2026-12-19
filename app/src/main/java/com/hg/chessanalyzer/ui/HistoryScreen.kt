package com.hg.chessanalyzer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hg.chessanalyzer.AppViewModel
import com.hg.chessanalyzer.tr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(vm: AppViewModel) {
    val p = LocalPalette.current
    val fmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    Column(Modifier.fillMaxSize()) {
        TopBar(tr("Lịch sử phân tích", "Analysis History"), onBack = { vm.back() })
        if (vm.history.isEmpty()) {
            Text(
                tr("Chưa có ván nào. Sau khi phân tích xong một ván, nó sẽ được lưu ở đây để xem lại offline.",
                    "Nothing here yet. Finished analyses are saved here for offline review."),
                modifier = Modifier.padding(20.dp), color = p.muted,
            )
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(vm.history, key = { it.id }) { h ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.surface)
                            .clickable { vm.openHistory(h) }.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("${h.white} – ${h.black}", fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1)
                            Text(
                                "${h.result} · ${h.moves} ${tr("nửa nước", "plies")} · depth ${h.depth}",
                                color = p.muted, fontSize = 13.sp,
                            )
                            val aw = if (h.accW >= 0) String.format(Locale.US, "%.1f", h.accW) else "—"
                            val ab = if (h.accB >= 0) String.format(Locale.US, "%.1f", h.accB) else "—"
                            Text("Accuracy  $aw / $ab", color = p.secondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(fmt.format(Date(h.date)), color = p.muted, fontSize = 12.sp)
                        }
                        IconButton(onClick = { vm.deleteHistory(h) }) { Icon(Icons.Filled.Delete, tr("Xóa", "Delete")) }
                    }
                }
            }
        }
    }
}
