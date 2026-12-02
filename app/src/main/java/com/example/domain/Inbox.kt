package com.example.domain

import com.example.domain.model.AcademyState
import com.example.domain.model.Attribute
import com.example.domain.model.Billet
import com.example.domain.model.BilletRole
import com.example.domain.model.Cadet
import com.example.domain.model.ClassYear
import com.example.domain.model.Company
import com.example.domain.model.GameState
import com.example.domain.model.InboxEntry
import com.example.domain.model.ReportLine
import com.example.domain.model.ReportTone
import kotlin.random.Random

/**
 * The Superintendent's inbox: two or three small requests and reports a week from the faculty, the
 * Commandant, company commanders, alumni, Aegis Command, families and the cadets themselves. Each is
 * answered with a quick choice; some answers take office hours or money. Items left unanswered expire,
 * usually with a small consequence. An entry is saved as "id" or "id:cadetId".
 */
object Inbox {
    enum class Sender(val title: String) {
        DEAN("Dean of Academics"),
        COMMANDANT("Commandant of Cadets"),
        COMPANY("Company Commander"),
        TAC("Tactical Officers"),
        ALUMNI("Alumni Association"),
        AEGIS("Aegis Command"),
        INVITATION("Invitation"),
        KESTREL("Kestrel Air Institute"),
        STAFF("Your Staff"),
        PRESS("The Press"),
        FAMILY("A Cadet's Family"),
        CADETS("The Corps")
    }

    data class Option(
        val label: String,
        val preview: String,
        val hours: Int = 0,
        val cost: Int = 0,
        val available: (GameState, Cadet?) -> Boolean = { _, _ -> true },
        /** Accepting an invitation: puts its event on the calendar for the invited week. */
        val schedules: Boolean = false,
        /** For an item about one of the staff: what this answer does to him. */
        val applyStaff: ((GameState, com.example.domain.model.StaffMember) -> Pair<GameState, List<ReportLine>>)? = null,
        val apply: (GameState, Cadet?, Random) -> Pair<GameState, List<ReportLine>>
    )

    data class Item(
        val id: String,
        val from: Sender,
        val title: String,
        val eligible: (GameState) -> Boolean = { true },
        val pickCadet: ((GameState, Random) -> Cadet?)? = null,
        val body: (GameState, Cadet?) -> String,
        val options: List<Option>,
        /** What happens if it goes unanswered. */
        val lapse: (GameState, Cadet?) -> Pair<GameState, List<ReportLine>> = { s, _ -> s to emptyList() },
        val weeks: Int = 2,
        val weight: (GameState) -> Int = { 2 },
        /** An invitation: the event it asks the academy to, on a date a few weeks out. */
        val invite: com.example.domain.model.EventType? = null,
        /** Tied to a time of year or a condition (finals, an exhausted corps, an offender): likely when it applies. */
        val timely: Boolean = false,
        /** An item about one of the staff (saved by his number in the entry's arg). */
        val pickStaff: ((GameState, Random) -> com.example.domain.model.StaffMember?)? = null,
        val staffBody: ((GameState, com.example.domain.model.StaffMember) -> String)? = null,
        val staffLapse: ((GameState, com.example.domain.model.StaffMember) -> Pair<GameState, List<ReportLine>>)? = null
    )

    data class Open(val entry: InboxEntry, val item: Item, val cadet: Cadet?, val staff: com.example.domain.model.StaffMember? = null) {
        fun body(s: GameState): String = if (staff != null && item.staffBody != null) item.staffBody.invoke(s, staff) else item.body(s, cadet)
    }

    const val MAX_OPEN = 5
    const val NO_REPEAT = 6

