package com.example.domain.model

/**
 * Aegis Academy core model. Everything here is plain Kotlin so the weekly simulation can be
 * tested on the JVM without Android.
 */

enum class Semester(val label: String) { FALL("Fall"), SPRING("Spring") }

/** Service-academy class years, from newest to most senior. */
enum class ClassYear(val title: String, val formal: String, val stripes: Int) {
    PLEBE("Plebe", "Fourth Class", 0),
    YEARLING("Yearling", "Third Class", 1),
    SECOND_CLASS("Second Class", "Second Class", 2),
    FIRSTIE("Firstie", "First Class", 3);

    val next: ClassYear? get() = entries.getOrNull(ordinal + 1)
}

enum class CompanyEmblem { GAUNTLET, GRIFFIN, WATCHTOWER, RAVEN }

/**
 * The four companies and their identities. [color] marks the company on shoulder boards and its guidon;
 * [trait] is the pillar the company is known for (its hours there count 5% more).
 */
enum class Company(
    val title: String,
    val color: Long,
    val nickname: String,
    val motto: String,
    val emblem: CompanyEmblem,
    val trait: Pillar,
    val character: String
) {
    ALPHA("Alpha", 0xFF9E2A2B, "The Ironclads", "First in, last out", CompanyEmblem.GAUNTLET, Pillar.DRILL_HONOR, "the parade-ground company"),
    BRAVO("Bravo", 0xFF2F5D9E, "The Griffins", "Courage before comfort", CompanyEmblem.GRIFFIN, Pillar.PHYSICAL_READINESS, "the company that wins the field"),
    CHARLIE("Charlie", 0xFF2F7A4F, "The Wardens", "Hold the line", CompanyEmblem.WATCHTOWER, Pillar.FIELD_DOCTRINE, "at home on the range and in the woods"),
    DELTA("Delta", 0xFF1E1E22, "The Ravens", "Eyes open, minds sharp", CompanyEmblem.RAVEN, Pillar.STRATEGY_ETHICS, "scholars and planners");

    /** How well a cadet suits this company: the attributes its pillar trains. */
    fun fit(c: Cadet): Double = trait.trains.entries.sumOf { (a, w) -> c.attr(a) * w }

    companion object { const val TRAIT_BONUS = 0.05 }
}

/** The five service attributes every cadet is developed in. */
enum class Attribute(val title: String, val short: String) {
    LEADERSHIP("Leadership", "LDR"),
    TACTICS("Tactics", "TAC"),
    ACADEMICS("Academics", "ACA"),
    FITNESS("Fitness", "FIT"),
    DISCIPLINE("Discipline", "DIS")
}

/** Insignia drawn on a specialty's collar brass. */
enum class Emblem { STAR, CROSSED_RIFLES, CASTLE, CADUCEUS, LIGHTNING, ARROWHEAD }

/**
 * Cadet specialties, matching the Aegis Ops MOSs graduates commission into. A cadet declares one (as early
 * as enrollment, by the end of Yearling year) and the Superintendent approves it. [weights] are what the
 * specialty calls for; a declared cadet grows faster in its [keyAttributes].
 */
