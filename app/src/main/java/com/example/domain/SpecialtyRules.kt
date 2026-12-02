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
    /** Declaration Day: the week each term when cadets declare their specialties, all at once. */
    const val DECLARATION_WEEK = 3

    private fun declareChance(y: ClassYear) = when (y) { ClassYear.PLEBE -> 0.2; ClassYear.YEARLING -> 0.5; else -> 0.75 }

    /** What a cadet asks for: usually his best fit, sometimes a specialty he simply wants. */
    fun preference(c: Cadet, rng: Random): Specialty =
        if (rng.nextInt(100) < 70) c.bestSpecialty else Specialty.entries[rng.nextInt(Specialty.entries.size)]

    fun growthBoost(c: Cadet, a: Attribute): Double = if (c.specialty?.keyAttributes?.contains(a) == true) GROWTH_BOOST else 1.0

    /** Declaration Day: undeclared cadets who are ready declare together, once a term. */
    fun declare(cadets: List<Cadet>, rng: Random): Pair<List<Cadet>, List<ReportLine>> {
        var n = 0
        val out = cadets.map { c ->
            if (c.specialty == null && c.declared == null && !c.specialtyOverdue && rng.nextDouble() < declareChance(c.classYear)) {
                n++; c.copy(declared = preference(c, rng))
            } else c
        }
        val lines = if (n == 0) listOf(ReportLine(ReportTone.NEUTRAL, "Declaration Day: no new specialty declarations this term."))
            else listOf(ReportLine(ReportTone.WARN, "Declaration Day: $n ${if (n == 1) "cadet has" else "cadets have"} declared a specialty and await your approval."))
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
        val a = state.academy
        val doubts = Random(a.rngSeed xor (id.hashCode().toLong() shl 3) xor a.turn.toLong()).nextInt(100) < AttritionRules.DENIAL_WAVER_PCT
        return AcademyActions.Outcome.Ok(
            state.update(id) {
                it.copy(declared = null, morale = (it.morale - DENY_MORALE).coerceAtLeast(0.0), deniedSpecialty = sp,
                    wavering = if (doubts && it.wavering == null) com.example.domain.model.WaverReason.SPECIALTY else it.wavering,
                    waverWeeks = if (doubts && it.wavering == null) 0 else it.waverWeeks)
            },
            if (doubts) "${c.formalName}'s request for ${sp.title} was denied. He took it hard and is thinking of leaving."
            else "${c.formalName}'s request for ${sp.title} was denied. He may declare again."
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

    const val COUNSEL_AGREE_MORALE = 2.0
    const val COUNSEL_REFUSE_MORALE = 2.0

    /**
     * Chance a cadet who declared [c.declared] agrees to switch to [toward] after a talk: the worse his own
     * choice suits him compared with yours, the stronger your case; a content cadet listens more readily.
     */
    fun persuadeChance(c: Cadet, toward: Specialty): Double {
        val asked = c.declared ?: return 0.0
        if (asked == toward) return 0.0
        val case = (toward.fit(c) - asked.fit(c)) / 30.0
        return (0.35 + case + (c.morale - 50) / 200.0).coerceIn(0.1, 0.9)
    }

    /** Talk with a cadet about his declaration. Uses a mentoring session; once a week per cadet. */
    fun counsel(state: GameState, id: String, toward: Specialty): AcademyActions.Outcome {
        val c = state.cadet(id) ?: return AcademyActions.Outcome.Refused("That cadet is no longer at the academy.")
        val asked = c.declared ?: return AcademyActions.Outcome.Refused("He has no declaration to discuss.")
        if (toward == asked) return AcademyActions.Outcome.Refused("He already asks for ${asked.title}.")
        val a = state.academy
        if (a.officeHours <= 0) return AcademyActions.Outcome.Refused("No office hours left this week.")
        if (c.counseledTurn == a.turn) return AcademyActions.Outcome.Refused("You've already talked with ${c.formalName} this week.")
        val roll = Random(a.rngSeed xor id.hashCode().toLong() xor (a.turn.toLong() shl 20)).nextDouble()
        val agreed = roll < persuadeChance(c, toward)
        val next = state.update(id) {
            if (agreed) it.copy(declared = toward, counseledTurn = a.turn, morale = (it.morale + COUNSEL_AGREE_MORALE).coerceAtMost(100.0))
            else it.copy(counseledTurn = a.turn, morale = (it.morale - COUNSEL_REFUSE_MORALE).coerceAtLeast(0.0))
        }.let { it.copy(academy = it.academy.copy(officeHours = a.officeHours - 1)) }
        return AcademyActions.Outcome.Ok(
            next,
            if (agreed) "${c.formalName} took your advice and now requests ${toward.title}."
            else "${c.formalName} heard you out but holds firm on ${asked.title}."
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
