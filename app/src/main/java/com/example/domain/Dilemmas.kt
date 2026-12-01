package com.example.domain

import com.example.domain.model.AcademyState
import com.example.domain.model.Cadet
import com.example.domain.model.ClassYear
import com.example.domain.model.Company
import com.example.domain.model.GameState
import com.example.domain.model.ReportLine
import com.example.domain.model.ReportTone
import kotlin.random.Random

/**
 * Command Dilemmas: occasional decisions that land on the Superintendent's desk. One must be settled
 * before the week can advance. A pending dilemma is saved as "id" or "id:cadetId" when it is about
 * one cadet.
 */
object Dilemmas {

    data class Choice(
        val label: String,
        val preview: String,
        val cost: Int = 0,
        val apply: (GameState, String?) -> Pair<GameState, List<ReportLine>>
    )

    data class Dilemma(
        val id: String,
        val title: String,
        val eligible: (GameState) -> Boolean = { true },
        /** Picks the cadet the dilemma is about, when it is about one. */
        val pickCadet: ((GameState, Random) -> Cadet?)? = null,
        val body: (GameState, Cadet?) -> String,
        val choices: List<Choice>
    )

    data class Pending(val dilemma: Dilemma, val cadet: Cadet?)

    // ---- small helpers for effects ----
    private fun GameState.academy(f: AcademyState.() -> AcademyState) = copy(academy = academy.f())
    private fun AcademyState.money(d: Int) = copy(treasury = treasury + d)
    private fun AcademyState.prestige(d: Int) = copy(prestige = (prestige + d).coerceIn(0, 1000))
    private fun AcademyState.honor(d: Double) = copy(honor = (honor + d).coerceIn(0.0, 100.0))
    private fun GameState.cadets(filter: (Cadet) -> Boolean, f: (Cadet) -> Cadet) =
        copy(cadets = cadets.map { if (filter(it)) f(it) else it })
    private fun Cadet.mood(d: Double) = copy(morale = (morale + d).coerceIn(0.0, 100.0))
    private fun Cadet.tired(d: Double) = copy(fatigue = (fatigue + d).coerceIn(0.0, 100.0))
    private fun line(tone: ReportTone, text: String) = listOf(ReportLine(tone, text))

