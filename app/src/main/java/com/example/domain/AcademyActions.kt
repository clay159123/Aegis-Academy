package com.example.domain

import com.example.domain.model.Attribute
import com.example.domain.model.Billet
import com.example.domain.model.ClassYear
import com.example.domain.model.Curriculum
import com.example.domain.model.GameState
import com.example.domain.model.Pillar
import com.example.domain.model.ReportLine
import com.example.domain.model.Rigor

/** The Superintendent's direct orders between turns. Each returns the new state, or a reason it can't be done. */
object AcademyActions {

    sealed interface Outcome {
        data class Ok(val state: GameState, val message: String, val lines: List<ReportLine> = emptyList()) : Outcome
        data class Refused(val reason: String) : Outcome
    }

    const val MENTOR_GAIN = 2.5
    const val MENTOR_MORALE = 6.0

    fun setHours(state: GameState, pillar: Pillar, hours: Int): GameState {
        val clamped = hours.coerceIn(0, Curriculum.MAX_PILLAR_HOURS)
        val others = state.curriculum.totalHours - state.curriculum.hoursFor(pillar)
        val allowed = clamped.coerceAtMost(Curriculum.MAX_TOTAL_HOURS - others)
        return state.copy(curriculum = state.curriculum.copy(hours = state.curriculum.hours + (pillar to allowed)))
    }

    fun setUniform(state: GameState, u: com.example.domain.model.UniformConfig): GameState = state.copy(uniform = u)

    fun setRigor(state: GameState, rigor: Rigor): GameState = state.copy(curriculum = state.curriculum.copy(rigor = rigor))

    fun mentor(state: GameState, cadetId: String, focus: Attribute): Outcome {
        val cadet = state.cadet(cadetId) ?: return Outcome.Refused("That cadet is no longer at the academy.")
        if (state.academy.mentorshipsLeft <= 0) return Outcome.Refused("No mentoring sessions left this week.")
        if (cadet.lastMentoredTurn == state.academy.turn) return Outcome.Refused("${cadet.formalName} has already been mentored this week.")
        val gain = MENTOR_GAIN * cadet.potential * AcademySimulationEngine.headroom(cadet.attr(focus))
        val updated = cadet.withAttr(focus, cadet.attr(focus) + gain)
            .copy(morale = (cadet.morale + MENTOR_MORALE).coerceAtMost(100.0), lastMentoredTurn = state.academy.turn)
        return Outcome.Ok(
            state.copy(
                cadets = state.cadets.map { if (it.id == cadetId) updated else it },
                academy = state.academy.copy(mentorshipsLeft = state.academy.mentorshipsLeft - 1)
            ),
            "Mentored ${cadet.formalName} in ${focus.title} (+${"%.1f".format(gain)})."
        )
    }

    /** Who may hold a billet: firsties, or second classmen when no firstie is available. */
    fun eligibleFor(state: GameState, billet: Billet) = state.cadets.filter { c ->
        (billet.company == null || c.company == billet.company) &&
            (c.classYear == ClassYear.FIRSTIE || c.classYear == ClassYear.SECOND_CLASS)
    }.sortedWith(compareByDescending<com.example.domain.model.Cadet> { it.classYear.ordinal }.thenByDescending { it.leadership })

    fun appoint(state: GameState, billet: Billet, cadetId: String): Outcome {
        val cadet = state.cadet(cadetId) ?: return Outcome.Refused("That cadet is no longer at the academy.")
        if (cadet !in eligibleFor(state, billet)) return Outcome.Refused("${cadet.formalName} is not eligible for ${billet.title}.")
        if (cadet.onProbation) return Outcome.Refused("Cadets on academic probation can't hold a billet.")
        // A cadet holds one billet at a time.
        val billets = state.academy.billets.filterValues { it != cadetId } + (billet to cadetId)
        return Outcome.Ok(state.copy(academy = state.academy.copy(billets = billets)), "${cadet.formalName} appointed ${billet.title}.")
    }

    fun vacate(state: GameState, billet: Billet): GameState =
        state.copy(academy = state.academy.copy(billets = state.academy.billets - billet))

    fun resolveDilemma(state: GameState, choiceIndex: Int): Outcome {
        val pending = Dilemmas.decode(state.academy.pendingDilemmaId, state)
            ?: return Outcome.Refused("No decision is waiting.")
        val choice = pending.dilemma.choices.getOrNull(choiceIndex) ?: return Outcome.Refused("Unknown option.")
        if (choice.cost > 0 && state.academy.treasury < choice.cost) return Outcome.Refused("The treasury can't cover ${choice.cost}.")
        val (after, lines) = choice.apply(state, pending.cadet?.id)
        return Outcome.Ok(after.copy(academy = after.academy.copy(pendingDilemmaId = null)), pending.dilemma.title, lines)
    }
}
