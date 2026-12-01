package com.example.domain

import com.example.domain.model.AcademyState
import com.example.domain.model.Cadet
import com.example.domain.model.Company
import com.example.domain.model.ReportLine
import com.example.domain.model.ReportTone
import kotlin.random.Random

/**
 * The intramural competition: four events a term (Midterm Inspection, Field Day, final exams and conduct),
 * points 10/6/3/0 by place. The year's leader is named Honor Company and adds a streamer to its guidon.
 */
object Intramurals {
    val POINTS = listOf(10, 6, 3, 0)
    const val FIELD_DAY_WEEK = 9

    private fun List<Cadet>.of(co: Company) = filter { it.company == co }
    private fun avg(list: List<Cadet>, f: (Cadet) -> Double) = if (list.isEmpty()) 0.0 else list.sumOf(f) / list.size

    /** Companies best first by [score]. */
    private fun rank(cadets: List<Cadet>, score: (List<Cadet>) -> Double): List<Company> =
        Company.entries.sortedByDescending { score(cadets.of(it)) }

    fun inspection(cadets: List<Cadet>) = rank(cadets) { l -> avg(l) { it.discipline } + avg(l) { it.morale } * 0.2 }
    fun fieldDay(cadets: List<Cadet>, rng: Random) = rank(cadets) { l -> avg(l) { it.fitness * 0.55 + it.tactics * 0.45 } + rng.nextDouble(-4.0, 4.0) }
    fun exams(cadets: List<Cadet>, scores: Map<String, Double>) = rank(cadets) { l -> avg(l) { scores[it.id] ?: it.academics } }
    fun conduct(cadets: List<Cadet>) = rank(cadets) { l -> -avg(l) { it.demerits.toDouble() } }

    /** Adds an event's points and returns the briefing line. */
    fun score(a: AcademyState, event: String, ranking: List<Company>): Pair<AcademyState, ReportLine> {
        val pts = a.companyPoints.toMutableMap()
        ranking.forEachIndexed { i, co -> pts[co] = (pts[co] ?: 0) + POINTS[i] }
        val first = ranking[0]
        val standings = Company.entries.sortedByDescending { pts[it] ?: 0 }.joinToString(", ") { "${it.title} ${pts[it] ?: 0}" }
        return a.copy(companyPoints = pts) to ReportLine(ReportTone.NEUTRAL,
            "$event: ${first.title} ${first.nickname} took first, ${ranking[1].title} second. Standings: $standings.")
    }

    /** The year's Honor Company: most points, ties broken by the stronger corps. */
    fun leader(a: AcademyState, cadets: List<Cadet>): Company =
        Company.entries.maxWith(compareBy<Company> { a.companyPoints[it] ?: 0 }.thenBy { co -> avg(cadets.of(co)) { it.overall } })
}
