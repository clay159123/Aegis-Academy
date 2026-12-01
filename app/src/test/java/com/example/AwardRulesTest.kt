package com.example

import com.example.domain.AcademyActions
import com.example.domain.AcademyActions.Outcome
import com.example.domain.AcademySimulationEngine
import com.example.domain.AwardRules
import com.example.domain.Dilemmas
import com.example.domain.StarterAcademy
import com.example.domain.model.Award
import com.example.domain.model.GameState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AwardRulesTest {
    /** The board in session: last week of the Spring term. */
    private fun session(s: GameState) = s.copy(academy = s.academy.copy(semester = com.example.domain.model.Semester.SPRING, week = 12, boardAdjourned = false))

    private fun play(s0: GameState, weeks: Int): GameState {
        var s = s0
        repeat(weeks) {
            if (s.academy.pendingDilemmaId != null) {
                val d = Dilemmas.decode(s.academy.pendingDilemmaId, s)!!
                s = (AcademyActions.resolveDilemma(s, d.dilemma.choices.indexOfFirst { it.cost == 0 }) as Outcome.Ok).state
            }
            s = AcademySimulationEngine.resolveWeek(s).state
        }
        return s
    }

    @Test fun `board awards respect the yearly allotment`() {
        var s = session(StarterAcademy.create(9))
        val award = Award.COMMANDANTS_COMMENDATION
        repeat(award.annualMax) {
            val pick = AwardRules.candidates(s, award).first()
            s = (AcademyActions.confer(s, award, pick.id) as Outcome.Ok).state
            assertTrue(s.cadet(pick.id)!!.holds(award))
        }
        assertEquals(0, AwardRules.remaining(s.academy, award))
        val another = AwardRules.candidates(s, award).first()
        assertTrue(AcademyActions.confer(s, award, another.id) is Outcome.Refused)
    }

    @Test fun `only short-listed cadets can receive board awards, and automatic awards cannot be conferred`() {
        val s = session(StarterAcademy.create(9))
        val plebe = s.cadets.first { it.classYear == com.example.domain.model.ClassYear.PLEBE }
        assertTrue(AcademyActions.confer(s, Award.CADET_OF_THE_YEAR, plebe.id) is Outcome.Refused)
        assertTrue(AcademyActions.confer(s, Award.DEANS_LIST, s.cadets.first().id) is Outcome.Refused)
    }

    @Test fun `conferring applies the award's bonuses`() {
        val s = session(StarterAcademy.create(9))
        val pick = AwardRules.candidates(s, Award.CADET_OF_THE_YEAR).first()
        val after = (AcademyActions.confer(s, Award.CADET_OF_THE_YEAR, pick.id) as Outcome.Ok).state
        assertEquals(s.academy.prestige + Award.CADET_OF_THE_YEAR.prestigeOnAward, after.academy.prestige)
        assertTrue(after.cadet(pick.id)!!.morale > pick.morale)
    }

    @Test fun `a conduct lapse opens one review, and revoking removes the award`() {
        val s0 = session(StarterAcademy.create(9))
        val pick = AwardRules.candidates(s0, Award.COMMANDANTS_COMMENDATION).first()
        val s1 = (AcademyActions.confer(s0, Award.COMMANDANTS_COMMENDATION, pick.id) as Outcome.Ok).state
        val lapsed = s1.copy(cadets = s1.cadets.map { if (it.id == pick.id) it.copy(demerits = 11) else it })
        val (flagged, lines) = AwardRules.flagReviews(s1, lapsed)
        assertEquals(1, flagged.academy.reviews.size)
        assertEquals(1, lines.size)
        // The same standing lapse doesn't reopen next week
        assertTrue(AwardRules.flagReviews(flagged, flagged).first.academy.reviews.size == 1)
        val revoked = (AcademyActions.settleReview(flagged, 0, revoke = true) as Outcome.Ok).state
        assertFalse(revoked.cadet(pick.id)!!.holds(Award.COMMANDANTS_COMMENDATION))
        assertTrue(revoked.academy.reviews.isEmpty())
        assertTrue(revoked.academy.honor > flagged.academy.honor)
        val stood = (AcademyActions.settleReview(flagged, 0, revoke = false) as Outcome.Ok).state
        assertTrue(stood.cadet(pick.id)!!.holds(Award.COMMANDANTS_COMMENDATION))
        assertTrue(stood.academy.honor < flagged.academy.honor)
    }

    @Test fun `a year of play earns automatic awards and the board meets once, before commissioning`() {
        var s = StarterAcademy.create(9)
        // Outside the final Spring week the board can't confer
        val early = AwardRules.candidates(s, Award.SUPERINTENDENTS_LAUREL).first()
        assertTrue(AcademyActions.confer(s, Award.SUPERINTENDENTS_LAUREL, early.id) is Outcome.Refused)
        s = play(s, 12)
        // Billet holders earn the Leadership Ribbon at Fall finals
        assertTrue(s.cadets.any { it.holds(Award.LEADERSHIP) })
        s = play(s, 11)
        assertTrue(AwardRules.boardInSession(s.academy))
        assertTrue(AcademyActions.advanceBlocker(s.copy(academy = s.academy.copy(pendingDilemmaId = null))) != null)
        val pick = AwardRules.candidates(s, Award.SUPERINTENDENTS_LAUREL).first()
        s = (AcademyActions.confer(s, Award.SUPERINTENDENTS_LAUREL, pick.id) as Outcome.Ok).state
        s = (AcademyActions.adjournBoard(s) as Outcome.Ok).state
        assertTrue(AcademyActions.confer(s, Award.SUPERINTENDENTS_LAUREL, pick.id) is Outcome.Refused)
        assertNull(AcademyActions.advanceBlocker(s.copy(academy = s.academy.copy(pendingDilemmaId = null))))
        s = play(s, 1)
        assertTrue(s.academy.boardUsed.isEmpty())
        assertFalse(s.academy.boardAdjourned)
        assertTrue(s.cadets.any { it.holds(Award.MARKSMANSHIP) })
        assertTrue(s.cadets.any { it.holds(Award.HONOR_COMPANY) })
        if (pick.classYear == com.example.domain.model.ClassYear.FIRSTIE)
            assertTrue(s.alumni.first { it.id.endsWith("_" + pick.id) }.honors.contains(Award.SUPERINTENDENTS_LAUREL.title))
    }
}
