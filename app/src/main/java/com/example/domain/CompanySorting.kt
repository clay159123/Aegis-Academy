package com.example.domain

import com.example.domain.model.Cadet
import com.example.domain.model.ClassYear
import com.example.domain.model.Company
import com.example.domain.model.GameState
import kotlin.math.ceil

/**
 * Sorting the incoming plebes into companies at the start of each year. Each plebe suits some companies
 * better than others (by the pillar each company is known for); the Superintendent decides.
 */
object CompanySorting {
    fun plebes(state: GameState) = state.cadets.filter { it.classYear == ClassYear.PLEBE }

    fun bestFit(c: Cadet): Company = Company.entries.maxBy { it.fit(c) }

    /** The most plebes one company should take, so companies stay close in size. */
    fun cap(state: GameState): Int = ceil(plebes(state).size / 4.0).toInt() + 2

    /** A balanced sort: the plebes with the clearest preference choose first. */
    fun recommend(state: GameState): Map<String, Company> {
        val cap = cap(state)
        val counts = Company.entries.associateWith { 0 }.toMutableMap()
        val out = mutableMapOf<String, Company>()
        plebes(state).sortedByDescending { c ->
            val f = Company.entries.map { it.fit(c) }.sortedDescending()
            f[0] - f[1]
        }.forEach { c ->
            val co = Company.entries.sortedByDescending { it.fit(c) }.first { counts.getValue(it) < cap }
            out[c.id] = co
            counts[co] = counts.getValue(co) + 1
        }
        return out
    }

    /** Places the plebes, then balances squads within each company. */
    fun confirm(state: GameState, placement: Map<String, Company>): AcademyActions.Outcome {
        val ps = plebes(state)
        if (ps.any { it.id !in placement }) return AcademyActions.Outcome.Refused("Every plebe needs a company.")
        val cap = cap(state)
        Company.entries.forEach { co ->
            if (placement.values.count { it == co } > cap) return AcademyActions.Outcome.Refused("${co.title} Company can take at most $cap plebes.")
        }
        var cadets = state.cadets.map { c -> placement[c.id]?.let { c.copy(company = it) } ?: c }
        // Squads: plebes fill the smaller squad of their company
        val staff = ChainOfCommand.staffIds(state.academy)
        val upper = cadets.filter { it.classYear != ClassYear.PLEBE && it.id !in staff }
        val placed = mutableListOf<Cadet>()
        cadets.filter { it.classYear == ClassYear.PLEBE }.forEach { p ->
            val pool = upper + placed
            val sq = (1..2).minBy { s -> pool.count { it.company == p.company && it.squad == s } }
            placed += p.copy(squad = sq)
        }
        val byId = placed.associateBy { it.id }
        cadets = cadets.map { byId[it.id] ?: it }
        val matched = ps.count { placement[it.id] == bestFit(it) }
        return AcademyActions.Outcome.Ok(
            state.copy(cadets = cadets, academy = state.academy.copy(sortingPending = false)),
            "The plebes are sorted: $matched of ${ps.size} placed in their best-fit company."
        )
    }
}
