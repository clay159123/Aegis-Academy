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

enum class Company(val title: String) { ALPHA("Alpha"), BRAVO("Bravo"), CHARLIE("Charlie"), DELTA("Delta") }

/** The five service attributes every cadet is developed in. */
enum class Attribute(val title: String, val short: String) {
    LEADERSHIP("Leadership", "LDR"),
    TACTICS("Tactics", "TAC"),
    ACADEMICS("Academics", "ACA"),
    FITNESS("Fitness", "FIT"),
    DISCIPLINE("Discipline", "DIS")
}

/** Aegis Command branches graduates are commissioned into (the Aegis Ops 2.0 universe). */
enum class Branch(val title: String, val keyAttributes: List<Attribute>) {
    TACTICAL_CORPS("Aegis Tactical Corps", listOf(Attribute.TACTICS, Attribute.FITNESS)),
    STRATEGIC_INTEL("Strategic Intelligence", listOf(Attribute.ACADEMICS, Attribute.TACTICS)),
    ENGINEERS("Corps of Engineers", listOf(Attribute.ACADEMICS, Attribute.DISCIPLINE)),
    FIELD_COMMAND("Field Command", listOf(Attribute.LEADERSHIP, Attribute.DISCIPLINE))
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
    val cleanTerms: Int = 0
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

    /** Best-fit commissioning branch: the one whose key attributes average highest. */
    val bestBranch: Branch
        get() = Branch.entries.maxBy { b -> b.keyAttributes.sumOf { attr(it) } }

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

data class Curriculum(
    val hours: Map<Pillar, Int> = Pillar.entries.associateWith { 5 },
    val rigor: Rigor = Rigor.STANDARD
) {
    val totalHours: Int get() = hours.values.sum()
    fun hoursFor(p: Pillar): Int = hours[p] ?: 0

    companion object {
        const val MAX_TOTAL_HOURS = 25
        const val MAX_PILLAR_HOURS = 10
    }
}

/** Corps leadership billets, held by senior cadets. */
enum class Billet(val title: String, val company: Company?) {
    FIRST_CAPTAIN("First Captain", null),
    ALPHA_CO("Alpha Company Commander", Company.ALPHA),
    BRAVO_CO("Bravo Company Commander", Company.BRAVO),
    CHARLIE_CO("Charlie Company Commander", Company.CHARLIE),
    DELTA_CO("Delta Company Commander", Company.DELTA)
}

data class AcademyState(
    val year: Int = 1,
    val semester: Semester = Semester.FALL,
    val week: Int = 1,
    val treasury: Int = 60_000,
    /** 0..1000. Drives applicant quality and the Aegis Command appropriation. */
    val prestige: Int = 250,
    /** 0..100. The corps' collective honor and good order. */
    val honor: Double = 70.0,
    val commissionedTotal: Int = 0,
    val pendingDilemmaId: String? = null,
    /** The week's mentoring sessions left. */
    val mentorshipsLeft: Int = MENTORSHIPS_PER_WEEK,
    val billets: Map<Billet, String> = emptyMap(),
    val rngSeed: Long = 1L,
    /** Board awards conferred this academic year. */
    val boardUsed: Map<Award, Int> = emptyMap(),
    /** Awards called into question, awaiting the Commandant's decision. */
    val reviews: List<AwardReview> = emptyList(),
    /** Building tiers that differ from where they started (see [Building.startTier]). */
    val campus: Map<Building, Int> = emptyMap(),
    val projects: List<Project> = emptyList()
) {
    /** A running week counter across the whole career (1-based). */
    val turn: Int get() = (year - 1) * WEEKS_PER_YEAR + (if (semester == Semester.SPRING) WEEKS_PER_SEMESTER else 0) + week

    val dateLabel: String get() = "Year $year · ${semester.label} · Week $week"

    companion object {
        const val WEEKS_PER_SEMESTER = 12
        const val WEEKS_PER_YEAR = 24
        const val MIDTERM_WEEK = 6
        const val MENTORSHIPS_PER_WEEK = 3
    }
}

data class Alumnus(
    val id: String,
    val name: String,
    val gradYear: Int,
    val overall: Int,
    val branch: Branch,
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
