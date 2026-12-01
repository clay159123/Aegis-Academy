package com.example.domain

import com.example.domain.model.Billet
import com.example.domain.model.Cadet
import com.example.domain.model.CadetRank
import com.example.domain.model.GameState
import com.example.domain.model.InsigniaColor
import com.example.domain.model.Plume
import com.example.domain.model.RankRegalia
import com.example.domain.model.RankGroup
import com.example.domain.model.Sash
import com.example.domain.model.UniformConfig
import com.example.domain.model.UniformOption
import com.example.domain.model.CoatColor
import com.example.domain.model.TrimColor
import com.example.domain.model.ButtonStyle
import com.example.domain.model.Trousers
import com.example.domain.model.FieldCover
import com.example.domain.model.FieldPattern
import com.example.domain.model.Headgear
import kotlin.math.roundToInt

/**
 * How the uniform affects the academy:
 * - Weekly cost: every cadet's kit (academy-wide items plus their rank's regalia) is paid for each week.
 * - Regalia score (0..100): how smart the parade uniform is, and how clearly it shows the chain of command.
 *   It counts toward the Midterm Inspection and lifts (or sags) corps morale.
 * - Field kit quality: better field uniforms make Aegis Field Doctrine training more effective.
 */
object UniformRules {
    const val SABRE_COST = 2

    fun rankOf(state: GameState, c: Cadet): CadetRank {
        val billet: Billet? = state.academy.billets.entries.firstOrNull { it.value == c.id }?.key
        return CadetRank.of(c.classYear, billet)
    }

    fun regaliaCost(r: RankRegalia): Int = r.plume.cost + r.sash.cost + r.insignia.cost + if (r.sabre) SABRE_COST else 0

    fun costPerCadet(u: UniformConfig, rank: CadetRank): Int = u.academyOptions.sumOf { it.cost } + regaliaCost(u.regalia(rank))

    fun weeklyCost(state: GameState): Int =
        (state.cadets.sumOf { costPerCadet(state.uniform, rankOf(state, it)) } * CampusRules.uniformBillFactor(state.academy)).roundToInt()

    /** Quartermaster & Tailor tier needed to issue an option. */
    fun qmTierFor(o: UniformOption): Int = when (o) {
        CoatColor.GRANITE, TrimColor.CRIMSON, ButtonStyle.AEGIS_CREST, Trousers.GRAY_CRIMSON_STRIPE,
        Headgear.PEAKED_CAP, FieldPattern.ARID, FieldCover.BOONIE -> 2
        CoatColor.MIDNIGHT, TrimColor.BRASS, ButtonStyle.SILVER, Trousers.WHITE,
        Headgear.SHAKO, FieldPattern.AEGIS_DIGITAL, FieldCover.HELMET -> 3
        Plume.BRASS, Sash.BRASS -> 4
        else -> 1
    }

    /** What in [u] the Quartermaster can't yet issue, if anything (by name and the tier it needs). */
    fun lockedItem(u: UniformConfig, qmTier: Int): Pair<String, Int>? {
        (u.academyOptions + u.ranks.values.flatMap { listOf(it.plume, it.sash, it.insignia) })
            .firstOrNull { qmTierFor(it) > qmTier }?.let { return it.title to qmTierFor(it) }
        if (qmTier < SABRE_QM_TIER && u.ranks.values.any { it.sabre }) return "Sabres" to SABRE_QM_TIER
        return null
    }

    /** How much a rank's regalia sets it apart: plume 1, sash 2, sabre 1, colored insignia 1. */
    fun distinction(r: RankRegalia): Int =
        (if (r.plume != Plume.NONE) 1 else 0) + (if (r.sash != Sash.NONE) 2 else 0) + (if (r.sabre) 1 else 0) +
            (if (r.insignia != InsigniaColor.BLACK) 1 else 0)

    /** Smartness points the academy-wide parade pieces add up to before they start to count, and the span to full marks. */
    const val SMART_FLOOR = 48
    const val SMART_SPAN = 31

    /** Smartness of the parade uniform's academy-wide pieces, 0..70. */
    fun paradeSmartness(u: UniformConfig): Double {
        val sum = listOf(u.coat, u.trim, u.buttons, u.trousers, u.headgear, u.belts).sumOf { it.smart }
        return ((sum - SMART_FLOOR) / SMART_SPAN.toDouble() * 70.0).coerceIn(0.0, 70.0)
    }

    /** The three parts of the chain-of-command score, 10 points each. */
    data class Hierarchy(val stepsUp: Double, val officersMarked: Double, val officersApart: Double) {
        val total: Double get() = stepsUp + officersMarked + officersApart
    }

    /**
     * How well the regalia shows the chain of command, 0..30: distinction never drops from one group to
     * the next, cadet officers are clearly marked, and they stand apart from the NCOs.
     */
    fun hierarchyParts(u: UniformConfig): Hierarchy {
        val d = RankGroup.entries.map { distinction(u.regalia(it)) }
        val monotonic = d.zipWithNext().all { (a, b) -> b >= a }
        val officers = RankGroup.entries.filter { it.isOfficer }.map { distinction(u.regalia(it)) }.average()
        val ncos = RankGroup.entries.filter { !it.isOfficer }.map { distinction(u.regalia(it)) }.average()
        return Hierarchy(if (monotonic) 10.0 else 0.0, (officers * 2.5).coerceAtMost(10.0), ((officers - ncos) / 3.0 * 10.0).coerceIn(0.0, 10.0))
    }

    fun hierarchy(u: UniformConfig): Double = hierarchyParts(u).total

    fun regaliaScore(u: UniformConfig): Int = (paradeSmartness(u) + hierarchy(u)).roundToInt().coerceIn(0, 100)

    /** Field Doctrine effectiveness from field kit: the starting kit is 1.0; better camo and cover add up to +10%. */
    fun fieldKitMultiplier(u: UniformConfig): Double {
        val smart = u.fieldPattern.smart + u.fieldCover.smart
        return (1.0 + (smart - 20) * 0.02).coerceIn(1.0, 1.1)
    }

    const val SABRE_QM_TIER = 2

    /** Corps morale pull from the uniform: pride in a sharp uniform, grumbling about a shabby one. */
    fun moraleEffect(u: UniformConfig): Double = (regaliaScore(u) - 60) / 10.0
}