    // ---- effect helpers ----
    private fun GameState.acad(f: AcademyState.() -> AcademyState) = copy(academy = academy.f())
    private fun AcademyState.money(d: Int) = copy(treasury = treasury + d)
    private fun AcademyState.prestige(d: Int) = copy(prestige = (prestige + d).coerceIn(0, 1000))
    private fun AcademyState.honor(d: Double) = copy(honor = (honor + d).coerceIn(0.0, 100.0))
    private fun GameState.each(filter: (Cadet) -> Boolean, f: (Cadet) -> Cadet) = copy(cadets = cadets.map { if (filter(it)) f(it) else it })
    private fun GameState.one(c: Cadet?, f: (Cadet) -> Cadet) = if (c == null) this else each({ it.id == c.id }, f)
    private fun GameState.company(co: Company, f: (Cadet) -> Cadet): GameState {
        val ids = ChainOfCommand.members(this, co).map { it.id }.toSet()
        return each({ it.id in ids }, f)
    }
    private fun Cadet.mood(d: Double) = copy(morale = (morale + d).coerceIn(0.0, 100.0))
    private fun Cadet.tired(d: Double) = copy(fatigue = (fatigue + d).coerceIn(0.0, 100.0))
    private fun Cadet.plus(a: Attribute, d: Double) = withAttr(a, (attr(a) + d).coerceIn(0.0, 100.0))
    private fun say(tone: ReportTone, text: String) = listOf(ReportLine(tone, text))

    private fun commander(s: GameState, r: Random): Cadet? =
        Company.entries.mapNotNull { co -> s.cadet(s.academy.billets[Billet.of(BilletRole.COMPANY_COMMANDER, co)]) }.randomOrNull(r)

    private fun inInbox(s: GameState): Set<String> = s.academy.inbox.mapNotNull { it.key.split(":").getOrNull(1) }.toSet()

    /** The worst conduct case this term not already before the Superintendent. */
    private fun offender(s: GameState, r: Random): Cadet? {
        val busy = inInbox(s)
        return s.cadets.filter { it.demerits >= DISCIPLINE_DEMERITS && it.id !in busy }.maxByOrNull { it.demerits * 10 + r.nextInt(10) }
    }

    const val DISCIPLINE_DEMERITS = 4
    const val SEPARATION_DEMERITS = 10

    /** Separates a cadet on the Commandant's recommendation: his billet opens and any reviews close. */
    private fun separate(s: GameState, c: Cadet): GameState {
        val out = s.copy(cadets = s.cadets.filter { it.id != c.id }, academy = s.academy.copy(billets = s.academy.billets.filterValues { it != c.id }))
        return LeadershipReviews.prune(AwardRules.pruneReviews(ChainOfCommand.settle(s, out).first))
    }

