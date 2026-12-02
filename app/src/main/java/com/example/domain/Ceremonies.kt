package com.example.domain

import com.example.domain.model.Award
import com.example.domain.model.Billet
import com.example.domain.model.BilletRole
import com.example.domain.model.Cadet
import com.example.domain.model.Ceremony
import com.example.domain.model.CeremonyKind
import com.example.domain.model.GameState
import com.example.domain.model.Sitter

/**
 * Ceremonies: when the Awards Board adjourns, the Appointments Board names the year's commanders, or the
 * Squad Leader Board meets at mid-year, the moment is captured as a picture of those honored.
 */
object Ceremonies {
    const val KEEP = 6

    fun sitter(state: GameState, c: Cadet, caption: String): Sitter = Sitter(
        firstName = c.firstName, lastName = c.lastName, skinTone = c.skinTone, faceSeed = c.faceSeed, classYear = c.classYear,
        company = c.company, specialty = c.specialty, awards = c.awards, rank = UniformRules.rankOf(state, c),
        corpsStaff = c.id in ChainOfCommand.staffIds(state.academy),
        commander = state.academy.billets[Billet.CORPS_COMMANDER] == c.id,
        caption = caption
    )

    /** The year's board award recipients, one figure each with every award he received. */
    fun awards(state: GameState): Ceremony? {
        val byCadet = state.academy.boardConferred.mapNotNull { e ->
            val id = e.substringBefore(":")
            val award = Award.entries.firstOrNull { it.name == e.substringAfter(":") } ?: return@mapNotNull null
            id to award
        }.groupBy({ it.first }, { it.second })
        val sitters = byCadet.mapNotNull { (id, list) ->
            val c = state.cadet(id) ?: return@mapNotNull null
            sitter(state, c, list.distinct().joinToString(" · ") { it.title })
        }
        return if (sitters.isEmpty()) null else Ceremony(CeremonyKind.AWARDS, state.academy.year, state.academy.semester, sitters)
    }

    /** The new Corps Staff and company commanders. */
    fun changeOfCommand(state: GameState): Ceremony? {
        val order = Billet.entries.filter { it.company == null } + Billet.entries.filter { it.role == BilletRole.COMPANY_COMMANDER }
        val sitters = order.mapNotNull { b ->
            val c = state.cadet(state.academy.billets[b]) ?: return@mapNotNull null
            sitter(state, c, if (b.company != null) "${b.company.title} Company Commander" else b.role.title)
        }
        return if (sitters.isEmpty()) null else Ceremony(CeremonyKind.CHANGE_OF_COMMAND, state.academy.year, state.academy.semester, sitters)
    }

    /** The squad leaders chosen at mid-year. */
    fun squadLeaders(state: GameState): Ceremony? {
        val sitters = Billet.entries.filter { it.role == BilletRole.SQUAD_LEADER }.mapNotNull { b ->
            val c = state.cadet(state.academy.billets[b]) ?: return@mapNotNull null
            sitter(state, c, "${b.company!!.title} ${Billet.squadName(b.squad!!)} Squad")
        }
        return if (sitters.isEmpty()) null else Ceremony(CeremonyKind.SQUAD_LEADERS, state.academy.year, state.academy.semester, sitters)
    }

    /** Puts [c] up to be shown now, and keeps it with the recent ones. */
    fun hold(state: GameState, c: Ceremony?): GameState = if (c == null) state else
        state.copy(academy = state.academy.copy(pendingCeremony = c, ceremonies = (state.academy.ceremonies + c).takeLast(KEEP)))

    fun dismiss(state: GameState): GameState = state.copy(academy = state.academy.copy(pendingCeremony = null))
}
