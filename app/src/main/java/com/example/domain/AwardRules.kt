package com.example.domain

import com.example.domain.model.AcademyState
import com.example.domain.model.Award
import com.example.domain.model.AwardKind
import com.example.domain.model.AwardReview
import com.example.domain.model.Cadet
import com.example.domain.model.ClassYear
import com.example.domain.model.Company
import com.example.domain.model.GameState
import com.example.domain.model.MarksmanGrade
import com.example.domain.model.Pillar
import com.example.domain.model.ReportLine
import com.example.domain.model.ReportTone
import com.example.domain.model.ReviewCause
import com.example.domain.model.Rigor
import com.example.domain.model.Semester
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Awards: who is eligible for the board awards, the automatic awards at finals and the Spring
 * qualifications, conduct reviews, and the bonuses awards give.
 */
object AwardRules {
    const val REVIEW_DEMERITS = 10
    const val HONOR_CODE_TERMS = 3
    const val CANDIDATES_SHOWN = 6

    // ---------- Board awards ----------

    /** The Awards Board sits once a year, in the last week of the Spring term, before Commissioning. */
    fun boardInSession(a: AcademyState): Boolean =
        a.semester == com.example.domain.model.Semester.SPRING && a.week == AcademyState.WEEKS_PER_SEMESTER && !a.boardAdjourned

    fun allotment(a: AcademyState, award: Award): Int = award.annualMax + CampusRules.extraBoardAllotment(a, award)

    fun remaining(a: AcademyState, award: Award): Int = (allotment(a, award) - (a.boardUsed[award] ?: 0)).coerceAtLeast(0)

    /** The board's short list for [award], best first. */
    fun candidates(state: GameState, award: Award): List<Cadet> {
        val pool = state.cadets.filter { c -> award.repeatable || !c.holds(award) }
        return when (award) {
            Award.CADET_OF_THE_YEAR -> pool
                .filter { (it.classYear == ClassYear.FIRSTIE || it.classYear == ClassYear.SECOND_CLASS) && it.demerits <= 4 && !it.onProbation }
                .sortedByDescending { it.overall + it.leadership * 0.2 }
            Award.SUPERINTENDENTS_LAUREL -> pool
                .filter { !it.onProbation && it.academics >= 55 }
                .sortedByDescending { AcademySimulationEngine.examScore(it) }
            Award.COMMANDANTS_COMMENDATION -> pool
                .filter { it.demerits <= 2 && it.discipline >= 50 }
                .sortedByDescending { it.discipline + it.leadership }
            else -> emptyList()
        }.take(CANDIDATES_SHOWN)
    }

    /** Pins an award on a cadet and applies its bonuses. Used by the board and the automatic awards. */
    fun pin(state: GameState, cadetId: String, award: Award, grade: Int? = null): GameState {
        val cadets = state.cadets.map { c ->
            if (c.id != cadetId) c else {
                val now = c.awards[award] ?: 0
                val next = grade ?: if (award.repeatable) now + 1 else 1
                c.copy(awards = c.awards + (award to next), morale = (c.morale + award.moraleOnAward).coerceAtMost(100.0))
            }
        }
        val a = state.academy
        return state.copy(
            cadets = cadets,
            academy = a.copy(
                prestige = (a.prestige + award.prestigeOnAward).coerceIn(0, 1000),
                honor = (a.honor + award.honorOnAward).coerceIn(0.0, 100.0)
            )
        )
    }

    // ---------- Automatic awards ----------

    data class AutoResult(val state: GameState, val lines: List<ReportLine>)

    /**
     * Run at term finals, before Commissioning, so graduating Firsties receive theirs.
     * [examScores] are the marks just sat.
     */
    fun awardAtFinals(state: GameState, examScores: Map<String, Double>, rng: Random): AutoResult {
        var s = state
        val given = linkedMapOf<Award, Int>()
        fun give(c: Cadet, award: Award, grade: Int? = null) {
            s = pin(s, c.id, award, grade)
            given[award] = (given[award] ?: 0) + 1
        }
        val billetIds = s.academy.billets.values.toSet()
        val demanding = s.curriculum.rigor == Rigor.DEMANDING

        state.cadets.forEach { c0 ->
            val score = examScores[c0.id] ?: return@forEach
            if (score >= AcademySimulationEngine.DEANS_LIST_SCORE) give(c0, Award.DEANS_LIST)
            if (c0.id in billetIds) give(c0, Award.LEADERSHIP)
            if (demanding && c0.fatigue <= 60 && score >= AcademySimulationEngine.PROBATION_SCORE) give(c0, Award.IRON_CRUCIBLE)
            if (c0.fitness >= 70 && !c0.holds(Award.PHYSICAL_EXCELLENCE)) give(c0, Award.PHYSICAL_EXCELLENCE)
        }
        // Honor Code: two clean terms in a row
        s = s.copy(cadets = s.cadets.map { c -> if (c.id in examScores) c.copy(cleanTerms = if (c.demerits == 0) c.cleanTerms + 1 else 0) else c })
        s.cadets.filter { it.cleanTerms >= HONOR_CODE_TERMS && it.discipline >= 55 && !it.holds(Award.HONOR_CODE) }.forEach { give(it, Award.HONOR_CODE) }

        if (s.academy.semester == Semester.SPRING) {
            // Range qualification
            s.cadets.forEach { c ->
                val q = c.tactics * 0.6 + c.discipline * 0.4 + CampusRules.rangeBonus(s.academy) + rng.nextDouble(-6.0, 6.0)
                val grade = when { q >= 74 -> 3; q >= 63 -> 2; q >= 53 -> 1; else -> 0 }
                if (grade > (c.awards[Award.MARKSMANSHIP] ?: 0)) give(c, Award.MARKSMANSHIP, grade)
            }
            // Field qualification
            // Cadets whose schedule gives Field Doctrine at least 3 hours a week can qualify
            run {
                val ease = CampusRules.fieldBadgeEase(s.academy)
                s.cadets.filter { s.curriculum.hours(it.specialty, Pillar.FIELD_DOCTRINE) >= 3 && it.tactics >= 58 - ease && it.fitness >= 55 - ease && !it.holds(Award.FIELD_DOCTRINE) }.forEach { give(it, Award.FIELD_DOCTRINE) }
            }
            // Honor Company: the year's intramural champion, with a streamer for its guidon
            val staff = ChainOfCommand.staffIds(s.academy)
            val best: Company? = Intramurals.leader(s.academy, s.cadets.filter { it.id !in staff })
            if (best != null) {
                s.cadets.filter { it.company == best && it.id !in staff && !it.holds(Award.HONOR_COMPANY) }.forEach { give(it, Award.HONOR_COMPANY) }
                s = s.copy(academy = s.academy.copy(streamers = s.academy.streamers + (best to ((s.academy.streamers[best] ?: emptyList()) + s.academy.year))))
                val line = ReportLine(ReportTone.CEREMONY, "${best.title} Company, ${best.nickname}, won the intramural year with ${s.academy.companyPoints[best] ?: 0} points: named Honor Company for Year ${s.academy.year}, a new streamer for its guidon.")
                return AutoResult(s, summarize(given, exclude = setOf(Award.HONOR_COMPANY)) + line)
            }
        }
        return AutoResult(s, summarize(given))
    }

