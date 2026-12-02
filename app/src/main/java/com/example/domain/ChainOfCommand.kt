package com.example.domain

import com.example.domain.model.AcademyState
import com.example.domain.model.Attribute
import com.example.domain.model.Award
import com.example.domain.model.Billet
import com.example.domain.model.BilletRole
import com.example.domain.model.GameState
import com.example.domain.model.Specialty
import com.example.domain.model.Cadet
import com.example.domain.model.ClassYear
import com.example.domain.model.Company

/** Who may fill which billet, and acting appointments to fill vacancies. */
object ChainOfCommand {
    /** The most cadets the academy enrolls across all four classes. */
    const val MAX_CORPS = 100

    fun eligible(b: Billet, c: Cadet): Boolean =
        c.classYear in b.role.eligible && !c.onProbation &&
            (b.company == null || c.company == b.company) &&
            (b.squad == null || c.squad == b.squad)

    /** What each role calls for. */
    fun weights(r: BilletRole): Map<Attribute, Double> = when (r) {
        BilletRole.CORPS_COMMANDER -> mapOf(Attribute.LEADERSHIP to 0.5, Attribute.DISCIPLINE to 0.2, Attribute.ACADEMICS to 0.15, Attribute.TACTICS to 0.15)
        BilletRole.DEPUTY_COMMANDER -> mapOf(Attribute.LEADERSHIP to 0.45, Attribute.DISCIPLINE to 0.3, Attribute.ACADEMICS to 0.25)
        BilletRole.COMMAND_SERGEANT_MAJOR -> mapOf(Attribute.DISCIPLINE to 0.5, Attribute.LEADERSHIP to 0.3, Attribute.FITNESS to 0.2)
        BilletRole.COMPANY_COMMANDER -> mapOf(Attribute.LEADERSHIP to 0.5, Attribute.TACTICS to 0.25, Attribute.DISCIPLINE to 0.25)
        BilletRole.EXECUTIVE_OFFICER -> mapOf(Attribute.LEADERSHIP to 0.35, Attribute.ACADEMICS to 0.35, Attribute.DISCIPLINE to 0.3)
        BilletRole.FIRST_SERGEANT -> mapOf(Attribute.DISCIPLINE to 0.5, Attribute.LEADERSHIP to 0.3, Attribute.FITNESS to 0.2)
        BilletRole.SQUAD_LEADER -> mapOf(Attribute.LEADERSHIP to 0.4, Attribute.FITNESS to 0.3, Attribute.DISCIPLINE to 0.3)
    }

    /** How well a cadet would do in a role, 0..100: the role's attributes, then his record and standing. */
    fun fit(r: BilletRole, c: Cadet): Double {
        var f = weights(r).entries.sumOf { (a, w) -> c.attr(a) * w }
        if (c.holds(Award.HONOR_CODE)) f += 3
        if (c.holds(Award.COMMANDANTS_COMMENDATION)) f += 3
        if (c.holds(Award.LEADERSHIP)) f += 2
        if (r.officer && c.specialty == Specialty.COMMAND_STAFF) f += 2
        f -= c.demerits * 0.6
        if (c.morale < 40) f -= 4
        if (c.wavering != null) f -= 8
        if (r.officer && c.classYear == ClassYear.SECOND_CLASS) f -= 5
        // NCO billets traditionally go to the class below the Firsties
        if (!r.officer && c.classYear != r.usual) f -= 3
        return f.coerceIn(0.0, 100.0)
    }

