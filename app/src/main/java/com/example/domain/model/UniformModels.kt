package com.example.domain.model

/**
 * Aegis Academy uniforms: West Point–style full dress gray with an Aegis touch, plus a field uniform.
 * The Superintendent sets everything academy-wide; what an individual cadet wears follows from their
 * rank, which comes from class year and billet.
 */

/** What a rank wears on the sleeve: chevrons, plus rockers below, bars below, and a diamond or star above. */
data class RankInsignia(val chevrons: Int, val rockers: Int = 0, val bars: Int = 0, val diamond: Boolean = false, val star: Boolean = false)

/**
 * Cadet rank, lowest to highest. Class year sets the base rank; billets raise it. Order matters: the
 * Regalia score checks that regalia never shrinks as rank rises.
 */
enum class CadetRank(val title: String, val short: String, val isOfficer: Boolean, val insignia: RankInsignia) {
    PRIVATE("Cadet Private", "PVT", false, RankInsignia(0)),
    CORPORAL("Cadet Corporal", "CPL", false, RankInsignia(2)),
    SERGEANT("Cadet Sergeant", "SGT", false, RankInsignia(3)),
    STAFF_SERGEANT("Cadet Staff Sergeant", "SSG", false, RankInsignia(3, rockers = 1)),
    FIRST_SERGEANT("Cadet First Sergeant", "1SG", false, RankInsignia(3, rockers = 2, diamond = true)),
    COMMAND_SERGEANT_MAJOR("Cadet Command Sergeant Major", "CSM", false, RankInsignia(3, rockers = 2, star = true)),
    LIEUTENANT("Cadet Lieutenant", "LT", true, RankInsignia(3, bars = 1)),
    FIRST_LIEUTENANT("Cadet First Lieutenant", "1LT", true, RankInsignia(3, bars = 2)),
    CAPTAIN("Cadet Captain", "CPT", true, RankInsignia(4)),
    MAJOR("Cadet Major", "MAJ", true, RankInsignia(4, bars = 1)),
    FIRST_CAPTAIN("First Captain", "1CPT", true, RankInsignia(4, star = true));

    val chevrons: Int get() = insignia.chevrons

    /** The uniform group this rank dresses with. */
    val group: RankGroup get() = when (this) {
        PRIVATE -> RankGroup.PLEBE
        CORPORAL, SERGEANT -> RankGroup.NCO
        STAFF_SERGEANT, FIRST_SERGEANT -> RankGroup.SNCO
        LIEUTENANT, FIRST_LIEUTENANT, CAPTAIN -> RankGroup.OFFICER
        COMMAND_SERGEANT_MAJOR, MAJOR, FIRST_CAPTAIN -> RankGroup.CORPS_STAFF
    }

    companion object {
        fun of(year: ClassYear, billet: Billet?): CadetRank = when (billet?.role) {
            BilletRole.CORPS_COMMANDER -> FIRST_CAPTAIN
            BilletRole.DEPUTY_COMMANDER -> MAJOR
            BilletRole.COMPANY_COMMANDER -> CAPTAIN
            BilletRole.EXECUTIVE_OFFICER -> FIRST_LIEUTENANT
            BilletRole.COMMAND_SERGEANT_MAJOR -> COMMAND_SERGEANT_MAJOR
            BilletRole.FIRST_SERGEANT -> FIRST_SERGEANT
            BilletRole.SQUAD_LEADER -> STAFF_SERGEANT
            null -> when (year) {
                ClassYear.PLEBE -> PRIVATE
                ClassYear.YEARLING -> CORPORAL
                ClassYear.SECOND_CLASS -> SERGEANT
                ClassYear.FIRSTIE -> LIEUTENANT
            }
        }
    }
}

/**
 * Regalia is set per group, not per rank: every rank in a group wears the same plume, sash, sabre and
 * chevron color. Order matters: the chain-of-command score checks that regalia never shrinks up the groups.
 */
enum class RankGroup(val title: String, val short: String, val isOfficer: Boolean, val who: String) {
    PLEBE("Plebes", "Plebe", false, "Plebes: cadet privates."),
    NCO("Cadet NCOs", "NCO", false, "Yearlings and Second Classmen: cadet corporals and sergeants."),
    SNCO("Senior NCOs", "SNCO", false, "Squad leaders and company first sergeants."),
    OFFICER("Cadet Officers", "Officer", true, "Firsties, company executive officers and company commanders."),
    CORPS_STAFF("Corps Staff", "Staff", true, "The Corps Commander, his deputy and the Command Sergeant Major.");

    val ranks: List<CadetRank> get() = CadetRank.entries.filter { it.group == this }
}

