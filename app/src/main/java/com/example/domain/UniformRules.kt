package com.example.domain

import com.example.domain.model.Billet
import com.example.domain.model.ButtonStyle
import com.example.domain.model.Cadet
import com.example.domain.model.CadetRank
import com.example.domain.model.CoatColor
import com.example.domain.model.Dress
import com.example.domain.model.FieldCover
import com.example.domain.model.FieldPattern
import com.example.domain.model.GameState
import com.example.domain.model.Headgear
import com.example.domain.model.InsigniaColor
import com.example.domain.model.Plume
import com.example.domain.model.RankGroup
import com.example.domain.model.RankRegalia
import com.example.domain.model.Sash
import com.example.domain.model.TrimColor
import com.example.domain.model.Trousers
import com.example.domain.model.UniformConfig
import com.example.domain.model.UniformOption
import kotlin.math.roundToInt

/**
 * How the uniform affects the academy:
 * - Weekly cost: every cadet's kit (his group's dress and regalia, plus the field uniform) is paid for each
 *   week, so dressing the big junior groups finely costs the most.
 * - Regalia score (0..100): how smart the parade uniforms are (weighted by how many cadets wear each), and
 *   how clearly they show the chain of command. It counts toward the Midterm Inspection and sways morale.
 * - Heritage: founding-era pieces from the Heritage Hall lift honor and impress at inspections.
 * - Field kit quality: better field uniforms make Aegis Field Doctrine training more effective.
 */
object UniformRules {
    const val SABRE_COST = 2
    const val SABRE_QM_TIER = 2

    fun rankOf(state: GameState, c: Cadet): CadetRank {
        val billet: Billet? = state.academy.billets.entries.firstOrNull { it.value == c.id }?.key
        return CadetRank.of(c.classYear, billet)
    }

    // ---------- Cost ----------

    fun regaliaCost(r: RankRegalia): Int = r.plume.cost + r.sash.cost + r.insignia.cost + if (r.sabre) SABRE_COST else 0

    /** A group's regalia as worn: a peaked cap takes no plume, so none is paid for or counted. */
    fun worn(d: Dress): RankRegalia = if (d.headgear == Headgear.PEAKED_CAP) d.regalia.copy(plume = Plume.NONE) else d.regalia

    fun dressCost(d: Dress): Int = d.pieces.sumOf { it.cost } + regaliaCost(worn(d))

    fun costPerCadet(u: UniformConfig, rank: CadetRank): Int = dressCost(u.dress(rank)) + u.fieldOptions.sumOf { it.cost }

    fun weeklyCost(state: GameState): Int =
        (state.cadets.sumOf { costPerCadet(state.uniform, rankOf(state, it)) } * CampusRules.uniformBillFactor(state.academy)).roundToInt()

    /** How many cadets wear each group's uniform today. */
    fun groupCounts(state: GameState): Map<RankGroup, Int> =
        state.cadets.groupingBy { rankOf(state, it).group }.eachCount()

    /** The weekly bill for one group's uniforms. */
    fun groupCost(state: GameState, g: RankGroup): Int =
        ((groupCounts(state)[g] ?: 0) * (dressCost(state.uniform.dress(g)) + state.uniform.fieldOptions.sumOf { it.cost }) * CampusRules.uniformBillFactor(state.academy)).roundToInt()

    // ---------- Unlocks ----------

    /** Quartermaster & Tailor tier needed to issue an option. Each tier's pieces outscore the tier below. */
    fun qmTierFor(o: UniformOption): Int = when (o) {
        CoatColor.GRANITE, TrimColor.CRIMSON, ButtonStyle.AEGIS_CREST, Trousers.GRAY_CRIMSON_STRIPE,
        Headgear.PEAKED_CAP, FieldPattern.ARID, FieldCover.BOONIE -> 2
        CoatColor.CADET_GRAY, TrimColor.BRASS, Trousers.WHITE,
        Headgear.SHAKO, FieldPattern.AEGIS_DIGITAL, FieldCover.HELMET -> 3
        Plume.BRASS, Sash.BRASS -> 4
        else -> 1
    }

    /** Heritage Hall tier needed for a founding-era piece, or 0 for an ordinary one. */
    fun heritageTierFor(o: UniformOption): Int = when (o) {
        ButtonStyle.FOUNDERS -> 1
        CoatColor.HERITAGE_GRAY -> 2
        Headgear.HERITAGE_SHAKO -> 3
        else -> 0
    }

    fun isHeritage(o: UniformOption) = heritageTierFor(o) > 0

    /** What in [u] can't yet be issued, if anything: its name and why. */
    fun lockedItem(u: UniformConfig, qmTier: Int, heritageTier: Int): String? {
        val all = u.groups.values.flatMap { d -> d.pieces + listOf(d.regalia.plume, d.regalia.sash, d.regalia.insignia) } + u.fieldOptions
        all.firstOrNull { qmTierFor(it) > qmTier }?.let { return "${it.title} needs the Quartermaster & Tailor at Tier ${qmTierFor(it)}." }
        all.firstOrNull { heritageTierFor(it) > heritageTier }?.let { return "${it.title} needs the Heritage Hall at Tier ${heritageTierFor(it)}." }
        if (qmTier < SABRE_QM_TIER && u.groups.values.any { it.regalia.sabre }) return "Sabres need the Quartermaster & Tailor at Tier $SABRE_QM_TIER."
        return null
    }