    /** Why he'd succeed or struggle in the role: strengths, then concerns. */
    fun reasons(r: BilletRole, c: Cadet): Pair<List<String>, List<String>> {
        val pros = mutableListOf<String>()
        val cons = mutableListOf<String>()
        weights(r).keys.sortedByDescending { c.attr(it) }.take(2).forEach { a ->
            val v = c.attr(a).toInt()
            if (v >= 55) pros += "${a.title} $v" else if (v < 40) cons += "${a.title} only $v"
        }
        if (c.holds(Award.HONOR_CODE)) pros += "Honor Code Ribbon"
        if (c.holds(Award.COMMANDANTS_COMMENDATION)) pros += "Commendation"
        if (c.holds(Award.LEADERSHIP)) pros += "Has led before"
        if (r.officer && c.specialty == Specialty.COMMAND_STAFF) pros += "Command & Staff"
        if (c.overall >= 65) pros += "Strong all-round"
        if (c.academics >= 65 && r == BilletRole.EXECUTIVE_OFFICER) pros += "Sharp administrator"
        if (c.demerits >= 6) cons += "${c.demerits} demerits"
        if (c.morale < 40) cons += "Low morale"
        if (c.wavering != null) cons += "Thinking of leaving"
        if (r.officer && c.classYear == ClassYear.SECOND_CLASS) cons += "Junior: less authority, resented by Firsties"
        if (!r.officer && c.classYear != r.usual) cons += "Usually a ${r.usual.title}'s billet"
        return pros to cons
    }

    /** Candidates for [b], best fit first. */
    fun candidates(cadets: List<Cadet>, b: Billet): List<Cadet> = cadets.filter { eligible(b, it) }
        .sortedByDescending { fit(b.role, it) }

    /** A usual-class candidate below this fit is passed over for a better one from another class. */
    const val USUAL_CLASS_MIN_FIT = 35.0

    /**
     * The board's pick for [b] from the free candidates (best first): a cadet from the billet's usual
     * class when there is a fit one, otherwise the best eligible cadet.
     */
    fun bestPick(b: Billet, free: List<Cadet>): Cadet? =
        free.firstOrNull { it.classYear == b.role.usual && fit(b.role, it) >= USUAL_CLASS_MIN_FIT } ?: free.firstOrNull()

    /** The billets filled at the start of the year: everything but the squad leaders. */
    val yearBillets: List<Billet> get() = Billet.entries.filter { it.role != BilletRole.SQUAD_LEADER }
    /** The billets filled at mid-year. */
    val squadBillets: List<Billet> get() = Billet.entries.filter { it.role == BilletRole.SQUAD_LEADER }

    /** Which board is due, and the billets it fills. */
    fun boardBillets(state: GameState): List<Billet>? = when {
        state.academy.appointmentsPending -> yearBillets
        state.academy.squadLeadersPending -> squadBillets
        else -> null
    }

    /** The board's recommended slate for [billets], senior billets chosen first, skipping cadets already serving. */
    fun recommend(state: GameState, billets: List<Billet> = boardBillets(state) ?: Billet.entries): Map<Billet, String> {
        val keep = state.academy.billets.filterKeys { it !in billets }
        val out = mutableMapOf<Billet, String>()
        billets.forEach { b ->
            bestPick(b, candidates(state.cadets, b).filter { it.id !in out.values && it.id !in keep.values })?.let { out[b] = it.id }
        }
        return out
    }

    /** How effective the holder of [b] is (0..100), for the weekly effects. */
    fun effectiveness(b: Billet, c: Cadet): Double = fit(b.role, c)

    /** Drops holders who left or no longer qualify (after moving up a class, say). */
    fun prune(billets: Map<Billet, String>, cadets: List<Cadet>): Map<Billet, String> {
        val byId = cadets.associateBy { it.id }
        return billets.filter { (b, id) -> byId[id]?.let { eligible(b, it) } == true }
    }

    /** Fills every vacant billet, senior billets first, with the best free candidate. Returns the new map and who was appointed. */
    fun fillVacancies(billets: Map<Billet, String>, cadets: List<Cadet>): Pair<Map<Billet, String>, List<Pair<Billet, Cadet>>> {
        val out = billets.toMutableMap()
        val made = mutableListOf<Pair<Billet, Cadet>>()
        Billet.entries.filter { it !in out }.forEach { b ->
            bestPick(b, candidates(cadets, b).filter { it.id !in out.values })?.let { out[b] = it.id; made += b to it }
        }
        return out to made
    }

