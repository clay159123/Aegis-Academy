package com.example.domain

import com.example.domain.model.Attribute
import com.example.domain.model.Billet
import com.example.domain.model.ClassYear
import com.example.domain.model.Curriculum
import com.example.domain.model.GameState
import com.example.domain.model.Pillar
import com.example.domain.model.ReportLine
import com.example.domain.model.Rigor

/** The Superintendent's direct orders between turns. Each returns the new state, or a reason it can't be done. */
object AcademyActions {

    sealed interface Outcome {
        data class Ok(val state: GameState, val message: String, val lines: List<ReportLine> = emptyList()) : Outcome
        data class Refused(val reason: String) : Outcome
    }

    const val MENTOR_GAIN = 2.5
    const val MENTOR_MORALE = 6.0

    fun setHours(state: GameState, pillar: Pillar, hours: Int): GameState {
        val clamped = hours.coerceIn(0, Curriculum.MAX_PILLAR_HOURS)
        val others = state.curriculum.totalHours - state.curriculum.hoursFor(pillar)
        val allowed = clamped.coerceAtMost(Curriculum.MAX_TOTAL_HOURS - others)
        return state.copy(curriculum = state.curriculum.copy(hours = state.curriculum.hours + (pillar to allowed)))
    }

    fun setUniform(state: GameState, u: com.example.domain.model.UniformConfig): Outcome {
        val locked = UniformRules.lockedItem(u, CampusRules.qmTier(state.academy))
        if (locked != null) return Outcome.Refused("${locked.first} needs the Quartermaster & Tailor at Tier ${locked.second}.")
        // Tradition over novelty: a replaced piece starts over, and the corps misses what it had worn for years
        val year = state.academy.year
        val old = state.uniform
        val changed = com.example.domain.model.ParadePiece.entries.filter { old.piece(it) != u.piece(it) }
        val since = old.since + changed.associateWith { year }
        val lost = changed.sumOf { UniformRules.tradition(old, it, year) }
        val hit = lost * UniformRules.CHANGE_MORALE_PER_POINT
        val cadets = if (hit > 0) state.cadets.map { it.copy(morale = (it.morale - hit).coerceAtLeast(0.0)) } else state.cadets
        val msg = if (lost > 0) "Uniform orders issued. The corps grumbles at losing the old ${changed.joinToString(" and ") { it.title.lowercase() }}: morale −${"%.1f".format(hit)}." else "Uniform orders issued."
        return Outcome.Ok(state.copy(uniform = u.copy(since = since), cadets = cadets), msg)
    }

    fun build(state: GameState, b: com.example.domain.model.Building): Outcome = CampusRules.start(state, b)
    fun rush(state: GameState, b: com.example.domain.model.Building): Outcome = CampusRules.rush(state, b)
    fun approveSpecialty(state: GameState, id: String) = SpecialtyRules.approve(state, id)
    fun denySpecialty(state: GameState, id: String) = SpecialtyRules.deny(state, id)
    fun assignSpecialty(state: GameState, id: String, sp: com.example.domain.model.Specialty) = SpecialtyRules.assign(state, id, sp)
    fun separate(state: GameState, id: String) = SpecialtyRules.separate(state, id)
    fun counsel(state: GameState, id: String, toward: com.example.domain.model.Specialty) = SpecialtyRules.counsel(state, id, toward)
    fun talkWavering(state: GameState, id: String) = AttritionRules.talk(state, id)
    fun lightenLoad(state: GameState, id: String) = AttritionRules.lightenLoad(state, id)
    fun grantDenied(state: GameState, id: String) = AttritionRules.grantDenied(state, id)

    // ---- Testing grants (testing mode only) ----
    const val GRANT_TREASURY = 10_000
    const val GRANT_PRESTIGE = 50
    const val GRANT_HONOR = 5.0
    fun grantTreasury(s: GameState) = s.copy(academy = s.academy.copy(treasury = s.academy.treasury + GRANT_TREASURY))
    fun grantPrestige(s: GameState) = s.copy(academy = s.academy.copy(prestige = (s.academy.prestige + GRANT_PRESTIGE).coerceAtMost(1000)))
    fun grantHonor(s: GameState) = s.copy(academy = s.academy.copy(honor = (s.academy.honor + GRANT_HONOR).coerceAtMost(100.0)))

    fun setRigor(state: GameState, rigor: Rigor): GameState = state.copy(curriculum = state.curriculum.copy(rigor = rigor))

