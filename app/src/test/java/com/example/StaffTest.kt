package com.example

import com.example.data.local.StaffCodec
import com.example.domain.AcademyActions
import com.example.domain.AcademySimulationEngine
import com.example.domain.Inbox
import com.example.domain.StaffRules
import com.example.domain.model.InboxEntry
import com.example.domain.model.Pillar
import com.example.domain.model.StaffRole
import com.example.domain.model.StaffTrait
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StaffTest {
    private fun ok(o: AcademyActions.Outcome) = (o as AcademyActions.Outcome.Ok).state

    @Test fun `a new career has every post filled and applicants waiting`() {
        val s = newAcademy(3)
        assertEquals(StaffRole.entries.toSet(), s.academy.staff.map { it.role }.toSet())
        assertEquals(StaffRules.APPLICANTS, s.academy.applicants.size)
        assertEquals(StaffRules.payroll(s.academy), AcademySimulationEngine.ledger(s).payroll)
        assertTrue(s.academy.staff.all { it.ribbons.contains("medal_basic_training") && it.ribbons.contains("medal_national_defense") })
    }

    @Test fun `hiring replaces the post holder for a signing fee`() {
        val s0 = newAcademy(3)
        val s = s0.copy(academy = s0.academy.copy(treasury = 100_000))
        val app = s.academy.applicants.first()
        val after = ok(AcademyActions.hireStaff(s, app.id))
        assertEquals(app.id, StaffRules.holder(after.academy, app.role)!!.id)
        assertEquals(s.academy.treasury - StaffRules.signingFee(app), after.academy.treasury)
        assertFalse(after.academy.applicants.any { it.id == app.id })
        assertEquals(StaffRole.entries.size, after.academy.staff.size)
    }

    @Test fun `an empty post teaches worse than an ordinary officer`() {
        val s = newAcademy(3)
        val head = StaffRules.holder(s.academy, StaffRole.HEAD_FIELD)!!
        val vacant = ok(AcademyActions.dismissStaff(s, head.id))
        assertNull(StaffRules.holder(vacant.academy, StaffRole.HEAD_FIELD))
        assertTrue(StaffRules.pillarFactor(vacant.academy, Pillar.FIELD_DOCTRINE) < StaffRules.pillarFactor(s.academy, Pillar.FIELD_DOCTRINE))
        val great = s.copy(academy = s.academy.copy(staff = s.academy.staff.map { if (it.id == head.id) it.copy(quality = 5, trait = StaffTrait.STEADY) else it }))
        assertTrue(StaffRules.pillarFactor(great.academy, Pillar.FIELD_DOCTRINE) > StaffRules.pillarFactor(s.academy, Pillar.FIELD_DOCTRINE) || head.quality == 5)
    }

    @Test fun `a running seminar speeds its specialty`() {
        val s = newAcademy(3)
        val prof = s.academy.staff.first { it.seminar != null }
        val sem = prof.seminar!!
        val on = ok(AcademyActions.toggleSeminar(s, prof.id))
        val cadet = s.cadets.first().copy(specialty = sem.specialty)
        assertTrue(StaffRules.seminarBoost(on.academy, cadet, sem.attribute) > 1.0)
        assertEquals(1.0, StaffRules.seminarBoost(s.academy, cadet, sem.attribute), 1e-9)
        assertEquals(StaffRules.payroll(s.academy) + StaffRules.SEMINAR_STIPEND, StaffRules.payroll(on.academy))
    }

    @Test fun `retiring officers leave at year's end`() {
        val s = newAcademy(3)
        val m = s.academy.staff.first()
        val a = s.academy.copy(staff = s.academy.staff.map { if (it.id == m.id) it.copy(retiring = true) else it })
        val (after, lines) = StaffRules.yearEnd(a, kotlin.random.Random(1))
        assertNull(after.staff.firstOrNull { it.id == m.id })
        assertTrue(lines.any { "retired" in it.text })
        assertTrue(after.staff.all { o -> o.yearsService == a.staff.first { it.id == o.id }.yearsService + 1 })
    }

    @Test fun `an unanswered offer from Kestrel costs the officer`() {
        val s0 = newAcademy(3)
        val m = s0.academy.staff.first().copy(quality = 5)
        val s = s0.copy(academy = s0.academy.copy(staff = listOf(m) + s0.academy.staff.drop(1), pendingDilemmaId = null,
            inbox = listOf(InboxEntry("staff_offer", s0.academy.turn, m.id.removePrefix("st").toInt()))))
        assertEquals(m.id, Inbox.open(s).single().staff!!.id)
        val matched = ok(AcademyActions.answerInbox(s, 0, 0))
        assertTrue(matched.academy.staff.first { it.id == m.id }.salary > m.salary)
        val after = stepWeek(s).state
        assertNull(after.academy.staff.firstOrNull { it.id == m.id })
    }

    @Test fun `staff survive a save`() {
        val s = newAcademy(3)
        assertEquals(s.academy.staff, StaffCodec.decode(StaffCodec.encode(s.academy.staff)))
        assertEquals(s.academy.applicants, StaffCodec.decode(StaffCodec.encode(s.academy.applicants)))
    }
}
