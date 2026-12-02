package com.example.domain.model

/**
 * The academy's officers: a Dean and a Commandant, a head for each department, and a Tactical Officer
 * for each company. They are career Aegis officers, older than the cadets, with the ribbons to show for it.
 */
enum class StaffRole(val title: String, val short: String, val pillar: Pillar? = null, val company: Company? = null) {
    DEAN("Dean of Academics", "Dean"),
    COMMANDANT("Commandant of Cadets", "Commandant"),
    HEAD_TACTICAL("Head of Tactical Command", "Tactics", pillar = Pillar.TACTICAL_COMMAND),
    HEAD_STRATEGY("Head of Strategic Studies", "Strategy", pillar = Pillar.STRATEGY_ETHICS),
    HEAD_PHYSICAL("Head of Physical Readiness", "Physical", pillar = Pillar.PHYSICAL_READINESS),
    HEAD_DRILL("Head of Drill & Honor", "Drill", pillar = Pillar.DRILL_HONOR),
    HEAD_FIELD("Head of Field Doctrine", "Field", pillar = Pillar.FIELD_DOCTRINE),
    TAC_ALPHA("Alpha Company Tactical Officer", "Alpha TAC", company = Company.ALPHA),
    TAC_BRAVO("Bravo Company Tactical Officer", "Bravo TAC", company = Company.BRAVO),
    TAC_CHARLIE("Charlie Company Tactical Officer", "Charlie TAC", company = Company.CHARLIE),
    TAC_DELTA("Delta Company Tactical Officer", "Delta TAC", company = Company.DELTA);

    val senior: Boolean get() = this == DEAN || this == COMMANDANT
    val isHead: Boolean get() = pillar != null
    val isTac: Boolean get() = company != null

    companion object {
        fun head(p: Pillar) = entries.first { it.pillar == p }
        fun tac(co: Company) = entries.first { it.company == co }
    }
}

/** Officer ranks as Aegis Ops wears them: bars, oak leaves and the eagle on the shoulder boards. */
enum class OfficerRank(val title: String, val short: String, val fieldGrade: Boolean) {
    CPT("Captain", "CPT", false),
    MAJ("Major", "MAJ", true),
    LTC("Lieutenant Colonel", "LTC", true),
    COL("Colonel", "COL", true)
}

/** Each officer's way of doing things. */
enum class StaffTrait(val title: String, val blurb: String) {
    DEMANDING("Demanding", "Drives his cadets hard: more growth, more fatigue."),
    BELOVED("Beloved", "The cadets would follow him anywhere: morale."),
    SCHOLAR("Published Scholar", "His name draws attention: prestige."),
    BY_THE_BOOK("By the Book", "Discipline sharpens, morale suffers a little."),
    OLD_HAND("Old Aegis Hand", "Field-wise: tactics and field doctrine land harder."),
    STEADY("Steady", "A calm presence: fewer cadets waver.")
}

/** Seminars professors offer to one specialty: that specialty's cadets grow faster in one attribute. */
enum class Seminar(val title: String, val specialty: Specialty, val attribute: Attribute) {
    CAMPAIGN_PLANNING("Campaign Planning", Specialty.COMMAND_STAFF, Attribute.LEADERSHIP),
    SMALL_UNIT_RAIDS("Small-Unit Raids", Specialty.INFANTRY, Attribute.TACTICS),
    DEMOLITIONS("Demolitions & Bridging", Specialty.ENGINEERS, Attribute.ACADEMICS),
    FIELD_SURGERY("Field Surgery", Specialty.MEDICAL, Attribute.ACADEMICS),
    SIGNALS_INTELLIGENCE("Signals Intelligence", Specialty.SIGNALS, Attribute.TACTICS),
    LONG_RANGE_PATROL("Long-Range Patrol", Specialty.RECON, Attribute.FITNESS)
}

data class StaffMember(
    val id: String,
    val firstName: String,
    val lastName: String,
    val rank: OfficerRank,
    val skinTone: SkinTone,
    val faceSeed: Int,
    /** 1 (poor) to 5 (outstanding). */
    val quality: Int,
    val trait: StaffTrait,
    /** Department heads offer a seminar; it runs only while [seminarOn]. */
    val seminar: Seminar?,
    val seminarOn: Boolean = false,
    val yearsService: Int,
    /** Weekly salary. */
    val salary: Int,
    /** The post he holds, or applies for. */
    val role: StaffRole,
    /** His branch, for collar brass and cord. */
    val branch: Specialty,
    /** Aegis Ops ribbon and badge ids, highest first. */
    val ribbons: List<String>,
    val badges: List<String>,
    /** Has announced he'll retire at the end of the academic year. */
    val retiring: Boolean = false
) {
    val name: String get() = "${rank.short} $firstName $lastName"
    val formalName: String get() = "${rank.title} $lastName"
}
