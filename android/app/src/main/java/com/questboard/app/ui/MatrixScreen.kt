@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.questboard.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.questboard.app.QuestboardApp
import com.questboard.app.data.QUADRANTS
import com.questboard.app.data.dateKey
import com.questboard.app.data.jobj
import com.questboard.app.data.questXp
import com.questboard.app.data.str
import java.time.LocalDate
import androidx.compose.ui.text.input.KeyboardType
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable
fun MatrixScreen(app: QuestboardApp, v: Int, now: Long) {
    val s = app.store
    var open by remember { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf<String?>(null) }
    var trash by remember { mutableStateOf(false) }
    val deleted = remember(v) { s.deletedQuests() }
    Column(Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HabitStrip(app, v)
        for (row in listOf(listOf(QUADRANTS[0], QUADRANTS[1]), listOf(QUADRANTS[2], QUADRANTS[3]))) {
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (quad in row) {
                    val quests = remember(v) { s.visibleQuests(quad.id) }
                    val col = C.quad(quad.id)
                    Column(Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(12.dp)).background(col.copy(alpha = 0.08f))
                        .border(1.dp, col.copy(alpha = 0.35f), RoundedCornerShape(12.dp)).padding(8.dp)) {
                        // one line each: title + open count + add; the subtitle no longer wraps (the XP per quest is in the quest)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(quad.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = C.text)
                                    val open = quests.count { !it.optBoolean("done") }
                                    if (open > 0) { HSpace(6.dp); Text("$open", color = col, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                                }
                                Text(quad.subtitle, color = C.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Box(Modifier.size(26.dp).clip(CircleShape).background(col.copy(alpha = 0.22f)).clickable { adding = quad.id },
                                contentAlignment = Alignment.Center) { QbIcon("plus", C.text, 13.dp) }
                        }
                        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                            if (quests.isEmpty()) item { Muted(if (quad.id == "q4") "Nothing to drop" else "No quests yet", Modifier.padding(top = 8.dp)) }
                            items(quests, key = { it.str("id") }) { q ->
                                QuestRow(q, fmtSpent(s.questTimeMs(q, now)), s.isQuestRunning(q.str("id")),
                                    onOpen = { open = q.str("id") }, onCheck = { s.setDone(q.str("id"), !q.optBoolean("done")) },
                                    onPlay = { s.toggleQuestTimer(q.str("id")) }, compact = true)
                            }
                        }
                    }
                }
            }
        }
        // deleted by mistake? the last 30 days can be brought back
        if (deleted.isNotEmpty()) Row(Modifier.fillMaxWidth().clickable { trash = true }.padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            QbIcon("undo", C.muted, 14.dp); HSpace(6.dp)
            Muted("Recently deleted · ${deleted.size}  (tap to restore)", size = 12)
        }
    }
    if (trash) RecentlyDeletedDialog(app, v) { trash = false }
    adding?.let { quad -> AddQuestDialog(app, quad) { adding = null } }
    open?.let { id -> QuestSheet(app, id, v, now) { open = null } }
}

