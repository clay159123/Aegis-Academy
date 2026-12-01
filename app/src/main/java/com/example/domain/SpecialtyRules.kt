package com.example.domain

import com.example.domain.model.Attribute
import com.example.domain.model.Cadet
import com.example.domain.model.ClassYear
import com.example.domain.model.GameState
import com.example.domain.model.ReportLine
import com.example.domain.model.ReportTone
import com.example.domain.model.Specialty
import kotlin.random.Random

/**
 * Specialties: cadets declare (some at enrollment, most during Plebe or Yearling year), the Superintendent
 * approves or denies, and anyone still undeclared at the end of Yearling year lands on the desk with a
 * recommendation.
 */
object SpecialtyRules {
    const val GROWTH_BOOST = 1.10
    const val APPROVE_MORALE = 5.0
    const val DENY_MORALE = 8.0
    const val OVERDUE_MORALE = 5.0
    const val ENROLL_DECLARED_PCT = 25

    /** Weekly chance an undeclared cadet declares, by class year. */
    private fun declareChance(y: ClassYear) = when (y) { ClassYear.PLEBE -> 0.02; ClassYear.YEARLING -> 0.06; else -> 0.1 }

    /** What a cadet asks for: usually his best fit, sometimes a specialty he simply wants. */
    fun preference(c: Cadet, rng: Random): Specialty =
        if (rng.nextInt(100) < 70) c.bestSpecialty else Specialty.entries[rng.nextInt(Specialty.entries.size)]

    fun growthBoost(c: Cadet, a: Attribute): Double = if (c.specialty?.keyAttributes?.contains(a) == true) GROWTH_BOOST else 1.0

    /** Weekly declarations. */
    fun declare(cadets: List<Cadet>, rng: Random): Pair<List<Cadet>, List<ReportLine>> {
        var n = 0
        val out = cadets.map { c ->
            if (c.specialty == null && c.declared == null && !c.specialtyOverdue && rng.nextDouble() < declareChance(c.classYear)) {
                n++; c.copy(declared = preference(c, rng))
            } else c
        }
        val lines = if (n == 0) emptyList() else listOf(ReportLine(ReportTone.NEUTRAL, "$n ${if (n == 1) "cadet has" else "cadets have"} declared a specialty and await your approval."))
        return out to lines
    }

    /** At the end of Yearling year: anyone with no specialty and no declaration is flagged. */
    fun flagOverdue(c: Cadet): Cadet =
        if (c.classYear == ClassYear.YEARLING && c.specialty == null && c.declared == null) c.copy(specialtyOverdue = true) else c

    fun pending(state: GameState) = state.cadets.filter { it.declared != null }
    fun overdue(state: GameState) = state.cadets.filter { it.specialtyOverdue }

    private fun GameState.update(id: String, f: (Cadet) -> Cadet) = copy(cadets = cadets.map { if (it.id == id) f(it) else it })

    fun approve(state: GameState, id: String): AcademyActions.Outcome {
        val c = state.cadet(id) ?: return AcademyActions.Outcome.Refused("That cadet is no longer at the academy.")
        val sp = c.declared ?: return AcademyActions.Outcome.Refused("No declaration is waiting.")
        return AcademyActions.Outcome.Ok(
            state.update(id) { it.copy(specialty = sp, declared = null, specialtyOverdue = false, morale = (it.morale + APPROVE_MORALE).coerceAtMost(100.0)) },
            "${c.formalName} approved for ${sp.title}."
        )
    }

    fun deny(state: GameState, id: String): AcademyActions.Outcome {
        val c = state.cadet(id) ?: return AcademyActions.Outcome.Refused("That cadet is no longer at the academy.")
        val sp = c.declared ?: return AcademyActions.Outcome.Refused("No declaration is waiting.")
        return AcademyActions.Outcome.Ok(
            state.update(id) { it.copy(declared = null, morale = (it.morale - DENY_MORALE).coerceAtLeast(0.0)) },
            "${c.formalName}'s request for ${sp.title} was denied. He may declare again."
        )
    }

    /** Settles an overdue cadet by assigning a specialty. Assigning against his best fit costs a little morale. */
    fun assign(state: GameState, id: String, sp: Specialty): AcademyActions.Outcome {
        val c = state.cadet(id) ?: return AcademyActions.Outcome.Refused("That cadet is no longer at the academy.")
        val hit = if (sp == c.bestSpecialty) 0.0 else 3.0
        return AcademyActions.Outcome.Ok(
            state.update(id) { it.copy(specialty = sp, declared = null, specialtyOverdue = false, morale = (it.morale - hit).coerceAtLeast(0.0)) },
            "${c.formalName} assigned to ${sp.title}."
        )
    }

    const val SEPARATE_PRESTIGE = 2

    /** Separates a cadet who never chose a path. */
    fun separate(state: GameState, id: String): AcademyActions.Outcome {
        val c = state.cadet(id) ?: return AcademyActions.Outcome.Refused("That cadet is no longer at the academy.")
        val a = state.academy
        return AcademyActions.Outcome.Ok(
            state.copy(
                cadets = state.cadets.filterNot { it.id == id },
                academy = a.copy(
                    prestige = (a.prestige - SEPARATE_PRESTIGE).coerceAtLeast(0),
                    billets = a.billets.filterValues { it != id },
                    reviews = a.reviews.filter { it.cadetId != id }
                )
            ),
            "${c.formalName} was separated from the academy."
        )
    }
}