    val all: List<Item> = listOf(
        // ---------- The Commandant: the discipline board ----------
        Item(
            id = "discipline",
            from = Sender.COMMANDANT,
            title = "Discipline Board",
            eligible = { s -> s.cadets.any { it.demerits >= DISCIPLINE_DEMERITS } },
            pickCadet = ::offender,
            body = { s, c -> c?.let { "${it.formalName} (${it.classYear.title}, ${ChainOfCommand.unitLabel(s, it)}) is before the board with ${it.demerits} demerits this term. The Commandant asks how you want it handled." } ?: "A conduct case is before the board." },
            options = listOf(
                Option("Extra duty", "Discipline +2 · his morale −3") { s, c, _ ->
                    s.one(c) { it.plus(Attribute.DISCIPLINE, 2.0).mood(-3.0) } to say(ReportTone.NEUTRAL, "${c?.formalName} walked extra duty tours.")
                },
                Option("Confine to barracks", "Discipline +4 · his morale −8") { s, c, _ ->
                    s.one(c) { it.plus(Attribute.DISCIPLINE, 4.0).mood(-8.0) } to say(ReportTone.NEUTRAL, "${c?.formalName} was confined to barracks for two weekends.")
                },
                Option("Hear it yourself", "Discipline +5 · demerits −2 · morale −1", hours = 1) { s, c, _ ->
                    s.one(c) { it.plus(Attribute.DISCIPLINE, 5.0).mood(-1.0).copy(demerits = (it.demerits - 2).coerceAtLeast(0)) } to
                        say(ReportTone.GOOD, "You heard ${c?.formalName}'s case yourself. He left your office a steadier cadet.")
                },
                Option("Recommend separation", "He leaves the academy · Honor +2", available = { _, c -> (c?.demerits ?: 0) >= SEPARATION_DEMERITS }) { s, c, _ ->
                    if (c == null) s to emptyList() else separate(s, c).acad { honor(2.0) } to
                        say(ReportTone.BAD, "${c.formalName} (${c.classYear.title}) was separated on the board's recommendation.")
                }
            ),
            lapse = { s, c -> s.one(c) { it.plus(Attribute.DISCIPLINE, 2.0).mood(-3.0) } to say(ReportTone.NEUTRAL, "The Commandant gave ${c?.formalName ?: "the cadet"} extra duty in your absence.") },
            weeks = 1,
            weight = { 5 },
            timely = true
        ),
        // ---------- The Dean ----------
        Item(
            id = "exam_prep",
            from = Sender.DEAN,
            title = "Extra Exam Preparation",
            eligible = { s -> s.academy.week in 8..10 },
            timely = true,
            body = { _, _ -> "The Dean proposes evening review sessions in the weeks before finals. The faculty are willing; the cadets will be tired." },
            options = listOf(
                Option("Approve the sessions", "Academics +1.2 for all · fatigue +6") { s, _, _ ->
                    s.each({ true }) { it.plus(Attribute.ACADEMICS, 1.2).tired(6.0) } to say(ReportTone.GOOD, "Evening review sessions ran ahead of finals.")
                },
                Option("Let them rest", "No change") { s, _, _ -> s to emptyList() }
            )
        ),
        Item(
            id = "guest_lecture",
            from = Sender.DEAN,
            title = "A Visiting Strategist",
            body = { _, _ -> "A retired Aegis general offers a lecture series on campaign planning, for an honorarium." },
            options = listOf(
                Option("Book the series", "Tactics +1.5 for upperclassmen · Prestige +1", cost = 800) { s, _, _ ->
                    s.each({ it.classYear.ordinal >= ClassYear.SECOND_CLASS.ordinal }) { it.plus(Attribute.TACTICS, 1.5) }.acad { prestige(1) } to
                        say(ReportTone.GOOD, "The visiting strategist's lectures packed the Academic Hall.")
                },
                Option("Decline with thanks", "No change") { s, _, _ -> s to emptyList() }
            )
        ),
        Item(
            id = "lab_equipment",
            from = Sender.DEAN,
            title = "Laboratory Equipment",
            body = { _, _ -> "The science faculty ask for new laboratory equipment. Their current kit predates most of the cadets." },
            options = listOf(
                Option("Fund it", "Academics +0.8 for all · Prestige +2", cost = 2500) { s, _, _ ->
                    s.each({ true }) { it.plus(Attribute.ACADEMICS, 0.8) }.acad { prestige(2) } to say(ReportTone.GOOD, "New laboratory equipment arrived at the Academic Hall.")
                },
                Option("Not this term", "No change") { s, _, _ -> s to emptyList() }
            )
        ),
        // ---------- Company commanders ----------
        Item(
            id = "company_dinner",
            from = Sender.COMPANY,
            title = "A Company Dinner",
            pickCadet = ::commander,
            body = { _, c -> c?.let { "${it.formalName}, commanding ${it.company.title} Company, asks for funds for a company dinner. ${it.company.nickname}' morale has been flagging, he says." } ?: "A company commander asks for a company dinner." },
            options = listOf(
                Option("Fund the dinner", "His company's morale +6", cost = 600) { s, c, _ ->
                    if (c == null) s to emptyList() else s.company(c.company) { it.mood(6.0) } to say(ReportTone.GOOD, "${c.company.title} Company dined together. Spirits rose.")
                },
                Option("Decline", "His company's morale −2") { s, c, _ ->
                    if (c == null) s to emptyList() else s.company(c.company) { it.mood(-2.0) } to emptyList()
                }
            ),
            lapse = { s, c -> if (c == null) s to emptyList() else s.company(c.company) { it.mood(-2.0) } to say(ReportTone.NEUTRAL, "${c.company.title} Company's dinner request went unanswered.") }
        ),
        Item(
            id = "saturday_drill",
            from = Sender.COMPANY,
            title = "Saturday Drill",
            pickCadet = ::commander,
            body = { _, c -> c?.let { "${it.formalName} wants to drill ${it.company.title} Company on Saturday mornings to sharpen it before the next inspection." } ?: "A company commander asks to drill on Saturdays." },
            options = listOf(
                Option("Approve", "His company: discipline +2.5 · fatigue +8") { s, c, _ ->
                    if (c == null) s to emptyList() else s.company(c.company) { it.plus(Attribute.DISCIPLINE, 2.5).tired(8.0) } to say(ReportTone.NEUTRAL, "${c.company.title} Company drilled on Saturday morning.")
                },
                Option("Let them have their weekend", "No change") { s, _, _ -> s to emptyList() }
            )
        ),
        Item(
            id = "commander_meeting",
            from = Sender.COMPANY,
            title = "A Word with You, Sir",
            pickCadet = ::commander,
            body = { _, c -> c?.let { "${it.formalName}, commanding ${it.company.title} Company, asks for an hour of your time to talk through how his company is run." } ?: "A company commander asks for your time." },
            options = listOf(
                Option("Make the time", "His leadership +2 · company morale +3", hours = 1) { s, c, _ ->
                    if (c == null) s to emptyList() else s.company(c.company) { it.mood(3.0) }.one(c) { it.plus(Attribute.LEADERSHIP, 2.0) } to
                        say(ReportTone.GOOD, "You spent an hour with ${c.formalName}. He went back to his company with a plan.")
                },
                Option("Too busy this week", "His morale −4") { s, c, _ -> s.one(c) { it.mood(-4.0) } to emptyList() }
            ),
            lapse = { s, c -> s.one(c) { it.mood(-4.0) } to emptyList() }
        ),
        // ---------- Tactical officers ----------
        Item(
            id = "worn_out",
            from = Sender.TAC,
            title = "The Corps Is Worn Out",
            eligible = { s -> s.cadets.isNotEmpty() && s.cadets.sumOf { it.fatigue } / s.cadets.size > 45 },
            timely = true,
            body = { s, _ -> "The tactical officers report the corps is running on fumes: average fatigue ${(s.cadets.sumOf { it.fatigue } / s.cadets.size).toInt()}. They recommend a rest day." },
            options = listOf(
                Option("Grant a rest day", "Fatigue −12 for all · academics −0.4") { s, _, _ ->
                    s.each({ true }) { it.tired(-12.0).plus(Attribute.ACADEMICS, -0.4) } to say(ReportTone.GOOD, "A rest day: the corps slept, wrote letters home and came back sharper.")
                },
                Option("Press on", "Discipline +1 for all · morale −2") { s, _, _ ->
                    s.each({ true }) { it.plus(Attribute.DISCIPLINE, 1.0).mood(-2.0) } to emptyList()
                }
            ),
            lapse = { s, _ -> s.each({ true }) { it.mood(-2.0) } to say(ReportTone.WARN, "The tactical officers' request for a rest day went unanswered.") },
            weeks = 1
        ),
        // ---------- Alumni, Aegis Command and the press ----------
        Item(
            id = "alumni_gift",
            from = Sender.ALUMNI,
            title = "An Alumnus Offers a Gift",
            body = { s, _ -> "A wealthy graduate${s.alumni.randomOrNull(Random(s.academy.turn))?.let { " of Year ${it.gradYear}" } ?: ""} wants to give to the academy, and would love to meet the Superintendent." },
            options = listOf(
                Option("Accept gratefully", "Treasury +2,500") { s, _, _ -> s.acad { money(2500) } to say(ReportTone.GOOD, "An alumni gift of 2,500 arrived.") },
                Option("Invite him to address the corps", "Treasury +4,000 · Prestige +2", hours = 1) { s, _, _ ->
                    s.acad { money(4000).prestige(2) } to say(ReportTone.GOOD, "The visiting alumnus addressed the corps and left a gift of 4,000.")
                }
            ),
            lapse = { s, _ -> s to say(ReportTone.NEUTRAL, "An alumnus's offer of a gift lapsed without reply.") },
            weight = { 1 }
        ),
        Item(
            id = "aegis_report",
            from = Sender.AEGIS,
            title = "A Request from Aegis Command",
            body = { _, _ -> "Aegis Command asks for a detailed report on the academy's training standards, due within two weeks." },
            options = listOf(
                Option("Prepare it yourself", "Prestige +3", hours = 1) { s, _, _ -> s.acad { prestige(3) } to say(ReportTone.GOOD, "Aegis Command praised your report on training standards.") },
                Option("Have the staff send the basics", "No change") { s, _, _ -> s to emptyList() }
            ),
            lapse = { s, _ -> s.acad { prestige(-2) } to say(ReportTone.WARN, "Aegis Command noted that its request went unanswered. Prestige −2.") }
        ),
        Item(
            id = "press",
            from = Sender.PRESS,
            title = "An Interview Request",
            body = { _, _ -> "A journalist from the capital wants to profile the academy and its Superintendent." },
            options = listOf(
                Option("Give the interview", "Prestige +4 (a small risk of a gaffe)", hours = 1) { s, _, r ->
                    if (r.nextInt(100) < 15) s.acad { prestige(-2) } to say(ReportTone.WARN, "The profile ran with an unflattering quote. Prestige −2.")
                    else s.acad { prestige(4) } to say(ReportTone.GOOD, "A glowing profile of the academy ran in the capital's papers. Prestige +4.")
                },
                Option("Decline politely", "No change") { s, _, _ -> s to emptyList() }
            ),
            weight = { 1 }
        ),
        // ---------- Invitations: accepting puts the event on the calendar ----------
        invitation("invite_general", com.example.domain.model.EventType.GENERAL_VISIT, "A General Would Like to Visit",
            "General Arlen Voss of Aegis Command would like to review the corps. A fine showing will be talked about across the service; a poor one too.",
            lapse = { s, _ -> s.acad { prestige(-1) } to say(ReportTone.NEUTRAL, "General Voss's aides noted the academy never replied. Prestige −1.") }),
        invitation("invite_city", com.example.domain.model.EventType.CITY_PARADE, "Founders' Day Parade",
            "The city invites the Corps of Cadets to march at the head of its Founders' Day Parade."),
        invitation("invite_kestrel", com.example.domain.model.EventType.KESTREL_EXCHANGE, "An Exchange with Kestrel",
            "Kestrel Air Institute invites a delegation of Firsties for a week of joint exercises. The academy pays its own travel.", acceptCost = 600),
        invitation("invite_gala", com.example.domain.model.EventType.CHARITY_GALA, "A Charity Gala",
            "You are invited to a charity gala in the capital. The academy's friends will be there, and their chequebooks.", acceptHours = 1),
        // ---------- The staff ----------
        Item(
            id = "staff_offer",
            from = Sender.KESTREL,
            title = "An Offer from Kestrel",
            pickStaff = { s, r -> s.academy.staff.filter { it.quality >= 4 && !it.retiring && s.academy.inbox.none { e -> e.key == "staff_offer" } }.randomOrNull(r) },
            eligible = { s -> s.academy.staff.any { it.quality >= 4 && !it.retiring } },
            body = { _, _ -> "" },
            staffBody = { _, m -> "Kestrel Air Institute has offered ${m.formalName}, your ${m.role.title}, a post at a third more pay. He'd rather stay, he says, if the academy can match it." },
            options = listOf(
                Option("Match the offer", "His salary +30%", applyStaff = { s, m ->
                    s.copy(academy = s.academy.copy(staff = s.academy.staff.map { if (it.id == m.id) it.copy(salary = (it.salary * 1.3).toInt()) else it })) to
                        say(ReportTone.GOOD, "${m.formalName} stays. Kestrel will have to look elsewhere.")
                }) { s, _, _ -> s to emptyList() },
                Option("Let him go", "The post falls open", applyStaff = { s, m ->
                    s.copy(academy = s.academy.copy(staff = s.academy.staff.filter { it.id != m.id })) to
                        say(ReportTone.WARN, "${m.formalName} left for Kestrel. The ${m.role.title} post is open.")
                }) { s, _, _ -> s to emptyList() }
            ),
            staffLapse = { s, m -> s.copy(academy = s.academy.copy(staff = s.academy.staff.filter { it.id != m.id })) to
                say(ReportTone.WARN, "Without an answer, ${m.formalName} accepted Kestrel's offer. The ${m.role.title} post is open.") },
            weight = { 1 }
        ),
        Item(
            id = "staff_retire",
            from = Sender.STAFF,
            title = "Thinking of Retirement",
            pickStaff = { s, r -> s.academy.staff.filter { it.yearsService >= StaffRules.RETIREMENT_YEARS && !it.retiring }.randomOrNull(r) },
            eligible = { s -> s.academy.staff.any { it.yearsService >= StaffRules.RETIREMENT_YEARS && !it.retiring } },
            body = { _, _ -> "" },
            staffBody = { _, m -> "After ${m.yearsService} years in uniform, ${m.formalName}, your ${m.role.title}, plans to retire at the end of the academic year." },
            options = listOf(
                Option("Wish him well", "He retires at year's end", applyStaff = { s, m ->
                    s.copy(academy = s.academy.copy(staff = s.academy.staff.map { if (it.id == m.id) it.copy(retiring = true) else it })) to
                        say(ReportTone.NEUTRAL, "${m.formalName} will retire at the end of the year.")
                }) { s, _, _ -> s to emptyList() },
                Option("Ask him to stay a few more years", "His salary +20%", hours = 1, applyStaff = { s, m ->
                    s.copy(academy = s.academy.copy(staff = s.academy.staff.map { if (it.id == m.id) it.copy(salary = (it.salary * 1.2).toInt(), yearsService = StaffRules.RETIREMENT_YEARS - 3) else it })) to
                        say(ReportTone.GOOD, "${m.formalName} agreed to stay on.")
                }) { s, _, _ -> s to emptyList() }
            ),
            staffLapse = { s, m -> s.copy(academy = s.academy.copy(staff = s.academy.staff.map { if (it.id == m.id) it.copy(retiring = true) else it })) to
                say(ReportTone.NEUTRAL, "${m.formalName} will retire at the end of the year.") },
            weight = { 1 }
        ),
        // ---------- Families and cadets ----------
        Item(
            id = "parent_letter",
            from = Sender.FAMILY,
            title = "A Letter from Home",
            pickCadet = { s, r -> s.cadets.filter { it.classYear == ClassYear.PLEBE && it.id !in inInbox(s) }.randomOrNull(r) },
            body = { _, c -> c?.let { "The parents of ${it.fullName}, a plebe from ${it.hometown}, write to ask how their son is getting on. He hasn't written home." } ?: "A family writes about their son." },
            options = listOf(
                Option("Reply personally", "His morale +6 · Prestige +1", hours = 1) { s, c, _ ->
                    s.one(c) { it.mood(6.0) }.acad { prestige(1) } to say(ReportTone.GOOD, "You wrote to ${c?.fullName}'s parents. He wrote home that week.")
                },
                Option("Send the standard letter", "No change") { s, _, _ -> s to emptyList() }
            ),
            lapse = { s, c -> s.one(c) { it.mood(-2.0) } to emptyList() }
        ),
        Item(
            id = "office_call",
            from = Sender.CADETS,
            title = "A Cadet Asks to See You",
            eligible = { s -> s.cadets.any { it.morale < 50 } },
            pickCadet = { s, r -> s.cadets.filter { it.morale < 50 && it.id !in inInbox(s) }.sortedBy { it.morale }.take(4).randomOrNull(r) },
            body = { s, c -> c?.let { "${it.formalName} (${it.classYear.title}, ${ChainOfCommand.unitLabel(s, it)}) has asked for a few minutes with the Superintendent. His morale is low." + if (it.wavering != null) " He's been talking about leaving." else "" } ?: "A cadet asks to see you." },
            options = listOf(
                Option("Make time for him", "His morale +10 · steadies a waverer", hours = 1) { s, c, _ ->
                    s.one(c) { it.mood(10.0).copy(wavering = null, waverWeeks = 0) } to say(ReportTone.GOOD, "You made time for ${c?.formalName}. He left your office standing taller.")
                },
                Option("Refer him to his TAC officer", "His morale +2") { s, c, _ -> s.one(c) { it.mood(2.0) } to emptyList() }
            ),
            lapse = { s, c -> s.one(c) { it.mood(-3.0) } to emptyList() }
        ),
        Item(
            id = "mess_complaint",
            from = Sender.CADETS,
            title = "Grumbling in the Mess Hall",
            body = { _, _ -> "The corps is complaining about the food. The Mess Hall says a better menu is possible, at a price." },
            options = listOf(
                Option("Improve the menu", "Morale +3 for all", cost = 1200) { s, _, _ -> s.each({ true }) { it.mood(3.0) } to say(ReportTone.GOOD, "The Mess Hall's new menu won over the corps.") },
                Option("Remind them it's the Army", "Morale −1 · discipline +0.5 for all") { s, _, _ ->
                    s.each({ true }) { it.mood(-1.0).plus(Attribute.DISCIPLINE, 0.5) } to emptyList()
                }
            ),
            lapse = { s, _ -> s.each({ true }) { it.mood(-2.0) } to say(ReportTone.NEUTRAL, "The complaints about the food went unanswered. The grumbling grew.") },
            weight = { 1 }
        )
    )

