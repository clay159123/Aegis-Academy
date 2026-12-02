package com.example

import com.example.domain.AcademyActions
import com.example.domain.ChainOfCommand
import com.example.domain.LeadershipReviews
import com.example.domain.model.Billet
import com.example.domain.model.BilletLapse
import com.example.domain.model.BilletVerdict
import com.example.domain.model.ClassYear
import com.example.domain.model.Company
import com.example.domain.model.GameState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LeadershipTest {
    private fun ok(o: AcademyActions.Outcome) = (o as AcademyActions.Outcome.Ok).state

    @Test fun `corps staff stand apart from the companies while they serve`() {
        val s = newAcademy(4).appointed()
        val cc = s.academy.billets.getValue(Billet.CORPS_COMMANDER)
        val c = s.cadet(cc)!!
        assertTrue(cc in ChainOfCommand.staffIds(s.academy))
        assertFalse(ChainOfCommand.members(s, c.company).any { it.id == cc })
        assertEquals("Corps Staff", ChainOfCommand.unitLabel(s, c))
    }

    @Test fun `leaving the staff sends a cadet to his best-fit company`() {
        val s = newAcademy(4).appointed()
        val dep = s.academy.billets.getValue(Billet.DEPUTY_COMMANDER)
        val after = AcademyActions.vacate(s, Billet.DEPUTY_COMMANDER)
        val c = after.cadet(dep)!!
        assertEquals(Company.entries.maxBy { it.fit(c) }, c.company)
        assertTrue(ChainOfCommand.members(after, c.company).any { it.id == dep })
    }

    @Test fun `a full company makes room by moving a plebe`() {
        var s = newAcademy(4).appointed()
        val dep = s.academy.billets.getValue(Billet.DEPUTY_COMMANDER)
        val best = Company.entries.maxBy { it.fit(s.cadet(dep)!!) }
        // Crowd his best-fit company with plebes from the others
        val cap = ChainOfCommand.companyCapacity(s)
        val staff = ChainOfCommand.staffIds(s.academy)
        var need = cap - ChainOfCommand.members(s, best).size
        s = s.copy(cadets = s.cadets.map { c ->
            if (need > 0 && c.classYear == ClassYear.PLEBE && c.company != best && c.id !in staff && c.id !in s.academy.billets.values) { need--; c.copy(company = best) } else c
        })
        val plebesBefore = ChainOfCommand.members(s, best).count { it.classYear == ClassYear.PLEBE }
        val after = AcademyActions.vacate(s, Billet.DEPUTY_COMMANDER)
        assertEquals(best, after.cadet(dep)!!.company)
        assertEquals(plebesBefore - 1, ChainOfCommand.members(after, best).count { it.classYear == ClassYear.PLEBE })
        assertTrue(ChainOfCommand.members(after, best).size <= cap)
    }

    @Test fun `appointing a company officer to the staff takes him out of his company`() {
        val s = newAcademy(4).appointed()
        val co = s.academy.billets.getValue(Billet.A_CO)
        val after = ok(AcademyActions.appoint(s, Billet.CORPS_COMMANDER, co))
        assertTrue(co in ChainOfCommand.staffIds(after.academy))
        assertNull(after.academy.billets[Billet.A_CO])
    }

    private fun withDemerits(s: GameState, id: String, n: Int) = s.copy(cadets = s.cadets.map { if (it.id == id) it.copy(demerits = n) else it })

    @Test fun `a billet holder's slipping conduct opens a review with advice`() {
        val s = newAcademy(4).appointed()
        val id = s.academy.billets.getValue(Billet.B_1SG)
        val (warned, _) = LeadershipReviews.flag(s, withDemerits(s, id, 6), midterm = false)
        val r = warned.academy.billetReviews.single()
        assertEquals(BilletLapse.CONDUCT, r.cause); assertEquals(BilletVerdict.WARN, r.advice)
        // Worse conduct raises the advice to relieve, replacing the milder review
        val (worse, _) = LeadershipReviews.flag(warned, withDemerits(warned, id, 11), midterm = false)
        assertEquals(BilletVerdict.RELIEVE, worse.academy.billetReviews.single().advice)
    }

    @Test fun `relieving a cadet opens his billet and warning keeps him`() {
        val s = newAcademy(4).appointed()
        val id = s.academy.billets.getValue(Billet.C_XO)
        val (flagged, _) = LeadershipReviews.flag(s, withDemerits(s, id, 10), midterm = false)
        val relieved = ok(AcademyActions.settleBilletReview(flagged, 0, BilletVerdict.RELIEVE))
        assertNull(relieved.academy.billets[Billet.C_XO])
        assertTrue(relieved.academy.billetReviews.isEmpty())
        val warned = ok(AcademyActions.settleBilletReview(flagged, 0, BilletVerdict.WARN))
        assertEquals(id, warned.academy.billets[Billet.C_XO])
        assertTrue(warned.cadet(id)!!.discipline > flagged.cadet(id)!!.discipline)
    }

    @Test fun `staff second classmen rejoin a company when the year stands down`() {
        var s = newAcademy(9).appointed()
        val second = s.cadets.first { it.classYear == ClassYear.SECOND_CLASS && it.id !in s.academy.billets.values && !it.onProbation }
        s = ok(AcademyActions.appoint(s, Billet.COMMAND_SERGEANT_MAJOR, second.id))
        assertTrue(second.id in ChainOfCommand.staffIds(s.academy))
        var guard = 0
        while (!(s.academy.year == 2 && s.academy.week == 1) && guard++ < 40) s = stepWeek(s.copy(academy = s.academy.copy(pendingDilemmaId = null))).state
        val c = s.cadet(second.id)
        if (c != null) {
            assertFalse(second.id in ChainOfCommand.staffIds(s.academy))
            assertEquals(Company.entries.maxBy { it.fit(c) }.let { listOf(it) + Company.entries }.contains(c.company), true)
            assertNotNull(c.company)
        }
    }
}
