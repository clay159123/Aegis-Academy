package com.example.domain.model

/** Where and how an award is worn. */
enum class AwardKind(val title: String) {
    /** Ribbon rack, left breast. */
    RIBBON("Ribbon"),
    /** Metal skill badge (cloth on the field uniform). */
    BADGE("Badge"),
    /** Unit award, right breast. */
    UNIT("Unit Award"),
    /** Full medal, worn at the neck. */
    MEDAL("Medal")
}

enum class AwardSource { AUTO, BOARD }

/**
 * Cadet awards. Board awards are conferred by the player from a list of eligible candidates, up to
 * [annualMax] a year; the rest are earned automatically at finals or the Spring qualifications.
 * [stripes] are the ribbon colors from edge to center (mirrored), as ARGB.
 */
enum class Award(
    val title: String,
    val kind: AwardKind,
    val source: AwardSource,
    val criteria: String,
    val stripes: List<Long>,
    val annualMax: Int = 0,
    /** May be earned more than once (a brass star per repeat), or graded (Marksmanship). */
    val repeatable: Boolean = false,
    val moraleOnAward: Double = 6.0,
    val prestigeOnAward: Int = 0,
    val honorOnAward: Double = 0.0,
    /** Honor-type awards go to review when the holder's conduct falls; academic ones on probation. */
    val review: ReviewCause? = null
) {
    CADET_OF_THE_YEAR(
        "Cadet of the Year Medal", AwardKind.MEDAL, AwardSource.BOARD,
        "Firsties and Second Classmen of high overall standing, few demerits and good academic standing.",
        listOf(0xFF8C1D28, 0xFFD9AE4F, 0xFF8C1D28), annualMax = 1, moraleOnAward = 15.0, prestigeOnAward = 6, honorOnAward = 1.0,
        review = ReviewCause.CONDUCT
    ),
    SUPERINTENDENTS_LAUREL(
        "Superintendent's Laurel", AwardKind.RIBBON, AwardSource.BOARD,
        "The academy's strongest scholars, in good academic standing.",
        listOf(0xFF2F6B48, 0xFFF4F2EE, 0xFFD9AE4F), annualMax = 2, moraleOnAward = 10.0, prestigeOnAward = 2,
        review = ReviewCause.ACADEMIC
    ),
    COMMANDANTS_COMMENDATION(
        "Commandant's Commendation", AwardKind.RIBBON, AwardSource.BOARD,
        "Exemplary discipline and leadership, with no more than two demerits this term.",
        listOf(0xFF364152, 0xFF8C1D28, 0xFFF4F2EE), annualMax = 3, repeatable = true, moraleOnAward = 10.0, honorOnAward = 1.0,
        review = ReviewCause.CONDUCT
    ),
    DEANS_LIST(
        "Dean's List", AwardKind.RIBBON, AwardSource.AUTO,
        "An exam mark of 54 or better at term finals (marks are set against the class year).",
        listOf(0xFF1F3A68, 0xFFF4F2EE, 0xFF1F3A68), repeatable = true, review = ReviewCause.ACADEMIC
    ),
    LEADERSHIP(
        "Cadet Leadership Ribbon", AwardKind.RIBBON, AwardSource.AUTO,
        "Holding a corps billet at the end of a term.",
        listOf(0xFFD9AE4F, 0xFF8C1D28, 0xFFD9AE4F), repeatable = true
    ),
    HONOR_CODE(
        "Honor Code Ribbon", AwardKind.RIBBON, AwardSource.AUTO,
        "Three consecutive terms without a single demerit, with discipline of 55 or more.",
        listOf(0xFFF4F2EE, 0xFF364152, 0xFFF4F2EE), moraleOnAward = 8.0, honorOnAward = 0.5, review = ReviewCause.CONDUCT
    ),
    IRON_CRUCIBLE(
        "Iron Crucible Ribbon", AwardKind.RIBBON, AwardSource.AUTO,
        "Finishing a term under Demanding rigor, passing finals and never breaking (fatigue 60 or less).",
        listOf(0xFF3A3A3D, 0xFFB86B14, 0xFF3A3A3D), repeatable = true
    ),
    HONOR_COMPANY(
        "Honor Company", AwardKind.UNIT, AwardSource.AUTO,
        "Every cadet of the company with the best overall standing and discipline at year's end.",
        listOf(0xFF8C1D28, 0xFF8C1D28, 0xFFD9AE4F), moraleOnAward = 5.0, prestigeOnAward = 2
    ),
    MARKSMANSHIP(
        "Marksmanship Badge", AwardKind.BADGE, AwardSource.AUTO,
        "Spring range qualification: Marksman, Sharpshooter or Expert, from tactics and discipline.",
        listOf(0xFFBFC4CA), repeatable = true, moraleOnAward = 4.0
    ),
    PHYSICAL_EXCELLENCE(
        "Physical Excellence Badge", AwardKind.BADGE, AwardSource.AUTO,
        "Fitness of 70 or more at term finals.",
        listOf(0xFFD9AE4F), moraleOnAward = 5.0
    ),
    FIELD_DOCTRINE(
        "Field Doctrine Badge", AwardKind.BADGE, AwardSource.AUTO,
        "Spring field qualification: tactics 58+, fitness 55+, with at least 3 weekly hours of Field Doctrine.",
        listOf(0xFF5D6B45), moraleOnAward = 5.0
    );

    val isBoard: Boolean get() = source == AwardSource.BOARD
}

enum class ReviewCause { CONDUCT, ACADEMIC }

/** A holder whose conduct or standing has called an award into question. */
data class AwardReview(val cadetId: String, val award: Award, val reason: String)

enum class MarksmanGrade(val title: String) { MARKSMAN("Marksman"), SHARPSHOOTER("Sharpshooter"), EXPERT("Expert") }
