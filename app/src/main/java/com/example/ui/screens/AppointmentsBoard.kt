package com.example.ui.screens

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.ChainOfCommand
import com.example.domain.model.Billet
import com.example.domain.model.BilletRole
import com.example.domain.model.Cadet
import com.example.domain.model.Company
import com.example.domain.model.GameState
import com.example.ui.components.CadetLook
import com.example.ui.components.CadetPortrait
import com.example.ui.components.Pill
import com.example.ui.components.SectionLabel
import com.example.ui.theme.LocalAcademyColors
import com.example.ui.theme.MonoStyle
import kotlin.math.roundToInt

fun roleBlurb(r: BilletRole) = when (r) {
    BilletRole.CORPS_COMMANDER -> "Leads the whole corps: sets its morale and honor. Firsties only."
    BilletRole.DEPUTY_COMMANDER -> "Second in command of the corps: adds to its morale."
    BilletRole.COMMAND_SERGEANT_MAJOR -> "The corps' senior NCO: keeps its honor and good order."
    BilletRole.COMPANY_COMMANDER -> "Leads the company: its morale rises and falls with him."
    BilletRole.EXECUTIVE_OFFICER -> "Runs the company's business: adds to its morale."
    BilletRole.FIRST_SERGEANT -> "The company's senior NCO: fewer conduct reports when he's strong."
    BilletRole.SQUAD_LEADER -> "Looks after his squad: their morale, and steadies plebes who think of quitting."
}

/** The positions in board order: corps staff, then each company's officers, NCO and squad leaders. */
private val BOARD_SECTIONS: List<Pair<String, List<Billet>>> =
    listOf("Corps Staff" to Billet.entries.filter { it.company == null }) +
        Company.entries.map { co -> "${co.title} Company" to Billet.entries.filter { it.company == co } }

/**
 * The Appointments Board, held between academic years (and when a career begins): every billet open, every
 * eligible cadet ranked by his fit for the role with the reasons why.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppointmentsBoard(game: GameState, onConfirm: (Map<Billet, String>) -> Unit) {
    val extra = LocalAcademyColors.current
    val slate = remember { mutableStateMapOf<Billet, String>() }
    var open by remember { mutableStateOf<Billet?>(null) }
    var confirmVacant by remember { mutableStateOf(false) }
    val billets = ChainOfCommand.boardBillets(game) ?: Billet.entries
    val squads = billets.all { it.role == BilletRole.SQUAD_LEADER }
    val recommended = remember(game.cadets) { ChainOfCommand.recommend(game, billets) }
    val serving = game.academy.billets.filterKeys { it !in billets }.entries.associate { it.value to it.key }
    val holderOf = serving + slate.entries.associate { it.value to it.key }

    // Drawn in the main window (not a dialog), so the phone's own insets keep the buttons clear of the navigation bar
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        androidx.activity.compose.BackHandler {}
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            // Keep clear of the status bar and the phone's navigation buttons
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                Column(Modifier.padding(16.dp)) {
                    Text(if (squads) "SQUAD LEADER BOARD" else "APPOINTMENTS BOARD", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                    Text(if (squads) "Mid-year. A term in, you know your cadets: choose a leader for each squad before the Spring term. Tap a squad to see who is eligible and how each would do."
                        else "Year ${game.academy.year}. Choose the corps' leaders for the year ahead. Squad leaders are chosen at mid-year. Tap a position to see who is eligible and how each would do.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { slate.clear(); slate.putAll(recommended) }) { Text("Fill with recommendations") }
                        Pill("${slate.size} of ${billets.size} filled", if (slate.size == billets.size) extra.positive else extra.brass)
                    }
                }
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                    BOARD_SECTIONS.forEach { (title, section) ->
                        val here = section.filter { it in billets }
                        if (here.isEmpty()) return@forEach
                        item(key = title) { SectionLabel(title, Modifier.padding(top = 8.dp)) }
                        here.forEach { b ->
                            item(key = b.name) {
                                val chosen = game.cadet(slate[b])
                                Column(Modifier.fillMaxWidth().clickable { open = if (open == b) null else b }.padding(vertical = 6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (chosen != null) CadetPortrait(chosen, CadetLook.of(game, chosen), 40.dp) else Spacer(Modifier.width(40.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(b.title, style = MaterialTheme.typography.labelMedium, color = extra.brass)
                                            Text(chosen?.let { "${it.fullName} · ${it.classYear.title}" } ?: "Open · tap to choose",
                                                style = MaterialTheme.typography.bodyMedium, color = if (chosen == null) extra.warning else MaterialTheme.colorScheme.onSurface)
                                        }
                                        chosen?.let { Text("fit ${ChainOfCommand.fit(b.role, it).roundToInt()}", style = MonoStyle) }
                                    }
                                    AnimatedVisibility(open == b) {
                                        Column(Modifier.padding(top = 6.dp)) {
                                            Text(roleBlurb(b.role), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            val candidates = ChainOfCommand.candidates(game.cadets, b)
                                            if (candidates.isEmpty()) Text("No eligible cadet.", style = MaterialTheme.typography.bodySmall)
                                            // A cadet already chosen for another position drops off this list
                                            candidates.filter { it.id !in serving && (holderOf[it.id] == null || holderOf[it.id] == b) }.take(8).forEach { c ->
                                                CandidateRow(game, b, c, holderOf[c.id], isRecommended = recommended[b] == c.id, selected = slate[b] == c.id) {
                                                    holderOf[c.id]?.let { slate.remove(it) }
                                                    slate[b] = c.id
                                                    open = null
                                                }
                                            }
                                            if (slate[b] != null) TextButton(onClick = { slate.remove(b) }) { Text("Leave open") }
                                        }
                                    }
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(16.dp)) {
                    Button(onClick = { if (slate.size < billets.size) confirmVacant = true else onConfirm(slate.toMap()) }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (squads) "Confirm the squad leaders" else "Confirm the appointments")
                    }
                }
            }
        }
        if (confirmVacant) androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmVacant = false },
            title = { Text("Leave billets open?") },
            text = { com.example.ui.components.KeepBarsHidden();  Text("${billets.size - slate.size} positions are still open. Units without leaders lose morale until they're filled. You can appoint them later from the Corps tab.") },
            confirmButton = { TextButton(onClick = { confirmVacant = false; onConfirm(slate.toMap()) }) { Text("Confirm anyway") } },
            dismissButton = { TextButton(onClick = { confirmVacant = false }) { Text("Keep choosing") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CandidateRow(game: GameState, b: Billet, c: Cadet, alreadyIn: Billet?, isRecommended: Boolean, selected: Boolean, onPick: () -> Unit) {
    val extra = LocalAcademyColors.current
    val (pros, cons) = ChainOfCommand.reasons(b.role, c)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp)
            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else androidx.compose.ui.graphics.Color.Transparent, MaterialTheme.shapes.small)
            .clickable(onClick = onPick).padding(6.dp),
        verticalAlignment = Alignment.Top
    ) {
        CadetPortrait(c, CadetLook.of(game, c), 36.dp, framed = false)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(c.fullName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("fit ${ChainOfCommand.fit(b.role, c).roundToInt()}", style = MonoStyle)
            }
            Text("${c.classYear.title}" + (c.specialty?.let { " · ${it.title}" } ?: "") + (alreadyIn?.let { " · now chosen as ${it.title}" } ?: ""),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 2.dp)) {
                if (isRecommended) Pill("Board's pick", extra.brass)
                pros.forEach { Pill(it, extra.positive) }
                cons.forEach { Pill(it, extra.warning) }
            }
        }
    }
}
