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

    val all: List<Dilemma> get() = base + rivalries + more

    private val base: List<Dilemma> = listOf(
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

    const val NO_REPEAT = 6

    /** The company a rivalry dilemma's instigator's company squares off against. */
    fun rivalOf(c: Cadet): Company = Company.entries[(c.company.ordinal + 1 + Math.floorMod(c.faceSeed, 3)) % Company.entries.size]

    private fun GameState.company(co: Company, f: (Cadet) -> Cadet): GameState {
        val staff = ChainOfCommand.staffIds(academy)
        return copy(cadets = cadets.map { if (it.company == co && it.id !in staff) f(it) else it })
    }
    private fun AcademyState.points(co: Company, d: Int) = copy(companyPoints = companyPoints + (co to ((companyPoints[co] ?: 0) + d).coerceAtLeast(0)))
    private fun pickInstigator(s: GameState, r: Random): Cadet? {
        val staff = ChainOfCommand.staffIds(s.academy)
        return s.cadets.filter { (it.classYear == ClassYear.YEARLING || it.classYear == ClassYear.SECOND_CLASS) && it.id !in staff }.randomOrNull(r)
    }

    /** Rivalries between the companies. They share the normal dilemma odds, so each is rare. */
    /** More desk matters: conduct, money, outside pressure, and a few tied to the time of year. */
    private val more: List<Dilemma> = listOf(
        Dilemma(
            id = "cheating_ring",
            title = "A Cheating Ring",
            eligible = { s -> s.academy.week in 9..12 && s.cadets.any { it.classYear == ClassYear.YEARLING } },
            pickCadet = { s, r -> s.cadets.filter { it.classYear == ClassYear.YEARLING }.randomOrNull(r) },
            body = { _, c -> "With finals near, the honor committee has found copies of an exam circulating among Yearlings. ${c?.formalName ?: "One cadet"} is named as the source." },
            choices = listOf(
                Choice("Full honor board", "Honor +5 · Yearling morale −4 · the source: 10 demerits") { s, id ->
                    s.academy { honor(5.0) }.cadets({ it.classYear == ClassYear.YEARLING }) { it.mood(-4.0) }.cadets({ it.id == id }) { it.copy(demerits = it.demerits + 10) } to
                        line(ReportTone.GOOD, "The honor board sat for three days. The code held.")
                },
                Choice("Reissue the exam quietly", "Honor −3 · Treasury −500", cost = 500) { s, _ ->
                    s.academy { honor(-3.0).money(-500) } to line(ReportTone.WARN, "A new exam was printed. The corps knows why.")
                }
            )
        ),
        Dilemma(
            id = "late_from_leave",
            title = "Late from Leave",
            eligible = { s -> s.academy.week in 1..3 },
            pickCadet = { s, r -> s.cadets.randomOrNull(r) },
            body = { _, c -> "${c?.formalName ?: "A cadet"} returned from leave two days late. He says the trains were snowed in; the TAC officer doubts it." },
            choices = listOf(
                Choice("By the book", "His demerits +6 · Honor +1") { s, id ->
                    s.academy { honor(1.0) }.cadets({ it.id == id }) { it.copy(demerits = it.demerits + 6) } to line(ReportTone.NEUTRAL, "He walked his tours.")
                },
                Choice("Take him at his word", "His morale +4 · Honor −1") { s, id ->
                    s.academy { honor(-1.0) }.cadets({ it.id == id }) { it.mood(4.0) } to line(ReportTone.NEUTRAL, "The matter was dropped.")
                }
            )
        ),
        Dilemma(
            id = "donors_son",
            title = "The Donor's Son",
            eligible = { s -> s.cadets.any { it.academics < 40 } },
            pickCadet = { s, r -> s.cadets.filter { it.academics < 40 }.randomOrNull(r) },
            body = { _, c -> "A wealthy patron, father of ${c?.fullName ?: "a struggling cadet"}, offers a generous gift and asks that his son's grades be \"reviewed sympathetically.\"" },
            choices = listOf(
                Choice("Decline the gift", "Honor +3") { s, _ -> s.academy { honor(3.0) } to line(ReportTone.GOOD, "The gift was declined. Word got around, and the corps approved.") },
                Choice("Arrange proper tutoring", "Treasury −600 · his academics +6", cost = 600) { s, id ->
                    s.academy { money(-600) }.cadets({ it.id == id }) { it.withAttr(com.example.domain.model.Attribute.ACADEMICS, it.academics + 6) } to
                        line(ReportTone.GOOD, "Tutors were found. The father was told his son would earn his grades.")
                },
                Choice("Accept, and look the other way", "Treasury +5,000 · Honor −6") { s, _ ->
                    s.academy { money(5000).honor(-6.0) } to line(ReportTone.BAD, "The gift was accepted. The faculty noticed.")
                }
            )
        ),
        Dilemma(
            id = "training_injury",
            title = "A Training Accident",
            pickCadet = { s, r -> s.cadets.filter { it.classYear != ClassYear.FIRSTIE }.randomOrNull(r) },
            body = { _, c -> "${c?.formalName ?: "A cadet"} was hurt in a rappelling exercise when a rope was rigged wrong. He'll recover. The instructors want it handled quietly." },
            choices = listOf(
                Choice("Full safety review", "Honor +2 · Treasury −800 · tactics −0.5 for all", cost = 800) { s, _ ->
                    s.academy { honor(2.0).money(-800) }.cadets({ true }) { it.withAttr(com.example.domain.model.Attribute.TACTICS, it.tactics - 0.5) } to
                        line(ReportTone.GOOD, "Training paused for a safety review. New procedures were posted.")
                },
                Choice("Handle it quietly", "Honor −3 · his morale −8") { s, id ->
                    s.academy { honor(-3.0) }.cadets({ it.id == id }) { it.mood(-8.0) } to line(ReportTone.WARN, "The accident was logged and forgotten. Not by him.")
                }
            )
        ),
        Dilemma(
            id = "kestrel_drill_challenge",
            title = "Kestrel's Drill Challenge",
            body = { _, _ -> "Kestrel Air Institute challenges the corps to a precision drill competition on neutral ground. Losing in public would sting." },
            choices = listOf(
                Choice("Accept the challenge", "Win or lose on the corps' discipline · Treasury −1,000", cost = 1000) { s, _ ->
                    val disc = if (s.cadets.isEmpty()) 0.0 else s.cadets.sumOf { it.discipline } / s.cadets.size
                    if (disc >= 50) s.academy { money(-1000).prestige(6) }.cadets({ true }) { it.mood(4.0) } to line(ReportTone.GOOD, "The corps out-drilled Kestrel. Prestige +6.")
                    else s.academy { money(-1000).prestige(-3) }.cadets({ true }) { it.mood(-3.0) } to line(ReportTone.WARN, "Kestrel took the trophy home. Prestige −3.")
                },
                Choice("Decline", "Prestige −1") { s, _ -> s.academy { prestige(-1) } to line(ReportTone.NEUTRAL, "The challenge was declined. Kestrel's paper had fun with it.") }
            )
        ),
        Dilemma(
            id = "chapel_hour",
            title = "The Chaplain's Request",
            body = { _, _ -> "The chaplain asks for an hour each week set aside for chapel and quiet reflection, taken from evening study." },
            choices = listOf(
                Choice("Grant the hour", "Morale +3 for all · academics −0.5") { s, _ ->
                    s.cadets({ true }) { it.mood(3.0).withAttr(com.example.domain.model.Attribute.ACADEMICS, it.academics - 0.5) } to line(ReportTone.GOOD, "Chapel hour began. The barracks are calmer for it.")
                },
                Choice("Keep study hours intact", "No change") { s, _ -> s to line(ReportTone.NEUTRAL, "Study hours stay as they are.") }
            )
        ),
        Dilemma(
            id = "winter_flu",
            title = "Influenza in the Barracks",
            eligible = { s -> s.academy.semester == com.example.domain.model.Semester.SPRING && s.academy.week <= 6 },
            body = { _, _ -> "The infirmary reports a flu spreading through the barracks. The surgeon recommends confining the sick and suspending drill for a week." },
            choices = listOf(
                Choice("Suspend drill", "Fatigue −8 for all · discipline −1") { s, _ ->
                    s.cadets({ true }) { it.tired(-8.0).withAttr(com.example.domain.model.Attribute.DISCIPLINE, it.discipline - 1.0) } to line(ReportTone.GOOD, "Drill was suspended. The flu burned out in days.")
                },
                Choice("Carry on", "Fatigue +8 · morale −4 for all") { s, _ ->
                    s.cadets({ true }) { it.tired(8.0).mood(-4.0) } to line(ReportTone.WARN, "The corps drilled through the flu. Half of it coughed through finals prep.")
                }
            )
        ),
        Dilemma(
            id = "senior_privileges",
            title = "Firstie Privileges",
            eligible = { s -> s.academy.semester == com.example.domain.model.Semester.SPRING && s.academy.week >= 7 },
            body = { _, _ -> "The Firsties petition for the traditional senior privileges in their final weeks: weekend passes and a later curfew." },
            choices = listOf(
                Choice("Grant them", "Firstie morale +8 · discipline −2 for Firsties") { s, _ ->
                    s.cadets({ it.classYear == ClassYear.FIRSTIE }) { it.mood(8.0).withAttr(com.example.domain.model.Attribute.DISCIPLINE, it.discipline - 2.0) } to
                        line(ReportTone.GOOD, "The Firsties have their privileges. The underclassmen count the days until theirs.")
                },
                Choice("Standards until the last day", "Firstie morale −5 · Honor +1") { s, _ ->
                    s.academy { honor(1.0) }.cadets({ it.classYear == ClassYear.FIRSTIE }) { it.mood(-5.0) } to line(ReportTone.NEUTRAL, "The petition was denied.")
                }
            )
        ),
        Dilemma(
            id = "plebe_parents_visit",
            title = "Parents at the Gate",
            eligible = { s -> s.academy.semester == com.example.domain.model.Semester.FALL && s.academy.week <= 4 },
            body = { _, _ -> "Parents of homesick plebes keep turning up at the gate, asking to see their sons during the first weeks." },
            choices = listOf(
                Choice("Allow short visits", "Plebe morale +6 · plebe discipline −1") { s, _ ->
                    s.cadets({ it.classYear == ClassYear.PLEBE }) { it.mood(6.0).withAttr(com.example.domain.model.Attribute.DISCIPLINE, it.discipline - 1.0) } to
                        line(ReportTone.GOOD, "Short visits were allowed on Sunday afternoons.")
                },
                Choice("No visits until Family Weekend", "Plebe morale −4 · plebe discipline +1") { s, _ ->
                    s.cadets({ it.classYear == ClassYear.PLEBE }) { it.mood(-4.0).withAttr(com.example.domain.model.Attribute.DISCIPLINE, it.discipline + 1.0) } to
                        line(ReportTone.NEUTRAL, "The gate stayed closed.")
                }
            )
        )
    )

    private val rivalries: List<Dilemma> = listOf(
        Dilemma(
            id = "stolen_guidon",
            title = "A Stolen Guidon",
            pickCadet = ::pickInstigator,
            body = { _, c -> c?.let { "${it.company.title} Company cadets, led by ${it.formalName}, slipped into ${rivalOf(it).title}'s company area overnight and made off with its guidon. ${rivalOf(it).title} Company wants it back, and wants blood." } ?: "A company guidon has been stolen." },
            choices = listOf(
                Choice("Order it returned with an apology", "Thieves' company −3 intramural points · the victims' morale +3 · Honor +1") { s, id ->
                    val c = s.cadet(id) ?: return@Choice s to line(ReportTone.NEUTRAL, "The guidon was returned.")
                    s.copy(academy = s.academy.points(c.company, -3).honor(1.0)).company(rivalOf(c)) { it.mood(3.0) } to
                        line(ReportTone.NEUTRAL, "${c.company.title} returned the guidon at morning formation, with a stiff apology.")
                },
                Choice("Let the rivalry run", "Both companies' morale +4 · Honor −2") { s, id ->
                    val c = s.cadet(id) ?: return@Choice s to line(ReportTone.NEUTRAL, "The rivalry ran its course.")
                    s.academy { honor(-2.0) }.company(c.company) { it.mood(4.0) }.company(rivalOf(c)) { it.mood(4.0) } to
                        line(ReportTone.WARN, "${rivalOf(c).title} won its guidon back in a night raid of its own. Both companies are delighted with themselves.")
                },
                Choice("Punish the raiders", "The ringleader +6 demerits · his company's morale −3 · Honor +2") { s, id ->
                    val c = s.cadet(id) ?: return@Choice s to line(ReportTone.NEUTRAL, "The raiders were punished.")
                    s.academy { honor(2.0) }.company(c.company) { it.mood(-3.0) }.cadets({ it.id == id }) { it.copy(demerits = it.demerits + 6) } to
                        line(ReportTone.NEUTRAL, "${c.formalName} and his raiders walked punishment tours all weekend.")
                }
            )
        ),
        Dilemma(
            id = "field_day_brawl",
            title = "A Brawl After Field Day",
            eligible = { s -> s.academy.week > Intramurals.FIELD_DAY_WEEK },
            pickCadet = ::pickInstigator,
            body = { _, c -> c?.let { "A disputed finish in the relay ended with ${it.company.title} and ${rivalOf(it).title} cadets trading punches behind the field house. ${it.formalName} threw the first one." } ?: "A brawl broke out after Field Day." },
            choices = listOf(
                Choice("Punish both companies", "Both companies' upperclassmen +2 demerits and morale −3 · Honor +3") { s, id ->
                    val c = s.cadet(id) ?: return@Choice s to line(ReportTone.NEUTRAL, "Both companies were punished.")
                    val hit = { x: Cadet -> if (x.classYear != ClassYear.PLEBE) x.copy(demerits = x.demerits + 2).mood(-3.0) else x }
                    s.academy { honor(3.0) }.company(c.company, hit).company(rivalOf(c), hit) to
                        line(ReportTone.NEUTRAL, "Both companies lost their weekend privileges. The message was received.")
                },
                Choice("Single out the instigator", "The instigator +6 demerits · his company's morale −4 · Honor +1") { s, id ->
                    val c = s.cadet(id) ?: return@Choice s to line(ReportTone.NEUTRAL, "The instigator was punished.")
                    s.academy { honor(1.0) }.company(c.company) { it.mood(-4.0) }.cadets({ it.id == id }) { it.copy(demerits = it.demerits + 6) } to
                        line(ReportTone.NEUTRAL, "${c.formalName} answered for the fight. His company thinks he took the fall for them all.")
                },
                Choice("Let it go quietly", "Honor −4") { s, _ ->
                    s.academy { honor(-4.0) } to line(ReportTone.WARN, "Nothing was said. Everyone noticed nothing was said.")
                }
            )
        ),
        Dilemma(
            id = "midnight_prank",
            title = "A Midnight Prank",
            pickCadet = ::pickInstigator,
            body = { _, c -> c?.let { "Every door in ${rivalOf(it).title} Company's barracks was painted overnight in ${it.company.title} Company's colors. Nobody saw anything. Everybody knows." } ?: "A prank has struck the barracks." },
            choices = listOf(
                Choice("Make them repaint it", "The pranksters' company fatigue +8 · the victims' morale +2 · Honor +1") { s, id ->
                    val c = s.cadet(id) ?: return@Choice s to line(ReportTone.NEUTRAL, "The doors were repainted.")
                    s.academy { honor(1.0) }.company(c.company) { it.tired(8.0) }.company(rivalOf(c)) { it.mood(2.0) } to
                        line(ReportTone.NEUTRAL, "${c.company.title} Company spent its Saturday with paintbrushes.")
                },
                Choice("Laugh it off", "Corps morale +2 · Honor −1") { s, _ ->
                    s.academy { honor(-1.0) }.cadets({ true }) { it.mood(2.0) } to
                        line(ReportTone.GOOD, "The corps is still laughing. The doors stay as they are until spring.")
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
        // No dilemma repeats until several others have come up
        val options = all.filter { it.eligible(state) && it.id !in state.academy.recentDilemmas }
        if (options.isEmpty()) return null
        val d = options[rng.nextInt(options.size)]
        val cadet = d.pickCadet?.invoke(state, rng)
        if (d.pickCadet != null && cadet == null) return null
        return if (cadet != null) "${d.id}:${cadet.id}" else d.id
    }

    fun signed(n: Int) = if (n >= 0) "+$n" else "$n"
}
