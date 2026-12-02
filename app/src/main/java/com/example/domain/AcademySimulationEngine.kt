package com.example.domain

import com.example.domain.model.AcademyState
import com.example.domain.model.Alumnus
import com.example.domain.model.Attribute
import com.example.domain.model.Billet
import com.example.domain.model.BilletRole
import com.example.domain.model.Specialty
import com.example.domain.model.Cadet
import com.example.domain.model.ClassYear
import com.example.domain.model.Company
import com.example.domain.model.Curriculum
import com.example.domain.model.GameState
import com.example.domain.model.Pillar
import com.example.domain.model.ReportLine
import com.example.domain.model.ReportTone
import com.example.domain.model.Rigor
import com.example.domain.model.Semester
import com.example.domain.model.WeeklyReport
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * The weekly turn. Pure and deterministic: the same state always resolves to the same next state,
 * because all randomness comes from the academy's saved seed.
 */
object AcademySimulationEngine {

    // ---- Economy ----
    const val BASE_APPROPRIATION = 5_500
    const val APPROPRIATION_PER_PRESTIGE = 14
    const val FACULTY_PAYROLL = 3_000
    const val UPKEEP_PER_CADET = 40
    const val COST_PER_HOUR = 28
    const val COMMISSIONING_GRANT = 800

    // ---- Development ----
    /** Where honor settles with no Drill & Honor hours, an average corps and an average Corps Commander. */
    const val HONOR_BASE = 50.0
    const val GROWTH_PER_HOUR = 0.15
    const val DEMERIT_LIMIT = 15
    const val PROBATION_SCORE = 30.0
    /** How effective a Second Class commander is compared with a Firstie. */
    const val JUNIOR_AUTHORITY = 0.6
    /** Morale cost to Firsties serving under a junior commander. */
    const val JUNIOR_RESENTMENT = 3.0

    data class TurnResult(val state: GameState, val report: WeeklyReport)

    data class Ledger(val appropriation: Int, val payroll: Int, val upkeep: Int, val curriculum: Int, val uniforms: Int, val campus: Int) {
        val net: Int get() = appropriation - payroll - upkeep - curriculum - uniforms - campus
    }

    fun rigorCost(r: Rigor) = when (r) { Rigor.RELAXED -> 0.85; Rigor.STANDARD -> 1.0; Rigor.DEMANDING -> 1.3 }

    fun ledger(state: GameState): Ledger = Ledger(
        appropriation = BASE_APPROPRIATION + state.academy.prestige * APPROPRIATION_PER_PRESTIGE,
        payroll = StaffRules.payroll(state.academy),
        upkeep = UPKEEP_PER_CADET * state.cadets.size,
        curriculum = (state.curriculum.averageTotal(state.cadets) * COST_PER_HOUR * rigorCost(state.curriculum.rigor)).roundToInt(),
        uniforms = UniformRules.weeklyCost(state),
        campus = CampusRules.weeklyUpkeep(state.academy)
    )

    /** Hours of training each attribute receives from the curriculum, before modifiers. */
    fun attributeHours(c: Curriculum, fieldKit: Double = 1.0, sp: Specialty? = null): Map<Attribute, Double> {
        val out = Attribute.entries.associateWith { 0.0 }.toMutableMap()
        Pillar.entries.forEach { p ->
            val eff = if (p == Pillar.FIELD_DOCTRINE) fieldKit else 1.0
            p.trains.forEach { (a, w) -> out[a] = out.getValue(a) + c.hours(sp, p) * w * eff }
        }
        return out
    }

    /**
     * Effective training hours per attribute this week: the timetable, how well each pillar's building
     * lands it, field kit for Field Doctrine, and wargames turning some tactics into leadership.
     */
    fun trainingHours(state: GameState, sp: Specialty? = null): Map<Attribute, Double> {
        val c = state.curriculum
        val a = state.academy
        val fieldKit = UniformRules.fieldKitMultiplier(state.uniform)
        val out = Attribute.entries.associateWith { 0.0 }.toMutableMap()
        Pillar.entries.forEach { p ->
            val eff = CampusRules.pillarMultiplier(a, p) * StaffRules.pillarFactor(a, p) * if (p == Pillar.FIELD_DOCTRINE) fieldKit else 1.0
            p.trains.forEach { (attr, w) -> out[attr] = out.getValue(attr) + c.hours(sp, p) * w * eff }
        }
        val wargame = CampusRules.wargameLeadershipShare(a)
        if (wargame > 0) out[Attribute.LEADERSHIP] = out.getValue(Attribute.LEADERSHIP) + c.hours(sp, Pillar.TACTICAL_COMMAND) * wargame
        return out
    }