    fun mentor(state: GameState, cadetId: String, focus: Attribute): Outcome {
        val cadet = state.cadet(cadetId) ?: return Outcome.Refused("That cadet is no longer at the academy.")
        if (state.academy.officeHours <= 0) return Outcome.Refused("No office hours left this week.")
        if (cadet.lastMentoredTurn == state.academy.turn) return Outcome.Refused("${cadet.formalName} has already been mentored this week.")
        val gain = MENTOR_GAIN * cadet.potential * AcademySimulationEngine.headroom(cadet.attr(focus))
        val updated = cadet.withAttr(focus, cadet.attr(focus) + gain)
            .copy(morale = (cadet.morale + MENTOR_MORALE).coerceAtMost(100.0), lastMentoredTurn = state.academy.turn)
        return Outcome.Ok(
            state.copy(
                cadets = state.cadets.map { if (it.id == cadetId) updated else it },
                academy = state.academy.copy(officeHours = state.academy.officeHours - 1)
            ),
            "Mentored ${cadet.formalName} in ${focus.title} (+${"%.1f".format(gain)})."
        )
    }

    /** Who may hold a billet, best fit first. */
    fun eligibleFor(state: GameState, billet: Billet) = ChainOfCommand.candidates(state.cadets, billet)

    fun appoint(state: GameState, billet: Billet, cadetId: String): Outcome {
        val cadet = state.cadet(cadetId) ?: return Outcome.Refused("That cadet is no longer at the academy.")
        if (cadet.onProbation) return Outcome.Refused("Cadets on academic probation can't hold a billet.")
        if (!ChainOfCommand.eligible(billet, cadet)) return Outcome.Refused("${cadet.formalName} is not eligible for ${billet.title}.")
        // A cadet holds one billet at a time.
        val billets = state.academy.billets.filterValues { it != cadetId } + (billet to cadetId)
        // Joining Corps Staff takes him out of his company; leaving it sends him back to one
        val (settled, notes) = ChainOfCommand.settle(state, state.copy(academy = state.academy.copy(billets = billets)))
        return Outcome.Ok(LeadershipReviews.prune(settled), (listOf("${cadet.formalName} appointed ${billet.title}.") + notes).joinToString(" "))
    }

    fun vacate(state: GameState, billet: Billet): GameState =
        LeadershipReviews.prune(ChainOfCommand.settle(state, state.copy(academy = state.academy.copy(billets = state.academy.billets - billet))).first)

    fun bookEvent(state: GameState, type: com.example.domain.model.EventType, week: Int) = Calendar.book(state, type, week)
    fun cancelEvent(state: GameState, turn: Int) = Calendar.cancel(state, turn)

    fun answerInbox(state: GameState, index: Int, choice: Int) = Inbox.answer(state, index, choice)

    fun settleBilletReview(state: GameState, index: Int, verdict: com.example.domain.model.BilletVerdict) = LeadershipReviews.settle(state, index, verdict)

    /** Confers a board award on one of the board's candidates, within the annual limit. */
    fun confer(state: GameState, award: com.example.domain.model.Award, cadetId: String): Outcome {
        if (!award.isBoard) return Outcome.Refused("${award.title} is earned, not conferred.")
        if (!AwardRules.boardInSession(state.academy)) return Outcome.Refused("The Awards Board sits in the final week of the Spring term.")
        if (AwardRules.remaining(state.academy, award) <= 0) return Outcome.Refused("This year's ${award.title} allotment is used.")
        val cadet = state.cadet(cadetId) ?: return Outcome.Refused("That cadet is no longer at the academy.")
        if (AwardRules.candidates(state, award).none { it.id == cadetId }) return Outcome.Refused("${cadet.formalName} is not on the board's list for ${award.title}.")
        val pinned = AwardRules.pin(state, cadetId, award)
        val used = state.academy.boardUsed + (award to (state.academy.boardUsed[award] ?: 0) + 1)
        return Outcome.Ok(pinned.copy(academy = pinned.academy.copy(boardUsed = used)), "${award.title} conferred on ${cadet.formalName}.")
    }

    /** Closes this year's Awards Board; unused allotments lapse. */
    fun sortPlebes(state: GameState, placement: Map<String, com.example.domain.model.Company>) = CompanySorting.confirm(state, placement)

    fun adjournBoard(state: GameState): Outcome {
        if (!AwardRules.boardInSession(state.academy)) return Outcome.Refused("The Awards Board is not in session.")
        val n = state.academy.boardUsed.values.sum()
        return Outcome.Ok(state.copy(academy = state.academy.copy(boardAdjourned = true)),
            "The Awards Board adjourned, having conferred $n ${if (n == 1) "award" else "awards"}.")
    }

