package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AcademyDatabase
import com.example.data.local.AcademyRepository
import com.example.domain.AcademyActions
import com.example.domain.AcademySimulationEngine
import com.example.domain.model.Attribute
import com.example.domain.model.Billet
import com.example.domain.model.GameState
import com.example.domain.model.Pillar
import com.example.domain.model.Rigor
import com.example.domain.model.WeeklyReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AcademyUiState(
    val game: GameState? = null,
    val reports: List<WeeklyReport> = emptyList(),
    /** The briefing to show right after a week resolves. */
    val freshReport: WeeklyReport? = null,
    val message: String? = null,
    /** Testing mode: tap Treasury, Prestige or Honor to add some. On by default during development. */
    val testing: Boolean = true
)

/**
 * Holds the live academy in memory, applies the Superintendent's orders through the pure domain
 * functions, and saves every change to the device in order.
 */
class AcademyViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = AcademyRepository(AcademyDatabase.getInstance(app).dao())

    private val _ui = MutableStateFlow(AcademyUiState())
    val ui: StateFlow<AcademyUiState> = _ui.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val game = repo.loadOrCreate()
            val reports = repo.recentReports()
            _ui.update { it.copy(game = game, reports = reports) }
        }
        viewModelScope.launch(Dispatchers.IO) {
            for (job in saves) job()
        }
    }

    /** Saves run one at a time in the order they were made, so an older snapshot never lands last. */
    private val saves = Channel<suspend () -> Unit>(Channel.UNLIMITED)

    private fun persist(state: GameState, report: WeeklyReport? = null) {
        saves.trySend { repo.save(state, report) }
    }

    private inline fun mutate(f: (GameState) -> GameState) {
        val current = _ui.value.game ?: return
        val next = f(current)
        if (next == current) return
        _ui.update { it.copy(game = next) }
        persist(next)
    }

    private fun apply(outcome: AcademyActions.Outcome) {
        when (outcome) {
            is AcademyActions.Outcome.Ok -> {
                _ui.update { it.copy(game = outcome.state, message = outcome.lines.firstOrNull()?.text ?: outcome.message) }
                persist(outcome.state)
            }
            is AcademyActions.Outcome.Refused -> _ui.update { it.copy(message = outcome.reason) }
        }
    }

    fun advanceWeek() {
        val current = _ui.value.game ?: return
        AcademyActions.advanceBlocker(current)?.let { why ->
            _ui.update { it.copy(message = why) }
            return
        }
        val result = AcademySimulationEngine.resolveWeek(current)
        _ui.update { it.copy(game = result.state, freshReport = result.report, reports = (listOf(result.report) + it.reports).take(30)) }
        persist(result.state, result.report)
    }

    fun setCoreHours(p: Pillar, hours: Int) = mutate { AcademyActions.setCoreHours(it, p, hours) }
    fun setTrackHours(sp: com.example.domain.model.Specialty?, p: Pillar, hours: Int) = mutate { AcademyActions.setTrackHours(it, sp, p, hours) }
    fun resetTrack(sp: com.example.domain.model.Specialty?) = mutate { AcademyActions.resetTrack(it, sp) }
    fun setRigor(r: Rigor) = mutate { AcademyActions.setRigor(it, r) }
    fun setUniform(u: com.example.domain.model.UniformConfig) {
        _ui.value.game?.let { g -> when (val o = AcademyActions.setUniform(g, u)) {
            is AcademyActions.Outcome.Ok -> mutate { o.state }
            is AcademyActions.Outcome.Refused -> _ui.update { it.copy(message = o.reason) }
        } }
    }
    fun approveSpecialty(id: String) { _ui.value.game?.let { apply(AcademyActions.approveSpecialty(it, id)) } }
    fun denySpecialty(id: String) { _ui.value.game?.let { apply(AcademyActions.denySpecialty(it, id)) } }
    fun assignSpecialty(id: String, sp: com.example.domain.model.Specialty) { _ui.value.game?.let { apply(AcademyActions.assignSpecialty(it, id, sp)) } }
    fun counsel(id: String, sp: com.example.domain.model.Specialty) { _ui.value.game?.let { apply(AcademyActions.counsel(it, id, sp)) } }
    fun talkWavering(id: String) { _ui.value.game?.let { apply(AcademyActions.talkWavering(it, id)) } }
    fun lightenLoad(id: String) { _ui.value.game?.let { apply(AcademyActions.lightenLoad(it, id)) } }
    fun grantDenied(id: String) { _ui.value.game?.let { apply(AcademyActions.grantDenied(it, id)) } }
    fun separate(id: String) { _ui.value.game?.let { apply(AcademyActions.separate(it, id)) } }
    fun rush(b: com.example.domain.model.Building) { _ui.value.game?.let { apply(AcademyActions.rush(it, b)) } }
    fun build(b: com.example.domain.model.Building) { _ui.value.game?.let { apply(AcademyActions.build(it, b)) } }
    fun mentor(cadetId: String, a: Attribute) { _ui.value.game?.let { apply(AcademyActions.mentor(it, cadetId, a)) } }
    fun appoint(b: Billet, cadetId: String) { _ui.value.game?.let { apply(AcademyActions.appoint(it, b, cadetId)) } }
    fun vacate(b: Billet) = mutate { AcademyActions.vacate(it, b) }
    fun confirmAppointments(slate: Map<com.example.domain.model.Billet, String>) { _ui.value.game?.let { apply(AcademyActions.confirmAppointments(it, slate)) } }
    fun sortPlebes(p: Map<String, com.example.domain.model.Company>) { _ui.value.game?.let { apply(AcademyActions.sortPlebes(it, p)) } }
    fun adjournBoard() { _ui.value.game?.let { apply(AcademyActions.adjournBoard(it)) } }
    fun confer(a: com.example.domain.model.Award, cadetId: String) { _ui.value.game?.let { apply(AcademyActions.confer(it, a, cadetId)) } }
    fun bookEvent(type: com.example.domain.model.EventType, week: Int) { _ui.value.game?.let { apply(AcademyActions.bookEvent(it, type, week)) } }
    fun cancelEvent(turn: Int) { _ui.value.game?.let { apply(AcademyActions.cancelEvent(it, turn)) } }
    fun answerInbox(index: Int, choice: Int) { _ui.value.game?.let { apply(AcademyActions.answerInbox(it, index, choice)) } }
    fun settleBilletReview(index: Int, verdict: com.example.domain.model.BilletVerdict) { _ui.value.game?.let { apply(AcademyActions.settleBilletReview(it, index, verdict)) } }
    fun settleReview(index: Int, revoke: Boolean) { _ui.value.game?.let { apply(AcademyActions.settleReview(it, index, revoke)) } }
    fun resolveDilemma(choice: Int) { _ui.value.game?.let { apply(AcademyActions.resolveDilemma(it, choice)) } }

    fun setTesting(on: Boolean) = _ui.update { it.copy(testing = on, message = if (on) "Testing mode on: tap Treasury, Prestige or Honor to add some." else "Testing mode off.") }
    private fun grant(f: (GameState) -> GameState, msg: String) {
        if (!_ui.value.testing) return
        mutate(f)
        _ui.update { it.copy(message = msg) }
    }
    fun grantTreasury() = grant(AcademyActions::grantTreasury, "+${AcademyActions.GRANT_TREASURY} treasury (testing grant).")
    fun grantPrestige() = grant(AcademyActions::grantPrestige, "+${AcademyActions.GRANT_PRESTIGE} Prestige (testing grant).")
    fun grantHonor() = grant(AcademyActions::grantHonor, "+${AcademyActions.GRANT_HONOR.toInt()} Honor (testing grant).")

    fun hireStaff(id: String) { _ui.value.game?.let { apply(AcademyActions.hireStaff(it, id)) } }
    fun dismissStaff(id: String) { _ui.value.game?.let { apply(AcademyActions.dismissStaff(it, id)) } }
    fun toggleSeminar(id: String) { _ui.value.game?.let { apply(AcademyActions.toggleSeminar(it, id)) } }
    fun dismissCeremony() = mutate { AcademyActions.dismissCeremony(it) }
    fun dismissReport() = _ui.update { it.copy(freshReport = null) }
    fun consumeMessage() = _ui.update { it.copy(message = null) }

    fun startNewCareer() {
        saves.trySend {
            val fresh = repo.startNewCareer()
            _ui.update { AcademyUiState(game = fresh, message = "A new career begins. Welcome, Superintendent.") }
        }
    }
}
