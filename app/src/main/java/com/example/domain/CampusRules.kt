package com.example.domain

import com.example.domain.model.AcademyState
import com.example.domain.model.Building
import com.example.domain.model.GameState
import com.example.domain.model.Pillar
import com.example.domain.model.Project
import com.example.domain.model.ReportLine
import com.example.domain.model.ReportTone

/** Construction costs and times, upkeep, and what each building's tier does to the rest of the academy. */
object CampusRules {
    /** Cost to reach a tier (index = tier). */
    private val COST = intArrayOf(0, 10_000, 15_000, 30_000, 60_000)
    private val WEEKS = intArrayOf(0, 3, 4, 6, 8)
    /** Extra weekly upkeep each tier adds. */
    private val UPKEEP_STEP = intArrayOf(0, 120, 140, 190, 250)

    fun tier(a: AcademyState, b: Building): Int = a.campus[b] ?: b.startTier

    fun cost(b: Building, toTier: Int): Int =
        (COST[toTier] * if (b == Building.SUPERINTENDENTS_HALL) 1.3 else 1.0).toInt()

    fun weeks(toTier: Int): Int = WEEKS[toTier]

    /** Weekly upkeep for a building: every tier above where it started costs more to run. */
    fun upkeep(b: Building, tier: Int): Int = ((b.startTier + 1)..tier).sumOf { UPKEEP_STEP[it] }

    fun weeklyUpkeep(a: AcademyState): Int = Building.entries.sumOf { upkeep(it, tier(a, it)) }

    fun crews(a: AcademyState): Int = if (tier(a, Building.SUPERINTENDENTS_HALL) >= 3) 2 else 1

    /** Why [b] can't be raised right now, or null if it can. */
    fun blocker(a: AcademyState, b: Building): String? {
        val t = tier(a, b)
        if (t >= b.maxTier) return "Already at Tier ${b.maxTier}."
        if (a.projects.any { it.building == b }) return "Already under construction."
        if (a.projects.size >= crews(a)) return "Every construction crew is busy."
        if (b != Building.SUPERINTENDENTS_HALL && t + 1 > tier(a, Building.SUPERINTENDENTS_HALL))
            return "Raise Superintendent's Hall to Tier ${t + 1} first."
        val c = cost(b, t + 1)
        if (a.treasury < c) return "The treasury can't cover ${"%,d".format(c)}."
        return null
    }

    fun start(state: GameState, b: Building): AcademyActions.Outcome {
        val a = state.academy
        blocker(a, b)?.let { return AcademyActions.Outcome.Refused(it) }
        val to = tier(a, b) + 1
        val c = cost(b, to)
        return AcademyActions.Outcome.Ok(
            state.copy(academy = a.copy(treasury = a.treasury - c, projects = a.projects + Project(b, to, weeks(to)))),
            if (to == 1) "Ground broken on the ${b.title}." else "${b.title} rising to Tier $to."
        )
    }

    const val RUSH_PRESTIGE_PER_WEEK = 5

    /** Prestige to finish a project now, as in Aegis Ops: paid per week left. */
    fun rushCost(p: Project): Int = (p.weeksLeft * RUSH_PRESTIGE_PER_WEEK).coerceAtLeast(RUSH_PRESTIGE_PER_WEEK)

    fun rush(state: GameState, b: Building): AcademyActions.Outcome {
        val a = state.academy
        val p = a.projects.firstOrNull { it.building == b } ?: return AcademyActions.Outcome.Refused("Nothing is being built there.")
        val cost = rushCost(p)
        if (a.prestige < cost) return AcademyActions.Outcome.Refused("Need $cost Prestige to rush the ${b.title}.")
        return AcademyActions.Outcome.Ok(
            state.copy(academy = a.copy(prestige = a.prestige - cost, campus = a.campus + (b to p.toTier), projects = a.projects - p)),
            "${b.title} rushed to Tier ${p.toTier} for $cost Prestige."
        )
    }

    /** One week of construction. Finished buildings take their new tier. */
    fun progress(a: AcademyState): Pair<AcademyState, List<ReportLine>> {
        if (a.projects.isEmpty()) return a to emptyList()
        val lines = mutableListOf<ReportLine>()
        var campus = a.campus
        val still = a.projects.mapNotNull { p ->
            if (p.weeksLeft <= 1) {
                campus = campus + (p.building to p.toTier)
                lines += ReportLine(ReportTone.CEREMONY, if (p.toTier == 1) "The ${p.building.title} opens its doors." else "The ${p.building.title} completes Tier ${p.toTier}.")
                null
            } else p.copy(weeksLeft = p.weeksLeft - 1)
        }
        return a.copy(campus = campus, projects = still) to lines
    }

    // ---------- Effects ----------