    /** Slows growth as an attribute nears its ceiling. */
    fun headroom(v: Double) = (1.08 - v / 100.0).coerceIn(0.05, 1.0)

    /** Weekly load on a cadet from the timetable. */
    fun load(c: Curriculum, sp: Specialty? = null) = c.totalFor(sp) * c.rigor.fatigue

    /** Where corps fatigue settles if this curriculum runs for a while (for an average-fitness cadet). */
    fun projectedFatigue(c: Curriculum, fitness: Double = 45.0, recoveryBonus: Double = 0.0, sp: Specialty? = null): Double =
        ((load(c, sp) * 0.9 * fitnessStrain(fitness) - 15.0) / (0.25 + recoveryBonus)).coerceIn(0.0, 100.0)

    private fun fitnessStrain(fitness: Double) = 1.2 - fitness / 200.0

    /** Weekly gain for one attribute of one cadet. */
    fun growth(cadet: Cadet, a: Attribute, hours: Double, rigor: Rigor): Double {
        val fatigueFactor = 1.0 - cadet.fatigue / 200.0
        val moraleFactor = 0.75 + cadet.morale / 400.0
        return hours * GROWTH_PER_HOUR * rigor.growth * cadet.potential * fatigueFactor * moraleFactor * headroom(cadet.attr(a))
    }

