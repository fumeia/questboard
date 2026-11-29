package com.questboard.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.questboard.app.data.dueInDays
import com.questboard.app.data.str
import org.json.JSONObject

object C {
    val bg = Color(0xFF16161A)
    val surface = Color(0xFF1F1F25)
    val card = Color(0xFF26262E)
    val line = Color(0x1FFFFFFF)
    val text = Color(0xFFEEEEEE)
    val muted = Color(0x8CFFFFFF)
    val accent = Color(0xFF3584E4)
    val green = Color(0xFF2EC27E)
    val gold = Color(0xFFF8E45C)
    val orange = Color(0xFFFFA348)
    val red = Color(0xFFE5534B)
    /** Focus (Pomodoros, focus blocks): violet, so it never looks like a "Do first" quest. */
    val violet = Color(0xFFC061CB)
    val ink = Color(0xFF241F31)
    fun quad(id: String) = when (id) {
        "q1" -> Color(0xFFE5534B); "q2" -> Color(0xFF3584E4); "q3" -> Color(0xFFE5A50A); else -> Color(0xFF9A9996)
    }
}

val QbColors = darkColorScheme(
    primary = C.accent, background = C.bg, surface = C.surface, surfaceVariant = C.card,
    onBackground = C.text, onSurface = C.text, secondary = C.green,
)

@Composable
fun QbTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = QbColors, content = content)

@Composable
fun QbIcon(name: String, tint: Color = C.text, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    val res = QB_ICONS[name] ?: QB_ICONS.getValue("star")
    Icon(painterResource(res), contentDescription = name, tint = tint, modifier = modifier.size(size))
}

@Composable
fun IconBtn(name: String, onClick: () -> Unit, tint: Color = C.text, size: Dp = 20.dp) =
    IconButton(onClick = onClick, modifier = Modifier.size(40.dp)) { QbIcon(name, tint, size) }

@Composable
fun Muted(text: String, modifier: Modifier = Modifier, size: Int = 12) =
    Text(text, color = C.muted, fontSize = size.sp, modifier = modifier, maxLines = 2, overflow = TextOverflow.Ellipsis)

@Composable
fun Pill(text: String, bg: Color, fg: Color = C.text, onClick: (() -> Unit)? = null) {
    Box(Modifier.clip(RoundedCornerShape(50)).background(bg)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
        .padding(horizontal = 10.dp, vertical = 5.dp)) {
        Text(text, color = fg, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun Bar(frac: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 5.dp) {
    Box(modifier.height(height).clip(RoundedCornerShape(50)).background(Color(0x1FFFFFFF))) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(frac.coerceIn(0f, 1f)).clip(RoundedCornerShape(50)).background(color))
    }
}

@Composable
fun Check(done: Boolean, size: Dp = 24.dp, onClick: () -> Unit) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(7.dp))
            .background(if (done) C.green else Color.Transparent)
            .border(2.dp, if (done) C.green else Color(0x73FFFFFF), RoundedCornerShape(7.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { if (done) QbIcon("check", Color.White, size * 2 / 3) }
}

/** Quest titles are mostly German: hyphenate long words ("Quanten-mechanik") instead of breaking them anywhere. */
val TitleStyle = androidx.compose.ui.text.TextStyle(hyphens = androidx.compose.ui.text.style.Hyphens.Auto,
    lineBreak = androidx.compose.ui.text.style.LineBreak.Paragraph, localeList = androidx.compose.ui.text.intl.LocaleList("de"))

/** Small heading above a group of controls (instead of a label squeezed in front of the chips). */
@Composable
fun Label(text: String, modifier: Modifier = Modifier) =
    Text(text.uppercase(), color = C.muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, modifier = modifier)

/** A text field without a box: the text itself is the control (titles, notes, "add a step"). */
@Composable
fun PlainField(value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier, size: Int = 15,
               bold: Boolean = false, singleLine: Boolean = true, onDone: (() -> Unit)? = null) {
    val style = androidx.compose.ui.text.TextStyle(color = C.text, fontSize = size.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
    androidx.compose.foundation.text.BasicTextField(value, onChange, modifier, singleLine = singleLine, maxLines = if (singleLine) 1 else 8,
        textStyle = style, cursorBrush = androidx.compose.ui.graphics.SolidColor(C.accent),
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = if (singleLine) androidx.compose.ui.text.input.ImeAction.Done else androidx.compose.ui.text.input.ImeAction.Default),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { onDone?.invoke() }),
        decorationBox = { inner ->
            Box { if (value.isEmpty()) Text(placeholder, style = style.copy(color = C.muted, fontWeight = FontWeight.Normal)); inner() }
        })
}