    private fun invitation(
        id: String, type: com.example.domain.model.EventType, title: String, text: String,
        acceptCost: Int = 0, acceptHours: Int = 0,
        lapse: (GameState, Cadet?) -> Pair<GameState, List<ReportLine>> = { s, _ -> s to emptyList() }
    ) = Item(
        id = id, from = Sender.INVITATION, title = title, invite = type,
        body = { _, _ -> text },
        options = listOf(
            Option("Accept", type.blurb, hours = acceptHours, cost = acceptCost, schedules = true) { s, _, _ -> s to emptyList() },
            Option("Decline politely", "No change") { s, _, _ -> s to emptyList() }
        ),
        lapse = lapse, weeks = 1, weight = { 1 }
    )

    fun byId(id: String) = all.firstOrNull { it.id == id }

    fun decode(e: InboxEntry, s: GameState): Open? {
        val parts = e.key.split(":", limit = 2)
        val item = byId(parts[0]) ?: return null
        val cadet = parts.getOrNull(1)?.let { s.cadet(it) }
        if (parts.size > 1 && cadet == null) return null
        if (item.pickStaff != null) {
            val staff = s.academy.staff.firstOrNull { it.id == "st${e.arg}" } ?: return null
            return Open(e, item, null, staff)
        }
        return Open(e, item, cadet)
    }

