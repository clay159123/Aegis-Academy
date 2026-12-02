package com.example.domain

import com.example.domain.model.AcademyState
import com.example.domain.model.Attribute
import com.example.domain.model.Cadet
import com.example.domain.model.Company
import com.example.domain.model.GameState
import com.example.domain.model.OfficerRank
import com.example.domain.model.OpsAwards
import com.example.domain.model.Pillar
import com.example.domain.model.ReportLine
import com.example.domain.model.ReportTone
import com.example.domain.model.Seminar
import com.example.domain.model.SkinTone
import com.example.domain.model.Specialty
import com.example.domain.model.StaffMember
import com.example.domain.model.StaffRole
import com.example.domain.model.StaffTrait
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Staff & faculty: who holds each post, what they cost, and what they do for the corps. Quality runs
 * 1..5 around an ordinary 3; an empty post costs more than a poor officer in it.
 */
object StaffRules {
    const val APPLICANTS = 4
    const val SIGNING_WEEKS = 4
    const val SEMINAR_STIPEND = 150
    const val RETIREMENT_YEARS = 25

    // ---------- Generation ----------

    private val SEMINARS_BY_ROLE = mapOf(
        StaffRole.HEAD_TACTICAL to listOf(Seminar.SMALL_UNIT_RAIDS, Seminar.CAMPAIGN_PLANNING, Seminar.SIGNALS_INTELLIGENCE),
        StaffRole.HEAD_STRATEGY to listOf(Seminar.CAMPAIGN_PLANNING, Seminar.FIELD_SURGERY, Seminar.SIGNALS_INTELLIGENCE, Seminar.DEMOLITIONS),
        StaffRole.HEAD_PHYSICAL to listOf(Seminar.LONG_RANGE_PATROL, Seminar.SMALL_UNIT_RAIDS, Seminar.FIELD_SURGERY),
        StaffRole.HEAD_DRILL to listOf(Seminar.CAMPAIGN_PLANNING, Seminar.DEMOLITIONS),
        StaffRole.HEAD_FIELD to listOf(Seminar.LONG_RANGE_PATROL, Seminar.DEMOLITIONS, Seminar.SMALL_UNIT_RAIDS)
    )

    private fun rankFor(role: StaffRole, q: Int, rng: Random): OfficerRank = when {
        role.senior -> if (q >= 3 || rng.nextBoolean()) OfficerRank.COL else OfficerRank.LTC
        role.isHead -> if (q >= 4 || rng.nextInt(100) < 35) OfficerRank.LTC else OfficerRank.MAJ
        else -> if (q >= 4 || rng.nextInt(100) < 30) OfficerRank.MAJ else OfficerRank.CPT
    }

    private fun yearsFor(rank: OfficerRank, rng: Random) = when (rank) {
        OfficerRank.CPT -> 7 + rng.nextInt(5)
        OfficerRank.MAJ -> 11 + rng.nextInt(6)
        OfficerRank.LTC -> 16 + rng.nextInt(6)
        OfficerRank.COL -> 21 + rng.nextInt(6)
    }

    private fun baseSalary(role: StaffRole) = when {
        role.senior -> 420
        role.isHead -> 280
        else -> 220
    }

    fun salaryFor(role: StaffRole, q: Int, years: Int) = (baseSalary(role) * (0.6 + 0.2 * q) + years * 3).roundToInt()