enum class Specialty(
    val title: String,
    val short: String,
    val weights: Map<Attribute, Double>,
    /** Branch color for the collar, cord and field tab, ARGB. */
    val color: Long,
    /** Second cord color (the cord is braided in two colors), ARGB. */
    val cordAccent: Long,
    val emblem: Emblem
) {
    COMMAND_STAFF("Command & Staff", "CMD", mapOf(Attribute.LEADERSHIP to 0.6, Attribute.ACADEMICS to 0.4), 0xFF8C1D28, 0xFFD9AE4F, Emblem.STAR),
    INFANTRY("Infantry", "INF", mapOf(Attribute.TACTICS to 0.55, Attribute.FITNESS to 0.45), 0xFF6FA8DC, 0xFF6FA8DC, Emblem.CROSSED_RIFLES),
    ENGINEERS("Engineers & EOD", "ENG", mapOf(Attribute.ACADEMICS to 0.45, Attribute.DISCIPLINE to 0.35, Attribute.TACTICS to 0.2), 0xFFC0392B, 0xFFF4F2EE, Emblem.CASTLE),
    MEDICAL("Medical", "MED", mapOf(Attribute.ACADEMICS to 0.55, Attribute.DISCIPLINE to 0.25, Attribute.FITNESS to 0.2), 0xFF6B1E2E, 0xFFF4F2EE, Emblem.CADUCEUS),
    SIGNALS("Signals", "SIG", mapOf(Attribute.ACADEMICS to 0.5, Attribute.TACTICS to 0.5), 0xFFE07B24, 0xFFF4F2EE, Emblem.LIGHTNING),
    RECON("Reconnaissance", "RCN", mapOf(Attribute.TACTICS to 0.4, Attribute.FITNESS to 0.35, Attribute.LEADERSHIP to 0.25), 0xFF1B1B1D, 0xFFD9AE4F, Emblem.ARROWHEAD);

    val keyAttributes: Set<Attribute> get() = weights.keys

    fun fit(c: Cadet): Double = weights.entries.sumOf { (a, w) -> c.attr(a) * w }
}

enum class SkinTone(val argb: Long, val shadowArgb: Long) {
    FAIR(0xFFF3D5C0, 0xFFD9AE94),
    LIGHT(0xFFE8BE9C, 0xFFC99A78),
    MEDIUM(0xFFC9946A, 0xFFA5734E),
    TAN(0xFFA9714A, 0xFF87563A),
    BROWN(0xFF7E5034, 0xFF633D27),
    DEEP(0xFF573522, 0xFF3F2618)
}

data class Cadet(
    val id: String,
    val firstName: String,
    val lastName: String,
    val skinTone: SkinTone,
    val faceSeed: Int,
    val hometown: String,
    val classYear: ClassYear,
    val company: Company,
    /** Squad within the company: 1 or 2. */
    val squad: Int = 1,
    val leadership: Double,
    val tactics: Double,
    val academics: Double,
    val fitness: Double,
    val discipline: Double,
    val morale: Double = 70.0,
    val fatigue: Double = 10.0,
    /** Hidden growth multiplier, 0.75..1.30. Revealed loosely by the dossier as "Potential". */
    val potential: Double = 1.0,
    val demerits: Int = 0,
    val onProbation: Boolean = false,
    /** Academic week number (absolute) this cadet was last mentored, to stop repeat mentoring in one week. */
    val lastMentoredTurn: Int = -1,
    /** Awards held: count for repeatable ribbons, grade (1..3) for Marksmanship, 1 otherwise. */
    val awards: Map<Award, Int> = emptyMap(),
    /** Consecutive terms finished without a demerit (Honor Code Ribbon). */
    val cleanTerms: Int = 0,
    /** Approved specialty. */
    val specialty: Specialty? = null,
    /** A declaration awaiting the Superintendent's approval. */
    val declared: Specialty? = null,
    /** Still undeclared at the end of Yearling year: on the Superintendent's desk. */
    val specialtyOverdue: Boolean = false,
    /** Week (turn) the Superintendent last talked with him about his declaration or his doubts. */
    val counseledTurn: Int = -1,
    /** Thinking of leaving, and why. */
    val wavering: WaverReason? = null,
    val waverWeeks: Int = 0,
    /** The specialty he asked for and was refused. */
    val deniedSpecialty: Specialty? = null
) {
    fun holds(a: Award) = (awards[a] ?: 0) > 0
    val awardCount: Int get() = awards.values.count { it > 0 }

    val fullName: String get() = "$firstName $lastName"
    val formalName: String get() = "Cadet $lastName"

    fun attr(a: Attribute): Double = when (a) {
        Attribute.LEADERSHIP -> leadership
        Attribute.TACTICS -> tactics
        Attribute.ACADEMICS -> academics
        Attribute.FITNESS -> fitness
        Attribute.DISCIPLINE -> discipline
    }

    fun withAttr(a: Attribute, v: Double): Cadet {
        val c = v.coerceIn(0.0, 100.0)
        return when (a) {
            Attribute.LEADERSHIP -> copy(leadership = c)
            Attribute.TACTICS -> copy(tactics = c)
            Attribute.ACADEMICS -> copy(academics = c)
            Attribute.FITNESS -> copy(fitness = c)
            Attribute.DISCIPLINE -> copy(discipline = c)
        }
    }

    val overall: Double get() = (leadership + tactics + academics + fitness + discipline) / 5.0

    /** The specialty this cadet's strengths suit best. */
    val bestSpecialty: Specialty get() = Specialty.entries.maxBy { it.fit(this) }

    val potentialLabel: String
        get() = when {
            potential >= 1.18 -> "Exceptional"
            potential >= 1.05 -> "High"
            potential >= 0.93 -> "Steady"
            else -> "Developing"
        }
}