    fun open(s: GameState): List<Open> = s.academy.inbox.mapNotNull { decode(it, s) }

    fun weeksLeft(e: InboxEntry, a: AcademyState): Int = e.expiresTurn - a.turn + 1

    /** Answers inbox item [index] with option [choice]. */
    fun answer(s: GameState, index: Int, choice: Int): AcademyActions.Outcome {
        val e = s.academy.inbox.getOrNull(index) ?: return AcademyActions.Outcome.Refused("That item is no longer in your inbox.")
        val o = decode(e, s)
        val rest = s.academy.inbox.filterIndexed { i, _ -> i != index }
        if (o == null) return AcademyActions.Outcome.Ok(s.copy(academy = s.academy.copy(inbox = rest)), "That matter has resolved itself.")
        val opt = o.item.options.getOrNull(choice) ?: return AcademyActions.Outcome.Refused("No such answer.")
        if (!opt.available(s, o.cadet)) return AcademyActions.Outcome.Refused("That isn't open to you here.")
        if (opt.hours > s.academy.officeHours) return AcademyActions.Outcome.Refused("That needs ${opt.hours} office ${if (opt.hours == 1) "hour" else "hours"}; you have ${s.academy.officeHours} left this week.")
        if (opt.cost > s.academy.treasury) return AcademyActions.Outcome.Refused("The treasury can't cover ${opt.cost}.")
        val invite = o.item.invite
        if (opt.schedules && invite != null) {
            if (e.arg <= s.academy.turn) return AcademyActions.Outcome.Refused("That date has passed.")
            if (Calendar.bookingAt(s.academy, e.arg) != null) return AcademyActions.Outcome.Refused("Week ${Calendar.weekOf(s.academy, e.arg)} already has an event. Cancel it first.")
        }
        var paid = s.copy(academy = s.academy.copy(inbox = rest, officeHours = s.academy.officeHours - opt.hours, treasury = s.academy.treasury - opt.cost))
        if (opt.schedules && invite != null) {
            paid = paid.copy(academy = paid.academy.copy(calendar = paid.academy.calendar + com.example.domain.model.Booking(invite, e.arg, invited = true)))
            return AcademyActions.Outcome.Ok(paid, "${invite.title} accepted for week ${Calendar.weekOf(s.academy, e.arg)}.")
        }
        val rng = Random(s.academy.rngSeed xor (s.academy.turn.toLong() shl 20) xor e.key.hashCode().toLong())
        val (next, lines) = if (o.staff != null && opt.applyStaff != null) opt.applyStaff.invoke(paid, o.staff) else opt.apply(paid, o.cadet, rng)
        return AcademyActions.Outcome.Ok(next, lines.firstOrNull()?.text ?: "${o.item.title}: ${opt.label.lowercase()}.")
    }