@Composable
fun HabitStrip(app: QuestboardApp, v: Int) {
    val habits = remember(v) { app.store.habits() }
    if (habits.isEmpty()) return
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        item { Muted("Today", size = 11) }
        items(habits, key = { it.str("id") }) { h ->
            val done = app.store.isChecked(h.str("id"))
            val streak = app.store.habitStreak(h.str("id"))
            Row(Modifier.clip(RoundedCornerShape(50)).background(if (done) C.green.copy(alpha = 0.35f) else C.card)
                .border(1.dp, if (done) C.green else C.line, RoundedCornerShape(50))
                .clickable { app.store.toggleCheckin(h.str("id")) }.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                QbIcon(h.str("icon", "star"), C.text, 16.dp)
                if (streak > 1) { HSpace(3.dp); Text("$streak", color = C.orange, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
fun AddQuestDialog(app: QuestboardApp, quadrant: String, onDone: () -> Unit) {
    var title by remember { mutableStateOf("") }
    var quad by remember { mutableStateOf(quadrant) }
    var due by remember { mutableStateOf<String?>(null) }
    var scheduled by remember { mutableStateOf<org.json.JSONObject?>(null) }
    var notes by remember { mutableStateOf("") }
    var withSteps by remember { mutableStateOf(false) }
    var steps by remember { mutableStateOf(listOf<String>()) }
    var newStep by remember { mutableStateOf("") }
    val submit = {
        val q = app.store.addQuest(title, quad, scheduled = scheduled, due = due?.let { jobj("date" to it) })
        if (q != null) {
            val id = q.str("id")
            if (notes.isNotBlank()) app.store.updateQuest(id, mapOf("notes" to notes.trim()))
            // steps typed but not confirmed with Enter count too
            if (withSteps) for (st in steps + listOf(newStep).filter { it.isNotBlank() }) app.store.addStep(id, st)
            onDone()
        }
    }
    AlertDialog(
        onDismissRequest = onDone, containerColor = C.surface,
        title = { Text("New quest") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(title, { title = it }, singleLine = true, placeholder = { Text("What needs doing?") }, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { submit() }))
                Label("Quadrant"); QuadrantChips(quad) { quad = it }
                Label("Due"); DueChips(due) { due = it }
                Label("Schedule"); ScheduleChips("new", scheduled) { scheduled = it }
                // steps: switch on to split the quest into sub-quests (each 10 XP, all done = bonus)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Label("Steps")
                        Muted("Split it into sub-quests, 10 XP each", size = 12)
                    }
                    androidx.compose.material3.Switch(withSteps, { withSteps = it }, colors = switchColors())
                }
                if (withSteps) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    steps.forEachIndexed { i, st ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(18.dp).clip(RoundedCornerShape(5.dp)).border(1.5.dp, Color(0x73FFFFFF), RoundedCornerShape(5.dp)))
                            HSpace(10.dp)
                            Text(st, fontSize = 14.sp, color = C.text, modifier = Modifier.weight(1f))
                            IconBtn("close", { steps = steps.filterIndexed { j, _ -> j != i } }, C.muted, 14.dp)
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) { QbIcon("plus", C.muted, 16.dp) }
                        HSpace(10.dp)
                        PlainField(newStep, { newStep = it }, if (steps.isEmpty()) "First step, e.g. Exercise 1" else "Add a step", Modifier.weight(1f),
                            size = 14, onDone = { if (newStep.isNotBlank()) { steps = steps + newStep.trim(); newStep = "" } })
                    }
                }
                Label("Notes")
                PlainField(notes, { notes = it }, "Add notes…", Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(C.card)
                    .padding(horizontal = 12.dp, vertical = 10.dp), size = 14, singleLine = false)
            }
        },
        confirmButton = { TextButton(onClick = submit) { Text("Add") } },
        dismissButton = { TextButton(onClick = onDone) { Text("Cancel") } },
    )
}

@Composable
fun QuadrantChips(selected: String, onPick: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (q in QUADRANTS) Pill(q.short, if (q.id == selected) C.quad(q.id) else C.quad(q.id).copy(alpha = 0.2f)) { onPick(q.id) }
    }
}

@Composable
fun DueChips(selected: String?, onPick: (String?) -> Unit) {
    val today = LocalDate.now()
    val ctx = LocalContext.current
    val quick = listOf("Today" to 0L, "Tomorrow" to 1L, "+1 week" to 7L)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for ((label, d) in quick) {
            val key = dateKey(today.plusDays(d))
            Pill(label, if (selected == key) C.accent else C.card) { onPick(if (selected == key) null else key) }
        }
        // any date: the system date picker, opening on the current due date (or today)
        val custom = selected != null && selected !in quick.map { dateKey(today.plusDays(it.second)) }
        val shown = selected?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        Pill(if (custom && shown != null) shown.format(DateTimeFormatter.ofPattern("EEE d MMM", java.util.Locale.ENGLISH)) else "Pick…", if (custom) C.accent else C.card) {
            val start = shown ?: today
            android.app.DatePickerDialog(ctx, { _, y, m, d -> onPick(dateKey(LocalDate.of(y, m + 1, d))) }, start.year, start.monthValue - 1, start.dayOfMonth).show()
        }
        if (selected != null) Pill("Clear", C.card) { onPick(null) }
    }
}

