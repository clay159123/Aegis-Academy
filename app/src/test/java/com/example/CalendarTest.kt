package com.example

import com.example.domain.AcademyActions
import com.example.domain.Calendar
import com.example.domain.model.EventType
import com.example.domain.model.GameState
import com.example.domain.model.InboxEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarTest {
    private fun ok(o: AcademyActions.Outcome) = (o as AcademyActions.Outcome.Ok).state
    private fun rich(): GameState = newAcademy(6).let { it.copy(academy = it.academy.copy(treasury = 50_000, pendingDilemmaId = null)) }

    @Test fun `booking pays up front and respects the term's limits`() {
        val s = rich()
        val a = ok(AcademyActions.bookEvent(s, EventType.FORMAL_BALL, 4))
        assertEquals(s.academy.treasury - EventType.FORMAL_BALL.cost, a.academy.treasury)
        assertNotNull(Calendar.bookingAt(a.academy, Calendar.turnOf(a.academy, 4)))
        // Milestone weeks, taken weeks and repeats are refused
        assertTrue(AcademyActions.bookEvent(a, EventType.FIELD_EXERCISE, 6) is AcademyActions.Outcome.Refused)
        assertTrue(AcademyActions.bookEvent(a, EventType.FIELD_EXERCISE, 4) is AcademyActions.Outcome.Refused)
        assertTrue(AcademyActions.bookEvent(a, EventType.FORMAL_BALL, 5) is AcademyActions.Outcome.Refused)
        val three = ok(AcademyActions.bookEvent(ok(AcademyActions.bookEvent(a, EventType.FIELD_EXERCISE, 5)), EventType.REVIEW_PARADE, 7))
        assertTrue(AcademyActions.bookEvent(three, EventType.ALUMNI_WEEKEND, 8) is AcademyActions.Outcome.Refused)
        // Invitations are not bookable
        assertTrue(AcademyActions.bookEvent(s, EventType.GENERAL_VISIT, 4) is AcademyActions.Outcome.Refused)
    }

    @Test fun `cancelling refunds half`() {
        val a = ok(AcademyActions.bookEvent(rich(), EventType.FORMAL_BALL, 4))
        val c = ok(AcademyActions.cancelEvent(a, Calendar.turnOf(a.academy, 4)))
        assertEquals(a.academy.treasury + EventType.FORMAL_BALL.cost / 2, c.academy.treasury)
        assertNull(Calendar.bookingAt(c.academy, Calendar.turnOf(a.academy, 4)))
    }

    @Test fun `an event is held in its week and then cleared`() {
        var s = ok(AcademyActions.bookEvent(rich(), EventType.FORMAL_BALL, 2))
        val morale = s.corpsMorale
        val r = stepWeek(s.copy(academy = s.academy.copy(pendingDilemmaId = null)))
        s = r.state
        assertTrue(s.academy.calendar.any { it.type == EventType.FORMAL_BALL })
        val r2 = stepWeek(s.copy(academy = s.academy.copy(pendingDilemmaId = null)))
        assertTrue(r2.report.lines.any { "Formal Ball" in it.text })
        assertTrue(r2.state.academy.calendar.none { it.type == EventType.FORMAL_BALL })
        assertTrue(r2.state.corpsMorale > 0 && morale > 0)
    }

    @Test fun `accepting an invitation puts it on the calendar`() {
        val s0 = rich()
        val turn = Calendar.turnOf(s0.academy, 4)
        val s = s0.copy(academy = s0.academy.copy(inbox = listOf(InboxEntry("invite_city", s0.academy.turn, turn))))
        val a = ok(AcademyActions.answerInbox(s, 0, 0))
        val b = Calendar.bookingAt(a.academy, turn)!!
        assertEquals(EventType.CITY_PARADE, b.type)
        assertTrue(b.invited)
        // Invitations don't count toward the term's own bookings
        assertTrue(Calendar.ownThisTerm(a.academy).isEmpty())
    }

    @Test fun `a disciplined corps impresses a visiting general more`() {
        val s = rich()
        val sharp = s.copy(cadets = s.cadets.map { it.copy(discipline = 85.0) })
        val sloppy = s.copy(cadets = s.cadets.map { it.copy(discipline = 25.0) })
        assertTrue(Calendar.turnout(sharp) > Calendar.turnout(sloppy))
        val turn = s.academy.turn
        fun held(g: GameState) = Calendar.hold(g.copy(academy = g.academy.copy(calendar = listOf(com.example.domain.model.Booking(EventType.GENERAL_VISIT, turn, true)))), turn, kotlin.random.Random(1)).first
        assertTrue(held(sharp).academy.prestige > held(sloppy).academy.prestige)
    }

    @Test fun `an invitation never takes a week promised to another invitation`() {
        val s0 = rich()
        repeat(30) { seed ->
            val pending = (2..4).map { Calendar.turnOf(s0.academy, s0.academy.week + it) }
            val s = s0.copy(academy = s0.academy.copy(inbox = pending.map { InboxEntry("invite_city", s0.academy.turn, it) }))
            val w = Calendar.openWeek(s.academy, kotlin.random.Random(seed))
            assertTrue(w == null || Calendar.turnOf(s.academy, w) !in pending)
        }
    }

    @Test fun `specialties are declared on Declaration Day only`() {
        var s = rich()
        var declaredOutside = 0
        var declaredOnDay = 0
        repeat(12) {
            val before = s.cadets.count { it.declared != null }
            val week = s.academy.week
            s = stepWeek(s.copy(academy = s.academy.copy(pendingDilemmaId = null, inbox = emptyList()))).state
            val added = s.cadets.count { it.declared != null } - before
            if (week == com.example.domain.SpecialtyRules.DECLARATION_WEEK) declaredOnDay += added else if (added > 0) declaredOutside += added
        }
        assertEquals(0, declaredOutside)
        assertTrue(declaredOnDay > 0)
    }
}
