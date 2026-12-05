package com.msmikeescom.stackfall.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.msmikeescom.stackfall.game.GameMode
import com.msmikeescom.stackfall.game.Record
import com.msmikeescom.stackfall.game.RecordRanking
import com.msmikeescom.stackfall.ui.components.LcdButton
import com.msmikeescom.stackfall.ui.components.LcdPanel
import com.msmikeescom.stackfall.ui.components.PixelText
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val SHOWN_RECORDS = 20

/** The signed-in player's best games, per mode. */
@Composable
fun RecordsScreen(records: List<Record>, signedIn: Boolean, initialMode: GameMode, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    var mode by rememberSaveable { mutableStateOf(initialMode) }
    val ranked = RecordRanking.rank(records, mode).take(SHOWN_RECORDS)
    val dateFormat = SimpleDateFormat("yy/MM/dd", Locale.US)

    ShellScreen {
        LcdPanel {
            PixelText("RECORDS", pixel = 4.dp)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ModeTab("MARATHON", mode == GameMode.MARATHON, Modifier.weight(1f)) { mode = GameMode.MARATHON }
                ModeTab("25 LINES", mode == GameMode.LINES_25, Modifier.weight(1f)) { mode = GameMode.LINES_25 }
            }
            Spacer(Modifier.height(16.dp))
            when {
                !signedIn -> PixelText("SIGN IN TO SAVE RECORDS", pixel = 2.dp)
                ranked.isEmpty() -> PixelText("NO RECORDS YET", pixel = 2.5.dp)
                else -> Column(Modifier.fillMaxWidth()) {
                    ranked.forEachIndexed { index, record ->
                        RecordRow(index + 1, record, dateFormat.format(Date(record.timeStamp)))
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            LcdButton("BACK", onBack, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ModeTab(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    LcdButton(if (selected) ">$label" else label, onClick, modifier, pixel = 2.dp)
}

@Composable
private fun RecordRow(rank: Int, record: Record, date: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Row {
            PixelText(rank.toString().padStart(2, ' ') + ".", pixel = 3.dp)
            Spacer(Modifier.width(10.dp))
            PixelText(record.score.toString().padStart(6, ' '), pixel = 3.dp)
            if (record.mode == GameMode.LINES_25) {
                Spacer(Modifier.width(10.dp))
                PixelText(if (record.completed) "CLEAR" else "FAIL", pixel = 3.dp)
            }
        }
        Spacer(Modifier.height(4.dp))
        val detail = buildString {
            append("LV ${record.level}")
            if (record.mode == GameMode.LINES_25) append(" H ${record.garbageHeight}")
            append(" LINES ${record.lines}  $date")
        }
        PixelText(detail, Modifier.padding(start = 27.dp), pixel = 2.dp)
    }
}