/** How cadet officers show their rank. NCOs always wear sleeve chevrons. */
enum class OfficerInsignia(val title: String) {
    CHEVRONS("Sleeve chevrons"),
    PIPS("Shoulder-board pips"),
    CUFF_BRAID("Cuff braid"),
    BOTH("Cuff braid and pips")
}

enum class UniformMode(val title: String) { PARADE("Parade"), FIELD("Field") }

/**
 * Every option has a weekly cost per cadet wearing it and a "smartness" that feeds the Regalia score.
 * Colors are ARGB.
 */
interface UniformOption {
    val title: String
    val cost: Int
    val smart: Int
}

enum class CoatColor(override val title: String, val argb: Long, val shadeArgb: Long, override val cost: Int, override val smart: Int) : UniformOption {
    CADET_GRAY("Cadet Gray", 0xFF7D828A, 0xFF62666D, 2, 12),
    GRANITE("Aegis Granite", 0xFF4A5261, 0xFF394150, 3, 14),
    MIDNIGHT("Midnight Slate", 0xFF2C3340, 0xFF1F252F, 3, 13)
}

enum class TrimColor(override val title: String, val argb: Long, override val cost: Int, override val smart: Int) : UniformOption {
    BLACK("Black", 0xFF1B1B1D, 1, 10),
    CRIMSON("Aegis Crimson", 0xFF8C1D28, 2, 13),
    BRASS("Brass", 0xFFC49A3C, 3, 12)
}

enum class ButtonStyle(override val title: String, val argb: Long, override val cost: Int, override val smart: Int) : UniformOption {
    BRASS_BALL("Brass Ball", 0xFFD9AE4F, 1, 10),
    AEGIS_CREST("Aegis Crest", 0xFFE0B75A, 2, 13),
    SILVER("Polished Silver", 0xFFD7DBE0, 2, 11)
}

enum class Trousers(override val title: String, val argb: Long, val stripeArgb: Long?, override val cost: Int, override val smart: Int) : UniformOption {
    GRAY_BLACK_STRIPE("Gray, Black Stripe", 0xFF6E737B, 0xFF1B1B1D, 1, 10),
    GRAY_CRIMSON_STRIPE("Gray, Crimson Stripe", 0xFF6E737B, 0xFF8C1D28, 2, 12),
    WHITE("Parade White", 0xFFF1EFEA, null, 3, 13)
}

enum class Headgear(override val title: String, override val cost: Int, override val smart: Int) : UniformOption {
    SHAKO("Tall Shako", 3, 14),
    KEPI("Kepi", 1, 9),
    PEAKED_CAP("Peaked Cap", 2, 11)
}

enum class Belts(override val title: String, override val cost: Int, override val smart: Int) : UniformOption {
    WAIST_BELT("White Waist Belt", 1, 12),
    BLACK_LEATHER("Black Leather Belt", 1, 9)
}

enum class FieldPattern(override val title: String, val base: Long, val spots: List<Long>, override val cost: Int, override val smart: Int) : UniformOption {
    AEGIS_DIGITAL("Aegis Gray Digital", 0xFF6F7670, listOf(0xFF4F5650, 0xFF8C928A, 0xFF3C423D), 3, 13),
    WOODLAND("Woodland", 0xFF5D6B45, listOf(0xFF3B4A2C, 0xFF7A6A44, 0xFF23291B), 2, 10),
    ARID("Arid", 0xFFB49E78, listOf(0xFF8E7A55, 0xFFCDBB95, 0xFF6E5E42), 2, 11)
}

enum class FieldCover(override val title: String, override val cost: Int, override val smart: Int) : UniformOption {
    PATROL_CAP("Patrol Cap", 1, 10),
    BOONIE("Boonie Hat", 1, 10),
    HELMET("Combat Helmet", 3, 12)
}

/** How a cadet's specialty shows on the parade uniform. Undeclared cadets wear plain brass. */
enum class SpecialtyMark(override val title: String, override val cost: Int, override val smart: Int) : UniformOption {
    BRASS_AND_CORD("Branch Collar Brass & Shoulder Cord", 0, 0),
    COLORED_COLLAR("Collar in Branch Color", 0, 0)
}

/** The Corps Commander's own mark of distinction, worn on top of the Corps Staff regalia. */
enum class CommanderMark(override val title: String, override val cost: Int, override val smart: Int) : UniformOption {
    GOLD_SASH("Gold Command Sash", 0, 0),
    WHITE_GLOVES("White Parade Gloves", 0, 0),
    COLLAR_STARS("Gold Collar Stars", 0, 0)
}

