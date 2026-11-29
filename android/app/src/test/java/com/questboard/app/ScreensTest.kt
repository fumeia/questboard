package com.questboard.app

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasScrollAction
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.questboard.app.data.dateKey
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.ZoneId

/**
 * Screenshots of every screen with realistic data, for design reviews (Robolectric + Roborazzi, no phone needed).
 *   ./gradlew testDebugUnitTest --tests '*ScreensTest*'    → app/build/screens/NN-name.png
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xxhdpi", application = ScreensTest.TestApp::class)
class ScreensTest {
    /** The real app, with WorkManager's test version (the real one is started by a provider that Robolectric skips). */
    class TestApp : QuestboardApp() {
        override fun onCreate() {
            androidx.work.testing.WorkManagerTestInitHelper.initializeTestWorkManager(this,
                androidx.work.Configuration.Builder().setExecutor(androidx.work.testing.SynchronousExecutor()).build())
            super.onCreate()
        }
    }

    @get:Rule val compose = createEmptyComposeRule()

    private val dir = System.getProperty("screens.dir") ?: "build/screens"
    private fun shot(name: String) {
        // with a timer ticking in the header, the activity plus a dialog window may not report "idle" in Robolectric
        runCatching { compose.waitForIdle() }.onFailure { println("note: $name captured without idle (${it.javaClass.simpleName})") }
        captureScreenRoboImage("$dir/$name.png")
    }
    private fun tap(text: String) = compose.onNodeWithText(text).performClick()
    /** Scroll the list holding this text until it is visible (a lazy list does not hold rows it has not drawn yet: then the vertical one). */
    private fun scrollTo(text: String) {
        val holding = compose.onAllNodes(hasScrollAction() and androidx.compose.ui.test.hasAnyDescendant(hasText(text, substring = true)))
        val target = if (holding.fetchSemanticsNodes().isNotEmpty()) holding.onLast()
            else compose.onAllNodes(hasScrollAction() and androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(
                androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange)).onLast()
        target.performScrollToNode(hasText(text, substring = true))
    }
    private fun tapNav(label: String) = compose.onAllNodes(hasText(label) and hasClickAction(), useUnmergedTree = false).onFirst().performClick()

    private fun seed(app: QuestboardApp) {
        val now = System.currentTimeMillis()
        val day = { n: Long -> dateKey(LocalDate.now().plusDays(n)) }
        val at = { n: Long, h: Int -> LocalDate.now().plusDays(n).atTime(h, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() }
        val ch = JSONArray()
        fun rec(c: String, r: JSONObject) { r.put("updatedAt", now); ch.put(JSONObject().put("c", c).put("r", r)) }
        fun o(vararg p: Pair<String, Any?>) = JSONObject().apply { for ((k, v) in p) put(k, v ?: JSONObject.NULL) }
        // goals = the three exams
        rec("goals", o("id" to "g-qm", "title" to "5.5 in QM 1", "createdAt" to at(-30, 9), "targetDate" to day(47), "done" to false))
        rec("goals", o("id" to "g-ss", "title" to "5.0 in Festkörperphysik", "createdAt" to at(-30, 9), "targetDate" to day(53), "done" to false))
        rec("goals", o("id" to "g-as", "title" to "5.5 in Astro", "createdAt" to at(-30, 9), "targetDate" to day(60), "done" to false))
        // quests of every kind
        rec("quests", o("id" to "q1", "title" to "Analysis II · Übungsblatt 5 abgeben", "quadrant" to "q1", "done" to false, "createdAt" to at(-3, 9),
            "source" to "notion", "due" to o("date" to day(0)), "topic" to "Analysis II"))
        rec("quests", o("id" to "q2", "title" to "QM Übungsblatt 7: Störungstheorie Aufgaben 1–3", "quadrant" to "q1", "done" to false, "createdAt" to at(-2, 9),
            "due" to o("date" to day(1)), "goalId" to "g-qm"))
        rec("quests", o("id" to "q3", "title" to "Festkörper Skript Kapitel 4: Phononen", "quadrant" to "q2", "done" to false, "createdAt" to at(-5, 9),
            "goalId" to "g-ss", "steps" to JSONArray().put(o("id" to "s1", "title" to "4.1 lineare Kette", "done" to true))
                .put(o("id" to "s2", "title" to "4.2 zweiatomige Kette", "done" to false)).put(o("id" to "s3", "title" to "4.3 Debye-Modell", "done" to false))))
        rec("quests", o("id" to "q4", "title" to "Astro Altklausur 2023 rechnen", "quadrant" to "q2", "done" to false, "createdAt" to at(-4, 9),
            "goalId" to "g-as", "due" to o("date" to day(5)), "scheduled" to o("date" to day(0), "start" to 14 * 60, "duration" to 90)))
        rec("quests", o("id" to "rpg.qm.respawn", "title" to "Physics RPG · Quantenmechanik: 3 respawns due", "quadrant" to "q2", "done" to false,
            "createdAt" to at(-1, 9), "source" to "physics-rpg", "kind" to "respawn", "respawns" to 3, "topic" to "Quantenmechanik", "link" to "https://rpg.example/"))
        rec("quests", o("id" to "rpg.qm", "title" to "Physics RPG · Quantenmechanik", "quadrant" to "q2", "done" to false, "createdAt" to at(-20, 9),
            "source" to "physics-rpg", "inMatrix" to false, "goalId" to "g-qm", "link" to "https://rpg.example/",
            "progress" to o("done" to 41, "total" to 180, "text" to "41/180 exercises · 3/22 rooms cleared · 6h 10m studied", "respawns" to 3)))
        rec("quests", o("id" to "q5", "title" to "Bibliotheksbuch zurückgeben", "quadrant" to "q3", "done" to false, "createdAt" to at(-6, 9), "due" to o("date" to day(2))))
        rec("quests", o("id" to "q6", "title" to "Mails beantworten", "quadrant" to "q3", "done" to false, "createdAt" to at(-1, 9)))
        rec("quests", o("id" to "q7", "title" to "Serie weiterschauen", "quadrant" to "q4", "done" to false, "createdAt" to at(-1, 9)))
        rec("quests", o("id" to "q8", "title" to "Laborbericht formatieren", "quadrant" to "q1", "done" to true, "doneAt" to at(0, 8), "createdAt" to at(-2, 9)))
        // habits with this week's check-ins
        rec("habits", o("id" to "h1", "title" to "Read 20 pages", "icon" to "book", "xp" to 10, "target" to 7, "createdAt" to at(-20, 9)))
        rec("habits", o("id" to "h2", "title" to "Sport", "icon" to "dumbbell", "xp" to 20, "target" to 3, "createdAt" to at(-20, 9)))
        for (n in -6L..0L) rec("checkins", o("id" to "h1.${day(n)}", "habitId" to "h1", "date" to day(n)))
        for (n in listOf(-5L, -3L)) rec("checkins", o("id" to "h2.${day(n)}", "habitId" to "h2", "date" to day(n)))
        // two weeks of focus sessions and XP
        var xp = 0
        for (n in -13L..0L) {
            val mins = listOf(95, 140, 60, 180, 210, 30, 120, 150, 75, 200, 160, 90, 185, 70)[(n + 13).toInt()]
            val q = listOf("q2", "q3", "q4", "rpg.qm")[(n + 13).toInt() % 4]
            val start = at(n, 9)
            rec("sessions", o("id" to "s$n", "questId" to q, "kind" to if (q == "rpg.qm") "rpg" else "pomodoro", "date" to day(n), "start" to start,
                "end" to start + mins * 60_000L, "durationMs" to mins * 60_000L, "exact" to true))
            rec("ledger", o("id" to "pomodoro.$n", "at" to start, "amount" to 10 * (mins / 25), "kind" to "pomodoro"))
            rec("ledger", o("id" to "rpg.qm.${day(n)}", "at" to start, "amount" to 220, "kind" to "rpg"))
            xp += 220
        }
        rec("ledger", o("id" to "quest.q8", "at" to at(0, 8), "amount" to 30, "kind" to "quest", "ref" to "q8"))
        rec("rewards", o("id" to "r1", "title" to "Kino", "cost" to 300, "icon" to "film", "repeatable" to true, "createdAt" to at(-10, 9)))
        app.store.applyRemote(ch, 1, emptyMap())
        app.store.startPomodoro("q3", 25)
    }

    @Test
    fun everyScreen() {
        val app = ApplicationProvider.getApplicationContext<QuestboardApp>()
        seed(app)
        ActivityScenario.launch(MainActivity::class.java).use {
            shot("01-matrix")
            compose.onNodeWithText("Festkörper Skript Kapitel 4: Phononen").performClick()
            shot("02-quest-sheet")
            scrollTo("Delete")
            shot("03-quest-sheet-bottom")
            androidx.test.espresso.Espresso.pressBack()
            tapNav("Habits"); shot("05-habits")
            tapNav("Calendar"); shot("06-calendar")
            tapNav("Timers"); shot("07-timers")
            tapNav("Shop"); shot("08-shop")
            tapNav("Progress"); shot("09-progress")
            scrollTo("Time per goal")
            shot("10-progress-stats")
            compose.onNodeWithContentDescription("level").performClick()
            shot("11-level")
            scrollTo("How you earn XP")
            shot("12-level-achievements")
            compose.onNodeWithContentDescription("bug").performClick()
            shot("13-settings")
            compose.onNodeWithText("Back", substring = true).performClick()  // Settings has no bottom bar
            tapNav("Matrix")
            compose.onAllNodes(androidx.compose.ui.test.hasContentDescription("plus")).onFirst().performClick()
            shot("14-add-quest")
            runCatching { compose.onNode(androidx.compose.ui.test.isToggleable()).performClick() }
            shot("15-add-quest-steps")
        }
    }
}