    val all: List<Dilemma> = listOf(
        Dilemma(
            id = "mascot_raid",
            title = "The Mascot Raid",
            body = { _, _ -> "A band of Bravo Company plebes slipped across the river overnight and returned with Kestrel Air Institute's brass falcon. The corps is delighted. Kestrel's Commandant is not." },
            choices = listOf(
                Choice("Punish the raiders", "Honor +4 · Bravo morale −6") { s, _ ->
                    s.academy { honor(4.0) }.cadets({ it.company == Company.BRAVO }) { it.mood(-6.0) } to
                        line(ReportTone.NEUTRAL, "The raiders walked punishment tours. Kestrel's Commandant sent a curt thank-you.")
                },
                Choice("Return it with a formal apology", "Treasury −1,500 · Prestige +6 · Honor +1", cost = 1_500) { s, _ ->
                    s.academy { money(-1_500).prestige(6).honor(1.0) } to
                        line(ReportTone.GOOD, "The falcon went home under escort with a handwritten apology. The papers called it gracious.")
                },
                Choice("Let the legend stand", "Corps morale +5 · Honor −5 · Prestige −4") { s, _ ->
                    s.academy { honor(-5.0).prestige(-4) }.cadets({ true }) { it.mood(5.0) } to
                        line(ReportTone.WARN, "The falcon now stands in the barracks lounge. Kestrel has filed a complaint with Aegis Command.")
                }
            )
        ),
        Dilemma(
            id = "endowment_strings",
            title = "An Endowment With Strings",
            body = { _, _ -> "A wealthy alumnus offers 15,000 to the academy fund, on the understanding that a relative entering next year will be \"looked after\" when billets are handed out." },
            choices = listOf(
                Choice("Accept the gift", "Treasury +15,000 · Honor −7") { s, _ ->
                    s.academy { money(15_000).honor(-7.0) } to
                        line(ReportTone.WARN, "The gift cleared. Word of the arrangement is already moving through the faculty lounge.")
                },
                Choice("Decline politely", "Honor +3 · Prestige +3") { s, _ ->
                    s.academy { honor(3.0).prestige(3) } to
                        line(ReportTone.GOOD, "You declined. The story of the refusal did the academy's reputation no harm.")
                }
            )
        ),
        Dilemma(
            id = "barracks_flu",
            title = "Flu in the Barracks",
            body = { s, _ -> "A fever is moving through the Citadel Barracks. About a fifth of the corps' ${s.cadets.size} cadets are reporting to sick call." },
            choices = listOf(
                Choice("Stand down field training", "Treasury −1,000 · Corps fatigue −15", cost = 1_000) { s, _ ->
                    s.academy { money(-1_000) }.cadets({ true }) { it.tired(-15.0) } to
                        line(ReportTone.GOOD, "Field training paused for the week. The infirmary had beds to spare by Friday.")
                },
                Choice("Train through it", "Corps fatigue +10 · Morale −5") { s, _ ->
                    s.cadets({ true }) { it.tired(10.0).mood(-5.0) } to
                        line(ReportTone.WARN, "Training carried on. So did the coughing.")
                }
            )
        ),
        Dilemma(
            id = "cheating_ring",
            title = "Cheating Ring Uncovered",
            eligible = { s -> s.cadets.count { it.classYear == ClassYear.YEARLING } >= 4 },
            body = { _, _ -> "An instructor has traced a shared answer key through three yearling sections. The Honor Committee awaits your direction." },
            choices = listOf(
                Choice("Separate the ringleaders", "Two yearlings dismissed · Honor +8 · Prestige −4") { s, _ ->
                    val out = s.cadets.filter { it.classYear == ClassYear.YEARLING }.sortedBy { it.discipline }.take(2)
                    val ids = out.map { it.id }.toSet()
                    s.copy(cadets = s.cadets.filterNot { it.id in ids }, academy = s.academy.honor(8.0).prestige(-4).copy(
                        billets = s.academy.billets.filterValues { it !in ids })) to
                        line(ReportTone.NEUTRAL, "${out.joinToString(" and ") { it.formalName }} were separated from the academy. The honor code holds.")
                },
                Choice("Honor board leniency", "Demerits for the yearling class · Honor −3") { s, _ ->
                    s.academy { honor(-3.0) }.cadets({ it.classYear == ClassYear.YEARLING }) { it.copy(demerits = it.demerits + 4).mood(-3.0) } to
                        line(ReportTone.NEUTRAL, "The yearling class took demerits and a stern lecture on the honor code.")
                },
                Choice("Handle it quietly", "Honor −10") { s, _ ->
                    s.academy { honor(-10.0) } to
                        line(ReportTone.BAD, "The matter was closed without a hearing. The cadets noticed.")
                }
            )
        ),
        Dilemma(
            id = "command_visit",
            title = "Aegis Command Observers",
            body = { _, _ -> "A delegation from Aegis Command will tour the academy next week to judge whether it deserves a larger appropriation." },
            choices = listOf(
                Choice("Full honors review", "Treasury −3,000 · Prestige rises with Honor", cost = 3_000) { s, _ ->
                    val gain = ((s.academy.honor - 40) / 3).toInt().coerceIn(-3, 15)
                    s.academy { money(-3_000).prestige(gain) } to
                        line(if (gain > 0) ReportTone.GOOD else ReportTone.WARN, "The corps passed in review before the delegation. Prestige ${signed(gain)}.")
                },
                Choice("Business as usual", "Prestige +3") { s, _ ->
                    s.academy { prestige(3) } to line(ReportTone.NEUTRAL, "The observers saw an ordinary week of hard work and approved.")
                }
            )
        ),
        Dilemma(
            id = "hazing_report",
            title = "A Hazing Report",
            eligible = { s -> s.cadets.any { it.classYear == ClassYear.PLEBE } },
            pickCadet = { s, r -> s.cadets.filter { it.classYear == ClassYear.PLEBE }.randomOrNull(r) },
            body = { _, c -> "${c?.formalName ?: "A plebe"} has reported being hazed by second classmen during a late-night \"uniform inspection\" in ${c?.company?.title ?: "their"} Company." },
            choices = listOf(
                Choice("Formal investigation", "Honor +5 · Second Class morale −5") { s, _ ->
                    s.academy { honor(5.0) }.cadets({ it.classYear == ClassYear.SECOND_CLASS }) { it.mood(-5.0) } to
                        line(ReportTone.GOOD, "The investigation found fault and the offenders were disciplined. Plebes report feeling safer.")
                },
                Choice("A quiet word with the seniors", "Honor −2 · the plebe's morale −8") { s, id ->
                    s.academy { honor(-2.0) }.cadets({ it.id == id }) { it.mood(-8.0) } to
                        line(ReportTone.WARN, "The seniors were spoken to. The plebe who came forward feels unheard.")
                }
            )
        ),
        Dilemma(
            id = "documentary",
            title = "A Documentary Crew",
            body = { _, _ -> "A broadcaster wants to film a season inside the academy: barracks, classrooms and the parade field." },
            choices = listOf(
                Choice("Full access", "Prestige +10 · Corps fatigue +6") { s, _ ->
                    s.academy { prestige(10) }.cadets({ true }) { it.tired(6.0) } to
                        line(ReportTone.GOOD, "Cameras followed the corps all week. Applications are already up.")
                },
                Choice("Parade and ceremonies only", "Prestige +4") { s, _ ->
                    s.academy { prestige(4) } to line(ReportTone.NEUTRAL, "The crew filmed the Friday parade and left satisfied.")
                },
                Choice("Decline", "No effect") { s, _ -> s to line(ReportTone.NEUTRAL, "The request was declined.") }
            )
        ),
        Dilemma(
            id = "storm_damage",
            title = "Storm Damage",
            body = { _, _ -> "A spring gale tore slate from the War Hall roof and flooded two lecture rooms." },
            choices = listOf(
                Choice("Repair at once", "Treasury −2,500", cost = 2_500) { s, _ ->
                    s.academy { money(-2_500) } to line(ReportTone.NEUTRAL, "Masons had the roof sound within the week.")
                },
                Choice("Patch and make do", "Corps morale −5 · Honor −1") { s, _ ->
                    s.academy { honor(-1.0) }.cadets({ true }) { it.mood(-5.0) } to
                        line(ReportTone.WARN, "Classes moved to the drafty gymnasium annex.")
                }
            )
        ),
        Dilemma(
            id = "testing_out",
            title = "A Plebe Asks to Test Out",
            eligible = { s -> s.cadets.any { it.classYear == ClassYear.PLEBE && it.academics >= 45 } },
            pickCadet = { s, r -> s.cadets.filter { it.classYear == ClassYear.PLEBE }.sortedByDescending { it.academics }.take(3).randomOrNull(r) },
            body = { _, c -> "${c?.fullName ?: "A plebe"} of ${c?.company?.title ?: "the"} Company petitions to skip introductory coursework and join advanced sections." },
            choices = listOf(
                Choice("Approve", "The plebe: Academics +6, morale +8") { s, id ->
                    s.cadets({ it.id == id }) { it.withAttr(com.example.domain.model.Attribute.ACADEMICS, it.academics + 6).mood(8.0) } to
                        line(ReportTone.GOOD, "The petition was approved. The advanced sections have a new face.")
                },
                Choice("Deny: everyone starts together", "The plebe: morale −10 · Honor +1") { s, id ->
                    s.academy { honor(1.0) }.cadets({ it.id == id }) { it.mood(-10.0) } to
                        line(ReportTone.NEUTRAL, "The petition was denied. Every plebe walks the same road.")
                }
            )
        ),
        Dilemma(
            id = "ring_weekend",
            title = "Ring Weekend Gala",
            eligible = { s -> s.cadets.any { it.classYear == ClassYear.FIRSTIE } },
            body = { _, _ -> "The First Class asks the academy to fund a formal gala for Ring Weekend, a tradition that lapsed a decade ago." },
            choices = listOf(
                Choice("Fund the gala", "Treasury −3,000 · Firsties morale +15 · Corps +3", cost = 3_000) { s, _ ->
                    s.academy { money(-3_000) }.cadets({ true }) { it.mood(if (it.classYear == ClassYear.FIRSTIE) 15.0 else 3.0) } to
                        line(ReportTone.GOOD, "The gala filled Founders' Hall. The tradition is back.")
                },
                Choice("Decline", "Firsties morale −8") { s, _ ->
                    s.cadets({ it.classYear == ClassYear.FIRSTIE }) { it.mood(-8.0) } to
                        line(ReportTone.WARN, "The firsties held a modest dinner in the mess hall instead.")
                }
            )
        )
    )

    fun byId(id: String): Dilemma? = all.firstOrNull { it.id == id }

    fun decode(pending: String?, state: GameState): Pending? {
        if (pending.isNullOrBlank()) return null
        val parts = pending.split(":", limit = 2)
        val d = byId(parts[0]) ?: return null
        return Pending(d, parts.getOrNull(1)?.let { state.cadet(it) })
    }

    /** Rolls whether a dilemma lands this week and returns its encoded id. */
    fun roll(state: GameState, rng: Random, chancePct: Int = 30): String? {
        if (rng.nextInt(100) >= chancePct) return null
        val options = all.filter { it.eligible(state) }
        if (options.isEmpty()) return null
        val d = options[rng.nextInt(options.size)]
        val cadet = d.pickCadet?.invoke(state, rng)
        if (d.pickCadet != null && cadet == null) return null
        return if (cadet != null) "${d.id}:${cadet.id}" else d.id
    }

    fun signed(n: Int) = if (n >= 0) "+$n" else "$n"
}
