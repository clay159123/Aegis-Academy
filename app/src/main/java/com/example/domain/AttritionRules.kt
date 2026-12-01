package com.example.domain

import com.example.domain.model.AcademyState
import com.example.domain.model.Attribute
import com.example.domain.model.Building
import com.example.domain.model.Cadet
import com.example.domain.model.ClassYear
import com.example.domain.model.GameState
import com.example.domain.model.ReportLine
import com.example.domain.model.ReportTone
import com.example.domain.model.Rigor
import com.example.domain.model.WaverReason
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Attrition. Most losses come in plebe year. Cadets first waver (with a reason) and the Superintendent can
 * intervene; medical discharges come without warning. Aiming for about 60% of each entering class to graduate.
 */
object AttritionRules {
    /** How likely each class year is to start doubting, relative to plebes. */
    fun yearFactor(y: ClassYear) = when (y) { ClassYear.PLEBE -> 1.0; ClassYear.YEARLING -> 0.45; ClassYear.SECOND_CLASS -> 0.25; ClassYear.FIRSTIE -> 0.12 }

    const val MAX_WAVER_WEEKS = 4
    const val DENIAL_WAVER_PCT = 35

    data class Week(val cadets: List<Cadet>, val departed: List<Pair<Cadet, String>>, val lines: List<ReportLine>)

    fun weekly(cadets: List<Cadet>, a: AcademyState, rigor: Rigor, rng: Random, steadiness: (Cadet) -> Double = { 1.0 }): Week {
        val lines = mutableListOf<ReportLine>()
        val departed = mutableListOf<Pair<Cadet, String>>()
        val infirmary = CampusRules.tier(a, Building.INFIRMARY)
        val medicalP = 0.0006 * when (rigor) { Rigor.RELAXED -> 0.6; Rigor.STANDARD -> 1.0; Rigor.DEMANDING -> 2.0 } * (1.0 - infirmary * 0.15)
        val resolve = CampusRules.resignationFactor(a)
        val kept = cadets.mapNotNull { c ->
            if (rng.nextDouble() < medicalP) {
                departed += c to "was medically discharged after a training injury"
                return@mapNotNull null
            }
            val w = c.wavering
            if (w != null) {
                val weeks = c.waverWeeks + 1
                val quitP = ((0.3 + (55 - c.morale) * 0.006) * resolve).coerceIn(0.1, 0.65)
                val steadyP = if (c.morale >= 65) 0.3 else 0.1
                val r = rng.nextDouble()
                when {
                    r < quitP || (weeks >= MAX_WAVER_WEEKS && c.morale < 50) -> {
                        departed += c to "resigned (${w.title.lowercase()})"
                        null
                    }
                    r < quitP + steadyP || weeks >= MAX_WAVER_WEEKS -> {
                        lines += ReportLine(ReportTone.GOOD, "${c.formalName} has steadied and will stay.")
                        c.copy(wavering = null, waverWeeks = 0)
                    }
                    else -> c.copy(waverWeeks = weeks)
                }
            } else {
                val f = yearFactor(c.classYear)
                val pressure = steadiness(c) * f * (0.013 + (62 - c.morale).coerceAtLeast(0.0) * 0.0012 + (c.fatigue - 55).coerceAtLeast(0.0) * 0.0008)
                val r = rng.nextDouble()
                val reason = when {
                    r < pressure -> if (c.classYear == ClassYear.PLEBE && rng.nextInt(100) < 40) WaverReason.HOMESICK else WaverReason.PRESSURE
                    r < pressure + 0.0015 -> WaverReason.PERSONAL
                    else -> null
                }
                if (reason != null) {
                    lines += ReportLine(ReportTone.WARN, "${c.formalName} (${c.classYear.title}) is wavering: ${reason.detail}.")
                    c.copy(wavering = reason, waverWeeks = 0)
                } else c
            }
        }
        return Week(kept, departed, lines)
    }

    fun wavering(state: GameState) = state.cadets.filter { it.wavering != null }

    // ---------- Interventions ----------

    fun talkChance(c: Cadet): Double =
        (0.4 + (c.morale - 50) / 150.0 + (c.discipline - 50) / 200.0 - if (c.wavering == WaverReason.PERSONAL) 0.15 else 0.0).coerceIn(0.1, 0.85)

    const val TALK_MORALE = 8.0
    const val LIGHTEN_FATIGUE = 25.0
    const val LIGHTEN_MORALE = 6.0
    const val LIGHTEN_TRAINING_COST = 1.5