    fun resolveWeek(input: GameState): TurnResult {
        val rng = Random(input.academy.rngSeed xor (input.academy.turn.toLong() * 0x9E3779B97F4A7C15uL.toLong()))
        val lines = mutableListOf<ReportLine>()
        val start = input.academy
        var academy = start
        val curriculum = input.curriculum
        // Each company's trait: its pillar counts a little more for its own cadets
        // Each cadet trains on the core plus his specialty's track (General Studies if he has none);
        // his company's trait adds a little to its pillar. Corps Staff stand apart from the companies.
        val trackHours = HashMap<Specialty?, Map<Attribute, Double>>()
        val unitHours = HashMap<Pair<Specialty?, Company?>, Map<Attribute, Double>>()
        fun hoursOf(c: Cadet, staff: Boolean): Map<Attribute, Double> = unitHours.getOrPut(c.specialty to if (staff) null else c.company) {
            val base = trackHours.getOrPut(c.specialty) { trainingHours(input, c.specialty) }
            if (staff) base else base.toMutableMap().also { h ->
                c.company.trait.trains.forEach { (a, w) -> h[a] = h.getValue(a) + curriculum.hours(c.specialty, c.company.trait) * w * Company.TRAIT_BONUS }
            }
        }
        val uniformMorale = UniformRules.moraleEffect(input)
        val regalia = UniformRules.regaliaScore(input)

        // 1) Treasury
        val ledger = ledger(input)
        academy = academy.copy(treasury = academy.treasury + ledger.net)
        val built = CampusRules.progress(academy)
        academy = built.first
        lines += built.second
        val recovery = 0.25 + CampusRules.recoveryBonus(start)
        val campusMorale = CampusRules.moraleBonus(start)

        // 2) Leadership billets
        val billetHolders = academy.billets.mapNotNull { (b, id) -> input.cadet(id)?.let { b to it } }.toMap()
        fun holder(b: Billet) = billetHolders[b]
        // A junior (Second Class) officer leads less effectively, and the Firsties under him resent it.
        fun authority(b: Billet, c: Cadet) = if (b.role.officer && c.classYear == ClassYear.SECOND_CLASS) JUNIOR_AUTHORITY else 1.0
        fun junior(b: Billet) = holder(b)?.let { b.role.officer && it.classYear == ClassYear.SECOND_CLASS } == true
        val commander = holder(Billet.CORPS_COMMANDER)
        val deputy = holder(Billet.DEPUTY_COMMANDER)
        val csm = holder(Billet.COMMAND_SERGEANT_MAJOR)
        // Corps staff: the commander sets morale and honor, the deputy adds to morale, the CSM to honor and good order
        fun eff(b: Billet, c: Cadet) = ChainOfCommand.effectiveness(b, c)
        val fcMorale = (commander?.let { (eff(Billet.CORPS_COMMANDER, it) - 50) / 8 } ?: -2.0) +
            (deputy?.let { (eff(Billet.DEPUTY_COMMANDER, it) - 50) / 20 * authority(Billet.DEPUTY_COMMANDER, it) } ?: -0.5)
        val fcHonor = (commander?.let { (eff(Billet.CORPS_COMMANDER, it) - 50) / 10 } ?: -2.0) +
            (csm?.let { (eff(Billet.COMMAND_SERGEANT_MAJOR, it) - 50) / 15 } ?: -1.0)
        // Companies: commander and XO lift morale; the first sergeant keeps order
        val companyLead = Company.entries.associateWith { co ->
            val cmd = Billet.of(BilletRole.COMPANY_COMMANDER, co); val xo = Billet.of(BilletRole.EXECUTIVE_OFFICER, co)
            (holder(cmd)?.let { (eff(cmd, it) - 50) / 10 * authority(cmd, it) } ?: -3.0) +
                (holder(xo)?.let { (eff(xo, it) - 50) / 25 * authority(xo, it) } ?: -1.0)
        }
        val companyConduct = Company.entries.associateWith { co ->
            val fs = Billet.of(BilletRole.FIRST_SERGEANT, co)
            holder(fs)?.let { 1.0 - ((eff(fs, it) - 40) / 40).coerceIn(0.0, 1.0) * 0.25 } ?: 1.1
        }
        // Squads: the squad leader looks after his cadets' morale and steadies the doubters
        fun squadLeader(c: Cadet) = holder(Billet.of(BilletRole.SQUAD_LEADER, c.company, c.squad))
        fun sqEff(c: Cadet, l: Cadet) = eff(Billet.of(BilletRole.SQUAD_LEADER, c.company, c.squad), l)
        // Squads have no leaders in the Fall (they're chosen at mid-year), so a vacancy only hurts in the Spring
        val spring = start.semester == Semester.SPRING
        val squadMorale = { c: Cadet -> squadLeader(c)?.let { if (it.id == c.id) 0.0 else (sqEff(c, it) - 50) / 15 } ?: if (spring) -2.0 else 0.0 }
        val squadSteadiness = { c: Cadet -> squadLeader(c)?.let { 1.0 - ((sqEff(c, it) - 40) / 40).coerceIn(0.0, 1.0) * 0.25 } ?: if (spring) 1.15 else 1.0 }
        val juniorCorps = junior(Billet.DEPUTY_COMMANDER)
        val juniorCompanies = Company.entries.filter { co -> junior(Billet.of(BilletRole.COMPANY_COMMANDER, co)) || junior(Billet.of(BilletRole.EXECUTIVE_OFFICER, co)) }.toSet()
        val billetIds = billetHolders.values.map { it.id }.toSet()
        // Corps Staff stand apart from the companies: no company trait, company leaders or squad
        val staff = ChainOfCommand.staffIds(academy)

        // 3) Cadet development, fatigue, morale, conduct
        var incidents = 0
        val separated = mutableListOf<Cadet>()
        val developed = input.cadets.mapNotNull { c0 ->
            var c = c0
            Attribute.entries.forEach { a -> c = c.withAttr(a, c.attr(a) + growth(c0, a, hoursOf(c0, c0.id in staff).getValue(a), curriculum.rigor) * SpecialtyRules.growthBoost(c0, a) * StaffRules.seminarBoost(start, c0, a)) }
            // By-the-book officers sharpen discipline a little more
            c = c.withAttr(Attribute.DISCIPLINE, c.discipline + StaffRules.disciplineGrowth(start, c0, c0.id in staff))
            if (c.id in billetIds) c = c.withAttr(Attribute.LEADERSHIP, c.leadership + 0.35 * c.potential * headroom(c.leadership))

            val fatigue = c.fatigue + load(curriculum, c0.specialty) * 0.9 * fitnessStrain(c.fitness) - recovery * c.fatigue - 15.0 + StaffRules.fatigueExtra(start, c0, c0.id in staff)
            c = c.copy(fatigue = fatigue.coerceIn(0.0, 100.0))

            val target = 62.0 + (academy.honor - 50) * 0.15 + fcMorale + uniformMorale + campusMorale + AwardRules.moraleBonus(c) + StaffRules.moraleBonus(start, c, c.id in staff) + (if (c.id in staff) 0.0 else companyLead.getValue(c.company) + squadMorale(c0)) -
                c.fatigue * 0.35 - (if (c.onProbation) 8.0 else 0.0) -
                (if (c.specialtyOverdue) SpecialtyRules.OVERDUE_MORALE else 0.0) -
                (if (c.classYear == ClassYear.FIRSTIE && (juniorCorps || (c.id !in staff && c.company in juniorCompanies))) JUNIOR_RESENTMENT else 0.0)
            val morale = c.morale + (target - c.morale) * 0.2 + rng.nextDouble(-2.0, 2.0)
            c = c.copy(morale = morale.coerceIn(0.0, 100.0))

            val pIncident = (((60 - c.discipline) * 0.004 + (50 - c.morale) * 0.003 + if (c.fatigue > 70) 0.02 else 0.0) * 1.25 * (if (c.id in staff) 1.0 else companyConduct.getValue(c.company)) * StaffRules.incidentFactor(start, if (c.id in staff) null else c.company)).coerceIn(0.0, 0.35)
            if (rng.nextDouble() < pIncident) {
                incidents++
                c = c.copy(demerits = c.demerits + 2 + rng.nextInt(3))
            }
            when {
                c.demerits >= DEMERIT_LIMIT -> { separated += c; null }
                else -> c
            }
        }
        if (incidents > 0) lines += ReportLine(if (incidents > 4) ReportTone.WARN else ReportTone.NEUTRAL,
            "$incidents conduct ${if (incidents == 1) "report" else "reports"} filed by the Tactical Officers.")
        separated.forEach { lines += ReportLine(ReportTone.BAD, "${it.formalName} (${it.classYear.title}) was separated after reaching $DEMERIT_LIMIT demerits.") }
        var cadets: List<Cadet> = developed
        val departed = separated.map { it.id }.toSet()
        if (departed.isNotEmpty()) {
            val vacated = academy.billets.filterValues { it in departed }.keys
            vacated.forEach { lines += ReportLine(ReportTone.WARN, "The ${it.title} billet is now vacant.") }
            academy = academy.copy(billets = academy.billets.filterValues { it !in departed })
        }

        // Doubts, resignations and medical discharges
        val week = AttritionRules.weekly(cadets, start, curriculum.rigor, rng) { c -> if (c.id in staff) 1.0 else squadSteadiness(c) * StaffRules.steadiness(start, c.company) }
        cadets = week.cadets
        lines += week.lines
        week.departed.forEach { (c, why) -> lines += ReportLine(ReportTone.BAD, "${c.formalName} (${c.classYear.title}) $why.") }
        if (week.departed.isNotEmpty()) {
            val gone = week.departed.map { it.first.id }.toSet()
            academy.billets.filterValues { it in gone }.keys.forEach { lines += ReportLine(ReportTone.WARN, "The ${it.title} billet is now vacant.") }
            academy = academy.copy(billets = academy.billets.filterValues { it !in gone })
        }

        // Declaration Day: specialties are declared all at once, early each term

        if (start.week == SpecialtyRules.DECLARATION_WEEK) {

            val declared = SpecialtyRules.declare(cadets, rng)

            cadets = declared.first

            lines += declared.second

        }

        // 4) Honor
        val avgDiscipline = cadets.averageOf { it.discipline }
        val honorTarget = HONOR_BASE + curriculum.averageHours(Pillar.DRILL_HONOR, cadets) * 2.5 + (avgDiscipline - 45) * 0.5 + fcHonor + CampusRules.honorTargetBonus(start) + UniformRules.heritageHonor(input) + StaffRules.honorBonus(start)
        val honor = academy.honor + (honorTarget - academy.honor) * 0.08 - incidents * 0.4
        academy = academy.copy(honor = honor.coerceIn(0.0, 100.0))
        val prestigeDrift = when { academy.honor >= 80 && academy.week % 2 == 0 -> 1; academy.honor < 40 -> -1; else -> 0 }
        academy = academy.copy(prestige = (academy.prestige + prestigeDrift + CampusRules.weeklyPrestige(start) + StaffRules.scholarPrestige(start)).coerceIn(0, 1000))

        var alumni = input.alumni
        var title = "Weekly Command Briefing"

        // 5) Milestones
        if (academy.week == AcademyState.MIDTERM_WEEK) {
            title = "Midterm Inspection"
            val decorations = AwardRules.inspectionBonus(input) + CampusRules.inspectionBonus(start)
            val score = avgDiscipline * 0.5 + academy.honor * 0.3 + regalia * 0.2 + decorations + UniformRules.heritageShowing(input)
            val delta = ((score - 55) / 2).roundToInt().coerceIn(-15, 20)
            academy = academy.copy(prestige = (academy.prestige + delta).coerceIn(0, 1000))
            Intramurals.score(academy, "Intramurals · inspection", Intramurals.inspection(cadets.filter { it.id !in staff })).let { (a2, l) -> academy = a2; lines += l }
            lines += ReportLine(ReportTone.CEREMONY, "Midterm Inspection scored ${score.roundToInt()} (discipline ${avgDiscipline.roundToInt()}, honor ${academy.honor.roundToInt()}, regalia $regalia, decorations +${decorations.roundToInt()}). Prestige ${Dilemmas.signed(delta)}.")
        }
        if (academy.week == Intramurals.FIELD_DAY_WEEK) {
            title = "Field Day"
            Intramurals.score(academy, "Field Day", Intramurals.fieldDay(cadets.filter { it.id !in staff }, rng)).let { (a2, l) -> academy = a2; lines += l }
        }
        if (academy.week == AcademyState.WEEKS_PER_SEMESTER) {
            title = "${academy.semester.label} Final Examinations"
            val exam = finals(cadets, rng, CampusRules.examBonus(start) + StaffRules.examBonus(start))
            cadets = exam.cadets
            lines += exam.lines
            // Billets held by cadets who failed out are vacated
            val present = cadets.map { it.id }.toSet()
            academy.billets.filterValues { it !in present }.keys.forEach { lines += ReportLine(ReportTone.WARN, "The ${it.title} billet is now vacant.") }
            academy = academy.copy(billets = academy.billets.filterValues { it in present })
            academy = academy.copy(prestige = (academy.prestige + exam.prestigeDelta).coerceIn(0, 1000))
            Intramurals.score(academy, "Intramurals · exams", Intramurals.exams(cadets.filter { it.id !in staff }, exam.scores)).let { (a2, l) -> academy = a2; lines += l }
            Intramurals.score(academy, "Intramurals · conduct", Intramurals.conduct(cadets.filter { it.id !in staff })).let { (a2, l) -> academy = a2; lines += l }
            val awarded = AwardRules.awardAtFinals(GameState(academy, curriculum, cadets, alumni, input.uniform), exam.scores, rng)
            academy = awarded.state.academy
            cadets = awarded.state.cadets
            lines += awarded.lines
            if (academy.semester == Semester.SPRING) {
                title = "Commissioning Week"
                val grad = commission(academy, cadets, alumni, rng)
                academy = grad.academy
                cadets = grad.cadets
                alumni = grad.alumni
                lines += grad.lines
            }
        }

        // This week's calendar events
        run {
            val (s2, l) = Calendar.hold(GameState(academy, curriculum, cadets, alumni, input.uniform), start.turn, rng)
            academy = s2.academy; cadets = s2.cadets; lines += l
        }

        // Cadets who left Corps Staff this week (graduation, the year's stand-down, departures) rejoin a company
        run {
            val (settled, notes) = ChainOfCommand.settle(input, GameState(academy, curriculum, cadets, alumni, input.uniform))
            cadets = settled.cadets
            notes.forEach { lines += ReportLine(ReportTone.NEUTRAL, it) }
        }
        // Billet holders whose conduct, standing or performance has slipped go to review
        run {
            val state = LeadershipReviews.prune(GameState(academy, curriculum, cadets, alumni, input.uniform))
            val (flagged, l) = LeadershipReviews.flag(input, state, midterm = academy.week == AcademyState.MIDTERM_WEEK)
            academy = flagged.academy
            lines += l
        }

        // Awards whose holders' conduct or standing has slipped go to review
        val reviewed = AwardRules.flagReviews(input, AwardRules.pruneReviews(GameState(academy, curriculum, cadets, alumni, input.uniform)))
        academy = reviewed.first.academy
        lines += reviewed.second

        // 6) Advance the calendar
        academy = when {
            academy.week < AcademyState.WEEKS_PER_SEMESTER -> academy.copy(week = academy.week + 1)
            // Mid-year: the Squad Leader Board meets before the Spring term
            academy.semester == Semester.FALL -> academy.copy(semester = Semester.SPRING, week = 1, squadLeadersPending = true)
            else -> academy.copy(year = academy.year + 1, semester = Semester.FALL, week = 1)
        }
        if (academy.week == 1) cadets = cadets.map { it.copy(demerits = 0) }
        // Staff: a new year ages and retires them; every term brings new applicants
        if (academy.week == 1 && academy.semester == Semester.FALL) StaffRules.yearEnd(academy, rng).let { (a2, l) -> academy = a2; lines += l }
        if (academy.week == 1) academy = StaffRules.refreshApplicants(academy, rng)
        academy = academy.copy(officeHours = CampusRules.officeHours(academy), rngSeed = rng.nextLong())

        // The inbox: unanswered items expire, new ones arrive
        run {
            val (s2, l) = Inbox.week(GameState(academy, curriculum, cadets, alumni, input.uniform), rng)
            academy = s2.academy; cadets = s2.cadets; lines += l
        }

        val next = GameState(academy, curriculum, cadets, alumni, input.uniform)
        // 7) A dilemma for the coming week (not during the first week of a term)
        if (academy.pendingDilemmaId == null && academy.week > 1) {
            Dilemmas.roll(next, rng, chancePct = 15)?.let { id ->
                val p = Dilemmas.decode(id, next)
                if (p != null) lines += ReportLine(ReportTone.WARN, "On your desk: ${p.dilemma.title}.")
                academy = academy.copy(pendingDilemmaId = id, recentDilemmas = (academy.recentDilemmas + id.substringBefore(":")).takeLast(Dilemmas.NO_REPEAT))
            }
        }

        // Renown comes harder the more an academy already has: the week's prestige gains taper near the top.
        val gained = academy.prestige - start.prestige
        if (gained > 0) academy = academy.copy(prestige = start.prestige + (gained * prestigeTaper(start.prestige)).roundToInt().coerceAtLeast(1))

        lines.add(0, ReportLine(if (ledger.net >= 0) ReportTone.NEUTRAL else ReportTone.WARN,
            "Treasury ${Dilemmas.signed(ledger.net)}: appropriation ${ledger.appropriation}, payroll ${ledger.payroll}, upkeep ${ledger.upkeep}, curriculum ${ledger.curriculum}, uniforms ${ledger.uniforms}."))

        val report = WeeklyReport(
            turn = start.turn,
            title = "$title · ${start.dateLabel}",
            lines = lines,
            treasuryDelta = academy.treasury - start.treasury,
            prestigeDelta = academy.prestige - start.prestige,
            honorDelta = academy.honor - start.honor
        )
        return TurnResult(next.copy(academy = academy), report)
    }