    /**
     * What a career leaves on a coat: service ribbons for everyone, more with the years and rank, valor
     * and a combat badge for some, and skill badges by branch.
     */
    fun career(rng: Random, rank: OfficerRank, years: Int, branch: Specialty): Pair<List<String>, List<String>> {
        val combat = rng.nextInt(100) < 45
        val ribbons = mutableSetOf("medal_basic_training", "medal_national_defense")
        if (years >= 4) ribbons += "medal_army_commendation"
        if (years >= 11 && rng.nextInt(100) < 80) ribbons += "medal_meritorious"
        if (rank == OfficerRank.COL && rng.nextInt(100) < 45) ribbons += "medal_defense_superior"
        if (combat) {
            ribbons += "medal_expeditionary"
            if (rng.nextInt(100) < 55) ribbons += "medal_bronze_valor"
            if (rng.nextInt(100) < 18) ribbons += "medal_purple_shield"
            if (rng.nextInt(100) < 6) ribbons += "medal_silver_vanguard"
        } else if (rng.nextInt(100) < 40) ribbons += "medal_expeditionary"
        if (rng.nextInt(100) < 25) ribbons += "medal_good_conduct"
        if (rng.nextInt(100) < 30) ribbons += "medal_night_owl"
        if (rng.nextInt(100) < 10) ribbons += "medal_air_medal"
        val badges = mutableListOf<String>()
        if (combat) badges += when (branch) {
            Specialty.INFANTRY, Specialty.RECON -> "insig_cib"
            Specialty.MEDICAL -> "insig_combat_medic"
            else -> "insig_cab"
        } else when (branch) {
            Specialty.INFANTRY -> if (rng.nextBoolean()) badges += "insig_eib_rifle"
            Specialty.MEDICAL -> if (rng.nextBoolean()) badges += "insig_cmb_medic"
            else -> {}
        }
        if (branch == Specialty.ENGINEERS && rng.nextInt(100) < 45) badges += "insig_eod_badge"
        if (branch == Specialty.RECON && rng.nextInt(100) < 45) badges += "insig_pathfinder"
        val jump = rng.nextInt(100)
        when {
            jump < 8 && years >= 18 -> badges += "insig_master_para"
            jump < 25 && years >= 12 -> badges += "insig_senior_para"
            jump < 45 -> badges += "insig_parachutist"
        }
        if (rng.nextInt(100) < 28) badges += "insig_air_assault"
        if ((rank == OfficerRank.LTC || rank == OfficerRank.COL) && rng.nextInt(100) < 60) badges += "insig_staff_crest"
        val order = OpsAwards.RIBBONS.map { it.id }
        return ribbons.sortedBy { order.indexOf(it) } to badges.distinct()
    }

    fun generate(rng: Random, id: String, role: StaffRole, meanQuality: Double): StaffMember {
        val q = (meanQuality + rng.nextDouble(-1.0, 1.0)).roundToInt().coerceIn(1, 5)
        val rank = rankFor(role, q, rng)
        val years = yearsFor(rank, rng)
        val seminar = SEMINARS_BY_ROLE[role]?.let { it[rng.nextInt(it.size)] }
        val branch = seminar?.specialty ?: Specialty.entries[rng.nextInt(Specialty.entries.size)]
        val (ribbons, badges) = career(rng, rank, years, branch)
        return StaffMember(
            id = id, firstName = CadetFactory.maleFirst[rng.nextInt(CadetFactory.maleFirst.size)],
            lastName = CadetFactory.lastNames[rng.nextInt(CadetFactory.lastNames.size)],
            rank = rank, skinTone = SkinTone.entries[rng.nextInt(SkinTone.entries.size)], faceSeed = rng.nextInt(1_000_000),
            quality = q, trait = StaffTrait.entries[rng.nextInt(StaffTrait.entries.size)], seminar = seminar,
            yearsService = years, salary = salaryFor(role, q, years), role = role, branch = branch, ribbons = ribbons, badges = badges
        )
    }

    /** A new career's staff: every post filled with ordinary officers. */
    fun initial(rng: Random): List<StaffMember> = StaffRole.entries.mapIndexed { i, r -> generate(rng, "st${i + 1}", r, 2.5) }

    /** Applicants improve with the academy's prestige. */
    fun applicantQuality(a: AcademyState) = (2.0 + a.prestige / 250.0).coerceAtMost(4.5)

    fun nextId(a: AcademyState): Int = ((a.staff + a.applicants).mapNotNull { it.id.removePrefix("st").toIntOrNull() }.maxOrNull() ?: 0) + 1

    /** A fresh pool of applicants for open or improvable posts. */
    fun refreshApplicants(a: AcademyState, rng: Random): AcademyState {
        val start = nextId(a)
        val roles = StaffRole.entries.shuffled(rng).take(APPLICANTS)
        return a.copy(applicants = roles.mapIndexed { i, r -> generate(rng, "st${start + i}", r, applicantQuality(a)) })
    }

    // ---------- Posts ----------

    fun holder(a: AcademyState, role: StaffRole): StaffMember? = a.staff.firstOrNull { it.role == role }

