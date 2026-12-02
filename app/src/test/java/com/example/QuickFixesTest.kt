package com.example

import com.example.domain.ChainOfCommand
import com.example.domain.model.Billet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickFixesTest {
    @Test fun `no two cadets share a surname in a new corps or after an intake`() {
        for (seed in 1L..5L) {
            val s = newAcademy(seed)
            assertEquals(s.cadets.size, s.cadets.map { it.lastName }.toSet().size)
        }
        var s = newAcademy(3).appointed()
        repeat(26) { s = stepWeek(s.copy(academy = s.academy.copy(pendingDilemmaId = null))).state.appointed() }
        assertEquals(s.cadets.size, s.cadets.map { it.lastName }.toSet().size)
    }

    @Test fun `recommendations come from the billet's usual class when a fit cadet is there`() {
        for (seed in 1L..5L) {
            val s = newAcademy(seed)
            val slate = ChainOfCommand.recommend(s)
            slate.forEach { (b, id) ->
                val c = s.cadet(id)!!
                val usualFree = ChainOfCommand.candidates(s.cadets, b).any {
                    it.classYear == b.role.usual && ChainOfCommand.fit(b.role, it) >= ChainOfCommand.USUAL_CLASS_MIN_FIT && it.id !in slate.values
                }
                assertTrue("$b went to a ${c.classYear} though a fit ${b.role.usual} was free", c.classYear == b.role.usual || !usualFree)
            }
            assertTrue(slate.filterKeys { it.role == com.example.domain.model.BilletRole.FIRST_SERGEANT }.values.all { s.cadet(it)!!.classYear == com.example.domain.model.ClassYear.SECOND_CLASS })
            assertEquals(slate.size, slate.values.toSet().size)
            assertTrue(Billet.CORPS_COMMANDER in slate)
        }
    }
}