    /**
     * The week turns over: unanswered items past their date expire (with their consequences), then two
     * or three new ones arrive, up to [MAX_OPEN] open at once.
     */
    fun week(s0: GameState, rng: Random): Pair<GameState, List<ReportLine>> {
        var s = s0
        val lines = mutableListOf<ReportLine>()
        val turn = s.academy.turn
        val (expired, kept) = s.academy.inbox.partition { it.expiresTurn < turn }
        s = s.copy(academy = s.academy.copy(inbox = kept))
        expired.forEach { e ->
            val o = decode(e, s) ?: return@forEach
            val (n, l) = if (o.staff != null && o.item.staffLapse != null) o.item.staffLapse.invoke(s, o.staff) else o.item.lapse(s, o.cadet)
            s = n; lines += l
        }
        // Something timely (finals approaching, an exhausted corps, an offender) is likely to land when it applies
        val openIds = s.academy.inbox.map { it.key.substringBefore(":") }.toSet()
        if (rng.nextInt(100) < TIMELY_PCT && all.any { it.timely && it.id !in openIds && it.eligible(s) }) s = arrive(s, rng, 1, timelyOnly = true)
        // Otherwise the mail is irregular: some weeks quiet, most bring one item, a few bring more
        val roll = rng.nextInt(100)
        s = arrive(s, rng, when { roll < 30 -> 0; roll < 70 -> 1; roll < 92 -> 2; else -> 3 })
        return s to lines
    }

