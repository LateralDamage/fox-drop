package com.foxdrop.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage

private val Faint = Color.White.copy(alpha = 0.7f)

/** Each variant gets its own colour so a row of chips reads at a glance. */
private fun variantColor(id: String) = when (id) {
    "gold" -> Color(0xFFE8C02A)
    "cheat" -> Color(0xFFB57BFF)
    "loot" -> Color(0xFF4CD18A)
    "bounty" -> Color(0xFFFF6B6B)
    "treat" -> Color(0xFFFF8A3D)
    "fortune" -> Color(0xFF2FD3B5)
    "cursed" -> Color(0xFFD65DB1)
    "infinite" -> Color(0xFFF07AD8)
    "outoftime" -> Color(0xFF9D7BFF)
    "frozen" -> Color(0xFF8FE3FF)
    "gummy" -> Color(0xFFFF9A9E)
    "galaxy" -> Color(0xFF8C9BFF)
    "gem" -> Color(0xFF3FE0C8)
    "holofoil" -> Color(0xFFD6F5E3)
    "cube" -> Color(0xFFC66BFF)
    "quack" -> Color(0xFFFFD21F)
    else -> Sky
}

@Composable
fun SpritesScreen(vm: FoxViewModel) {
    val load = vm.sprites
    val list = load.value
    val got by vm.prefs.spritesGot.collectAsState()
    var needOnly by remember { mutableStateOf(false) }
    if (list == null) {
        if (load.loading) Spinner() else Problem(load.error ?: "Couldn't load the Sprite list. Pull down to try again.")
        return
    }
    val keys = list.keys
    val have = keys.count { it in got }
    val variantNames = list.variants.associateBy { it.id }
    val shown = if (needOnly) list.sprites.filter { s -> s.variants.any { "${s.id}:$it" !in got } } else list.sprites

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Sprite collection", fontWeight = FontWeight.Black, fontSize = 22.sp)
                    Text(list.season, fontSize = 13.sp, color = Sky)
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("$have", fontWeight = FontWeight.Black, fontSize = 34.sp, color = FoxOrange)
                        Text("  of ${keys.size} collected", color = Faint, modifier = Modifier.padding(bottom = 6.dp))
                    }
                    LinearProgressIndicator(
                        progress = { if (keys.isEmpty()) 0f else have.toFloat() / keys.size },
                        color = FoxOrange, trackColor = Night, modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Toggle("All Sprites", !needOnly) { needOnly = false }
                        Toggle("Still need", needOnly) { needOnly = true }
                    }
                }
            }
        }
        item { Problem(load.error?.takeIf { !load.loading }) }
        if (shown.isEmpty()) item {
            Text("You've collected every Sprite this season! 🦊🏆", fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp))
        }
        items(shown, key = { it.id }) { s -> SpriteCard(s, variantNames, got, vm.prefs::toggleSprite) }
        item {
            Text(
                "Tap a version when you've collected it. " + list.variants.filter { it.note.isNotBlank() }.joinToString(" ") { "${it.name}: ${it.note.lowercase()}." } +
                    "\nList updated ${list.updated}." + (if (list.credit.isNotBlank()) " ${list.credit}" else ""),
                fontSize = 12.sp, color = Faint, modifier = Modifier.padding(4.dp),
            )
        }
    }
}

