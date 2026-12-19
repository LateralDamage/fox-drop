package com.foxdrop.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** The Winterfest guide: free presents, key dates and what's new. Hand-kept in docs/winterfest.json, like the Sprites. */
const val WINTERFEST_URL = "https://lateraldamage.github.io/fox-drop/winterfest.json"

/** [after] is how many presents must be opened before this one unlocks (0 = any time). */
data class Present(val id: String, val name: String, val type: String, val note: String, val after: Int)

data class Winterfest(
    val title: String, val from: LocalDate, val until: LocalDate, val lastPresentDay: LocalDate, val how: String,
    val presents: List<Present>, val dates: List<Pair<LocalDate, String>>, val news: List<Pair<String, String>>, val credit: String,
) {
    fun isOn(today: LocalDate = LocalDate.now()) = title.isNotBlank() && today in from..until

    /** Where [opened] presents leaves him: one a day, counting today, until the last present day. */
    fun pace(opened: Int, today: LocalDate = LocalDate.now()): String {
        val left = presents.size - opened
        val days = (ChronoUnit.DAYS.between(today, lastPresentDay) + 1).toInt().coerceAtLeast(0)
        return when {
            left <= 0 -> "You opened every present! 🎉"
            days == 0 -> "Present days are over."
            days > left -> "$left to go, $days days left. You can miss ${days - left} and still get them all."
            days == left -> "$left to go, $days days left. Open one every day!"
            else -> "$days day${if (days == 1) "" else "s"} left. Pick your favourites!"
        }
    }

    companion object {
        fun parse(json: String): Winterfest {
            val o = JSONObject(json)
            fun JSONArray?.objects() = if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }
            return Winterfest(
                o.optString("title"), LocalDate.parse(o.getString("from")), LocalDate.parse(o.getString("until")),
                LocalDate.parse(o.getString("lastPresentDay")), o.optString("how"),
                o.optJSONArray("presents").objects().map { Present(it.getString("id"), it.getString("name"), it.optString("type"), it.optString("note"), it.optInt("after")) },
                o.optJSONArray("dates").objects().map { LocalDate.parse(it.getString("date")) to it.getString("text") },
                o.optJSONArray("new").objects().map { it.getString("name") to it.getString("text") },
                o.optString("credit"),
            )
        }
    }
}

private val Ice = Color(0xFF8FE3FF)
private val Festive = Brush.linearGradient(listOf(Color(0xFFB3202E), Color(0xFF6A1440), Color(0xFF174A6E)))
private val day = DateTimeFormatter.ofPattern("MMM d", Locale.US)

/** The way in, on the Events tab: how many presents are opened and how long is left. Tapping it opens the guide. */
@Composable
fun WinterfestCard(w: Winterfest, prefs: Prefs) {
    val opened by prefs.presentsOpened.collectAsState()
    var open by remember { mutableStateOf(false) }
    if (open) WinterfestDialog(w, prefs, onClose = { open = false })
    val n = w.presents.count { it.id in opened }
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.Transparent)) {
        Column(Modifier.fillMaxWidth().background(Festive).clickable { open = true }.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("❄️ ${w.title}", fontWeight = FontWeight.Black, fontSize = 20.sp, modifier = Modifier.weight(1f))
                Text("🎁 $n / ${w.presents.size}", fontWeight = FontWeight.Black, fontSize = 18.sp, color = Gold)
            }
            Text(
                "Free presents until ${day.format(w.lastPresentDay)}. Tap for the presents, dates and new stuff.",
                fontSize = 13.sp, color = Color.White.copy(alpha = 0.9f),
            )
        }
    }
}

@Composable
private fun WinterfestDialog(w: Winterfest, prefs: Prefs, onClose: () -> Unit) {
    val opened by prefs.presentsOpened.collectAsState()
    val n = w.presents.count { it.id in opened }
    val soft = Color.White.copy(alpha = 0.75f)
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Card(
            shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel),
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.92f).padding(12.dp),
        ) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Column(Modifier.fillMaxWidth().background(Festive).padding(18.dp)) {
                    Text("❄️ ${w.title}", fontWeight = FontWeight.Black, fontSize = 26.sp)
                    Text("${day.format(w.from)} to ${day.format(w.until)}", fontWeight = FontWeight.Bold, color = Gold)
                    Text(w.how, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
                }
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🎁 $n of ${w.presents.size} opened", fontWeight = FontWeight.Black, fontSize = 18.sp)
                    LinearProgressIndicator(
                        progress = { if (w.presents.isEmpty()) 0f else n.toFloat() / w.presents.size },
                        color = Gold, trackColor = Night, modifier = Modifier.fillMaxWidth(),
                    )
                    Text(w.pace(n), fontSize = 14.sp, color = Ice)
                    Text("Tap a present when you've opened it in Fortnite.", fontSize = 12.sp, color = soft)
                    w.presents.forEach { p ->
                        val have = p.id in opened
                        val locked = !have && n < p.after
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(if (have) Color(0xFF1F6B45) else Night.copy(alpha = 0.6f))
                                .clickable(enabled = !locked) { prefs.setPresents(if (have) opened - p.id else opened + p.id) }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(if (have) "✅" else if (locked) "🔒" else "🎁", fontSize = 20.sp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(p.name, fontWeight = FontWeight.Bold, color = if (locked) soft else Color.White)
                                Text(
                                    p.type + (if (locked) " · open ${p.after - n} more first" else if (p.note.isNotBlank()) " · ${p.note}" else ""),
                                    fontSize = 12.sp, color = soft,
                                )
                            }
                        }
                    }
                    val today = LocalDate.now()
                    val coming = w.dates.filter { it.first >= today }
                    if (coming.isNotEmpty()) Section("📅 Dates to know")
                    coming.forEach { (d, text) ->
                        Row {
                            Text(if (d == today) "Today" else day.format(d), fontWeight = FontWeight.Black, color = FoxOrange, modifier = Modifier.width(64.dp))
                            Text(text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        }
                    }
                    if (w.news.isNotEmpty()) Section("✨ New in the game")
                    w.news.forEach { (name, text) ->
                        Column {
                            Text(name, fontWeight = FontWeight.Bold, color = Ice)
                            Text(text, fontSize = 14.sp)
                        }
                    }
                    if (w.credit.isNotBlank()) Text(w.credit, fontSize = 11.sp, color = soft)
                }
            }
            TextButton(onClick = onClose, modifier = Modifier.align(Alignment.End).padding(horizontal = 8.dp)) { Text("Done") }
        }
    }
}

@Composable
private fun Section(text: String) {
    Spacer(Modifier.height(4.dp))
    Text(text, fontWeight = FontWeight.Black, fontSize = 18.sp)
}