    fun signingFee(m: StaffMember) = m.salary * SIGNING_WEEKS

    private fun GameState.moraleFor(role: StaffRole, d: Double): GameState = copy(cadets = cadets.map { c ->
        if (role.company == null || c.company == role.company) c.copy(morale = (c.morale + d).coerceIn(0.0, 100.0)) else c
    })

    /** Hires an applicant into his post; whoever held it is let go. */
    fun hire(state: GameState, applicantId: String): AcademyActions.Outcome {
        val a = state.academy
        val m = a.applicants.firstOrNull { it.id == applicantId } ?: return AcademyActions.Outcome.Refused("That applicant has taken another post.")
        val fee = signingFee(m)
        if (a.treasury < fee) return AcademyActions.Outcome.Refused("The signing fee of $fee is more than the treasury holds.")
        val old = holder(a, m.role)
        val next = state.copy(academy = a.copy(
            staff = a.staff.filter { it.role != m.role } + m,
            applicants = a.applicants - m,
            treasury = a.treasury - fee
        ))
        return AcademyActions.Outcome.Ok(next, "${m.name} is the new ${m.role.title}." + (old?.let { " ${it.formalName} has been let go." } ?: ""))
    }

    /** Dismisses an officer, leaving his post empty. */
    fun dismiss(state: GameState, staffId: String): AcademyActions.Outcome {
        val a = state.academy
        val m = a.staff.firstOrNull { it.id == staffId } ?: return AcademyActions.Outcome.Refused("He's no longer on the staff.")
        val hit = if (m.role.isTac) 4.0 else if (m.role.senior) 2.0 else 1.0
        val next = state.copy(academy = a.copy(staff = a.staff - m)).moraleFor(m.role, -hit)
        return AcademyActions.Outcome.Ok(next, "${m.formalName} has been dismissed. The ${m.role.title} post is empty.")
    }

    fun toggleSeminar(state: GameState, staffId: String): AcademyActions.Outcome {
        val a = state.academy
        val m = a.staff.firstOrNull { it.id == staffId } ?: return AcademyActions.Outcome.Refused("He's no longer on the staff.")
        val s = m.seminar ?: return AcademyActions.Outcome.Refused("${m.formalName} offers no seminar.")
        val on = !m.seminarOn
        return AcademyActions.Outcome.Ok(state.copy(academy = a.copy(staff = a.staff.map { if (it.id == staffId) it.copy(seminarOn = on) else it })),
            if (on) "${m.formalName}'s ${s.title} seminar opens to ${s.specialty.title} cadets." else "${s.title} is no longer offered.")
    }

    // ---------- Effects ----------

    private fun q(m: StaffMember?) = (m?.quality ?: 3) - 3

    /** Weekly payroll: salaries plus stipends for the seminars running. */
    fun payroll(a: AcademyState): Int = a.staff.sumOf { it.salary } + a.staff.count { it.seminarOn && it.seminar != null } * SEMINAR_STIPEND

    /** How well a subject is taught: its department head (an empty post hurts), the Dean for Strategy. */
    fun pillarFactor(a: AcademyState, p: Pillar): Double {
        val head = holder(a, StaffRole.head(p))
        var f = if (head == null) 0.88 else 1.0 + 0.06 * q(head)
        if (head?.trait == StaffTrait.DEMANDING) f += 0.06
        if (head?.trait == StaffTrait.OLD_HAND && (p == Pillar.TACTICAL_COMMAND || p == Pillar.FIELD_DOCTRINE)) f += 0.05
        if (p == Pillar.STRATEGY_ETHICS) f += holder(a, StaffRole.DEAN)?.let { 0.03 * q(it) } ?: -0.05
        return f
    }

    /** Exam points from the Dean. */
    fun examBonus(a: AcademyState): Double = holder(a, StaffRole.DEAN)?.let { 1.5 * q(it) + if (it.trait == StaffTrait.SCHOLAR) 1.0 else 0.0 } ?: -2.0

    /** Honor the Commandant adds to where the corps settles. */
    fun honorBonus(a: AcademyState): Double = holder(a, StaffRole.COMMANDANT)?.let { 1.5 * q(it) + if (it.trait == StaffTrait.BY_THE_BOOK) 1.5 else 0.0 } ?: -3.0