/** The level number in a circle whose outline fills up (gold) toward the next level: progress without numbers. */
@Composable
fun LevelRing(level: Int, frac: Float, size: Dp = 32.dp, fontSize: Int = 13) {
    Box(Modifier.size(size).semantics { contentDescription = "level" }, contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val stroke = (this.size.minDimension / 11f).coerceAtLeast(2.5f * density)
            val inset = stroke / 2
            val arcSize = androidx.compose.ui.geometry.Size(this.size.width - stroke, this.size.height - stroke)
            val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
            drawCircle(C.gold.copy(alpha = 0.14f), radius = this.size.minDimension / 2 - inset)
            drawArc(Color(0x29FFFFFF), 0f, 360f, false, topLeft, arcSize, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
            if (frac > 0f) drawArc(C.gold, -90f, 360f * frac.coerceIn(0f, 1f), false, topLeft, arcSize,
                style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
        }
        Text("$level", color = C.gold, fontWeight = FontWeight.ExtraBold, fontSize = fontSize.sp, maxLines = 1)
    }
}

@Composable
fun Dot(color: Color, size: Dp = 8.dp) = Box(Modifier.size(size).clip(CircleShape).background(color))

/** Things one screen asks the whole app to do: show "Deleted … · Undo", open a goal on the Progress tab. */
object UiBus {
    val undo = mutableStateOf<Pair<String, () -> Unit>?>(null)
    val openGoal = mutableStateOf<String?>(null)
}

fun showUndo(text: String, undo: () -> Unit) { UiBus.undo.value = text to undo }

fun isRpg(q: JSONObject) = q.str("source") == "physics-rpg"

/** Reviews due in the game: the course quest carries progress.respawns, the "respawns due" quest its own count. */
fun rpgReviews(q: JSONObject): Int {
    if (!isRpg(q)) return 0
    if (q.str("kind") == "respawn")
        return if (q.has("respawns")) q.optInt("respawns") else Regex(": (\\d+) respawns? due").find(q.str("title"))?.groupValues?.get(1)?.toIntOrNull() ?: 0
    return q.optJSONObject("progress")?.optInt("respawns") ?: 0
}

/** "Physics RPG · Quantenmechanik: 3 respawns due" was cut short in a quadrant: the game icon and the chip say the rest. */
fun rowTitle(q: JSONObject): String {
    val t = q.str("title")
    if (!isRpg(q) || !t.startsWith("Physics RPG · ")) return t
    val rest = t.removePrefix("Physics RPG · ")
    return if (q.str("kind") == "respawn") q.str("topic").ifEmpty { rest.substringBefore(":") } else rest
}

@Composable
fun Chip(text: String, color: Color) =
    Text(text, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(color.copy(alpha = 0.16f)).padding(horizontal = 5.dp, vertical = 1.dp))

/**
 * One quest on two lines: [check] title [steps] [timer / play] on top, the details as small chips below.
 * compact (matrix quadrants): at most two chips, in the order due date, reviews due, time slot, progress, time.
 * Physics RPG quests open the game instead of starting a timer (the game records the time; a timer would count it twice).
 */
@Composable
fun QuestRow(q: JSONObject, timeLabel: String, running: Boolean, onOpen: () -> Unit, onCheck: () -> Unit, onPlay: () -> Unit,
             showDot: Boolean = false, compact: Boolean = false) {
    val ctx = LocalContext.current
    val done = q.optBoolean("done")
    val rpg = isRpg(q)  // the game button at the end says it; no extra icon before the title
    // line 1 holds only what you tap: the check box, the title (it gets all the width) and play / open game
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(onClick = onOpen).padding(vertical = 3.dp, horizontal = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)) {
            Check(done, if (compact) 20.dp else 24.dp, onCheck)
            if (showDot) Dot(C.quad(q.str("quadrant")))
            Text(rowTitle(q), color = if (done) C.muted else C.text, fontSize = 14.sp, maxLines = 2, lineHeight = 17.sp,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), style = TitleStyle)
            if (!done) {
                val link = q.str("link")
                if (rpg && link.isNotEmpty()) Box(Modifier.size(28.dp).clip(CircleShape).clickable {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
                }, contentAlignment = Alignment.Center) { QbIcon("game", C.text, 16.dp) }
                else Box(Modifier.size(28.dp).clip(CircleShape).clickable(onClick = onPlay), contentAlignment = Alignment.Center) {
                    QbIcon(if (running) "pause" else "play", if (running) C.green else C.muted, 16.dp)
                }
            }
        }
        val chips = mutableListOf<@Composable () -> Unit>()
        if (running && timeLabel.isNotEmpty()) chips += { Chip("● $timeLabel", C.green) }
        val dd = if (done) null else dueInDays(q)
        if (dd != null) {
            val (txt, col) = when {
                dd < 0 -> "${-dd}d late" to C.red
                dd == 0L -> "today" to C.red
                dd == 1L -> "tomorrow" to C.orange
                dd <= 3 -> "in ${dd}d" to C.orange
                else -> "in ${dd}d" to C.muted
            }
            chips += { Chip(txt, col) }
        }
        val reviews = if (done) 0 else rpgReviews(q)
        if (reviews > 0) chips += { Chip("$reviews review${if (reviews == 1) "" else "s"} due", C.orange) }
        val sc = q.optJSONObject("scheduled")
        if (sc != null && sc.has("start")) chips += { Chip(fmtMin(sc.optInt("start")), C.accent) }
        val steps = q.optJSONArray("steps")
        if (steps != null && steps.length() > 0) {
            val d = (0 until steps.length()).count { steps.getJSONObject(it).optBoolean("done") }
            chips += { Chip("$d/${steps.length()} steps", if (d == steps.length()) C.green else C.muted) }
        }
        val ext = q.optJSONObject("progress")  // integration progress (Physics RPG: exercises done of all)
        if ((steps == null || steps.length() == 0) && ext != null && ext.optInt("total") > 0) {
            val d = ext.optInt("done").coerceIn(0, ext.optInt("total"))
            chips += { Chip("$d/${ext.optInt("total")}", if (d == ext.optInt("total")) C.green else C.muted) }
        }
        if (!running && timeLabel.isNotEmpty()) chips += { Muted(timeLabel, size = 11) }
        val shown = if (compact) chips.take(2) else chips
        val notion = !compact && q.str("source") == "notion"
        val indent = (if (compact) 26 else 32) + (if (showDot) 14 else 0)
        if (shown.isNotEmpty() || notion) Row(Modifier.padding(start = indent.dp, top = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            for (c in shown) c()
            if (notion) QbIcon("book", C.muted, 12.dp)
        }
    }
}

@Composable
fun SectionTitle(text: String, color: Color = C.muted) =
    Text(text, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))

@Composable
fun HSpace(w: Dp) = Spacer(Modifier.width(w))

// ---- formatting ------------------------------------------------------------

fun fmtTimer(ms: Long): String {
    val total = (ms + 500) / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

fun fmtSpent(ms: Long): String {
    val mins = ms / 60000
    if (mins <= 0) return if (ms >= 1000) "<1m" else ""
    val h = mins / 60
    return if (h > 0) "${h}h %02dm".format(mins % 60) else "${mins}m"
}

fun fmtMin(min: Int): String = "%02d:%02d".format((min / 60) % 24, min % 60)