    private fun summarize(given: Map<Award, Int>, exclude: Set<Award> = emptySet()): List<ReportLine> {
        val parts = given.filterKeys { it !in exclude }.map { (a, n) -> "${a.title} ×$n" }
        return if (parts.isEmpty()) emptyList() else listOf(ReportLine(ReportTone.GOOD, "Awards earned: ${parts.joinToString(", ")}."))
    }

    // ---------- Conduct reviews ----------

    /**
     * Opens reviews for award holders whose conduct or standing slipped this week: demerits reaching
     * [REVIEW_DEMERITS], or a new academic probation. Each lapse is reviewed once.
     */
    fun flagReviews(before: GameState, state: GameState): Pair<GameState, List<ReportLine>> {
        val existing = state.academy.reviews.map { it.cadetId to it.award }.toSet()
        val new = mutableListOf<AwardReview>()
        state.cadets.forEach { c ->
            val was = before.cadet(c.id) ?: return@forEach
            val conductLapse = was.demerits < REVIEW_DEMERITS && c.demerits >= REVIEW_DEMERITS
            val academicLapse = !was.onProbation && c.onProbation
            c.awards.filterValues { it > 0 }.keys.forEach { award ->
                val reason = when (award.review) {
                    ReviewCause.CONDUCT -> if (conductLapse) "${c.demerits} demerits this term" else null
                    ReviewCause.ACADEMIC -> if (academicLapse) "placed on academic probation" else null
                    null -> null
                }
                if (reason != null && (c.id to award) !in existing) new += AwardReview(c.id, award, reason)
            }
        }
        if (new.isEmpty()) return state to emptyList()
        val lines = new.map { r ->
            val c = state.cadet(r.cadetId)!!
            ReportLine(ReportTone.WARN, "Conduct review: ${c.formalName}'s ${r.award.title} (${r.reason}).")
        }
        return state.copy(academy = state.academy.copy(reviews = state.academy.reviews + new)) to lines
    }

    /** Drops reviews for cadets who have left. */
    fun pruneReviews(state: GameState): GameState {
        val ids = state.cadets.map { it.id }.toSet()
        return state.copy(academy = state.academy.copy(reviews = state.academy.reviews.filter { it.cadetId in ids }))
    }

    /** The staff's advice on a conduct review: revoke for a serious lapse, let a first slip stand. */
    fun adviseRevoke(c: Cadet, r: AwardReview): Boolean =
        c.demerits >= REVIEW_DEMERITS + 2 || (r.award.review == ReviewCause.ACADEMIC && c.onProbation)

    const val REVOKE_HONOR = 2.0
    const val REVOKE_MORALE = 15.0
    const val STAND_HONOR = 1.0

    // ---------- Bonuses ----------

    /** Pride: a decorated cadet's morale settles higher, up to +4. */
    fun moraleBonus(c: Cadet): Double = c.awardCount.coerceAtMost(4).toDouble()

    /** Decorations worn at the Midterm Inspection: up to +8 points. */
    fun inspectionBonus(state: GameState): Double =
        (state.cadets.sumOf { it.awardCount } / 6.0).coerceAtMost(8.0)

    /** Prestige a graduating class brings from its decorations: board awards count most. */
    fun commissioningPrestige(graduates: List<Cadet>): Int = graduates.sumOf { c ->
        c.awards.filterValues { it > 0 }.keys.sumOf { if (it.isBoard) 1.0 else 0.25 }
    }.roundToInt()

    /** The awards line in the Commissioning Ledger. */
    fun honorsText(c: Cadet): List<String> = c.awards.filterValues { it > 0 }.keys
        .filter { it.isBoard || it.kind == AwardKind.UNIT || it == Award.HONOR_CODE }
        .map { it.title }

    fun gradeTitle(grade: Int): String = MarksmanGrade.entries.getOrNull(grade - 1)?.title ?: ""
}
