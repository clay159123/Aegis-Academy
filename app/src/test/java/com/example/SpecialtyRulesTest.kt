package com.example

import com.example.domain.AcademyActions
import com.example.domain.AcademyActions.Outcome
import com.example.domain.AcademySimulationEngine
import com.example.domain.SpecialtyRules
import com.example.domain.StarterAcademy
import com.example.domain.model.Attribute
import com.example.domain.model.Billet
import com.example.domain.model.ClassYear
import com.example.domain.model.Specialty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpecialtyRulesTest {
    @Test fun `upperclassmen arrive with specialties and some plebes have declared`() {
        val s = StarterAcademy.create(4)
        assertTrue(s.cadets.filter { it.classYear.ordinal >= ClassYear.SECOND_CLASS.ordinal }.all { it.specialty != null })
        assertTrue(s.cadets.none { it.classYear == ClassYear.PLEBE && it.specialty != null })
    }

    @Test fun `approving sets the specialty and denying clears the request`() {
        val s0 = StarterAcademy.create(4)
        val c = s0.cadets.first { it.specialty == null }
        val s = s0.copy(cadets = s0.cadets.map { if (it.id == c.id) it.copy(declared = Specialty.SIGNALS) else it })
        val ok = (AcademyActions.approveSpecialty(s, c.id) as Outcome.Ok).state.cadet(c.id)!!
        assertEquals(Specialty.SIGNALS, ok.specialty); assertNull(ok.declared)
        val no = (AcademyActions.denySpecialty(s, c.id) as Outcome.Ok).state.cadet(c.id)!!
        assertNull(no.specialty); assertNull(no.declared)
        assertTrue(no.morale < c.morale)
    }

    @Test fun `undeclared yearlings are flagged at year's end and can be assigned or separated`() {
        var s = StarterAcademy.create(4)
        // Clear every declaration so some Yearlings are certain to reach the deadline
        s = s.copy(cadets = s.cadets.map { if (it.classYear == ClassYear.YEARLING) it.copy(specialty = null, declared = null) else it })
        repeat(24) {
            s = AcademySimulationEngine.resolveWeek(s.copy(academy = s.academy.copy(pendingDilemmaId = null))).state
        }
        val overdue = SpecialtyRules.overdue(s)
        assertTrue(overdue.isNotEmpty())
        assertTrue(overdue.all { it.classYear == ClassYear.SECOND_CLASS })
        val a = overdue.first()
        val assigned = (AcademyActions.assignSpecialty(s, a.id, a.bestSpecialty) as Outcome.Ok).state.cadet(a.id)!!
        assertEquals(a.bestSpecialty, assigned.specialty); assertFalse(assigned.specialtyOverdue)
        val gone = (AcademyActions.separate(s, a.id) as Outcome.Ok).state
        assertNull(gone.cadet(a.id))
    }

    @Test fun `a specialty speeds growth in its own attributes`() {
        val c = StarterAcademy.create(4).cadets.first().copy(specialty = Specialty.INFANTRY)
        assertEquals(SpecialtyRules.GROWTH_BOOST, SpecialtyRules.growthBoost(c, Attribute.FITNESS), 1e-9)
        assertEquals(1.0, SpecialtyRules.growthBoost(c, Attribute.ACADEMICS), 1e-9)
    }

    @Test fun `a junior company commander weighs on the firsties under him`() {
        val s0 = StarterAcademy.create(4).let { it.copy(academy = it.academy.copy(pendingDilemmaId = null)) }
        val junior = s0.cadets.filter { it.classYear == ClassYear.SECOND_CLASS && it.company.name == "ALPHA" }.maxBy { it.leadership }
        val s1 = (AcademyActions.appoint(s0, Billet.ALPHA_CO, junior.id) as Outcome.Ok).state
        val firsties = s0.cadets.filter { it.classYear == ClassYear.FIRSTIE && it.company.name == "ALPHA" }.map { it.id }
        val before = AcademySimulationEngine.resolveWeek(s0).state
        val after = AcademySimulationEngine.resolveWeek(s1).state
        val avg = { st: com.example.domain.model.GameState -> firsties.mapNotNull { st.cadet(it) }.map { it.morale }.average() }
        assertTrue(avg(after) < avg(before))
    }

    @Test fun `specialties survive a save round trip`() {
        val c = StarterAcademy.create(4).cadets.first().copy(specialty = Specialty.RECON, declared = Specialty.MEDICAL, specialtyOverdue = true)
        val back = with(com.example.data.local.AcademyRepository) { c.toEntity().toModel() }
        assertEquals(c, back)
    }
}

class CounselTest {
    private fun pendingMismatch(): Pair<com.example.domain.model.GameState, com.example.domain.model.Cadet> {
        val s0 = StarterAcademy.create(4)
        val c0 = s0.cadets.first { it.specialty == null }
        val worst = Specialty.entries.minBy { it.fit(c0) }
        val c = c0.copy(declared = worst, morale = 70.0)
        return s0.copy(cadets = s0.cadets.map { if (it.id == c.id) c else it }) to c
    }

    @Test fun `a talk uses a mentoring session and can only happen once a week`() {
        val (s, c) = pendingMismatch()
        val r = AcademyActions.counsel(s, c.id, c.bestSpecialty) as Outcome.Ok
        assertEquals(s.academy.mentorshipsLeft - 1, r.state.academy.mentorshipsLeft)
        assertTrue(AcademyActions.counsel(r.state, c.id, c.bestSpecialty) is Outcome.Refused)
        val after = r.state.cadet(c.id)!!
        assertTrue(after.declared == c.bestSpecialty || after.declared == c.declared)
    }

    @Test fun `a stronger case is more persuasive`() {
        val (_, c) = pendingMismatch()
        val best = SpecialtyRules.persuadeChance(c, c.bestSpecialty)
        val others = Specialty.entries.filter { it != c.declared && it != c.bestSpecialty }.map { SpecialtyRules.persuadeChance(c, it) }
        assertTrue(others.all { best >= it })
        val unhappy = c.copy(morale = 20.0)
        assertTrue(SpecialtyRules.persuadeChance(unhappy, c.bestSpecialty) < best)
    }

    @Test fun `over many cadets some agree and some hold firm`() {
        val (s, c) = pendingMismatch()
        var agreed = 0
        repeat(40) { i ->
            val st = s.copy(academy = s.academy.copy(rngSeed = i.toLong() * 7919))
            val r = AcademyActions.counsel(st, c.id, c.bestSpecialty) as Outcome.Ok
            if (r.state.cadet(c.id)!!.declared == c.bestSpecialty) agreed++
        }
        assertTrue("agreed $agreed of 40", agreed in 5..39)
    }
}
