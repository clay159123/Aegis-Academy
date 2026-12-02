package com.example

import com.example.domain.AcademyActions
import com.example.domain.AcademySimulationEngine
import com.example.domain.Dilemmas
import com.example.domain.StarterAcademy
import com.example.domain.model.AcademyState
import com.example.domain.model.Attribute
import com.example.domain.model.Billet
import com.example.domain.model.ClassYear
import com.example.domain.model.GameState
import com.example.domain.model.Pillar
import com.example.domain.model.Rigor
import com.example.domain.model.Semester
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SimulationEngineTest {

    private fun fresh(seed: Long = 42L) = newAcademy(seed)

    /** Advances, settling any dilemma with its first affordable free option. */
    private fun play(s0: GameState, weeks: Int): GameState {
        var s = s0
        repeat(weeks) {
            if (s.academy.pendingDilemmaId != null) {
                val d = Dilemmas.decode(s.academy.pendingDilemmaId, s)!!
                val idx = d.dilemma.choices.indexOfFirst { it.cost == 0 }
                s = (AcademyActions.resolveDilemma(s, idx) as AcademyActions.Outcome.Ok).state
            }
            s = stepWeek(s).state
        }
        return s
    }

    @Test fun `a new career is a full corps of 100 awaiting its first appointments`() {
        val raw = com.example.domain.StarterAcademy.create(42)
        assertEquals(com.example.domain.ChainOfCommand.MAX_CORPS, raw.cadets.size)
        assertTrue(raw.academy.appointmentsPending)
        assertTrue(raw.academy.billets.isEmpty())
        assertTrue(AcademyActions.advanceBlocker(raw) != null)
        val s = fresh()
        // The year's board fills everything but the squad leaders, who are chosen at mid-year
        assertEquals(com.example.domain.ChainOfCommand.yearBillets.size, s.academy.billets.size)
        assertTrue(s.academy.billets.keys.none { it.role == com.example.domain.model.BilletRole.SQUAD_LEADER })
        // Every squad has members to lead
        com.example.domain.model.Company.entries.forEach { co -> (1..2).forEach { sq -> assertTrue(s.cadets.count { it.company == co && it.squad == sq } >= 10) } }
        assertEquals(1, s.academy.turn)
    }

    @Test fun `same seed resolves to the same week`() {
        val a = stepWeek(fresh(7)).state
        val b = stepWeek(fresh(7)).state
        assertEquals(a, b)
    }

    @Test fun `week advances and treasury follows the ledger`() {
        val s = fresh()
        val ledger = AcademySimulationEngine.ledger(s)
        val next = stepWeek(s).state
        assertEquals(2, next.academy.week)
        assertEquals(s.academy.treasury + ledger.net, next.academy.treasury)
    }

    @Test fun `curriculum hours trained raise matching attributes`() {
        var s = fresh()
        // Only Physical Readiness, in the core and every track
        val tracks: List<com.example.domain.model.Specialty?> = listOf<com.example.domain.model.Specialty?>(null) + com.example.domain.model.Specialty.entries
        Pillar.entries.forEach { p -> s = AcademyActions.setCoreHours(s, p, 0); tracks.forEach { sp -> s = AcademyActions.setTrackHours(s, sp, p, 0) } }
        s = AcademyActions.setCoreHours(s, Pillar.PHYSICAL_READINESS, 6)
        tracks.forEach { sp -> s = AcademyActions.setTrackHours(s, sp, Pillar.PHYSICAL_READINESS, 6) }
        val before = s.cadets.associate { it.id to it }
        val after = stepWeek(s).state
        after.cadets.forEach { c ->
            val b = before[c.id] ?: return@forEach
            assertTrue(c.fitness > b.fitness)
            assertEquals(b.academics, c.academics, 1e-9)
        }
    }

    @Test fun `core and track hours are capped per subject and in total`() {
        var s = fresh()
        s = AcademyActions.setCoreHours(s, Pillar.TACTICAL_COMMAND, 99)
        assertEquals(3, s.curriculum.core[Pillar.TACTICAL_COMMAND]) // the core is already full
        s = AcademyActions.setCoreHours(s, Pillar.STRATEGY_ETHICS, 0)
        s = AcademyActions.setCoreHours(s, Pillar.TACTICAL_COMMAND, 99)
        assertEquals(com.example.domain.model.Curriculum.MAX_CORE_PILLAR, s.curriculum.core[Pillar.TACTICAL_COMMAND])
        Pillar.entries.forEach { s = AcademyActions.setCoreHours(s, it, 10) }
        assertTrue(s.curriculum.coreTotal <= com.example.domain.model.Curriculum.CORE_HOURS)
        Pillar.entries.forEach { s = AcademyActions.setTrackHours(s, com.example.domain.model.Specialty.MEDICAL, it, 10) }
        assertTrue(s.curriculum.trackTotal(com.example.domain.model.Specialty.MEDICAL) <= com.example.domain.model.Curriculum.TRACK_HOURS)
    }

    @Test fun `a cadet trains on the core plus his own track`() {
        val c = com.example.domain.model.Curriculum()
        assertEquals(25, c.totalFor(com.example.domain.model.Specialty.MEDICAL))
        assertEquals(25, c.totalFor(null))
        assertTrue(c.hours(com.example.domain.model.Specialty.MEDICAL, Pillar.STRATEGY_ETHICS) > c.hours(com.example.domain.model.Specialty.RECON, Pillar.STRATEGY_ETHICS))
        assertTrue(c.hours(com.example.domain.model.Specialty.RECON, Pillar.FIELD_DOCTRINE) > c.hours(com.example.domain.model.Specialty.MEDICAL, Pillar.FIELD_DOCTRINE))
        val s = fresh()
        val med = AcademySimulationEngine.trainingHours(s, com.example.domain.model.Specialty.MEDICAL)
        val rcn = AcademySimulationEngine.trainingHours(s, com.example.domain.model.Specialty.RECON)
        assertTrue(med.getValue(com.example.domain.model.Attribute.ACADEMICS) > rcn.getValue(com.example.domain.model.Attribute.ACADEMICS))
        assertTrue(rcn.getValue(com.example.domain.model.Attribute.FITNESS) > med.getValue(com.example.domain.model.Attribute.FITNESS))
        val reset = AcademyActions.resetTrack(AcademyActions.setTrackHours(s, null, Pillar.DRILL_HONOR, 0), null)
        assertEquals(com.example.domain.model.Curriculum.recommended(null), reset.curriculum.track(null))
    }

    @Test fun `demanding rigor tires the corps more than relaxed`() {
        val relaxed = play(AcademyActions.setRigor(fresh(), Rigor.RELAXED), 6)
        val demanding = play(AcademyActions.setRigor(fresh(), Rigor.DEMANDING), 6)
        assertTrue(demanding.corpsFatigue > relaxed.corpsFatigue + 10)
    }

    @Test fun `mentoring spends a session and cannot repeat on the same cadet`() {
        val s = fresh()
        val id = s.cadets.first().id
        val ok = AcademyActions.mentor(s, id, Attribute.TACTICS) as AcademyActions.Outcome.Ok
        assertEquals(AcademyState.OFFICE_HOURS_PER_WEEK - 1, ok.state.academy.officeHours)
        assertTrue(ok.state.cadet(id)!!.tactics > s.cadet(id)!!.tactics)
        assertTrue(AcademyActions.mentor(ok.state, id, Attribute.FITNESS) is AcademyActions.Outcome.Refused)
    }

    @Test fun `plebes cannot hold billets and one cadet holds one billet`() {
        val s = fresh()
        val plebe = s.cadets.first { it.classYear == ClassYear.PLEBE }
        assertTrue(AcademyActions.appoint(s, Billet.CORPS_COMMANDER, plebe.id) is AcademyActions.Outcome.Refused)
        // The corps commander must be a Firstie
        val second = s.cadets.first { it.classYear == ClassYear.SECOND_CLASS && !it.onProbation }
        assertTrue(AcademyActions.appoint(s, Billet.CORPS_COMMANDER, second.id) is AcademyActions.Outcome.Refused)
        // Squad leaders must belong to the squad
        val s2 = s.copy(academy = s.academy.copy(squadLeadersPending = true)).appointed()
        assertEquals(Billet.entries.size, s2.academy.billets.size)
        val outsider = s.cadets.first { it.classYear == ClassYear.YEARLING && !(it.company == com.example.domain.model.Company.ALPHA && it.squad == 1) }
        assertTrue(AcademyActions.appoint(s, Billet.A_SQ1, outsider.id) is AcademyActions.Outcome.Refused)
        val co = s.academy.billets.getValue(Billet.A_CO)
        val r = AcademyActions.appoint(s, Billet.CORPS_COMMANDER, co) as AcademyActions.Outcome.Ok
        assertEquals(co, r.state.academy.billets[Billet.CORPS_COMMANDER])
        assertNull(r.state.academy.billets[Billet.A_CO])
    }

    @Test fun `fall rolls into spring after week twelve, and the squad leader board meets`() {
        val s = play(fresh(), 12)
        assertEquals(Semester.SPRING, s.academy.semester)
        assertEquals(1, s.academy.week)
        assertTrue(s.academy.squadLeadersPending)
        assertTrue(AcademyActions.advanceBlocker(s.copy(academy = s.academy.copy(pendingDilemmaId = null))) != null)
        val led = s.appointed()
        assertEquals(Billet.entries.size, led.academy.billets.size)
        assertTrue(led.academy.billets.filterKeys { it.role == com.example.domain.model.BilletRole.SQUAD_LEADER }.all { (b, id) -> led.cadet(id)!!.let { it.company == b.company && it.squad == b.squad } })
    }

    @Test fun `a full year commissions the firsties and brings in plebes`() {
        val s0 = fresh()
        val s = play(s0, 24)
        assertEquals(2, s.academy.year)
        assertEquals(Semester.FALL, s.academy.semester)
        assertEquals(1, s.academy.week)
        assertTrue(s.alumni.isNotEmpty())
        assertEquals(s.alumni.size, s.academy.commissionedTotal)
        assertEquals(1, s.alumni.count { it.classRank == 1 })
        assertTrue(s.cadets.none { c -> s.alumni.any { it.id.endsWith("_" + c.id) } })
        assertTrue(s.cadets.count { it.classYear == ClassYear.PLEBE } >= 12)
        assertTrue(s.cadets.size <= com.example.domain.ChainOfCommand.MAX_CORPS)
        // Ids stay unique after intake
        assertEquals(s.cadets.size, s.cadets.map { it.id }.toSet().size)
        // The chain of command stands down; the Appointments Board fills it anew
        assertTrue(s.academy.appointmentsPending)
        assertTrue(s.academy.billets.isEmpty())
        val next = s.appointed()
        assertEquals(com.example.domain.ChainOfCommand.yearBillets.size, next.academy.billets.size)
        assertTrue(next.academy.billets.all { (b, id) -> com.example.domain.ChainOfCommand.eligible(b, next.cadet(id)!!) })
        assertEquals(next.academy.billets.size, next.academy.billets.values.toSet().size)
    }

    @Test fun `cadets grow over a year`() {
        val s0 = fresh()
        val s = play(s0, 23)
        val pairs = s.cadets.mapNotNull { c -> s0.cadet(c.id)?.let { it to c } }
        val avgGain = pairs.map { (a, b) -> b.overall - a.overall }.average()
        assertTrue("average gain $avgGain", avgGain > 5)
    }

    @Test fun `every dilemma has a free option and resolves`() {
        val s = fresh()
        Dilemmas.all.forEach { d ->
            assertTrue(d.id, d.choices.any { it.cost == 0 })
            val cadet = d.pickCadet?.invoke(s, kotlin.random.Random(1))
            val id = if (cadet != null) "${d.id}:${cadet.id}" else d.id
            val pending = s.copy(academy = s.academy.copy(pendingDilemmaId = id))
            d.choices.indices.forEach { i ->
                val r = AcademyActions.resolveDilemma(pending, i)
                assertTrue("${d.id}[$i]", r is AcademyActions.Outcome.Ok)
                assertNull((r as AcademyActions.Outcome.Ok).state.academy.pendingDilemmaId)
            }
        }
    }

    @Test fun `a long career stays stable`() {
        val s = play(fresh(3), 24 * 5)
        assertEquals(6, s.academy.year)
        assertFalse(s.cadets.isEmpty())
        assertNotNull(s.alumni.firstOrNull())
        assertTrue(s.academy.prestige in 0..1000)
        assertTrue(s.cadets.all { c -> Attribute.entries.all { c.attr(it) in 0.0..100.0 } })
    }
}
