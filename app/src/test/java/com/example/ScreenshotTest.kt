package com.example

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.onRoot
import com.example.domain.AcademyActions
import com.example.domain.AcademySimulationEngine
import com.example.domain.StarterAcademy
import com.example.domain.model.GameState
import com.example.ui.screens.AcademicsScreen
import com.example.ui.screens.BriefingDialog
import com.example.ui.screens.CommandScreen
import com.example.ui.screens.CorpsScreen
import com.example.ui.theme.AegisAcademyTheme
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import org.junit.Rule
import com.example.ui.components.drawEmblem
import androidx.compose.foundation.layout.size
import com.example.domain.model.Award as A
import com.example.domain.model.Building as B
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Renders each screen to PNG under build/screens so the art and layout can be checked by eye. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h1400dp-xxhdpi")
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
class ScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun shoot(name: String, dark: Boolean = false, content: @Composable () -> Unit) {
        rule.setContent { AegisAcademyTheme(darkTheme = dark) { Surface { content() } } }
        rule.waitForIdle()
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bmp))
        val dir = File("build/screens").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun midgame(): GameState {
        var s = newAcademy(42)
        repeat(30) {
            if (s.academy.pendingDilemmaId != null) s = (AcademyActions.resolveDilemma(s, 0) as? AcademyActions.Outcome.Ok)?.state ?: s
            s = stepWeek(s).state
        }
        return s
    }

    @Test fun command() {
        val s = midgame()
        shoot("command") { CommandScreen(s, emptyList(), PaddingValues(), {}, {}, {}, {}, {}, {}) }
    }
    @Test fun commandDark() {
        val s = midgame()
        shoot("command_dark", dark = true) { CommandScreen(s, emptyList(), PaddingValues(), {}, {}, {}, {}, {}, {}) }
    }
    @Test fun academics() { shoot("academics") { AcademicsScreen(newAcademy(42), PaddingValues(), { _, _ -> }, { _, _, _ -> }, {}, {}) } }
    @Test fun corps() { shoot("corps") { CorpsScreen(newAcademy(42), PaddingValues(), { _, _ -> }, { _, _ -> }, {}) } }
    @Test fun portraits() {
        val s = newAcademy(42)
        shoot("portraits") {
            androidx.compose.foundation.layout.FlowRow {
                listOf(0, 1, 2, 3, 20, 21, 36, 37, 50, 51, 60, 62).map { s.cadets[it] }.forEach { com.example.ui.components.CadetPortrait(it, com.example.ui.components.CadetLook.of(s, it), androidx.compose.ui.unit.Dp(130f)) }
            }
        }
    }
    @Test fun awards() {
        var s = newAcademy(42)
        repeat(26) {
            if (s.academy.pendingDilemmaId != null) s = (com.example.domain.AcademyActions.resolveDilemma(s, 0) as? com.example.domain.AcademyActions.Outcome.Ok)?.state ?: s
            s = stepWeek(s).state
        }
        val c = s.cadets.first { it.awards.isNotEmpty() }
        s = s.copy(academy = s.academy.copy(reviews = listOf(com.example.domain.model.AwardReview(c.id, c.awards.keys.first(), "11 demerits this term"))))
        s = s.copy(academy = s.academy.copy(semester = com.example.domain.model.Semester.SPRING, week = 12))
        shoot("awards") { com.example.ui.screens.AwardsScreen(s, PaddingValues(), { _, _ -> }, { _, _ -> }) }
    }
    private fun campusAt(tiers: (com.example.domain.model.Building) -> Int, sem: com.example.domain.model.Semester, projects: List<com.example.domain.model.Project> = emptyList()): com.example.domain.model.GameState {
        val s = newAcademy(42)
        return s.copy(academy = s.academy.copy(semester = sem, campus = com.example.domain.model.Building.entries.associateWith(tiers), projects = projects))
    }
    @Test fun campusStart() { shoot("campus_start") { com.example.ui.screens.CampusMap(newAcademy(42)) {} } }
    @Test fun campusMid() {
        val s = campusAt({ b -> when (b) { B.SUPERINTENDENTS_HALL, B.ACADEMIC_HALL, B.PARADE_PLAIN -> 3; B.TACTICS_CENTER, B.GYMNASIUM -> 1; B.INFIRMARY, B.HERITAGE_HALL -> 0; else -> 2 } },
            com.example.domain.model.Semester.SPRING, listOf(com.example.domain.model.Project(B.INFIRMARY, 1, 1), com.example.domain.model.Project(B.MESS_HALL, 3, 4)))
        shoot("campus_mid") { com.example.ui.screens.CampusMap(s) {} }
    }
    @Test fun campusT1() { shoot("campus_t1") { com.example.ui.screens.CampusMap(campusAt({ 1 }, com.example.domain.model.Semester.SPRING)) {} } }
    @Test fun campusT2() { shoot("campus_t2") { com.example.ui.screens.CampusMap(campusAt({ 2 }, com.example.domain.model.Semester.FALL)) {} } }
    @Test fun campusT3() { shoot("campus_t3") { com.example.ui.screens.CampusMap(campusAt({ 3 }, com.example.domain.model.Semester.SPRING)) {} } }
    @Test fun campusFull() { shoot("campus_full") { com.example.ui.screens.CampusMap(campusAt({ 4 }, com.example.domain.model.Semester.FALL)) {} } }
    @Test fun studio() { shoot("studio") { com.example.ui.screens.UniformStudioScreen(newAcademy(42), PaddingValues()) {} } }
    @Test fun studioField() {
        // Field preview: flip the default mode by rendering figures directly
        val s = newAcademy(42)
        shoot("figures_field") {
            androidx.compose.foundation.layout.FlowRow {
                com.example.domain.model.CadetRank.entries.forEach { r ->
                    val c = s.cadets[r.ordinal * 9]
                    com.example.ui.components.CadetFigure(c, com.example.ui.components.CadetLook(s.uniform, r, com.example.domain.model.UniformMode.FIELD), androidx.compose.ui.unit.Dp(200f))
                }
            }
        }
    }
    @Test fun figuresParade() {
        val s = newAcademy(42)
        shoot("figures_parade") {
            androidx.compose.foundation.layout.FlowRow {
                com.example.domain.model.CadetRank.entries.forEach { r ->
                    val c = s.cadets[r.ordinal * 9 + 4]
                    com.example.ui.components.CadetFigure(c, com.example.ui.components.CadetLook(s.uniform, r), androidx.compose.ui.unit.Dp(200f))
                }
            }
        }
    }
    @Test fun variants() {
        val s = newAcademy(42)
        val m = com.example.domain.model.UniformConfig()
        val looks = listOf(
            m.everyone { it.copy(headgear = com.example.domain.model.Headgear.KEPI, coat = com.example.domain.model.CoatColor.GRANITE, trim = com.example.domain.model.TrimColor.CRIMSON, trousers = com.example.domain.model.Trousers.GRAY_CRIMSON_STRIPE) },
            m.everyone { it.copy(headgear = com.example.domain.model.Headgear.HERITAGE_SHAKO, coat = com.example.domain.model.CoatColor.HERITAGE_GRAY, buttons = com.example.domain.model.ButtonStyle.FOUNDERS, trousers = com.example.domain.model.Trousers.WHITE) },
            m.everyone { it.copy(buttons = com.example.domain.model.ButtonStyle.AEGIS_CREST, belts = com.example.domain.model.Belts.BLACK_LEATHER, headgear = com.example.domain.model.Headgear.SHAKO) },
        )
        shoot("variants") {
            androidx.compose.foundation.layout.FlowRow {
                looks.forEachIndexed { i, u -> com.example.ui.components.CadetFigure(s.cadets[i * 7], com.example.ui.components.CadetLook(u, com.example.domain.model.CadetRank.CAPTAIN), androidx.compose.ui.unit.Dp(200f)) }
                listOf(com.example.domain.model.FieldCover.BOONIE to com.example.domain.model.FieldPattern.WOODLAND, com.example.domain.model.FieldCover.HELMET to com.example.domain.model.FieldPattern.ARID).forEachIndexed { i, (c, p) ->
                    com.example.ui.components.CadetFigure(s.cadets[30 + i], com.example.ui.components.CadetLook(m.copy(fieldCover = c, fieldPattern = p), com.example.domain.model.CadetRank.SERGEANT, com.example.domain.model.UniformMode.FIELD), androidx.compose.ui.unit.Dp(200f))
                }
            }
        }
    }
    @Test fun decorated() {
        val s = newAcademy(42)

        val sets = listOf(
            mapOf(A.DEANS_LIST to 1, A.MARKSMANSHIP to 1),
            mapOf(A.HONOR_CODE to 1, A.DEANS_LIST to 2, A.LEADERSHIP to 1, A.HONOR_COMPANY to 1, A.MARKSMANSHIP to 2, A.PHYSICAL_EXCELLENCE to 1),
            A.entries.associateWith { if (it == A.MARKSMANSHIP) 3 else if (it.repeatable) 3 else 1 }
        )
        shoot("decorated") {
            androidx.compose.foundation.layout.FlowRow {
                sets.forEachIndexed { i, aw ->
                    val c = s.cadets[50 + i].copy(awards = aw)
                    com.example.ui.components.CadetFigure(c, com.example.ui.components.CadetLook(s.uniform, com.example.domain.model.CadetRank.entries[3 + i]), androidx.compose.ui.unit.Dp(200f))
                }
                val c = s.cadets[53].copy(awards = sets[2])
                com.example.ui.components.CadetFigure(c, com.example.ui.components.CadetLook(s.uniform, com.example.domain.model.CadetRank.SERGEANT, com.example.domain.model.UniformMode.FIELD), androidx.compose.ui.unit.Dp(200f))
            }
        }
    }
    @Test fun specialties() {
        val s = newAcademy(42)
        val SP = com.example.domain.model.Specialty.entries
        shoot("specialties") {
            androidx.compose.foundation.layout.FlowRow {
                SP.forEachIndexed { i, sp -> com.example.ui.components.CadetFigure(s.cadets[40 + i], com.example.ui.components.CadetLook(s.uniform, com.example.domain.model.CadetRank.SERGEANT, specialty = sp), androidx.compose.ui.unit.Dp(150f)) }
                SP.forEachIndexed { i, sp -> com.example.ui.components.CadetFigure(s.cadets[40 + i], com.example.ui.components.CadetLook(s.uniform.everyone { it.copy(specialtyMark = com.example.domain.model.SpecialtyMark.COLORED_COLLAR) }, com.example.domain.model.CadetRank.SERGEANT, specialty = sp), androidx.compose.ui.unit.Dp(150f)) }
                SP.forEachIndexed { i, sp -> com.example.ui.components.CadetFigure(s.cadets[40 + i], com.example.ui.components.CadetLook(s.uniform, com.example.domain.model.CadetRank.SERGEANT, com.example.domain.model.UniformMode.FIELD, specialty = sp), androidx.compose.ui.unit.Dp(150f)) }
            }
        }
    }
    @Test fun wavering() {
        val s0 = newAcademy(42)
        val ids = s0.cadets.filter { it.classYear == com.example.domain.model.ClassYear.PLEBE }.take(2).map { it.id }
        val s = s0.copy(cadets = s0.cadets.map {
            when (it.id) {
                ids[0] -> it.copy(wavering = com.example.domain.model.WaverReason.HOMESICK, waverWeeks = 1, morale = 48.0)
                ids[1] -> it.copy(wavering = com.example.domain.model.WaverReason.SPECIALTY, deniedSpecialty = com.example.domain.model.Specialty.RECON, morale = 55.0)
                else -> it
            }
        })
        shoot("wavering") { CorpsScreen(s, PaddingValues(), { _, _ -> }, { _, _ -> }, {}) }
    }
    @Test fun companyPhoto() {
        var s = newAcademy(42)
        repeat(26) { s = stepWeek(s.copy(academy = s.academy.copy(pendingDilemmaId = null))).state }
        shoot("company_photo") { com.example.ui.components.CompanyPhoto(s, com.example.domain.model.Company.BRAVO) }
    }
    @Test fun ranks() {
        val s = newAcademy(42)
        shoot("ranks") {
            androidx.compose.foundation.layout.FlowRow {
                com.example.domain.model.CadetRank.entries.forEach { r -> com.example.ui.components.CadetFigure(s.cadets[r.ordinal * 7], com.example.ui.components.CadetLook(s.uniform, r), androidx.compose.ui.unit.Dp(130f)) }
                com.example.domain.model.CadetRank.entries.forEach { r -> com.example.ui.components.CadetFigure(s.cadets[r.ordinal * 7], com.example.ui.components.CadetLook(s.uniform, r, com.example.domain.model.UniformMode.FIELD), androidx.compose.ui.unit.Dp(130f)) }
            }
        }
    }
    @Test fun commanderMarks() {
        val s = newAcademy(42)
        shoot("commander") {
            androidx.compose.foundation.layout.Row {
                com.example.domain.model.CommanderMark.entries.forEach { m ->
                    // Decorated, so the aiguillette can be checked against the ribbon rack
                    val decorated = s.cadets[3].copy(awards = com.example.domain.model.Award.entries.associateWith { 1 })
                    com.example.ui.components.CadetFigure(decorated, com.example.ui.components.CadetLook(s.uniform.copy(commanderMark = m), com.example.domain.model.CadetRank.FIRST_CAPTAIN, corpsStaff = true, commander = true), androidx.compose.ui.unit.Dp(220f))
                }
            }
        }
    }
    @Test fun leadershipDesk() {
        val s0 = newAcademy(42)
        val r = listOf(
            com.example.domain.model.BilletReview(s0.academy.billets.getValue(com.example.domain.model.Billet.B_1SG), com.example.domain.model.Billet.B_1SG, com.example.domain.model.BilletLapse.CONDUCT, "7 demerits this term", com.example.domain.model.BilletVerdict.WARN),
            com.example.domain.model.BilletReview(s0.academy.billets.getValue(com.example.domain.model.Billet.D_XO), com.example.domain.model.Billet.D_XO, com.example.domain.model.BilletLapse.ACADEMIC, "placed on academic probation", com.example.domain.model.BilletVerdict.RELIEVE)
        )
        val s = s0.copy(academy = s0.academy.copy(billetReviews = r))
        shoot("leadership") { CorpsScreen(s, PaddingValues(), { _, _ -> }, { _, _ -> }, {}) }
    }
    @Test fun officerInsignia() {
        val s = newAcademy(42)
        val ranks = listOf(com.example.domain.model.CadetRank.LIEUTENANT, com.example.domain.model.CadetRank.FIRST_LIEUTENANT, com.example.domain.model.CadetRank.CAPTAIN, com.example.domain.model.CadetRank.MAJOR, com.example.domain.model.CadetRank.FIRST_CAPTAIN)
        shoot("officer_insignia") {
            androidx.compose.foundation.layout.Column {
                com.example.domain.model.OfficerInsignia.entries.forEach { style ->
                    androidx.compose.material3.Text(style.title)
                    androidx.compose.foundation.layout.Row {
                        ranks.forEach { r ->
                            androidx.compose.foundation.layout.Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                                com.example.ui.components.CadetFigure(s.cadets[2], com.example.ui.components.CadetLook(s.uniform, r, company = com.example.domain.model.Company.BRAVO,
                                    corpsStaff = r.ordinal >= com.example.domain.model.CadetRank.MAJOR.ordinal, commander = false, officerInsignia = style), androidx.compose.ui.unit.Dp(112f))
                                androidx.compose.material3.Text(r.short)
                            }
                        }
                    }
                }
            }
        }
    }
    @Test fun officerHashmarks() {
        val s = newAcademy(42)
        val firstie = s.cadets.first { it.classYear == com.example.domain.model.ClassYear.FIRSTIE }
        shoot("officer_hashmarks") {
            androidx.compose.foundation.layout.Column {
                listOf(true to "Hashmarks moved up the forearm", false to "No hashmarks on officers").forEach { (marks, label) ->
                    androidx.compose.material3.Text(label)
                    androidx.compose.foundation.layout.Row {
                        listOf(com.example.domain.model.CadetRank.LIEUTENANT, com.example.domain.model.CadetRank.CAPTAIN, com.example.domain.model.CadetRank.FIRST_CAPTAIN).forEach { r ->
                            com.example.ui.components.CadetFigure(firstie, com.example.ui.components.CadetLook(s.uniform, r, company = com.example.domain.model.Company.BRAVO,
                                corpsStaff = r == com.example.domain.model.CadetRank.FIRST_CAPTAIN, officerInsignia = com.example.domain.model.OfficerInsignia.CUFF_BRAID, officerHashmarks = marks), androidx.compose.ui.unit.Dp(190f))
                        }
                    }
                }
            }
        }
    }
    private fun midYear(): GameState {
        var s = newAcademy(42)
        while (!s.academy.squadLeadersPending) s = stepWeek(s.copy(academy = s.academy.copy(pendingDilemmaId = null))).state
        return (com.example.domain.AcademyActions.confirmAppointments(s, com.example.domain.ChainOfCommand.recommend(s)) as com.example.domain.AcademyActions.Outcome.Ok).state
    }
    @Test fun ceremonyCommand() { val s = newAcademy(42); shoot("ceremony_command") { com.example.ui.components.CeremonyScene(s, s.academy.pendingCeremony!!) } }
    @Test fun ceremonySquads() { val s = midYear(); shoot("ceremony_squads") { com.example.ui.components.CeremonyScene(s, s.academy.pendingCeremony!!) } }
    @Test fun ceremonyAwards() {
        var s = midYear().let { it.copy(academy = it.academy.copy(semester = com.example.domain.model.Semester.SPRING, week = 12)) }
        listOf(com.example.domain.model.Award.CADET_OF_THE_YEAR, com.example.domain.model.Award.SUPERINTENDENTS_LAUREL, com.example.domain.model.Award.COMMANDANTS_COMMENDATION).forEach { a ->
            com.example.domain.AwardRules.candidates(s, a).firstOrNull()?.let { c -> s = (com.example.domain.AcademyActions.confer(s, a, c.id) as com.example.domain.AcademyActions.Outcome.Ok).state }
        }
        s = (com.example.domain.AcademyActions.adjournBoard(s) as com.example.domain.AcademyActions.Outcome.Ok).state
        val g = s
        shoot("ceremony_awards") { com.example.ui.components.CeremonyScene(g, g.academy.pendingCeremony!!) }
    }
    @Test fun staffFigures() {
        val s = newAcademy(42)
        val picks = listOf(com.example.domain.model.StaffRole.DEAN, com.example.domain.model.StaffRole.COMMANDANT, com.example.domain.model.StaffRole.HEAD_FIELD,
            com.example.domain.model.StaffRole.TAC_ALPHA, com.example.domain.model.StaffRole.TAC_BRAVO, com.example.domain.model.StaffRole.HEAD_STRATEGY)
        shoot("staff") {
            androidx.compose.foundation.layout.Column {
                androidx.compose.foundation.layout.FlowRow {
                    picks.forEach { r -> s.academy.staff.firstOrNull { it.role == r }?.let { m -> com.example.ui.components.StaffFigure(m, androidx.compose.ui.unit.Dp(200f)) } }
                }
                androidx.compose.foundation.layout.Row {
                    s.academy.staff.take(5).forEach { m -> com.example.ui.components.StaffPortrait(m, androidx.compose.ui.unit.Dp(70f)) }
                }
            }
        }
    }
    @Test fun faculty() { shoot("faculty") { com.example.ui.screens.FacultyScreen(newAcademy(42), PaddingValues(), {}, {}, {}) } }
    @Test fun guidons() {
        val s = newAcademy(42).let { it.copy(academy = it.academy.copy(streamers = mapOf(com.example.domain.model.Company.ALPHA to listOf(1, 2, 3), com.example.domain.model.Company.CHARLIE to listOf(4)))) }
        shoot("guidons") {
            androidx.compose.foundation.layout.Row {
                com.example.domain.model.Company.entries.forEach { com.example.ui.components.Guidon(it, s.academy.streamers[it]?.size ?: 0, androidx.compose.ui.unit.Dp(100f)) }
            }
        }
    }
    @Test fun emblems() {
        shoot("emblems") {
            androidx.compose.foundation.Canvas(androidx.compose.ui.Modifier.size(androidx.compose.ui.unit.Dp(400f), androidx.compose.ui.unit.Dp(200f))) {
                drawRect(androidx.compose.ui.graphics.Color(0xFF2F5D9E))
                com.example.domain.model.CompanyEmblem.entries.forEachIndexed { i, e ->
                    drawEmblem(androidx.compose.ui.geometry.Offset(size.width * (0.125f + i * 0.25f), size.height / 2), size.width * 0.1f, e, androidx.compose.ui.graphics.Color(0xFFF2E3BC))
                }
            }
        }
    }
    @Test fun briefing() {
        var s = newAcademy(42)
        var r = stepWeek(s)
        repeat(23) {
            s = r.state
            if (s.academy.pendingDilemmaId != null) s = (AcademyActions.resolveDilemma(s, 0) as? AcademyActions.Outcome.Ok)?.state ?: s
            r = stepWeek(s)
        }
        shoot("briefing") { BriefingDialog(r.report) {} }
    }
}