    /**
     * A cadet's expected exam mark: academics, judged against what their class year is expected to know
     * (seniors sit harder papers), minus a penalty for exhaustion.
     */
    fun examScore(c: Cadet): Double = c.academics - c.classYear.ordinal * 6.0 - (if (c.fatigue > 60) 8.0 else 0.0)

    const val DEANS_LIST_SCORE = 54.0

    /** Share of a prestige gain an academy keeps at [prestige]: nearly all early on, a quarter near the top. */
    fun prestigeTaper(prestige: Int): Double = (1.15 - prestige / 1000.0).coerceIn(0.15, 1.0)

    private data class ExamResult(val cadets: List<Cadet>, val lines: List<ReportLine>, val prestigeDelta: Int, val scores: Map<String, Double>)

    private fun finals(cadets: List<Cadet>, rng: Random, bonus: Double): ExamResult {
        if (cadets.isEmpty()) return ExamResult(cadets, emptyList(), 0, emptyMap())
        val scores = mutableMapOf<String, Double>()
        var newProbation = 0
        var dismissed = 0
        var cleared = 0
        val after = cadets.mapNotNull { c ->
            val score = examScore(c) + bonus + rng.nextDouble(-8.0, 8.0)
            scores[c.id] = score
            when {
                score < PROBATION_SCORE && c.onProbation -> { dismissed++; null }
                score < PROBATION_SCORE -> { newProbation++; c.copy(onProbation = true) }
                else -> {
                    if (c.onProbation) cleared++
                    c.copy(onProbation = false)
                }
            }
        }
        val avg = cadets.averageOf { it.academics }
        val delta = ((avg - 45) / 2).roundToInt().coerceIn(-10, 15)
        val lines = mutableListOf(ReportLine(ReportTone.CEREMONY, "Final examinations: corps average ${avg.roundToInt()}. Prestige ${Dilemmas.signed(delta)}."))
        if (cleared > 0) lines += ReportLine(ReportTone.GOOD, "$cleared ${if (cleared == 1) "cadet" else "cadets"} cleared academic probation.")
        if (newProbation > 0) lines += ReportLine(ReportTone.WARN, "$newProbation ${if (newProbation == 1) "cadet" else "cadets"} placed on academic probation.")
        if (dismissed > 0) lines += ReportLine(ReportTone.BAD, "$dismissed ${if (dismissed == 1) "cadet" else "cadets"} failed a second term on probation and left the academy.")
        return ExamResult(after, lines, delta, scores.filterKeys { id -> after.any { it.id == id } })
    }