    // ---------- Smartness ----------

    /** Smartness points of a dress's six pieces: from 59 for the plainest to 88 for the finest. */
    fun dressPoints(d: Dress): Int = d.pieces.sumOf { it.smart }

    const val SMART_FLOOR = 40
    const val SMART_SPAN = 48

    /** How smart one group's dress is, 0..70. */
    fun smartness(d: Dress): Double = ((dressPoints(d) - SMART_FLOOR) / SMART_SPAN.toDouble() * 70.0).coerceIn(0.0, 70.0)

    /** The corps' smartness, 0..70: each group's, weighted by how many cadets wear it. */
    fun paradeSmartness(u: UniformConfig, counts: Map<RankGroup, Int> = emptyMap()): Double {
        val total = counts.values.sum()
        return if (total == 0) RankGroup.entries.map { smartness(u.dress(it)) }.average()
        else RankGroup.entries.sumOf { smartness(u.dress(it)) * (counts[it] ?: 0) } / total
    }

    // ---------- Chain of command ----------

    /** How much a group's regalia sets it apart: plume 1, sash 2, sabre 1, colored insignia 1. */
    fun distinction(r: RankRegalia): Int =
        (if (r.plume != Plume.NONE) 1 else 0) + (if (r.sash != Sash.NONE) 2 else 0) + (if (r.sabre) 1 else 0) +
            (if (r.insignia != InsigniaColor.BLACK) 1 else 0)

    /** How fine a group's whole uniform is: its regalia, plus up to 4 more for finer pieces than the plainest. */
    fun finery(d: Dress): Double = distinction(worn(d)) + ((dressPoints(d) - 59) / 8.0).coerceIn(0.0, 4.0)

    /** Groups whose uniform is finer than the group directly above them, as (lower, higher) pairs. */
    fun outranked(u: UniformConfig): List<Pair<RankGroup, RankGroup>> =
        RankGroup.entries.zipWithNext().filter { (lo, hi) -> finery(u.dress(lo)) > finery(u.dress(hi)) + 0.01 }

    /** The three parts of the chain-of-command score, 10 points each. */
    data class Hierarchy(val stepsUp: Double, val officersMarked: Double, val officersApart: Double) {
        val total: Double get() = stepsUp + officersMarked + officersApart
    }

    /**
     * How well the uniforms show the chain of command, 0..30: no group out-dresses the one above it, cadet
     * officers are clearly marked, and their uniforms stand apart from the NCOs'.
     */
    fun hierarchyParts(u: UniformConfig): Hierarchy {
        val officers = RankGroup.entries.filter { it.isOfficer }
        val ncos = RankGroup.entries.filter { !it.isOfficer }
        val marked = officers.map { distinction(worn(u.dress(it))) }.average()
        val apart = officers.map { finery(u.dress(it)) }.average() - ncos.map { finery(u.dress(it)) }.average()
        return Hierarchy(if (outranked(u).isEmpty()) 10.0 else 0.0, (marked * 2.5).coerceAtMost(10.0), (apart / 3.0 * 10.0).coerceIn(0.0, 10.0))
    }

    fun hierarchy(u: UniformConfig): Double = hierarchyParts(u).total

    // ---------- Totals ----------

    fun regaliaScore(u: UniformConfig, counts: Map<RankGroup, Int> = emptyMap()): Int =
        (paradeSmartness(u, counts) + hierarchy(u)).roundToInt().coerceIn(0, 100)

    fun regaliaScore(state: GameState): Int = regaliaScore(state.uniform, groupCounts(state))

    /** Corps morale pull from the uniform: pride in a sharp uniform, grumbling about a shabby one. */
    fun moraleEffect(state: GameState): Double = (regaliaScore(state) - 60) / 10.0

    // ---------- Heritage ----------

    /** Founding-era pieces worn across the corps, 0..3: the average number per cadet. */
    fun heritage(state: GameState): Double {
        val counts = groupCounts(state)
        val total = counts.values.sum()
        if (total == 0) return 0.0
        return RankGroup.entries.sumOf { g -> state.uniform.dress(g).pieces.count(::isHeritage) * (counts[g] ?: 0) }.toDouble() / total
    }

    /** Honor the corps settles toward from wearing its history: up to +4.5. */
    fun heritageHonor(state: GameState): Double = heritage(state) * 1.5

    /** Points heritage adds to the Midterm Inspection and to reviews: up to +6. */
    fun heritageShowing(state: GameState): Double = heritage(state) * 2.0

    // ---------- Field ----------

    /** Field Doctrine effectiveness from field kit: the starting kit is 1.0; better camo and cover add up to +10%. */
    fun fieldKitMultiplier(u: UniformConfig): Double {
        val smart = u.fieldPattern.smart + u.fieldCover.smart
        return (1.0 + (smart - 20) * 0.02).coerceIn(1.0, 1.1)
    }
}
