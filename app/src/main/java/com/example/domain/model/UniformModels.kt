package com.example.domain.model

/**
 * Aegis Academy uniforms: West Point–style full dress gray with an Aegis touch, plus a field uniform.
 * The Superintendent sets everything academy-wide; what an individual cadet wears follows from their
 * rank, which comes from class year and billet.
 */

/** Cadet rank. Class year sets the base rank; command billets raise it. */
enum class CadetRank(val title: String, val short: String, val isOfficer: Boolean) {
    PRIVATE("Cadet Private", "CDT PVT", false),
    CORPORAL("Cadet Corporal", "CDT CPL", false),
    SERGEANT("Cadet Sergeant", "CDT SGT", false),
    LIEUTENANT("Cadet Lieutenant", "CDT LT", true),
    CAPTAIN("Cadet Captain", "CDT CPT", true),
    FIRST_CAPTAIN("First Captain", "1ST CPT", true);

    /** Sleeve chevrons worn on parade: privates none, then two, three, three and a bar, four, four and a star. */
    val chevrons: Int get() = when (this) { PRIVATE -> 0; CORPORAL -> 2; SERGEANT -> 3; LIEUTENANT -> 3; CAPTAIN -> 4; FIRST_CAPTAIN -> 4 }

    companion object {
        fun of(year: ClassYear, billet: Billet?): CadetRank = when {
            billet == Billet.FIRST_CAPTAIN -> FIRST_CAPTAIN
            billet != null -> CAPTAIN
            else -> when (year) {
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
    BLACK("Black Braid", 0xFF1B1B1D, 1, 10),
    CRIMSON("Aegis Crimson", 0xFF8C1D28, 2, 13),
    BRASS("Brass Braid", 0xFFC49A3C, 3, 12)
}

enum class ButtonStyle(override val title: String, val argb: Long, override val cost: Int, override val smart: Int) : UniformOption {
    BRASS_BALL("Brass Ball", 0xFFD9AE4F, 1, 10),
    AEGIS_CREST("Aegis Crest", 0xFFE0B75A, 2, 13),
    SILVER("Polished Silver", 0xFFD7DBE0, 2, 11)
}

enum class ButtonRows(override val title: String, val rows: Int, override val cost: Int, override val smart: Int) : UniformOption {
    SINGLE("Single Row", 1, 0, 7),
    TRIPLE("Three Rows with Braid", 3, 2, 14)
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
    CROSS_BELTS("White Cross Belts & Breastplate", 2, 14),
    WAIST_BELT("White Waist Belt", 1, 9),
    BLACK_LEATHER("Black Leather Belt", 1, 8)
}

enum class FieldPattern(override val title: String, val base: Long, val spots: List<Long>, override val cost: Int, override val smart: Int) : UniformOption {
    AEGIS_DIGITAL("Aegis Gray Digital", 0xFF6F7670, listOf(0xFF4F5650, 0xFF8C928A, 0xFF3C423D), 3, 12),
    WOODLAND("Woodland", 0xFF5D6B45, listOf(0xFF3B4A2C, 0xFF7A6A44, 0xFF23291B), 2, 10),
    ARID("Arid", 0xFFB49E78, listOf(0xFF8E7A55, 0xFFCDBB95, 0xFF6E5E42), 2, 10)
}

enum class FieldCover(override val title: String, override val cost: Int, override val smart: Int) : UniformOption {
    PATROL_CAP("Patrol Cap", 1, 10),
    BOONIE("Boonie Hat", 1, 8),
    HELMET("Combat Helmet", 3, 12)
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
    val buttonRows: ButtonRows = ButtonRows.TRIPLE,
    val trousers: Trousers = Trousers.GRAY_BLACK_STRIPE,
    val headgear: Headgear = Headgear.SHAKO,
    val belts: Belts = Belts.CROSS_BELTS,
    val fieldPattern: FieldPattern = FieldPattern.AEGIS_DIGITAL,
    val fieldCover: FieldCover = FieldCover.PATROL_CAP,
    val ranks: Map<CadetRank, RankRegalia> = DEFAULT_RANKS
) {
    fun regalia(r: CadetRank): RankRegalia = ranks[r] ?: RankRegalia()

    /** The academy-wide parade and field options, for costing and scoring. */
    val academyOptions: List<UniformOption> get() = listOf(coat, trim, buttons, buttonRows, trousers, headgear, belts, fieldPattern, fieldCover)

    companion object {
        /** The West Point tradition with an Aegis touch: crimson sashes and sabres for cadet officers. */
        val DEFAULT_RANKS = mapOf(
            CadetRank.PRIVATE to RankRegalia(),
            CadetRank.CORPORAL to RankRegalia(),
            CadetRank.SERGEANT to RankRegalia(plume = Plume.BLACK),
            CadetRank.LIEUTENANT to RankRegalia(plume = Plume.BLACK, sash = Sash.CRIMSON, sabre = true, insignia = InsigniaColor.BRASS),
            CadetRank.CAPTAIN to RankRegalia(plume = Plume.WHITE, sash = Sash.CRIMSON, sabre = true, insignia = InsigniaColor.BRASS),
            CadetRank.FIRST_CAPTAIN to RankRegalia(plume = Plume.CRIMSON, sash = Sash.CRIMSON, sabre = true, insignia = InsigniaColor.BRASS)
        )
    }
}