    private data class GradResult(val academy: AcademyState, val cadets: List<Cadet>, val alumni: List<Alumnus>, val lines: List<ReportLine>)

    private fun commission(academy: AcademyState, cadets: List<Cadet>, alumni: List<Alumnus>, rng: Random): GradResult {
        val lines = mutableListOf<ReportLine>()
        val firsties = cadets.filter { it.classYear == ClassYear.FIRSTIE }.sortedByDescending { it.overall }
        val honorCut = (firsties.size / 10).coerceAtLeast(1)
        val firstCaptainId = academy.billets[Billet.CORPS_COMMANDER]
        val graduates = firsties.mapIndexed { i, c ->
            val honors = buildList {
                if (i == 0) add("Distinguished Graduate") else if (i < honorCut + 1) add("Honor Graduate")
                if (c.id == firstCaptainId) add("First Captain")
                addAll(AwardRules.honorsText(c))
            }.joinToString(" · ")
            Alumnus(
                id = "a${academy.year}_${c.id}",
                name = c.fullName,
                gradYear = academy.year,
                overall = c.overall.roundToInt(),
                specialty = c.specialty ?: c.bestSpecialty,
                classRank = i + 1,
                honors = honors
            )
        }
        val quality = if (graduates.isEmpty()) 0.0 else graduates.map { it.overall }.average()
        val prestigeGain = (graduates.size * ((quality - 50) / 12)).roundToInt().coerceIn(-20, 35) +
            (AwardRules.commissioningPrestige(firsties) * CampusRules.commissioningAwardFactor(academy)).roundToInt()
        val grant = graduates.size * COMMISSIONING_GRANT
        lines += ReportLine(ReportTone.CEREMONY, "The Class of Year ${academy.year} commissioned ${graduates.size} officers into Aegis Command (average ${quality.roundToInt()}).")
        var retention = 0
        academy.classSizes[academy.year]?.takeIf { it > 0 }?.let { entered ->
            lines += AttritionRules.classLine(academy.year, graduates.size, entered)
            if (academy.year >= AttritionRules.REVIEW_FROM_YEAR) {
                val (p, why) = AttritionRules.retentionVerdict(graduates.size.toDouble() / entered)
                retention = p
                lines += ReportLine(if (p > 0) ReportTone.GOOD else if (p < 0) ReportTone.WARN else ReportTone.NEUTRAL, "$why Prestige ${Dilemmas.signed(p)}.")
            }
        }
        graduates.firstOrNull()?.let { lines += ReportLine(ReportTone.CEREMONY, "Distinguished Graduate: ${it.name}, ${it.specialty.title}.") }
        Specialty.entries.forEach { b ->
            val n = graduates.count { it.specialty == b }
            if (n > 0) lines += ReportLine(ReportTone.NEUTRAL, "$n to ${b.title}.")
        }
        lines += ReportLine(ReportTone.GOOD, "Aegis Command commissioning grant +$grant. Prestige ${Dilemmas.signed(prestigeGain)}.")

        val overdue = cadets.count { SpecialtyRules.flagOverdue(it).specialtyOverdue && !it.specialtyOverdue }
        if (overdue > 0) lines += ReportLine(ReportTone.WARN, "$overdue ${if (overdue == 1) "Yearling ends" else "Yearlings end"} the year without a specialty. Each is on your desk with a recommendation.")
        val remaining = cadets.filter { it.classYear != ClassYear.FIRSTIE }.map { SpecialtyRules.flagOverdue(it).let { c -> c.copy(classYear = c.classYear.next ?: c.classYear) } }
        val prestige = (academy.prestige + prestigeGain + retention).coerceIn(0, 1000)
        // Applicants depend on prestige; the academy enrolls at most 100 cadets in all.
        val applicants = CadetFactory.intakeSize(prestige) + CampusRules.intakeBonus(academy)
        val room = (ChainOfCommand.MAX_CORPS - remaining.size).coerceAtLeast(0)
        val intake = minOf(applicants, room)
        val quality0 = CadetFactory.intakeQuality(prestige) + CampusRules.intakeQualityBonus(academy)
        val nextId = (cadets.mapNotNull { it.id.removePrefix("c").toIntOrNull() }.maxOrNull() ?: 0) + 1
        val plebes = mutableListOf<Cadet>()
        repeat(intake) { i ->
            val (co, sq) = ChainOfCommand.placement(remaining + plebes)
            plebes += CadetFactory.create(rng, "c${nextId + i}", ClassYear.PLEBE, co, quality0, taken = (remaining + plebes).map { it.lastName }.toSet()).copy(squad = sq)
        }
        lines += ReportLine(ReportTone.GOOD, "$intake new plebes reported for Year ${academy.year + 1}" +
            (if (applicants > room) " (the corps is full at ${ChainOfCommand.MAX_CORPS})" else " from $applicants applicants") + ". Classes moved up.")
        // Every billet comes open: the Appointments Board fills them before the new term begins.
        val billets = emptyMap<Billet, String>()
        lines += ReportLine(ReportTone.CEREMONY, "The chain of command stands down. The Appointments Board meets before the new year begins.")
        return GradResult(
            academy = academy.copy(
                treasury = academy.treasury + grant,
                prestige = prestige,
                commissionedTotal = academy.commissionedTotal + graduates.size,
                billets = billets,
                // A new academic year: the awards board starts fresh
                boardUsed = emptyMap(),
                boardConferred = emptyList(),
                boardAdjourned = false,
                appointmentsPending = true,
                sortingPending = true,
                // A new year: the intramural standings start over
                companyPoints = emptyMap(),
                classSizes = academy.classSizes + ((academy.year + 4) to intake)
            ),
            cadets = remaining + plebes,
            alumni = alumni + graduates,
            lines = lines
        )
    }

    private inline fun List<Cadet>.averageOf(f: (Cadet) -> Double) = if (isEmpty()) 0.0 else sumOf(f) / size
}