/** Bottom sheet with everything you can do to one quest. */
@Composable
fun QuestSheet(app: QuestboardApp, id: String, v: Int, now: Long, onClose: () -> Unit) {
    val s = app.store
    val q = remember(v) { s.getQuest(id) }
    if (q == null) { LaunchedEffect(id) { onClose() }; return }
    val ctx = LocalContext.current
    var title by remember(id) { mutableStateOf(q.str("title")) }
    var notes by remember(id) { mutableStateOf(q.str("notes")) }
    val saveText = {
        if (title.trim().isNotEmpty() && title != q.str("title")) s.updateQuest(id, mapOf("title" to title.trim()))
        if (notes != q.str("notes")) s.updateQuest(id, mapOf("notes" to notes))
    }
    ModalBottomSheet(onDismissRequest = { saveText(); onClose() }, containerColor = C.surface) {
        // Scrolls: without it a long step list ran out of height and the last step was drawn
        // on top of the XP / time / Notion row below it.
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)
            .navigationBarsPadding().imePadding().padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // the title itself is the text field (no box); tap it to rename
            Row(verticalAlignment = Alignment.Top) {
                Box(Modifier.padding(top = 2.dp)) { Check(q.optBoolean("done")) { s.setDone(id, !q.optBoolean("done")) } }
                HSpace(12.dp)
                PlainField(title, { title = it }, "Quest title", Modifier.weight(1f), size = 20, bold = true, singleLine = false)
            }
            // the things you came here to do, right under the title
            if (!q.optBoolean("done")) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val link = q.str("link")
                if (isRpg(q)) {
                    if (link.isNotEmpty()) Pill("Open Physics RPG", C.accent.copy(alpha = 0.55f)) { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link))) }
                    Muted("Study time comes from the game, so there is no timer here (it would count twice).", size = 12)
                } else {
                    Pill("${app.settings.pomodoroMin}m focus", C.violet.copy(alpha = 0.45f)) { s.startPomodoro(id, app.settings.pomodoroMin) }
                    val running = s.isQuestRunning(id)
                    Pill(if (running) "Pause stopwatch" else "Stopwatch", if (running) C.green.copy(alpha = 0.4f) else C.card) { s.toggleQuestTimer(id) }
                    if (link.isNotEmpty()) Pill(if (q.str("source") == "notion") "Open in Notion" else "Open link", C.card) {
                        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
                    }
                }
            }
            val reviews = rpgReviews(q)
            if (reviews > 0) Chip("$reviews review${if (reviews == 1) "" else "s"} due in the game: do those first", C.orange)
            s.extProgress(q)?.let { p -> Muted(p.text, size = 13) }
            // where it goes and when: a small heading over each row of choices
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { Label("Quadrant"); QuadrantChips(q.str("quadrant")) { s.updateQuest(id, mapOf("quadrant" to it)) } }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { Label("Goal"); GoalChips(app, q) }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Label("Due")
                DueChips(q.optJSONObject("due")?.str("date")?.ifEmpty { null }) { d -> s.updateQuest(id, mapOf("due" to d?.let { jobj("date" to it) })) }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Label("Schedule")
                ScheduleChips(id, q.optJSONObject("scheduled")) { s.updateQuest(id, mapOf("scheduled" to it)) }
            }
            StepsEditor(app, q, now)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Label("Notes")
                PlainField(notes, { notes = it }, "Add notes…", Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(C.card)
                    .padding(horizontal = 12.dp, vertical = 10.dp), size = 14, singleLine = false)
            }
            // footer: what it is worth, delete, done
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                QbIcon("sparkle", C.gold, 14.dp); HSpace(4.dp); Muted("${questXp(q)} XP", size = 13)
                val spent = fmtSpent(s.questTimeMs(q, now))
                if (spent.isNotEmpty()) { HSpace(12.dp); QbIcon("stopwatch", C.muted, 14.dp); HSpace(4.dp); Muted(spent, size = 13) }
                Spacer(Modifier.weight(1f))
                // one tap; "Undo" shows for a few seconds (and Recently deleted keeps it 30 days)
                TextButton(onClick = {
                    saveText(); s.deleteQuest(id); onClose()
                    showUndo("Deleted “${q.str("title")}”") { s.restoreQuest(id) }
                }) { Text("Delete", color = C.red) }
                TextButton(onClick = { saveText(); onClose() }) { Text("Done") }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

/** Long-term goal this quest counts toward. */
@Composable
fun GoalChips(app: QuestboardApp, q: org.json.JSONObject) {
    val id = q.str("id")
    val current = q.str("goalId")
    val goals = app.store.goals().filter { !it.optBoolean("done") || it.str("id") == current }
    if (goals.isEmpty()) { Muted("Create long-term goals on the Progress tab, then link quests here.", size = 12); return }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (g in goals) {
            val gid = g.str("id")
            Pill(g.str("title"), if (gid == current) C.green.copy(alpha = 0.45f) else C.card) {
                app.store.updateQuest(id, mapOf("goalId" to if (gid == current) null else gid))
            }
        }
    }
}