/** The six academy-wide parade pieces. Each remembers the year it was adopted: the longer worn, the more tradition it carries. */
enum class ParadePiece(val title: String) { COAT("Coat"), TRIM("Trim"), BUTTONS("Buttons"), TROUSERS("Trousers"), HEADGEAR("Headgear"), BELTS("Belt") }

/** Plume worn atop the parade headgear. */
enum class Plume(override val title: String, val argb: Long?, override val cost: Int, override val smart: Int) : UniformOption {
    NONE("None", null, 0, 0),
    BLACK("Black", 0xFF1B1B1D, 1, 3),
    WHITE("White", 0xFFF4F2EE, 1, 3),
    CRIMSON("Crimson", 0xFFA6232F, 1, 4),
    BRASS("Brass", 0xFFD9AE4F, 2, 4)
}

enum class Sash(override val title: String, val argb: Long?, override val cost: Int, override val smart: Int) : UniformOption {
    NONE("None", null, 0, 0),
    CRIMSON("Crimson Sash", 0xFFA6232F, 2, 5),
    BRASS("Brass Sash", 0xFFC49A3C, 3, 5)
}

enum class InsigniaColor(override val title: String, val argb: Long, override val cost: Int, override val smart: Int) : UniformOption {
    BLACK("Black", 0xFF1B1B1D, 0, 2),
    BRASS("Brass", 0xFFD9AE4F, 1, 3),
    CRIMSON("Crimson", 0xFFA6232F, 1, 3)
}

/** What one rank wears beyond the academy-wide uniform. */
data class RankRegalia(
    val plume: Plume = Plume.NONE,
    val sash: Sash = Sash.NONE,
    val sabre: Boolean = false,
    val insignia: InsigniaColor = InsigniaColor.BLACK
)

data class UniformConfig(
    val coat: CoatColor = CoatColor.CADET_GRAY,
    val trim: TrimColor = TrimColor.BLACK,
    val buttons: ButtonStyle = ButtonStyle.BRASS_BALL,
    val trousers: Trousers = Trousers.GRAY_BLACK_STRIPE,
    val headgear: Headgear = Headgear.KEPI,
    val belts: Belts = Belts.WAIST_BELT,
    val fieldPattern: FieldPattern = FieldPattern.WOODLAND,
    val fieldCover: FieldCover = FieldCover.PATROL_CAP,
    val specialtyMark: SpecialtyMark = SpecialtyMark.BRASS_AND_CORD,
    val ranks: Map<RankGroup, RankRegalia> = DEFAULT_RANKS,
    val commanderMark: CommanderMark = CommanderMark.GOLD_SASH,
    /** Academic year each parade piece was adopted. The starting uniform is already a few years old. */
    val since: Map<ParadePiece, Int> = ParadePiece.entries.associateWith { FOUNDING_YEAR }
) {
    fun piece(p: ParadePiece): UniformOption = when (p) {
        ParadePiece.COAT -> coat; ParadePiece.TRIM -> trim; ParadePiece.BUTTONS -> buttons
        ParadePiece.TROUSERS -> trousers; ParadePiece.HEADGEAR -> headgear; ParadePiece.BELTS -> belts
    }
    fun adopted(p: ParadePiece): Int = since[p] ?: FOUNDING_YEAR

    fun regalia(r: CadetRank): RankRegalia = regalia(r.group)
    fun regalia(g: RankGroup): RankRegalia = ranks[g] ?: RankRegalia()

    /** The academy-wide parade and field options, for costing and scoring. */
    val academyOptions: List<UniformOption> get() = listOf(coat, trim, buttons, trousers, headgear, belts, fieldPattern, fieldCover)

    companion object {
        /** The starting uniform has been worn since before Year 1, so it begins the game with full tradition. */
        const val FOUNDING_YEAR = -2

        /** The West Point tradition with an Aegis touch: crimson sashes for cadet officers (sabres come with the Quartermaster). */
        val DEFAULT_RANKS = mapOf(
            RankGroup.PLEBE to RankRegalia(),
            RankGroup.NCO to RankRegalia(plume = Plume.BLACK),
            RankGroup.SNCO to RankRegalia(plume = Plume.BLACK, insignia = InsigniaColor.BRASS),
            RankGroup.OFFICER to RankRegalia(plume = Plume.BLACK, sash = Sash.CRIMSON, insignia = InsigniaColor.BRASS),
            RankGroup.CORPS_STAFF to RankRegalia(plume = Plume.CRIMSON, sash = Sash.CRIMSON, insignia = InsigniaColor.BRASS)
        )
    }
}