    /**
     * The Appointments Board (start of year) or Squad Leader Board (mid-year): installs the slate for that
     * board's billets, keeping whoever holds the others.
     */
    fun confirmAppointments(state: GameState, slate: Map<Billet, String>): Outcome {
        val billets = ChainOfCommand.boardBillets(state) ?: return Outcome.Refused("No board is sitting.")
        val keep = state.academy.billets.filterKeys { it !in billets }
        val seen = keep.values.toMutableSet()
        slate.forEach { (b, id) ->
            if (b !in billets) return Outcome.Refused("${b.title} is not this board's to fill.")
            val c = state.cadet(id) ?: return Outcome.Refused("A chosen cadet is no longer at the academy.")
            if (!ChainOfCommand.eligible(b, c)) return Outcome.Refused("${c.formalName} is not eligible for ${b.title}.")
            if (!seen.add(id)) return Outcome.Refused("${c.formalName} can hold only one billet.")
        }
        val vacant = billets.size - slate.size
        val squads = billets.first().role == com.example.domain.model.BilletRole.SQUAD_LEADER
        val appointed = state.copy(academy = state.academy.copy(
            billets = keep + slate,
            appointmentsPending = if (squads) state.academy.appointmentsPending else false,
            squadLeadersPending = if (squads) false else state.academy.squadLeadersPending
        ))
        return Outcome.Ok(
            LeadershipReviews.prune(ChainOfCommand.settle(state, appointed).first),
            (if (squads) "The squad leaders are chosen" else "The year's appointments are made") +
                if (vacant > 0) ", with $vacant ${if (vacant == 1) "billet" else "billets"} left vacant." else "."
        )
    }

    /** Why the week can't advance yet, if anything stands in the way. */
    fun advanceBlocker(state: GameState): String? = when {
        state.academy.sortingPending -> "Sort the new plebes into companies before the term begins."
        state.academy.appointmentsPending -> "Make the year's appointments before the term begins."
        state.academy.squadLeadersPending -> "Choose the squad leaders before the Spring term begins."
        state.academy.pendingDilemmaId != null -> "Settle the decision on your desk before advancing."
        AwardRules.boardInSession(state.academy) -> "The Awards Board must meet before Commissioning."
        else -> null
    }

    /** Settles a conduct review: revoke the award (honor up, cadet morale down) or let it stand (honor down). */
    fun settleReview(state: GameState, index: Int, revoke: Boolean): Outcome {
        val review = state.academy.reviews.getOrNull(index) ?: return Outcome.Refused("That review is closed.")
        val rest = state.academy.reviews.filterIndexed { i, _ -> i != index }
        val cadet = state.cadet(review.cadetId)
            ?: return Outcome.Ok(state.copy(academy = state.academy.copy(reviews = rest)), "Review closed.")
        val a = state.academy
        return if (revoke) {
            val held = cadet.awards[review.award] ?: 0
            val left = if (review.award.repeatable) held - 1 else 0
            val updated = cadet.copy(
                awards = if (left > 0) cadet.awards + (review.award to left) else cadet.awards - review.award,
                morale = (cadet.morale - AwardRules.REVOKE_MORALE).coerceAtLeast(0.0)
            )
            Outcome.Ok(
                state.copy(
                    cadets = state.cadets.map { if (it.id == cadet.id) updated else it },
                    academy = a.copy(reviews = rest, honor = (a.honor + AwardRules.REVOKE_HONOR).coerceAtMost(100.0))
                ),
                "${review.award.title} revoked from ${cadet.formalName}."
            )
        } else Outcome.Ok(
            state.copy(academy = a.copy(reviews = rest, honor = (a.honor - AwardRules.STAND_HONOR).coerceAtLeast(0.0))),
            "${cadet.formalName} keeps the ${review.award.title}."
        )
    }

    fun resolveDilemma(state: GameState, choiceIndex: Int): Outcome {
        val pending = Dilemmas.decode(state.academy.pendingDilemmaId, state)
            ?: return Outcome.Refused("No decision is waiting.")
        val choice = pending.dilemma.choices.getOrNull(choiceIndex) ?: return Outcome.Refused("Unknown option.")
        if (choice.cost > 0 && state.academy.treasury < choice.cost) return Outcome.Refused("The treasury can't cover ${choice.cost}.")
        val (after, lines) = choice.apply(state, pending.cadet?.id)
        return Outcome.Ok(after.copy(academy = after.academy.copy(pendingDilemmaId = null)), pending.dilemma.title, lines)
    }
}