/** Weekly curriculum pillars and what each one trains. Weights per pillar add up to 1. */
enum class Pillar(val title: String, val blurb: String, val trains: Map<Attribute, Double>) {
    TACTICAL_COMMAND("Tactical Command", "Small-unit tactics, orders and wargaming",
        mapOf(Attribute.TACTICS to 0.65, Attribute.LEADERSHIP to 0.35)),
    STRATEGY_ETHICS("Strategic Studies & Ethics", "History, strategy, law of armed conflict",
        mapOf(Attribute.ACADEMICS to 0.7, Attribute.LEADERSHIP to 0.3)),
    PHYSICAL_READINESS("Physical Readiness", "Conditioning, combatives, swim and obstacle course",
        mapOf(Attribute.FITNESS to 1.0)),
    DRILL_HONOR("Drill & Honor", "Parade drill, inspections, the honor code",
        mapOf(Attribute.DISCIPLINE to 0.8, Attribute.LEADERSHIP to 0.2)),
    FIELD_DOCTRINE("Aegis Field Doctrine", "Field exercises, navigation and Aegis procedures",
        mapOf(Attribute.TACTICS to 0.4, Attribute.FITNESS to 0.35, Attribute.DISCIPLINE to 0.25))
}

enum class Rigor(val title: String, val growth: Double, val fatigue: Double) {
    RELAXED("Relaxed", 0.8, 0.7),
    STANDARD("Standard", 1.0, 1.0),
    DEMANDING("Demanding", 1.25, 1.4)
}

/**
 * The timetable: a core curriculum every cadet takes ([CORE_HOURS] a week), plus a track of
 * [TRACK_HOURS] set for each specialty, and General Studies for cadets who have none yet.
 */