    /** Conduct incidents in a company (null: Corps Staff) scale with its TAC and the Commandant. */
    fun incidentFactor(a: AcademyState, co: Company?): Double {
        val tac = co?.let { holder(a, StaffRole.tac(it)) }
        val t = if (co == null) 1.0 else tac?.let { 1.0 - 0.06 * q(it) - if (it.trait == StaffTrait.BY_THE_BOOK) 0.05 else 0.0 } ?: 1.12
        val cmd = holder(a, StaffRole.COMMANDANT)?.let { 1.0 - 0.03 * q(it) } ?: 1.05
        return t * cmd
    }

    /** How steady a company's doubters are (below 1 fewer waver), from its TAC. */
    fun steadiness(a: AcademyState, co: Company?): Double {
        if (co == null) return 1.0
        return holder(a, StaffRole.tac(co))?.let { 1.0 - 0.05 * q(it) - if (it.trait == StaffTrait.STEADY) 0.1 else 0.0 } ?: 1.08
    }

    /** Morale the staff lend a cadet: beloved officers lift it, by-the-book ones press on it, a good TAC helps his company. */
    fun moraleBonus(a: AcademyState, c: Cadet, staffCadet: Boolean): Double {
        var m = 0.0
        a.staff.forEach { s ->
            val reaches = s.role.company == null || (!staffCadet && s.role.company == c.company)
            if (!reaches) return@forEach
            val scale = if (s.role.isTac || s.role.senior) 1.5 else 0.5
            if (s.trait == StaffTrait.BELOVED) m += scale
            if (s.trait == StaffTrait.BY_THE_BOOK) m -= scale / 3
            if (s.role.isTac) m += 0.5 * q(s)
        }
        if (!staffCadet && holder(a, StaffRole.tac(c.company)) == null) m -= 1.5
        return m
    }

    /** Extra weekly discipline from by-the-book officers. */
    fun disciplineGrowth(a: AcademyState, c: Cadet, staffCadet: Boolean): Double =
        a.staff.filter { it.trait == StaffTrait.BY_THE_BOOK && (it.role.company == null || (!staffCadet && it.role.company == c.company)) }
            .sumOf { if (it.role.isTac) 0.05 else 0.02 }

    /** Extra weekly fatigue from demanding officers. */
    fun fatigueExtra(a: AcademyState, c: Cadet, staffCadet: Boolean): Double =
        a.staff.filter { it.trait == StaffTrait.DEMANDING && (it.role.company == null || (!staffCadet && it.role.company == c.company)) }
            .sumOf { if (it.role.isTac) 0.8 else 0.3 }

    /** A running seminar speeds its specialty's cadets in its attribute. */
    fun seminarBoost(a: AcademyState, c: Cadet, attr: Attribute): Double {
        val s = a.staff.filter { it.seminarOn && it.seminar?.specialty == c.specialty && it.seminar?.attribute == attr }
        return 1.0 + s.sumOf { 0.06 * it.quality }
    }

    /** Prestige scholars bring, every fourth week. */
    fun scholarPrestige(a: AcademyState): Int = if (a.week % 4 == 0) a.staff.count { it.trait == StaffTrait.SCHOLAR } else 0

    // ---------- The year turns ----------

    /** At year's end: officers gain a year, some grow in the post, and those retiring leave. */
    fun yearEnd(a: AcademyState, rng: Random): Pair<AcademyState, List<ReportLine>> {
        val lines = mutableListOf<ReportLine>()
        val leaving = a.staff.filter { it.retiring }
        leaving.forEach { lines += ReportLine(ReportTone.CEREMONY, "${it.formalName} retired after ${it.yearsService} years of service. The ${it.role.title} post is open.") }
        val staff = (a.staff - leaving.toSet()).map { m ->
            val grows = m.quality < 5 && m.yearsService < 22 && rng.nextInt(100) < 20
            if (grows) lines += ReportLine(ReportTone.GOOD, "${m.formalName} has grown into the ${m.role.title} post.")
            m.copy(yearsService = m.yearsService + 1, quality = if (grows) m.quality + 1 else m.quality)
        }
        return a.copy(staff = staff) to lines
    }
}
