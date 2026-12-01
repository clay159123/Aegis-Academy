package com.example

import com.example.domain.AcademyActions
import com.example.domain.AcademyActions.Outcome
import com.example.domain.AcademySimulationEngine
import com.example.domain.AttritionRules
import com.example.domain.StarterAcademy
import com.example.domain.model.ClassYear
import com.example.domain.model.GameState
import com.example.domain.model.Specialty
import com.example.domain.model.WaverReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AttritionRulesTest {
    private fun withWaverer(reason: WaverReason, morale: Double = 60.0): Pair<GameState, String> {
        val s = StarterAcademy.create(8)
        val c = s.cadets.first { it.classYear == ClassYear.PLEBE }
        val w = c.copy(wavering = reason, morale = morale, deniedSpecialty = if (reason == WaverReason.SPECIALTY) Specialty.RECON else null)
        return s.copy(cadets = s.cadets.map { if (it.id == c.id) w else it }) to c.id
    }

    @Test fun `talking uses a session, once a week, and either reaches him or not`() {
        val (s, id) = withWaverer(WaverReason.PRESSURE)
        val r = AcademyActions.talkWavering(s, id) as Outcome.Ok
        assertEquals(s.academy.mentorshipsLeft - 1, r.state.academy.mentorshipsLeft)
        assertTrue(AcademyActions.talkWavering(r.state, id) is Outcome.Refused)
    }

    @Test fun `an excused week keeps him but costs training`() {
        val (s, id) = withWaverer(WaverReason.HOMESICK)
        val before = s.cadet(id)!!
        val after = (AcademyActions.lightenLoad(s, id) as Outcome.Ok).state.cadet(id)!!
        assertNull(after.wavering)
        assertTrue(after.overall < before.overall)
        assertTrue(after.fatigue <= before.fatigue)
    }

    @Test fun `a denied cadet can be won back by granting his specialty`() {
        val (s, id) = withWaverer(WaverReason.SPECIALTY)
        assertTrue(AcademyActions.lightenLoad(s, id) is Outcome.Refused)
        val after = (AcademyActions.grantDenied(s, id) as Outcome.Ok).state.cadet(id)!!
        assertEquals(Specialty.RECON, after.specialty)
        assertNull(after.wavering)
    }

    @Test fun `left alone, waverers resign or steady within four weeks`() {
        val (s0, id) = withWaverer(WaverReason.PRESSURE, morale = 40.0)
        var s = s0.copy(academy = s0.academy.copy(pendingDilemmaId = null))
        repeat(AttritionRules.MAX_WAVER_WEEKS) { s = AcademySimulationEngine.resolveWeek(s.copy(academy = s.academy.copy(pendingDilemmaId = null))).state }
        val c = s.cadet(id)
        assertTrue(c == null || c.wavering == null || c.waverWeeks < AttritionRules.MAX_WAVER_WEEKS)
    }

    @Test fun `aegis command rewards a rigorous but well-led class and frowns on extremes`() {
        assertTrue(AttritionRules.retentionVerdict(0.60).first > 0)
        assertTrue(AttritionRules.retentionVerdict(0.35).first < 0)
        assertTrue(AttritionRules.retentionVerdict(0.95).first < 0)
    }

    @Test fun `entering class sizes are recorded and reported at graduation`() {
        var s = StarterAcademy.create(8)
        assertEquals(StarterAcademy.CADETS_PER_CLASS, s.academy.classSizes[1])
        var sawClassLine = false
        repeat(24) {
            val r = AcademySimulationEngine.resolveWeek(s.copy(academy = s.academy.copy(pendingDilemmaId = null)))
            if (r.report.lines.any { it.text.startsWith("The Class of Year 1:") }) sawClassLine = true
            s = r.state
        }
        assertTrue(sawClassLine)
        assertTrue((s.academy.classSizes[5] ?: 0) >= 20)
    }

    @Test fun `waverers and class sizes survive a save round trip`() {
        val (s, id) = withWaverer(WaverReason.SPECIALTY)
        val c = s.cadet(id)!!.copy(waverWeeks = 2)
        assertEquals(c, with(com.example.data.local.AcademyRepository) { c.toEntity().toModel() })
        val back = with(com.example.data.local.AcademyRepository) { s.toEntity().toModel() }
        assertEquals(s.academy.classSizes, back.classSizes)
    }
}