data class Curriculum(
    val core: Map<Pillar, Int> = DEFAULT_CORE,
    val tracks: Map<Specialty, Map<Pillar, Int>> = Specialty.entries.associateWith { recommended(it) },
    val general: Map<Pillar, Int> = DEFAULT_GENERAL,
    val rigor: Rigor = Rigor.STANDARD
) {
    /** A track's hours: a specialty's, or General Studies for [sp] == null. */
    fun track(sp: Specialty?): Map<Pillar, Int> = if (sp == null) general else tracks[sp] ?: recommended(sp)

    /** The full weekly schedule for a cadet of specialty [sp]: core plus his track. */
    fun schedule(sp: Specialty?): Map<Pillar, Int> = Pillar.entries.associateWith { (core[it] ?: 0) + (track(sp)[it] ?: 0) }

    fun hours(sp: Specialty?, p: Pillar): Int = schedule(sp)[p] ?: 0
    fun totalFor(sp: Specialty?): Int = schedule(sp).values.sum()
    val coreTotal: Int get() = core.values.sum()
    fun trackTotal(sp: Specialty?): Int = track(sp).values.sum()

    /** Average weekly hours of [p] across [cadets] (their own schedules). */
    fun averageHours(p: Pillar, cadets: List<Cadet>): Double =
        if (cadets.isEmpty()) hours(null, p).toDouble() else cadets.sumOf { hours(it.specialty, p) }.toDouble() / cadets.size

    fun averageTotal(cadets: List<Cadet>): Double =
        if (cadets.isEmpty()) totalFor(null).toDouble() else cadets.sumOf { totalFor(it.specialty) }.toDouble() / cadets.size

    fun withTrack(sp: Specialty?, hours: Map<Pillar, Int>) = if (sp == null) copy(general = hours) else copy(tracks = tracks + (sp to hours))

    companion object {
        const val CORE_HOURS = 15
        const val TRACK_HOURS = 10
        const val MAX_CORE_PILLAR = 6
        const val MAX_TRACK_PILLAR = 6
        val MAX_TOTAL_HOURS = CORE_HOURS + TRACK_HOURS

        val DEFAULT_CORE = mapOf(
            Pillar.TACTICAL_COMMAND to 3, Pillar.STRATEGY_ETHICS to 3, Pillar.PHYSICAL_READINESS to 3, Pillar.DRILL_HONOR to 4, Pillar.FIELD_DOCTRINE to 2
        )
        val DEFAULT_GENERAL = Pillar.entries.associateWith { 2 }

        /** Each specialty's recommended track: the subjects its officers need most. */
        fun recommended(sp: Specialty?): Map<Pillar, Int> = Pillar.entries.associateWith { 0 } + when (sp) {
            null -> DEFAULT_GENERAL
            Specialty.COMMAND_STAFF -> mapOf(Pillar.STRATEGY_ETHICS to 4, Pillar.TACTICAL_COMMAND to 4, Pillar.DRILL_HONOR to 2)
            Specialty.INFANTRY -> mapOf(Pillar.FIELD_DOCTRINE to 4, Pillar.TACTICAL_COMMAND to 3, Pillar.PHYSICAL_READINESS to 3)
            Specialty.ENGINEERS -> mapOf(Pillar.STRATEGY_ETHICS to 4, Pillar.DRILL_HONOR to 3, Pillar.FIELD_DOCTRINE to 3)
            Specialty.MEDICAL -> mapOf(Pillar.STRATEGY_ETHICS to 6, Pillar.PHYSICAL_READINESS to 2, Pillar.DRILL_HONOR to 2)
            Specialty.SIGNALS -> mapOf(Pillar.STRATEGY_ETHICS to 5, Pillar.TACTICAL_COMMAND to 3, Pillar.FIELD_DOCTRINE to 2)
            Specialty.RECON -> mapOf(Pillar.FIELD_DOCTRINE to 4, Pillar.PHYSICAL_READINESS to 4, Pillar.TACTICAL_COMMAND to 2)
        }
    }
}

/** Why a cadet is thinking of leaving. */
enum class WaverReason(val title: String, val detail: String) {
    PRESSURE("The pressure", "worn down by the pace and the discipline"),
    HOMESICK("Homesickness", "a plebe missing home"),
    SPECIALTY("Denied his specialty", "his heart was set on the specialty you refused"),
    PERSONAL("Family matters", "trouble at home pulling him away")
}