    private fun step(t: Int, startTier: Int): Double =
        if (startTier == 0) 1.0 + 0.05 * t else when (t) { 4 -> 1.2; 2, 3 -> 1.1; else -> 1.0 }

    /** How strongly a pillar's hours land, from the building that hosts it. */
    fun pillarMultiplier(a: AcademyState, p: Pillar): Double = when (p) {
        Pillar.STRATEGY_ETHICS -> step(tier(a, Building.ACADEMIC_HALL), 1)
        Pillar.DRILL_HONOR -> step(tier(a, Building.PARADE_PLAIN), 1)
        Pillar.TACTICAL_COMMAND -> step(tier(a, Building.TACTICS_CENTER), 0)
        Pillar.PHYSICAL_READINESS -> step(tier(a, Building.GYMNASIUM), 0)
        Pillar.FIELD_DOCTRINE -> step(tier(a, Building.FIELD_TRAINING), 0)
    }

    /** Wargame cells (Tactics Center Tier 3+) turn some tactical hours into leadership. */
    fun wargameLeadershipShare(a: AcademyState): Double = if (tier(a, Building.TACTICS_CENTER) >= 3) 0.15 else 0.0

    fun officeHours(a: AcademyState): Int = AcademyState.OFFICE_HOURS_PER_WEEK + (if (tier(a, Building.SUPERINTENDENTS_HALL) >= 2) 1 else 0) + (if (tier(a, Building.SUPERINTENDENTS_HALL) >= 4) 1 else 0)

    fun extraBoardAllotment(a: AcademyState, award: com.example.domain.model.Award): Int =
        if (award == com.example.domain.model.Award.COMMANDANTS_COMMENDATION && tier(a, Building.SUPERINTENDENTS_HALL) >= 4) 1 else 0

    fun intakeBonus(a: AcademyState): Int = when (tier(a, Building.BARRACKS)) { 4 -> 6; 2, 3 -> 3; else -> 0 }

    fun intakeQualityBonus(a: AcademyState): Double = if (tier(a, Building.HERITAGE_HALL) >= 4) 2.0 else 0.0

    /** Extra share of fatigue shed each week. */
    fun recoveryBonus(a: AcademyState): Double {
        var r = 0.0
        if (tier(a, Building.BARRACKS) >= 3) r += 0.03
        r += when (tier(a, Building.GYMNASIUM)) { 0 -> 0.0; 4 -> 0.03; else -> 0.01 }
        r += when (tier(a, Building.INFIRMARY)) { 0 -> 0.0; 1 -> 0.02; 2, 3 -> 0.04; else -> 0.06 }
        return r
    }

    fun moraleBonus(a: AcademyState): Double =
        (tier(a, Building.MESS_HALL) - 1).coerceAtLeast(0) * 2.0 +
            (if (tier(a, Building.BARRACKS) >= 4) 2.0 else 0.0) +
            (if (tier(a, Building.INFIRMARY) >= 4) 1.0 else 0.0)

    fun resignationFactor(a: AcademyState): Double = if (tier(a, Building.INFIRMARY) >= 3) 0.5 else 1.0

    fun examBonus(a: AcademyState): Double = when (tier(a, Building.ACADEMIC_HALL)) { 4 -> 5.0; 3 -> 3.0; else -> 0.0 }

    fun inspectionBonus(a: AcademyState): Double = when (tier(a, Building.PARADE_PLAIN)) { 4 -> 6.0; 2, 3 -> 3.0; else -> 0.0 }

    fun honorTargetBonus(a: AcademyState): Double = if (tier(a, Building.PARADE_PLAIN) >= 3) 3.0 else 0.0

    /** Prestige earned this week from parades and the Heritage Hall. */
    fun weeklyPrestige(a: AcademyState): Int {
        var p = 0
        if (tier(a, Building.PARADE_PLAIN) >= 4 && a.week % 2 == 0) p++
        val h = tier(a, Building.HERITAGE_HALL)
        if (h >= 3 && a.week % 2 == 0) p++ else if (h in 1..2 && a.week % 4 == 0) p++
        return p
    }

    fun commissioningAwardFactor(a: AcademyState): Double = if (tier(a, Building.HERITAGE_HALL) >= 2) 1.5 else 1.0

    fun rangeBonus(a: AcademyState): Double = tier(a, Building.FIELD_TRAINING) * 2.0

    fun fieldBadgeEase(a: AcademyState): Double = if (tier(a, Building.FIELD_TRAINING) >= 3) 3.0 else 0.0

    fun uniformBillFactor(a: AcademyState): Double = when (tier(a, Building.QUARTERMASTER)) { 4 -> 0.7; 2, 3 -> 0.85; else -> 1.0 }

    fun qmTier(a: AcademyState): Int = tier(a, Building.QUARTERMASTER)
    fun heritageTier(a: AcademyState): Int = tier(a, Building.HERITAGE_HALL)
}