/** Steps of a group: tick each (10 XP); all done = quest XP + 50 % bonus. Each step has its own Pomodoro and goal link. */
@Composable
fun StepsEditor(app: QuestboardApp, q: org.json.JSONObject, now: Long) {
    val s = app.store
    val id = q.str("id")
    val steps = s.steps(q)
    var newStep by remember(id) { mutableStateOf("") }
    var goalMenuFor by remember(id) { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label("Steps")
            if (steps.isNotEmpty()) { HSpace(8.dp); Muted("${steps.count { it.optBoolean("done") }}/${steps.size} · +${com.questboard.app.data.groupBonus(q)} XP when all are done", size = 12) }
        }
        for (st in steps) Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            val sid = st.str("id")
            val done = st.optBoolean("done")
            val running = s.isStepRunning(id, sid)
            val goal = s.getGoal(st.str("goalId"))
            Check(done, 22.dp) { s.toggleStep(id, sid) }
            HSpace(10.dp)
            Column(Modifier.weight(1f)) {
                Text(st.str("title"), fontSize = 14.sp, color = if (done) C.muted else C.text)
                val spent = fmtSpent(s.stepTimeMs(id, sid, now))
                val meta = listOfNotNull(goal?.let { "★ " + it.str("title") }, spent.ifEmpty { null }).joinToString(" · ")
                if (meta.isNotEmpty()) Muted(meta, size = 11)
            }
            if ((!done || running) && !isRpg(q)) IconBtn(if (running) "pause" else "target",
                { s.toggleStepPomodoro(id, sid, app.settings.pomodoroMin) }, if (running) C.green else C.violet, 16.dp)
            // goal link and remove live in one small menu instead of two icons on every row
            Box {
                Box(Modifier.size(36.dp).clip(CircleShape).clickable { goalMenuFor = sid }, contentAlignment = Alignment.Center) {
                    Text("⋯", color = C.muted, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                DropdownMenu(expanded = goalMenuFor == sid, onDismissRequest = { goalMenuFor = null }) {
                    for (g in s.goals().filter { !it.optBoolean("done") })
                        DropdownMenuItem(text = { Text((if (g.str("id") == st.str("goalId")) "★ " else "☆ ") + g.str("title")) },
                            onClick = { s.setStepGoal(id, sid, if (g.str("id") == st.str("goalId")) null else g.str("id")); goalMenuFor = null })
                    DropdownMenuItem(text = { Text("Remove step", color = C.red) }, onClick = { s.deleteStep(id, sid); goalMenuFor = null })
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) { QbIcon("plus", C.muted, 16.dp) }
            HSpace(10.dp)
            PlainField(newStep, { newStep = it }, "Add a step", Modifier.weight(1f), size = 14,
                onDone = { if (newStep.isNotBlank()) { s.addStep(id, newStep); newStep = "" } })
        }
    }
}

fun parseHm(text: String): Int? {
    val m = Regex("^(\\d{1,2})(?::?(\\d{2}))?$").find(text.trim()) ?: return null
    val h = m.groupValues[1].toInt()
    val min = m.groupValues[2].ifEmpty { "0" }.toInt()
    return if (h in 0..23 && min in 0..59) h * 60 + min else null
}

/** Quests deleted in the last 30 days, newest first; Restore puts them back where they were (quadrant, goal, steps, time). */
@Composable
fun RecentlyDeletedDialog(app: QuestboardApp, v: Int, onClose: () -> Unit) {
    val list = remember(v) { app.store.deletedQuests() }
    val now = System.currentTimeMillis()
    AlertDialog(onDismissRequest = onClose, containerColor = C.surface,
        title = { Text("Recently deleted") },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (list.isEmpty()) Muted("Nothing deleted in the last 30 days.", size = 13)
                for (q in list) Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(q.str("title"), fontSize = 14.sp, maxLines = 2)
                        val days = ((now - q.optLong("deletedAt", q.optLong("updatedAt"))) / 86_400_000L).toInt()
                        Muted((if (days == 0) "today" else if (days == 1) "yesterday" else "$days days ago") + if (q.optBoolean("done")) " · was done" else "", size = 11)
                    }
                    Pill("Restore", C.accent.copy(alpha = 0.5f)) { app.store.restoreQuest(q.str("id")) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } })
}

