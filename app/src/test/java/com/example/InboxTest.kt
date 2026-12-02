package com.example

import com.example.domain.AcademyActions
import com.example.domain.Inbox
import com.example.domain.StarterAcademy
import com.example.domain.model.InboxEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InboxTest {
    @Test fun `a new career starts with letters waiting`() {
        assertTrue(StarterAcademy.create(3).academy.inbox.size >= 1)
    }

    @Test fun `two or three items arrive a week and never more than five are open`() {
        var s = newAcademy(8)
        var arrivals = 0
        repeat(24) {
            val before = s.academy.inbox.toSet()
            s = stepWeek(s.copy(academy = s.academy.copy(pendingDilemmaId = null))).state
            arrivals += (s.academy.inbox.toSet() - before).size
            assertTrue(s.academy.inbox.size <= Inbox.MAX_OPEN)
            assertTrue(s.academy.inbox.all { it.expiresTurn >= s.academy.turn })
        }
        assertTrue("only $arrivals arrivals", arrivals >= 24)
    }

    @Test fun `answering spends office hours and money`() {
        val s0 = newAcademy(8)
        val s = s0.copy(academy = s0.academy.copy(inbox = listOf(InboxEntry("aegis_report", s0.academy.turn + 1), InboxEntry("lab_equipment", s0.academy.turn + 1))))
        val a = (AcademyActions.answerInbox(s, 0, 0) as AcademyActions.Outcome.Ok).state
        assertEquals(s.academy.officeHours - 1, a.academy.officeHours)
        assertEquals(1, a.academy.inbox.size)
        val b = (AcademyActions.answerInbox(a, 0, 0) as AcademyActions.Outcome.Ok).state
        assertEquals(a.academy.treasury - 2500, b.academy.treasury)
        val noHours = s.copy(academy = s.academy.copy(officeHours = 0))
        assertTrue(AcademyActions.answerInbox(noHours, 0, 0) is AcademyActions.Outcome.Refused)
    }

    @Test fun `separation is only on the table for serious offenders`() {
        val s0 = newAcademy(8)
        val c = s0.cadets.first()
        fun withDemerits(n: Int) = s0.copy(cadets = s0.cadets.map { if (it.id == c.id) it.copy(demerits = n) else it },
            academy = s0.academy.copy(inbox = listOf(InboxEntry("discipline:${c.id}", s0.academy.turn))))
        assertTrue(AcademyActions.answerInbox(withDemerits(5), 0, 3) is AcademyActions.Outcome.Refused)
        val out = (AcademyActions.answerInbox(withDemerits(11), 0, 3) as AcademyActions.Outcome.Ok).state
        assertFalse(out.cadets.any { it.id == c.id })
        assertFalse(c.id in out.academy.billets.values)
    }

    @Test fun `an unanswered item expires with its consequence`() {
        val s0 = newAcademy(8)
        val s = s0.copy(academy = s0.academy.copy(pendingDilemmaId = null, inbox = listOf(InboxEntry("aegis_report", s0.academy.turn))))
        val r = stepWeek(s)
        assertFalse(r.state.academy.inbox.any { it.key == "aegis_report" && it.expiresTurn == s0.academy.turn })
        assertTrue(r.report.lines.any { "Aegis Command noted" in it.text })
    }
}