/** The kinds of leadership billet, who may hold them, and who normally does. */
enum class BilletRole(val title: String, val short: String, val officer: Boolean, val eligible: Set<ClassYear>, val usual: ClassYear) {
    CORPS_COMMANDER("Corps Commander (First Captain)", "Corps CO", true, setOf(ClassYear.FIRSTIE), ClassYear.FIRSTIE),
    DEPUTY_COMMANDER("Deputy Corps Commander", "Deputy", true, setOf(ClassYear.FIRSTIE, ClassYear.SECOND_CLASS), ClassYear.FIRSTIE),
    COMMAND_SERGEANT_MAJOR("Command Sergeant Major", "CSM", false, setOf(ClassYear.SECOND_CLASS, ClassYear.FIRSTIE), ClassYear.SECOND_CLASS),
    COMPANY_COMMANDER("Company Commander", "Co. CO", true, setOf(ClassYear.FIRSTIE, ClassYear.SECOND_CLASS), ClassYear.FIRSTIE),
    EXECUTIVE_OFFICER("Executive Officer", "XO", true, setOf(ClassYear.FIRSTIE, ClassYear.SECOND_CLASS), ClassYear.FIRSTIE),
    FIRST_SERGEANT("First Sergeant", "1SG", false, setOf(ClassYear.SECOND_CLASS, ClassYear.FIRSTIE), ClassYear.SECOND_CLASS),
    SQUAD_LEADER("Squad Leader", "Sqd Ldr", false, setOf(ClassYear.YEARLING, ClassYear.SECOND_CLASS), ClassYear.YEARLING)
}

/**
 * The chain of command: one corps of four companies, each of two squads. The corps has a commander, a
 * deputy and a command sergeant major; each company a commander, an executive officer and a first sergeant;
 * each squad a squad leader.
 */
enum class Billet(val role: BilletRole, val company: Company?, val squad: Int? = null) {
    CORPS_COMMANDER(BilletRole.CORPS_COMMANDER, null),
    DEPUTY_COMMANDER(BilletRole.DEPUTY_COMMANDER, null),
    COMMAND_SERGEANT_MAJOR(BilletRole.COMMAND_SERGEANT_MAJOR, null),
    A_CO(BilletRole.COMPANY_COMMANDER, Company.ALPHA), A_XO(BilletRole.EXECUTIVE_OFFICER, Company.ALPHA), A_1SG(BilletRole.FIRST_SERGEANT, Company.ALPHA),
    A_SQ1(BilletRole.SQUAD_LEADER, Company.ALPHA, 1), A_SQ2(BilletRole.SQUAD_LEADER, Company.ALPHA, 2),
    B_CO(BilletRole.COMPANY_COMMANDER, Company.BRAVO), B_XO(BilletRole.EXECUTIVE_OFFICER, Company.BRAVO), B_1SG(BilletRole.FIRST_SERGEANT, Company.BRAVO),
    B_SQ1(BilletRole.SQUAD_LEADER, Company.BRAVO, 1), B_SQ2(BilletRole.SQUAD_LEADER, Company.BRAVO, 2),
    C_CO(BilletRole.COMPANY_COMMANDER, Company.CHARLIE), C_XO(BilletRole.EXECUTIVE_OFFICER, Company.CHARLIE), C_1SG(BilletRole.FIRST_SERGEANT, Company.CHARLIE),
    C_SQ1(BilletRole.SQUAD_LEADER, Company.CHARLIE, 1), C_SQ2(BilletRole.SQUAD_LEADER, Company.CHARLIE, 2),
    D_CO(BilletRole.COMPANY_COMMANDER, Company.DELTA), D_XO(BilletRole.EXECUTIVE_OFFICER, Company.DELTA), D_1SG(BilletRole.FIRST_SERGEANT, Company.DELTA),
    D_SQ1(BilletRole.SQUAD_LEADER, Company.DELTA, 1), D_SQ2(BilletRole.SQUAD_LEADER, Company.DELTA, 2);

    val title: String get() = when {
        company == null -> role.title
        squad != null -> "${company.title} ${squadName(squad)} Squad Leader"
        else -> "${company.title} Company ${role.title}"
    }

    companion object {
        fun squadName(n: Int) = if (n == 1) "1st" else "2nd"
        fun of(role: BilletRole, company: Company? = null, squad: Int? = null) = entries.first { it.role == role && it.company == company && it.squad == squad }
    }
}

