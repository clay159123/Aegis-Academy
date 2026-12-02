package com.example.domain

import com.example.domain.model.AcademyState
import com.example.domain.model.Attribute
import com.example.domain.model.Booking
import com.example.domain.model.Cadet
import com.example.domain.model.ClassYear
import com.example.domain.model.EventType
import com.example.domain.model.GameState
import com.example.domain.model.ReportLine
import com.example.domain.model.ReportTone
import com.example.domain.model.WaverReason
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * The term calendar: events the Superintendent books ahead (balls, field exercises, parades) and
 * invitations accepted from outside (a general's visit, a city parade). Each is paid when booked and
 * held in its week; some go better for a corps that has prepared.
 */
object Calendar {
    const val BOOKINGS_PER_TERM = 3
    const val CANCEL_REFUND = 0.5

    /** The weeks the term's own milestones fill. */
    fun milestone(week: Int): String? = when (week) {
        SpecialtyRules.DECLARATION_WEEK -> "Declaration Day"
        AcademyState.MIDTERM_WEEK -> "Midterm Inspection"
        Intramurals.FIELD_DAY_WEEK -> "Field Day"
        AcademyState.WEEKS_PER_SEMESTER -> "Final Examinations"
        else -> null
    }

    /** The turn of [week] in the current term. */
    fun turnOf(a: AcademyState, week: Int): Int = a.turn - a.week + week

    fun weekOf(a: AcademyState, turn: Int): Int = turn - (a.turn - a.week)

    fun bookingAt(a: AcademyState, turn: Int): Booking? = a.calendar.firstOrNull { it.turn == turn }

    /** This term's bookings of the Superintendent's own (invitations don't count). */
    fun ownThisTerm(a: AcademyState): List<Booking> {
        val first = turnOf(a, 1); val last = turnOf(a, AcademyState.WEEKS_PER_SEMESTER)
        return a.calendar.filter { !it.invited && it.turn in first..last }
    }

    /** Why [type] can't be booked in [week] of this term, or null if it can. */
    fun blocker(a: AcademyState, type: EventType, week: Int): String? = when {
        type.invitationOnly -> "${type.title} comes by invitation only."
        week <= a.week -> "That week has passed."
        week > AcademyState.WEEKS_PER_SEMESTER -> "Book within this term."
        milestone(week) != null -> "Week $week is taken by the ${milestone(week)}."
        bookingAt(a, turnOf(a, week)) != null -> "Week $week already has an event."
        ownThisTerm(a).size >= BOOKINGS_PER_TERM -> "You can book $BOOKINGS_PER_TERM events a term."
        ownThisTerm(a).any { it.type == type } -> "${type.title} is already on this term's calendar."
        a.treasury < type.cost -> "The treasury can't cover ${type.cost}."
        else -> null
    }

    fun book(state: GameState, type: EventType, week: Int): AcademyActions.Outcome {
        val a = state.academy
        blocker(a, type, week)?.let { return AcademyActions.Outcome.Refused(it) }
        return AcademyActions.Outcome.Ok(
            state.copy(academy = a.copy(treasury = a.treasury - type.cost, calendar = a.calendar + Booking(type, turnOf(a, week), invited = false))),
            "${type.title} booked for week $week."
        )
    }

    fun cancel(state: GameState, turn: Int): AcademyActions.Outcome {
        val a = state.academy
        val b = bookingAt(a, turn) ?: return AcademyActions.Outcome.Refused("Nothing is booked that week.")
        if (turn <= a.turn) return AcademyActions.Outcome.Refused("It's too late to cancel.")
        val refund = (b.type.cost * CANCEL_REFUND).roundToInt()
        val honorCost = if (b.invited) 1.0 else 0.0
        return AcademyActions.Outcome.Ok(
            state.copy(academy = a.copy(calendar = a.calendar - b, treasury = a.treasury + refund, honor = (a.honor - honorCost).coerceAtLeast(0.0))),
            "${b.type.title} cancelled" + (if (refund > 0) ", ${refund} refunded." else ".") + (if (b.invited) " Backing out of an invitation cost a little honor." else "")
        )
    }

    /** An open week [minAhead]..[maxAhead] weeks out this term, for an invitation's date. */
    fun openWeek(a: AcademyState, rng: Random, minAhead: Int = 2, maxAhead: Int = 4): Int? =
        ((a.week + minAhead)..(a.week + maxAhead).coerceAtMost(AcademyState.WEEKS_PER_SEMESTER))
            // Not a week already booked, nor one promised to another invitation still in the inbox
            .filter { w -> milestone(w) == null && bookingAt(a, turnOf(a, w)) == null && a.inbox.none { it.key.startsWith("invite_") && it.arg == turnOf(a, w) } }
            .randomOrNull(rng)

    // ---- holding events ----
    private fun GameState.each(filter: (Cadet) -> Boolean = { true }, f: (Cadet) -> Cadet) = copy(cadets = cadets.map { if (filter(it)) f(it) else it })
    private fun Cadet.plus(at: Attribute, d: Double) = withAttr(at, (attr(at) + d).coerceIn(0.0, 100.0))
    private fun Cadet.mood(d: Double) = copy(morale = (morale + d).coerceIn(0.0, 100.0))
    private fun Cadet.tired(d: Double) = copy(fatigue = (fatigue + d).coerceIn(0.0, 100.0))
    private fun GameState.acad(f: AcademyState.() -> AcademyState) = copy(academy = academy.f())

    /** How well the corps would show to a visitor today, 0..100: discipline and the parade uniform. */
    fun turnout(s: GameState): Double {
        val disc = if (s.cadets.isEmpty()) 0.0 else s.cadets.sumOf { it.discipline } / s.cadets.size
        return disc * 0.6 + UniformRules.regaliaScore(s) * 0.4 + UniformRules.heritageShowing(s)
    }

    /** Holds the events booked for [turn]; returns the state and the briefing lines. Past bookings are cleared. */
    fun hold(s0: GameState, turn: Int, rng: Random): Pair<GameState, List<ReportLine>> {
        var s = s0
        val lines = mutableListOf<ReportLine>()
        s.academy.calendar.filter { it.turn == turn }.forEach { b ->
            val (n, text) = held(s, b.type, rng)
            s = n
            lines += ReportLine(ReportTone.CEREMONY, text)
        }
        s = s.copy(academy = s.academy.copy(calendar = s.academy.calendar.filter { it.turn > turn }))
        return s to lines
    }

    private fun held(s: GameState, t: EventType, rng: Random): Pair<GameState, String> = when (t) {
        EventType.FORMAL_BALL ->
            s.each { it.mood(6.0).tired(-3.0) }.acad { copy(prestige = (prestige + 2).coerceAtMost(1000)) } to
                "The Formal Ball: the corps in full dress under the Mess Hall's lights. Morale +6, Prestige +2."
        EventType.FAMILY_WEEKEND -> {
            val homesick = setOf(WaverReason.HOMESICK, WaverReason.PERSONAL)
            val steadied = s.cadets.count { it.wavering in homesick }
            s.each { c ->
                val m = c.mood(if (c.classYear == ClassYear.PLEBE) 8.0 else 5.0).tired(-5.0)
                if (c.wavering in homesick) m.copy(wavering = null, waverWeeks = 0) else m
            } to "Family Weekend: parents filled the Parade Plain. Morale up across the corps" +
                (if (steadied > 0) "; $steadied homesick ${if (steadied == 1) "cadet" else "cadets"} steadied." else ".")
        }
        EventType.FIELD_EXERCISE -> {
            val kit = UniformRules.fieldKitMultiplier(s.uniform)
            s.each { it.plus(Attribute.TACTICS, 1.5 * kit).plus(Attribute.FITNESS, 1.0).plus(Attribute.DISCIPLINE, 0.5).tired(10.0) } to
                "A week-long field exercise in the hills. Tactics +${"%.1f".format(1.5 * kit)}, fitness +1; the corps came back tired."
        }
        EventType.ACADEMIC_SYMPOSIUM ->
            s.each({ it.classYear != ClassYear.PLEBE }) { it.plus(Attribute.ACADEMICS, 1.2) }.acad { copy(prestige = (prestige + 2).coerceAtMost(1000)) } to
                "The Academic Symposium drew scholars from across the capital. Upperclassmen academics +1.2, Prestige +2."
        EventType.REVIEW_PARADE -> {
            val d = ((UniformRules.regaliaScore(s) + UniformRules.heritageShowing(s) - 50) / 10.0).roundToInt().coerceIn(-2, 5)
            s.each { it.plus(Attribute.DISCIPLINE, 0.5) }.acad { copy(prestige = (prestige + d).coerceIn(0, 1000), honor = (honor + 1).coerceAtMost(100.0)) } to
                "A Review Parade before the city's notables. The uniform ${if (d >= 2) "dazzled" else if (d >= 0) "passed muster" else "drew murmurs"}: Prestige ${Dilemmas.signed(d)}, Honor +1."
        }
        EventType.ALUMNI_WEEKEND -> {
            val gift = 1500 + s.academy.prestige * 5 + s.alumni.size * 20
            s.acad { copy(treasury = treasury + gift, prestige = (prestige + 1).coerceAtMost(1000)) } to
                "Alumni Weekend: old graduates walked the Plain again and opened their wallets. Gifts of $gift, Prestige +1."
        }
        EventType.GENERAL_VISIT -> {
            val score = turnout(s)
            val d = ((score - 50) / 4).roundToInt().coerceIn(-4, 8)
            s.acad { copy(prestige = (prestige + d).coerceIn(0, 1000), honor = (honor + if (d >= 0) 1.0 else -1.0).coerceIn(0.0, 100.0)) } to
                "General's visit: he inspected the corps (turnout ${score.roundToInt()}) and " +
                (if (d >= 4) "left deeply impressed" else if (d >= 0) "left satisfied" else "left with notes for Aegis Command") + ". Prestige ${Dilemmas.signed(d)}."
        }
        EventType.CITY_PARADE ->
            s.each { it.tired(6.0).plus(Attribute.ACADEMICS, -0.3) }.acad { copy(prestige = (prestige + 3).coerceAtMost(1000), honor = (honor + 1).coerceAtMost(100.0)) } to
                "The corps marched in the city's Founders' Day Parade. Prestige +3, Honor +1."
        EventType.KESTREL_EXCHANGE ->
            s.each({ it.classYear == ClassYear.FIRSTIE }) { it.plus(Attribute.TACTICS, 1.0).plus(Attribute.LEADERSHIP, 1.0) }.acad { copy(prestige = (prestige + 2).coerceAtMost(1000)) } to
                "A Firstie delegation spent the week at Kestrel Air Institute. Firsties tactics and leadership +1, Prestige +2."
        EventType.CHARITY_GALA -> {
            val pledged = 3000 + rng.nextInt(1500)
            s.acad { copy(treasury = treasury + pledged, prestige = (prestige + 1).coerceAtMost(1000)) } to
                "You attended the charity gala in the capital and came back with pledges of $pledged. Prestige +1."
        }
    }
}