    /** Company and squad for a newcomer: the smallest company, then its smaller squad. */
    fun placement(cadets: List<Cadet>): Pair<Company, Int> {
        val co = Company.entries.minBy { co -> cadets.count { it.company == co } }
        val sq = (1..2).minBy { s -> cadets.count { it.company == co && it.squad == s } }
        return co to sq
    }

    fun squadMembers(cadets: List<Cadet>, co: Company, squad: Int) = cadets.filter { it.company == co && it.squad == squad }
    fun classSizesAtStart() = mapOf(ClassYear.PLEBE to 31, ClassYear.YEARLING to 26, ClassYear.SECOND_CLASS to 23, ClassYear.FIRSTIE to 20)

    // ---------- Corps Staff ----------

    /** Cadets serving on Corps Staff: they stand apart from the companies while they serve. */
    fun staffIds(a: AcademyState): Set<String> = a.billets.filterKeys { it.company == null }.values.toSet()

    /** A company's own cadets, leaving out any serving on Corps Staff. */
    fun members(state: GameState, co: Company): List<Cadet> {
        val staff = staffIds(state.academy)
        return state.cadets.filter { it.company == co && it.id !in staff }
    }

    /** How many cadets a company should hold before a returning cadet bumps a plebe. */
    fun companyCapacity(state: GameState): Int {
        val staff = staffIds(state.academy)
        return kotlin.math.ceil(state.cadets.count { it.id !in staff } / 4.0).toInt() + 2
    }

    private fun smallerSquad(cadets: List<Cadet>, staff: Set<String>, co: Company, except: String): Int =
        (1..2).minBy { s -> cadets.count { it.company == co && it.squad == s && it.id !in staff && it.id != except } }

    /**
     * Cadets who left Corps Staff between [before] and [after] rejoin a company: the one they hold a billet
     * in, or else the one they fit best, with priority. A full company sends a plebe to his next-best company.
     */
    fun settle(before: GameState, after: GameState): Pair<GameState, List<String>> {
        val leavers = staffIds(before.academy) - staffIds(after.academy)
        var s = after
        val notes = mutableListOf<String>()
        leavers.forEach { id ->
            val c = s.cadet(id) ?: return@forEach
            val staff = staffIds(s.academy)
            val held = s.academy.billets.entries.firstOrNull { it.value == id }?.key
            if (held?.company != null) {
                val sq = held.squad ?: smallerSquad(s.cadets, staff, held.company, id)
                s = s.copy(cadets = s.cadets.map { if (it.id == id) it.copy(company = held.company, squad = sq) else it })
                return@forEach
            }
            val best = Company.entries.maxBy { it.fit(c) }
            val cap = companyCapacity(s)
            fun size(co: Company) = s.cadets.count { it.company == co && it.id !in staff && it.id != id }
            var cadets = s.cadets
            if (size(best) >= cap) {
                // Bump the plebe who loses least by moving to a company with room
                val move = cadets.filter { it.company == best && it.classYear == ClassYear.PLEBE && it.id !in staff }
                    .flatMap { p -> Company.entries.filter { it != best && size(it) < cap }.map { alt -> Triple(p, alt, best.fit(p) - alt.fit(p)) } }
                    .minByOrNull { it.third }
                if (move != null) {
                    val (p, alt, _) = move
                    val sq = smallerSquad(cadets, staff, alt, p.id)
                    cadets = cadets.map { if (it.id == p.id) it.copy(company = alt, squad = sq) else it }
                    notes += "${p.formalName} moved from ${best.title} to ${alt.title} Company to make room."
                }
            }
            val sq = smallerSquad(cadets, staff, best, id)
            cadets = cadets.map { if (it.id == id) it.copy(company = best, squad = sq) else it }
            s = s.copy(cadets = cadets)
            notes += "${c.formalName} left Corps Staff and joined ${best.title} Company, ${Billet.squadName(sq)} Squad."
        }
        return s to notes
    }

    /** Where a cadet serves: Corps Staff, or his company and squad. */
    fun unitLabel(state: GameState, c: Cadet): String =
        if (c.id in staffIds(state.academy)) "Corps Staff" else "${c.company.title} ${Billet.squadName(c.squad)} Sqd"
}