data class AcademyState(
    val year: Int = 1,
    val semester: Semester = Semester.FALL,
    val week: Int = 1,
    val treasury: Int = 60_000,
    /** 0..1000. Drives applicant quality and the Aegis Command appropriation. */
    val prestige: Int = 250,
    /** 0..100. The corps' collective honor and good order. */
    val honor: Double = 60.0,
    val commissionedTotal: Int = 0,
    val pendingDilemmaId: String? = null,
    /** The week's mentoring sessions left. */
    val officeHours: Int = OFFICE_HOURS_PER_WEEK,
    val billets: Map<Billet, String> = emptyMap(),
    val rngSeed: Long = 1L,
    /** Board awards conferred this academic year. */
    val boardUsed: Map<Award, Int> = emptyMap(),
    /** Between academic years every billet is filled anew at the Appointments Board. */
    val appointmentsPending: Boolean = false,
    /** The incoming plebes are sorted into companies at the start of each year. */
    val sortingPending: Boolean = false,
    /** Squad leaders are chosen at mid-year, between the Fall and Spring terms. */
    val squadLeadersPending: Boolean = false,
    /** The annual Awards Board has met and adjourned this year. */
    val boardAdjourned: Boolean = false,
    /** Awards called into question, awaiting the Commandant's decision. */
    val reviews: List<AwardReview> = emptyList(),
    /** Billet holders flagged for review: keep, warn or relieve. */
    val billetReviews: List<BilletReview> = emptyList(),
    /** Building tiers that differ from where they started (see [Building.startTier]). */
    val campus: Map<Building, Int> = emptyMap(),
    val projects: List<Project> = emptyList(),
    /** This year's intramural standings. */
    val companyPoints: Map<Company, Int> = emptyMap(),
    /** Years each company was Honor Company: a streamer on its guidon for each. */
    val streamers: Map<Company, List<Int>> = emptyMap(),
    /** Recently seen dilemmas, so none repeats too soon. */
    val recentDilemmas: List<String> = emptyList(),
    /** Open inbox items, and the kinds seen lately (so they don't repeat too soon). */
    val inbox: List<InboxEntry> = emptyList(),
    val recentInbox: List<String> = emptyList(),
    /** Events booked or accepted for coming weeks. */
    val calendar: List<Booking> = emptyList(),
    /** Board awards conferred this year, as "cadetId:AWARD", for the Awards Ceremony. */
    val boardConferred: List<String> = emptyList(),
    /** A ceremony to show the Superintendent now, and the most recent ones to look back on. */
    val pendingCeremony: Ceremony? = null,
    val ceremonies: List<Ceremony> = emptyList(),
    /** The academy's officers, and those applying for posts this term. */
    val staff: List<StaffMember> = emptyList(),
    val applicants: List<StaffMember> = emptyList(),
    /** How many plebes entered each class, keyed by the year that class graduates. */
    val classSizes: Map<Int, Int> = emptyMap()
) {
    /** A running week counter across the whole career (1-based). */
    val turn: Int get() = (year - 1) * WEEKS_PER_YEAR + (if (semester == Semester.SPRING) WEEKS_PER_SEMESTER else 0) + week

    val dateLabel: String get() = "Year $year · ${semester.label} · Week $week"

    companion object {
        const val WEEKS_PER_SEMESTER = 12
        const val WEEKS_PER_YEAR = 24
        const val MIDTERM_WEEK = 6
        const val OFFICE_HOURS_PER_WEEK = 4
    }
}

/** An item in the Superintendent's inbox: "id" or "id:cadetId", answerable through [expiresTurn]. */
data class InboxEntry(val key: String, val expiresTurn: Int, /** For an invitation, the turn it is for. */ val arg: Int = 0)