/**
 * Put a quest into the calendar: when (now, +15 / +30 min, +1 h, or "Pick day & time…" = the date picker and then the
 * time picker, for any day ahead), then how long (15 min to 2 h, or typed minutes). Shows where it is
 * scheduled now, with Clear. Used in the quest sheet and in the New quest dialog (key = quest id or "new").
 */
@Composable
fun ScheduleChips(key: String, current: org.json.JSONObject?, onSet: (org.json.JSONObject?) -> Unit) {
    val ctx = LocalContext.current
    var start by remember(key) { mutableStateOf<LocalDateTime?>(null) }  // picked start, waiting for the length
    var mins by remember(key) { mutableStateOf("") }
    fun plan(at: LocalDateTime, minutes: Int) {
        onSet(jobj("date" to dateKey(at.toLocalDate()), "start" to at.hour * 60 + at.minute, "duration" to minutes))
        start = null; mins = ""
    }
    fun inMin(m: Long): LocalDateTime {  // from now, rounded up to the next 5 minutes
        val t = LocalDateTime.now().plusMinutes(m).withSecond(0).withNano(0)
        return t.plusMinutes(((5 - t.minute % 5) % 5).toLong())
    }
    fun dayText(d: LocalDate) = when (d) {
        LocalDate.now() -> "today"
        LocalDate.now().plusDays(1) -> "tomorrow"
        else -> d.format(DateTimeFormatter.ofPattern("EEE d MMM", java.util.Locale.ENGLISH))
    }
    /** The system date picker (from today on), then the time picker: any day and time ahead. */
    fun pickDateTime() {
        val cur = current?.let { c -> runCatching { LocalDate.parse(c.str("date")).atStartOfDay().plusMinutes(c.optInt("start").toLong()) }.getOrNull() }
        val init = start ?: cur ?: inMin(30)
        android.app.DatePickerDialog(ctx, { _, y, m, d ->
            android.app.TimePickerDialog(ctx, { _, h, min -> start = LocalDateTime.of(y, m + 1, d, h, min) },
                init.hour, init.minute, android.text.format.DateFormat.is24HourFormat(ctx)).show()
        }, init.year, init.monthValue - 1, init.dayOfMonth).apply { datePicker.minDate = System.currentTimeMillis() - 1000 }.show()
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (current != null) Row(verticalAlignment = Alignment.CenterVertically) {
            val d = runCatching { LocalDate.parse(current.str("date")) }.getOrNull()
            val st = current.optInt("start"); val du = current.optInt("duration", 60)
            Muted("In the calendar: " + (d?.let { dayText(it) } ?: current.str("date")) + " ${fmtMin(st)}–${fmtMin((st + du) % 1440)}", Modifier.weight(1f), 12)
            Pill("Clear", C.card) { onSet(null) }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for ((label, m) in listOf("Now" to 0L, "+15 min" to 15L, "+30 min" to 30L, "+1 h" to 60L)) {
                val at = if (m == 0L) LocalDateTime.now().withSecond(0).withNano(0) else inMin(m)
                Pill(label, if (start == at) C.accent else C.card) { start = at }
            }
            Pill("Pick…", C.accent.copy(alpha = 0.45f)) { pickDateTime() }
        }
        start?.let { at ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(C.accent.copy(alpha = 0.12f)).padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("From ${dayText(at.toLocalDate())}, ${fmtMin(at.hour * 60 + at.minute)} — for how long?", fontSize = 13.sp, color = C.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (m in listOf(15, 25, 30, 45, 60, 90, 120)) Pill(if (m < 60) "$m min" else if (m % 60 == 0) "${m / 60} h" else "${m / 60} h ${m % 60}", C.card) { plan(at, m) }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(mins, { mins = it.filter(Char::isDigit) }, singleLine = true, placeholder = { Text("min") },
                        modifier = Modifier.size(90.dp, 56.dp), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { mins.toIntOrNull()?.takeIf { it in 1..720 }?.let { plan(at, it) } }))
                    Pill("Set", C.accent.copy(alpha = 0.5f)) { mins.toIntOrNull()?.takeIf { it in 1..720 }?.let { plan(at, it) } }
                    Pill("Cancel", C.card) { start = null }
                }
            }
        }
    }
}
