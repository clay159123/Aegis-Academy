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
        val cadets = ClassYear.entries.flatMap { year ->
            List(CADETS_PER_CLASS) { i ->
                val c = CadetFactory.create(rng, "c${++n}", year, Company.entries[i % Company.entries.size])
                // Upperclassmen chose long ago; about half the Yearlings have too.
                val settled = year.ordinal >= ClassYear.SECOND_CLASS.ordinal || (year == ClassYear.YEARLING && i % 2 == 0)
                if (settled) c.copy(specialty = c.declared ?: SpecialtyRules.preference(c, rng), declared = null) else c
            }
        }
        // Seat the strongest firsties in the starting billets so the corps has leaders on day one.
        val firsties = cadets.filter { it.classYear == ClassYear.FIRSTIE }.sortedByDescending { it.leadership }
        val billets = mutableMapOf<Billet, String>()
        firsties.firstOrNull()?.let { billets[Billet.FIRST_CAPTAIN] = it.id }
        Billet.entries.filter { it.company != null }.forEach { b ->
            firsties.firstOrNull { it.company == b.company && it.id !in billets.values }?.let { billets[b] = it.id }
        }
        return GameState(
            // The starting classes count from where they stand today; Aegis Command judges from Year 4.
            academy = AcademyState(billets = billets, rngSeed = rng.nextLong(), classSizes = (1..4).associateWith { CADETS_PER_CLASS }),
            curriculum = Curriculum(),
            cadets = cadets
        )
    }
}
