package com.example

import com.example.data.local.CeremonyCodec
import com.example.domain.AcademyActions
import com.example.domain.AwardRules
import com.example.domain.ChainOfCommand
import com.example.domain.StarterAcademy
import com.example.domain.model.Award
import com.example.domain.model.CeremonyKind
import com.example.domain.model.Semester
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CeremonyTest {
    private fun ok(o: AcademyActions.Outcome) = (o as AcademyActions.Outcome.Ok).state

    @Test fun `the year's appointments are marked by a change of command`() {
        val s = StarterAcademy.create(5).appointed()
        val c = s.academy.pendingCeremony!!
        assertEquals(CeremonyKind.CHANGE_OF_COMMAND, c.kind)
        assertEquals(7, c.sitters.size)
        assertTrue(c.sitters.first().commander)
        assertTrue(c.sitters.take(3).all { it.corpsStaff })
        assertEquals(c, s.academy.ceremonies.last())
        assertNull(AcademyActions.dismissCeremony(s).academy.pendingCeremony)
    }

    @Test fun `mid-year brings the squad leaders' ceremony`() {
        var s = newAcademy(5)
        while (!s.academy.squadLeadersPending) s = stepWeek(s.copy(academy = s.academy.copy(pendingDilemmaId = null))).state
        s = ok(AcademyActions.confirmAppointments(s, ChainOfCommand.recommend(s)))
        val c = s.academy.pendingCeremony!!
        assertEquals(CeremonyKind.SQUAD_LEADERS, c.kind)
        assertEquals(8, c.sitters.size)
        assertEquals(Semester.SPRING, c.semester)
    }

    @Test fun `adjourning the board gathers its recipients`() {
        var s = newAcademy(5)
        s = s.copy(academy = s.academy.copy(semester = Semester.SPRING, week = 12, pendingCeremony = null))
        val pick = AwardRules.candidates(s, Award.CADET_OF_THE_YEAR).first()
        s = ok(AcademyActions.confer(s, Award.CADET_OF_THE_YEAR, pick.id))
        s = ok(AcademyActions.adjournBoard(s))
        val c = s.academy.pendingCeremony!!
        assertEquals(CeremonyKind.AWARDS, c.kind)
        assertEquals(pick.lastName, c.sitters.single().lastName)
        assertTrue(c.sitters.single().awards.containsKey(Award.CADET_OF_THE_YEAR))
    }

    @Test fun `an empty board holds no ceremony`() {
        var s = newAcademy(5)
        s = s.copy(academy = s.academy.copy(semester = Semester.SPRING, week = 12, pendingCeremony = null))
        assertNull(ok(AcademyActions.adjournBoard(s)).academy.pendingCeremony)
    }

    @Test fun `ceremonies survive a save`() {
        val s = StarterAcademy.create(5).appointed()
        val c = s.academy.pendingCeremony
        assertNotNull(c)
        assertEquals(c, CeremonyCodec.decode(CeremonyCodec.encode(c)))
        assertEquals(s.academy.ceremonies, CeremonyCodec.decodeAll(CeremonyCodec.encodeAll(s.academy.ceremonies)))
    }
}
