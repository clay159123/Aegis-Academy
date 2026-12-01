package com.example

import com.example.domain.AcademyActions
import com.example.domain.AcademySimulationEngine
import com.example.domain.ChainOfCommand
import com.example.domain.StarterAcademy
import com.example.domain.model.GameState

/** Makes the Appointments Board's recommended appointments. */
fun GameState.appointed(): GameState =
    (AcademyActions.confirmAppointments(this, ChainOfCommand.recommend(this)) as AcademyActions.Outcome.Ok).state

/** A new career with its first appointments made. */
fun newAcademy(seed: Long): GameState = StarterAcademy.create(seed).appointed()

/** One week, making the year's or mid-year appointments first when they're due. */
fun stepWeek(s: GameState): AcademySimulationEngine.TurnResult {
    var x = s
    while (x.academy.appointmentsPending || x.academy.squadLeadersPending) x = x.appointed()
    return AcademySimulationEngine.resolveWeek(x)
}
