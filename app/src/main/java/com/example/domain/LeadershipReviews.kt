package com.example.domain

import com.example.domain.model.BilletLapse
import com.example.domain.model.BilletReview
import com.example.domain.model.BilletVerdict
import com.example.domain.model.GameState
import com.example.domain.model.ReportLine
import com.example.domain.model.ReportTone
import kotlin.math.roundToInt

/**
 * Billet reviews: when a cadet in a leadership position slips (conduct, academics, or plain poor
 * performance) his case comes to the Superintendent's desk with the staff's advice: keep, warn or relieve.
 */
object LeadershipReviews {
    /** Demerits this term that bring a warning, and that bring a recommendation to relieve. */
    const val WARN_DEMERITS = 6
    const val RELIEVE_DEMERITS = 10
    /** At midterm, a holder below this fit is reviewed when a free cadet would do markedly better. */
    const val POOR_FIT = 35.0
    const val BETTER_BY = 15.0

    const val WARN_DISCIPLINE = 4.0
    const val WARN_MORALE = 5.0
    const val RELIEVE_MORALE = 12.0
    const val KEEP_HONOR = 1.0
    const val RELIEVE_HONOR = 1.0

    /**
     * Opens reviews for this week's lapses by billet holders. [midterm] adds the performance check.
     * A cadet has at most one open review per billet; a worse lapse replaces a milder one.
     */
    fun flag(before: GameState, state: GameState, midterm: Boolean): Pair<GameState, List<ReportLine>> {
        val open = state.academy.billetReviews.filter { state.academy.billets[it.billet] == it.cadetId }
        val reviews = open.toMutableList()
        val lines = mutableListOf<ReportLine>()
        val holders = state.academy.billets.values.toSet()
        fun raise(r: BilletReview) {
            val existing = reviews.indexOfFirst { it.cadetId == r.cadetId && it.billet == r.billet }
            if (existing >= 0 && reviews[existing].advice.ordinal >= r.advice.ordinal) return
            if (existing >= 0) reviews[existing] = r else reviews += r
            val c = state.cadet(r.cadetId) ?: return
            lines += ReportLine(ReportTone.WARN, "Leadership review: ${c.formalName}, ${r.billet.title} (${r.reason}). Advice: ${r.advice.title.lowercase()}.")
        }
        state.academy.billets.forEach { (b, id) ->
            val c = state.cadet(id) ?: return@forEach
            val was = before.cadet(id)
            val wasDemerits = was?.demerits ?: 0
            when {
                wasDemerits < RELIEVE_DEMERITS && c.demerits >= RELIEVE_DEMERITS ->
                    raise(BilletReview(id, b, BilletLapse.CONDUCT, "${c.demerits} demerits this term", BilletVerdict.RELIEVE))
                wasDemerits < WARN_DEMERITS && c.demerits >= WARN_DEMERITS ->
                    raise(BilletReview(id, b, BilletLapse.CONDUCT, "${c.demerits} demerits this term", BilletVerdict.WARN))
            }
            if (was != null && !was.onProbation && c.onProbation)
                raise(BilletReview(id, b, BilletLapse.ACADEMIC, "placed on academic probation", BilletVerdict.RELIEVE))
            if (midterm) {
                val fit = ChainOfCommand.fit(b.role, c)
                val better = ChainOfCommand.candidates(state.cadets, b).firstOrNull { it.id !in holders }
                if (fit < POOR_FIT && better != null && ChainOfCommand.fit(b.role, better) >= fit + BETTER_BY)
                    raise(BilletReview(id, b, BilletLapse.PERFORMANCE,
                        "fit only ${fit.roundToInt()}; ${better.formalName} would bring ${ChainOfCommand.fit(b.role, better).roundToInt()}", BilletVerdict.RELIEVE))
            }
        }
        return state.copy(academy = state.academy.copy(billetReviews = reviews)) to lines
    }

    /** Drops reviews whose cadet no longer holds that billet. */
    fun prune(state: GameState): GameState = state.copy(academy = state.academy.copy(
        billetReviews = state.academy.billetReviews.filter { state.academy.billets[it.billet] == it.cadetId }))

    private fun GameState.update(id: String, f: (com.example.domain.model.Cadet) -> com.example.domain.model.Cadet) = copy(cadets = cadets.map { if (it.id == id) f(it) else it })

    /** Settles a billet review with [verdict]. */
    fun settle(state: GameState, index: Int, verdict: BilletVerdict): AcademyActions.Outcome {
        val r = state.academy.billetReviews.getOrNull(index) ?: return AcademyActions.Outcome.Refused("That review is closed.")
        val rest = state.academy.billetReviews.filterIndexed { i, _ -> i != index }
        val a = state.academy.copy(billetReviews = rest)
        val c = state.cadet(r.cadetId)
        if (c == null || state.academy.billets[r.billet] != r.cadetId) return AcademyActions.Outcome.Ok(state.copy(academy = a), "Review closed.")
        val lapse = r.cause != BilletLapse.PERFORMANCE
        return when (verdict) {
            BilletVerdict.KEEP -> AcademyActions.Outcome.Ok(
                state.copy(academy = if (lapse) a.copy(honor = (a.honor - KEEP_HONOR).coerceAtLeast(0.0)) else a),
                "${c.formalName} stays on as ${r.billet.title}."
            )
            BilletVerdict.WARN -> AcademyActions.Outcome.Ok(
                state.copy(academy = a).update(c.id) { it.copy(discipline = (it.discipline + WARN_DISCIPLINE).coerceAtMost(100.0), morale = (it.morale - WARN_MORALE).coerceAtLeast(0.0)) },
                "${c.formalName} was formally warned. He keeps the ${r.billet.title} billet."
            )
            BilletVerdict.RELIEVE -> {
                val relieved = state.copy(academy = a.copy(
                    billets = a.billets - r.billet,
                    honor = if (r.cause == BilletLapse.CONDUCT) (a.honor + RELIEVE_HONOR).coerceAtMost(100.0) else a.honor
                )).update(c.id) { it.copy(morale = (it.morale - RELIEVE_MORALE).coerceAtLeast(0.0)) }
                val (settled, notes) = ChainOfCommand.settle(state, relieved)
                AcademyActions.Outcome.Ok(settled, (listOf("${c.formalName} was relieved as ${r.billet.title}. The billet is open.") + notes).joinToString(" "))
            }
        }
    }
}