    private fun GameState.update(id: String, f: (Cadet) -> Cadet) = copy(cadets = cadets.map { if (it.id == id) f(it) else it })

    /** A heart-to-heart. Uses a mentoring session; once a week per cadet. */
    fun talk(state: GameState, id: String): AcademyActions.Outcome {
        val c = state.cadet(id) ?: return AcademyActions.Outcome.Refused("That cadet is no longer at the academy.")
        if (c.wavering == null) return AcademyActions.Outcome.Refused("${c.formalName} isn't thinking of leaving.")
        val a = state.academy
        if (a.mentorshipsLeft <= 0) return AcademyActions.Outcome.Refused("No mentoring sessions left this week.")
        if (c.counseledTurn == a.turn) return AcademyActions.Outcome.Refused("You've already talked with ${c.formalName} this week.")
        val reached = Random(a.rngSeed xor (id.hashCode().toLong() shl 7) xor a.turn.toLong()).nextDouble() < talkChance(c)
        val next = state.update(id) {
            if (reached) it.copy(wavering = null, waverWeeks = 0, counseledTurn = a.turn, morale = (it.morale + TALK_MORALE).coerceAtMost(100.0))
            else it.copy(counseledTurn = a.turn)
        }.let { it.copy(academy = it.academy.copy(mentorshipsLeft = a.mentorshipsLeft - 1)) }
        return AcademyActions.Outcome.Ok(next,
            if (reached) "You got through to ${c.formalName}. He'll stay." else "${c.formalName} listened, but he's still unsure.")
    }

    /** An excused week (or compassionate leave): rest and relief, at the cost of missed training. */
    fun lightenLoad(state: GameState, id: String): AcademyActions.Outcome {
        val c = state.cadet(id) ?: return AcademyActions.Outcome.Refused("That cadet is no longer at the academy.")
        val w = c.wavering ?: return AcademyActions.Outcome.Refused("${c.formalName} isn't thinking of leaving.")
        if (w == WaverReason.SPECIALTY) return AcademyActions.Outcome.Refused("Rest won't fix this. He wants his specialty.")
        val next = state.update(id) { x ->
            var y = x.copy(wavering = null, waverWeeks = 0, fatigue = (x.fatigue - LIGHTEN_FATIGUE).coerceAtLeast(0.0), morale = (x.morale + LIGHTEN_MORALE).coerceAtMost(100.0))
            Attribute.entries.forEach { at -> y = y.withAttr(at, y.attr(at) - LIGHTEN_TRAINING_COST) }
            y
        }
        return AcademyActions.Outcome.Ok(next,
            if (w == WaverReason.PERSONAL) "${c.formalName} was granted compassionate leave and will return." else "${c.formalName} was given an excused week to recover.")
    }

    /** Reverse a denial: grant the specialty he wanted. */
    fun grantDenied(state: GameState, id: String): AcademyActions.Outcome {
        val c = state.cadet(id) ?: return AcademyActions.Outcome.Refused("That cadet is no longer at the academy.")
        val sp = c.deniedSpecialty ?: return AcademyActions.Outcome.Refused("He has no refused specialty to grant.")
        return AcademyActions.Outcome.Ok(
            state.update(id) { it.copy(specialty = sp, declared = null, deniedSpecialty = null, wavering = null, waverWeeks = 0, morale = (it.morale + 8.0).coerceAtMost(100.0)) },
            "You reconsidered: ${c.formalName} is approved for ${sp.title}."
        )
    }

    // ---------- Aegis Command's review of graduation rates ----------

    /** Classes are judged from the first one to enter under the Superintendent (graduating Year 4). */
    const val REVIEW_FROM_YEAR = 4

    fun retentionVerdict(rate: Double): Pair<Int, String> = when {
        rate < 0.45 -> -8 to "Aegis Command is troubled by how many cadets this class lost."
        rate < 0.50 -> -3 to "Aegis Command notes a heavy washout rate."
        rate <= 0.75 -> 5 to "Aegis Command commends the class: rigorous, and well led."
        rate <= 0.85 -> 0 to "Aegis Command finds the class's retention unremarkable."
        else -> -4 to "Aegis Command wonders whether the academy's standards are slipping."
    }

    fun classLine(year: Int, graduates: Int, entered: Int): ReportLine =
        ReportLine(ReportTone.NEUTRAL, "The Class of Year $year: $graduates of $entered plebes reached graduation (${(100.0 * graduates / entered).roundToInt()}%).")
}
