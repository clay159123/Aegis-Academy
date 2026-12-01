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
    val ranks: Map<CadetRank, RankRegalia> = DEFAULT_RANKS
) {
    fun regalia(r: CadetRank): RankRegalia = ranks[r] ?: RankRegalia()

    /** The academy-wide parade and field options, for costing and scoring. */
    val academyOptions: List<UniformOption> get() = listOf(coat, trim, buttons, trousers, headgear, belts, fieldPattern, fieldCover)

    companion object {
        /** The West Point tradition with an Aegis touch: crimson sashes for cadet officers (sabres come with the Quartermaster). */
        val DEFAULT_RANKS = mapOf(
            CadetRank.PRIVATE to RankRegalia(),
            CadetRank.CORPORAL to RankRegalia(),
            CadetRank.SERGEANT to RankRegalia(plume = Plume.BLACK),
            CadetRank.STAFF_SERGEANT to RankRegalia(plume = Plume.BLACK),
            CadetRank.FIRST_SERGEANT to RankRegalia(plume = Plume.BLACK, insignia = InsigniaColor.BRASS),
            CadetRank.COMMAND_SERGEANT_MAJOR to RankRegalia(plume = Plume.BLACK, insignia = InsigniaColor.BRASS),
            CadetRank.LIEUTENANT to RankRegalia(plume = Plume.BLACK, sash = Sash.CRIMSON, insignia = InsigniaColor.BRASS),
            CadetRank.FIRST_LIEUTENANT to RankRegalia(plume = Plume.BLACK, sash = Sash.CRIMSON, insignia = InsigniaColor.BRASS),
            CadetRank.CAPTAIN to RankRegalia(plume = Plume.WHITE, sash = Sash.CRIMSON, insignia = InsigniaColor.BRASS),
            CadetRank.MAJOR to RankRegalia(plume = Plume.WHITE, sash = Sash.CRIMSON, insignia = InsigniaColor.BRASS),
            CadetRank.FIRST_CAPTAIN to RankRegalia(plume = Plume.CRIMSON, sash = Sash.CRIMSON, insignia = InsigniaColor.BRASS)
        )
    }
}
