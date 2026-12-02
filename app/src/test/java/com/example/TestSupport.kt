package com.example

import com.example.domain.AcademyActions
import com.example.domain.AcademySimulationEngine
import com.example.domain.ChainOfCommand
import com.example.domain.StarterAcademy
import com.example.domain.model.GameState

/** Settles whatever start-of-year or mid-year board is due, as the boards recommend. */
fun GameState.appointed(): GameState {
    var s = this
    if (s.academy.sortingPending) s = (AcademyActions.sortPlebes(s, com.example.domain.CompanySorting.recommend(s)) as AcademyActions.Outcome.Ok).state
    if (s.academy.appointmentsPending || s.academy.squadLeadersPending)
        s = (AcademyActions.confirmAppointments(s, ChainOfCommand.recommend(s)) as AcademyActions.Outcome.Ok).state
    return s
}

/** A new career with its first appointments made. */
fun newAcademy(seed: Long): GameState = StarterAcademy.create(seed).appointed()

/** One week, making the year's or mid-year appointments first when they're due. */
fun stepWeek(s: GameState): AcademySimulationEngine.TurnResult {
    var x = s
    while (x.academy.sortingPending || x.academy.appointmentsPending || x.academy.squadLeadersPending) x = x.appointed()
    return AcademySimulationEngine.resolveWeek(x)
}


/** Gives every group the same change to its dress. */
fun com.example.domain.model.UniformConfig.everyone(f: (com.example.domain.model.Dress) -> com.example.domain.model.Dress) =
    copy(groups = com.example.domain.model.RankGroup.entries.associateWith { f(dress(it)) })
