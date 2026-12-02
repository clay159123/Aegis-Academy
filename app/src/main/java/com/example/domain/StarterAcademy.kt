package com.example.domain

import com.example.domain.model.AcademyState
import com.example.domain.model.Billet
import com.example.domain.model.ClassYear
import com.example.domain.model.Company
import com.example.domain.model.Curriculum
import com.example.domain.model.GameState
import kotlin.random.Random

/** The academy a new career starts with: Year 1, Fall, Week 1, a full four-class corps. */
object StarterAcademy {
    const val CADETS_PER_CLASS = 16

    fun create(seed: Long = System.currentTimeMillis()): GameState {
        val rng = Random(seed)
        var n = 0
        // A full corps of 100, shaped by attrition: larger junior classes, smaller senior ones
        val sizes = ChainOfCommand.classSizesAtStart()
        val cadets = mutableListOf<com.example.domain.model.Cadet>()
        ClassYear.entries.forEach { year ->
            repeat(sizes.getValue(year)) { i ->
                val (co, sq) = ChainOfCommand.placement(cadets.filter { it.classYear == year })
                val c = CadetFactory.create(rng, "c${++n}", year, co, taken = cadets.map { it.lastName }.toSet()).copy(squad = sq)
                // Upperclassmen chose long ago; about half the Yearlings have too.
                val settled = year.ordinal >= ClassYear.SECOND_CLASS.ordinal || (year == ClassYear.YEARLING && i % 2 == 0)
                cadets += if (settled) c.copy(specialty = c.declared ?: SpecialtyRules.preference(c, rng), declared = null) else c
            }
        }
        val start = GameState(
            // The starting classes count from where they stand today; Aegis Command judges from Year 4.
            academy = AcademyState(appointmentsPending = true, sortingPending = true, rngSeed = rng.nextLong(), classSizes = mapOf(1 to sizes.getValue(ClassYear.FIRSTIE), 2 to sizes.getValue(ClassYear.SECOND_CLASS), 3 to sizes.getValue(ClassYear.YEARLING), 4 to sizes.getValue(ClassYear.PLEBE))),
            curriculum = Curriculum(),
            cadets = cadets
        )
        // A full staff of ordinary officers, a few applicants, and a first few letters on the desk
        val staffed = start.copy(academy = StaffRules.refreshApplicants(start.academy.copy(staff = StaffRules.initial(rng)), rng))
        return Inbox.arrive(staffed, rng, 2)
    }
}