    /** Up to [count] new items, by weight, none repeating an open or recent one. */
    const val TIMELY_PCT = 60

    fun arrive(s0: GameState, rng: Random, count: Int, timelyOnly: Boolean = false): GameState {
        var s = s0
        repeat(count) {
            if (s.academy.inbox.size >= MAX_OPEN) return s
            val openIds = s.academy.inbox.map { it.key.substringBefore(":") }.toSet()
            val pool = all.filter { it.id !in openIds && (timelyOnly || it.id !in s.academy.recentInbox) && it.eligible(s) && (!timelyOnly || it.timely) }
            if (pool.isEmpty()) return s
            var roll = rng.nextInt(pool.sumOf { it.weight(s) }.coerceAtLeast(1))
            val item = pool.first { roll -= it.weight(s); roll < 0 }
            val cadet = item.pickCadet?.invoke(s, rng)
            if (item.pickCadet != null && cadet == null) return@repeat
            val staff = item.pickStaff?.invoke(s, rng)
            if (item.pickStaff != null && staff == null) return@repeat
            val date = if (item.invite != null) Calendar.openWeek(s.academy, rng)?.let { Calendar.turnOf(s.academy, it) } ?: return@repeat
                else staff?.id?.removePrefix("st")?.toIntOrNull() ?: 0
            val key = if (cadet != null) "${item.id}:${cadet.id}" else item.id
            s = s.copy(academy = s.academy.copy(
                inbox = s.academy.inbox + InboxEntry(key, s.academy.turn + item.weeks - 1, date),
                // The discipline board can sit every week; other items wait their turn
                recentInbox = if (item.id == "discipline") s.academy.recentInbox else (s.academy.recentInbox + item.id).takeLast(NO_REPEAT)
            ))
        }
        return s
    }
}
