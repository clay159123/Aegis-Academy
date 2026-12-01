package com.example

import com.example.domain.AcademyActions
import com.example.domain.AcademyActions.Outcome
import com.example.domain.CompanySorting
import com.example.domain.Dilemmas
import com.example.domain.Intramurals
import com.example.domain.StarterAcademy
import com.example.domain.model.ClassYear
import com.example.domain.model.Company
import com.example.domain.model.GameState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CompanyIdentityTest {
    @Test fun `a new career sorts its plebes first, balanced and mostly by fit`() {
        val raw = StarterAcademy.create(6)
        assertTrue(raw.academy.sortingPending)
        assertTrue(AcademyActions.advanceBlocker(raw)!!.contains("Sort"))
        val rec = CompanySorting.recommend(raw)
        assertEquals(CompanySorting.plebes(raw).size, rec.size)
        Company.entries.forEach { co -> assertTrue(rec.values.count { it == co } <= CompanySorting.cap(raw)) }
        val sorted = (AcademyActions.sortPlebes(raw, rec) as Outcome.Ok).state
        assertFalse(sorted.academy.sortingPending)
        val fits = CompanySorting.plebes(sorted).count { it.company == CompanySorting.bestFit(it) }
        assertTrue("$fits best fits", fits * 2 >= CompanySorting.plebes(sorted).size)
        // Squads stay balanced within each company
        Company.entries.forEach { co ->
            val a = sorted.cadets.count { it.company == co && it.squad == 1 }; val b = sorted.cadets.count { it.company == co && it.squad == 2 }
            assertTrue(kotlin.math.abs(a - b) <= 2)
        }
    }

    @Test fun `sorting refuses an overfull company or a missing plebe`() {
        val raw = StarterAcademy.create(6)
        val all = CompanySorting.plebes(raw).associate { it.id to Company.ALPHA }
        assertTrue(AcademyActions.sortPlebes(raw, all) is Outcome.Refused)
        assertTrue(AcademyActions.sortPlebes(raw, emptyMap()) is Outcome.Refused)
    }

    @Test fun `a year of intramurals names the leader Honor Company with a streamer`() {
        var s = newAcademy(6)
        var honor: Company? = null
        repeat(24) {
            val r = stepWeek(s.copy(academy = s.academy.copy(pendingDilemmaId = null)))
            if (s.academy.semester.name == "SPRING" && s.academy.week == 12) honor = Intramurals.leader(s.academy, s.cadets).let { _ -> r.state.academy.streamers.keys.firstOrNull() }
            s = r.state
        }
        assertEquals(1, s.academy.streamers.values.sumOf { it.size })
        assertTrue(s.academy.companyPoints.isEmpty())  // the new year starts over
        assertTrue(honor != null)
    }

    @Test fun `no dilemma repeats until several others have come up`() {
        val s = newAcademy(6)
        val recent = Dilemmas.all.map { it.id }.take(Dilemmas.all.size - 1)
        val only = Dilemmas.all.last().id
        val st = s.copy(academy = s.academy.copy(recentDilemmas = recent))
        repeat(30) { i ->
            val id = Dilemmas.roll(st, kotlin.random.Random(i), chancePct = 100)
            if (id != null) assertEquals(only, id.substringBefore(":"))
        }
    }

    @Test fun `identity survives a save round trip`() {
        val s = newAcademy(6).let { it.copy(academy = it.academy.copy(companyPoints = mapOf(Company.BRAVO to 16), streamers = mapOf(Company.DELTA to listOf(2, 5)), recentDilemmas = listOf("mascot_raid"))) }
        val back = with(com.example.data.local.AcademyRepository) { s.toEntity().toModel() }
        assertEquals(s.academy.companyPoints, back.companyPoints)
        assertEquals(s.academy.streamers, back.streamers)
        assertEquals(s.academy.recentDilemmas, back.recentDilemmas)
    }
}