@Composable
private fun Toggle(label: String, on: Boolean, onClick: () -> Unit) {
    if (on) Button(onClick, colors = ButtonDefaults.buttonColors(containerColor = FoxOrange)) { Text(label) }
    else OutlinedButton(onClick) { Text(label) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpriteCard(s: Sprite, names: Map<String, SpriteVariant>, got: Set<String>, onToggle: (String) -> Unit) {
    val count = s.variants.count { "${s.id}:$it" in got }
    val done = s.variants.isNotEmpty() && count == s.variants.size
    val comingSoon = s.variants.isEmpty() && s.locked.isNotEmpty()
    var gallery by remember { mutableStateOf(false) }
    if (gallery) SpriteGallery(s, names, got, onClose = { gallery = false })
    Card(
        colors = CardDefaults.cardColors(containerColor = Panel),
        border = if (done) BorderStroke(2.dp, Color(0xFFE8C02A)) else null,
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                if (s.img.isNotBlank()) {
                    AsyncImage(
                        model = s.img, contentDescription = "${s.name} Sprite, tap to see every version",
                        modifier = Modifier.padding(end = 10.dp).size(64.dp).clip(RoundedCornerShape(10.dp)).clickable { gallery = true },
                    )
                }
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(s.name, fontWeight = FontWeight.Black, fontSize = 18.sp, modifier = Modifier.weight(1f))
                        Text(
                            when { comingSoon -> "🔒 ${s.locked.values.first()}"; done -> "🏆 all ${s.variants.size}"; else -> "$count / ${s.variants.size}" },
                            color = if (done) Color(0xFFE8C02A) else Faint, fontWeight = FontWeight.Bold,
                        )
                    }
                    if (s.ability.isNotBlank()) Text(s.ability, fontSize = 14.sp)
                    if (s.where.isNotBlank()) Text("📍 ${s.where}", fontSize = 13.sp, color = Faint)
                }
            }
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                s.variants.forEach { v ->
                    val key = "${s.id}:$v"
                    val have = key in got
                    val c = variantColor(v)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (have) c else Color.Transparent)
                            .border(2.dp, c, RoundedCornerShape(50))
                            .clickable { onToggle(key) }
                            .padding(start = if (s.imgFor(v).isNotBlank()) 4.dp else 12.dp, end = 12.dp, top = 3.dp, bottom = 3.dp),
                    ) {
                        ChipPicture(s.imgFor(v))
                        Text(
                            (if (have) "✓ " else "") + (names[v]?.name ?: v),
                            fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (have) Night else c,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    }
                }
                // Not out yet: dimmed, not tappable, with the release day.
                s.locked.forEach { (v, day) ->
                    val c = variantColor(v).copy(alpha = 0.45f)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .border(2.dp, c, RoundedCornerShape(50))
                            .padding(start = if (s.imgFor(v).isNotBlank()) 4.dp else 12.dp, end = 12.dp, top = 3.dp, bottom = 3.dp),
                    ) {
                        ChipPicture(s.imgFor(v), alpha = 0.45f)
                        Text(
                            "🔒 ${names[v]?.name ?: v} · $day",
                            fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c, modifier = Modifier.padding(vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

/** A small picture of one form at the start of its chip; nothing when that form has no picture. */
@Composable
private fun ChipPicture(url: String, alpha: Float = 1f) {
    if (url.isBlank()) return
    AsyncImage(url, null, Modifier.padding(end = 6.dp).size(28.dp).clip(CircleShape).background(Night.copy(alpha = 0.35f)), alpha = alpha)
}

/** Tapping a Sprite's picture shows every form of it big, with a tick on the ones already collected. Tap to close. */
@Composable
private fun SpriteGallery(s: Sprite, names: Map<String, SpriteVariant>, got: Set<String>, onClose: () -> Unit) {
    val forms = (s.variants + s.locked.keys).filter { s.imgFor(it).isNotBlank() }.ifEmpty { listOf("base") }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Panel),
            modifier = Modifier.fillMaxWidth().padding(16.dp).clickable(onClick = onClose),
        ) {
            Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
                Text(s.name, fontWeight = FontWeight.Black, fontSize = 22.sp)
                Text(if (forms.size == 1) "Only one picture so far" else "Every version", fontSize = 13.sp, color = Faint)
                Spacer(Modifier.height(12.dp))
                // Two to a row (one big picture when there's only one); an odd one out keeps its half width.
                forms.chunked(if (forms.size == 1) 1 else 2).forEach { row -> Row(
                    Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    row.forEach { v ->
                        val c = variantColor(v)
                        val have = "${s.id}:$v" in got
                        val day = s.locked[v]
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp))
                                    .background(Brush.verticalGradient(listOf(c.copy(alpha = 0.55f), c.copy(alpha = 0.12f)))),
                            ) {
                                AsyncImage(
                                    s.imgFor(v).ifBlank { s.img }, "${s.name} ${names[v]?.name ?: v}",
                                    Modifier.fillMaxSize().padding(6.dp), contentScale = ContentScale.Fit, alpha = if (day != null) 0.45f else 1f,
                                )
                            }
                            Text(
                                (if (have) "✓ " else if (day != null) "🔒 " else "") + (names[v]?.name ?: v) + (day?.let { " · $it" } ?: ""),
                                fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c, modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                    if (row.size == 1 && forms.size > 1) Spacer(Modifier.weight(1f))
                } }
            }
        }
    }
}