/** Events on the term calendar. Some come only by invitation. */
enum class EventType(val title: String, val blurb: String, val cost: Int, val invitationOnly: Boolean = false) {
    FORMAL_BALL("Formal Ball", "Morale +6 · Prestige +2 · a little rest", 2500),
    FAMILY_WEEKEND("Family Weekend", "Morale +5 (plebes +8) · steadies homesick cadets", 1200),
    FIELD_EXERCISE("Field Exercise", "Tactics +1.5 (more with better field kit) · fitness +1 · fatigue +10", 2000),
    ACADEMIC_SYMPOSIUM("Academic Symposium", "Upperclassmen academics +1.2 · Prestige +2", 1500),
    REVIEW_PARADE("Review Parade", "Prestige by how smart the uniform is (−2 to +5) · Honor +1", 1000),
    ALUMNI_WEEKEND("Alumni Weekend", "Gifts that grow with prestige and alumni · Prestige +1", 1500),
    GENERAL_VISIT("A General's Visit", "Prestige −4 to +8 by the corps' discipline and uniform", 0, invitationOnly = true),
    CITY_PARADE("Founders' Day Parade", "Prestige +3 · Honor +1 · fatigue +6", 0, invitationOnly = true),
    KESTREL_EXCHANGE("Kestrel Exchange", "Firsties tactics and leadership +1 · Prestige +2", 600, invitationOnly = true),
    CHARITY_GALA("Charity Gala", "Pledges of 3,000+ · Prestige +1", 0, invitationOnly = true)
}

data class Booking(val type: EventType, val turn: Int, val invited: Boolean)

data class Alumnus(
    val id: String,
    val name: String,
    val gradYear: Int,
    val overall: Int,
    val specialty: Specialty,
    val classRank: Int,
    val honors: String
)

enum class ReportTone { GOOD, NEUTRAL, WARN, BAD, CEREMONY }

data class ReportLine(val tone: ReportTone, val text: String)

data class WeeklyReport(
    val turn: Int,
    val title: String,
    val lines: List<ReportLine>,
    val treasuryDelta: Int,
    val prestigeDelta: Int,
    val honorDelta: Double
)

/** Everything the simulation needs for one turn. */
data class GameState(
    val academy: AcademyState,
    val curriculum: Curriculum,
    val cadets: List<Cadet>,
    val alumni: List<Alumnus> = emptyList(),
    val uniform: UniformConfig = UniformConfig()
) {
    val corpsMorale: Double get() = if (cadets.isEmpty()) 0.0 else cadets.sumOf { it.morale } / cadets.size
    val corpsFatigue: Double get() = if (cadets.isEmpty()) 0.0 else cadets.sumOf { it.fatigue } / cadets.size
    fun cadet(id: String?): Cadet? = id?.let { i -> cadets.firstOrNull { it.id == i } }
}


/** Why a billet holder is under review. */
enum class BilletLapse(val title: String) { CONDUCT("Conduct"), ACADEMIC("Academics"), PERFORMANCE("Performance") }

/** What the Commandant's staff advises for a billet review. */
enum class BilletVerdict(val title: String) { KEEP("Keep him"), WARN("Warn him"), RELIEVE("Relieve him") }

data class BilletReview(val cadetId: String, val billet: Billet, val cause: BilletLapse, val reason: String, val advice: BilletVerdict)


/** The pictures taken when boards close: who was honored, in their new uniforms. */
enum class CeremonyKind(val title: String, val place: String) {
    AWARDS("Awards Ceremony", "Heritage Hall"),
    CHANGE_OF_COMMAND("Change of Command", "Parade Plain"),
    SQUAD_LEADERS("Squad Leaders", "Parade Plain")
}

/** One cadet as he stood at a ceremony, kept so the picture survives his graduation. */
data class Sitter(
    val firstName: String,
    val lastName: String,
    val skinTone: SkinTone,
    val faceSeed: Int,
    val classYear: ClassYear,
    val company: Company,
    val specialty: Specialty?,
    val awards: Map<Award, Int>,
    val rank: CadetRank,
    val corpsStaff: Boolean,
    val commander: Boolean,
    /** What he was honored for: an award or a billet. */
    val caption: String
)

data class Ceremony(val kind: CeremonyKind, val year: Int, val semester: Semester, val sitters: List<Sitter>) {
    val title: String get() = "${kind.title} · Year $year"
}
