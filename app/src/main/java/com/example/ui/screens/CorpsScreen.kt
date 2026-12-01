package com.example.ui.screens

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AcademyActions
import com.example.domain.AcademySimulationEngine
import com.example.domain.model.Attribute
import com.example.domain.model.Billet
import com.example.domain.model.Cadet
import com.example.domain.model.ClassYear
import com.example.domain.model.GameState
import com.example.ui.components.CadetFigure
import com.example.ui.components.CadetLook
import com.example.ui.components.CadetPortrait
import com.example.domain.UniformRules
import com.example.domain.model.UniformMode
import com.example.ui.components.Pill
import com.example.ui.components.SectionLabel
import com.example.ui.components.StatBar
import com.example.ui.components.StoneCard
import com.example.ui.theme.LocalAcademyColors
import com.example.ui.theme.MonoStyle
import kotlin.math.roundToInt

private enum class SortBy(val title: String) { OVERALL("Overall"), NAME("Name"), MORALE("Morale") }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CorpsScreen(
    game: GameState,
    contentPadding: PaddingValues,
    onMentor: (String, Attribute) -> Unit,
    onAppoint: (Billet, String) -> Unit,
    onVacate: (Billet) -> Unit
) {
    var filter by rememberSaveable { mutableStateOf<ClassYear?>(null) }
    var sort by rememberSaveable { mutableStateOf(SortBy.OVERALL) }
    var dossierId by rememberSaveable { mutableStateOf<String?>(null) }
    var billetPicker by rememberSaveable { mutableStateOf<Billet?>(null) }
    val extra = LocalAcademyColors.current
    val billetOf = game.academy.billets.entries.associate { it.value to it.key }

    val shown = game.cadets
        .filter { filter == null || it.classYear == filter }
        .let { list ->
            when (sort) {
                SortBy.OVERALL -> list.sortedByDescending { it.overall }
                SortBy.NAME -> list.sortedBy { it.lastName + it.firstName }
                SortBy.MORALE -> list.sortedBy { it.morale }
            }
        }

    LazyColumn(
        Modifier.fillMaxSize().padding(contentPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("CORPS OF CADETS", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                Pill("Mentoring ${game.academy.mentorshipsLeft} left", extra.brass)
            }
        }
        item {
            StoneCard(title = "Corps Leadership") {
                Billet.entries.forEach { b ->
                    val holder = game.cadet(game.academy.billets[b])
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable { billetPicker = b }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (holder != null) CadetPortrait(holder, CadetLook.of(game, holder), 44.dp)
                        else Spacer(Modifier.width(44.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(b.title, style = MaterialTheme.typography.labelMedium, color = extra.brass)
                            Text(holder?.fullName ?: "Vacant · tap to appoint", style = MaterialTheme.typography.bodyMedium,
                                color = if (holder == null) extra.warning else MaterialTheme.colorScheme.onSurface)
                        }
                        if (holder != null) Text("LDR ${holder.leadership.roundToInt()}", style = MonoStyle)
                    }
                }
            }
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = filter == null, onClick = { filter = null }, label = { Text("All ${game.cadets.size}") })
                ClassYear.entries.forEach { y ->
                    FilterChip(selected = filter == y, onClick = { filter = y }, label = { Text("${y.title} ${game.cadets.count { it.classYear == y }}") })
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Sort:", style = MaterialTheme.typography.labelMedium)
                SortBy.entries.forEach { s -> TextButton(onClick = { sort = s }) { Text(s.title, fontWeight = if (sort == s) FontWeight.Bold else FontWeight.Normal) } }
            }
        }
        items(shown, key = { it.id }) { c -> CadetRow(game, c, billetOf[c.id]) { dossierId = c.id } }
    }

    game.cadet(dossierId)?.let { c ->
        DossierDialog(game, c, billetOf[c.id], onMentor = { a -> onMentor(c.id, a) }, onDismiss = { dossierId = null })
    }
    billetPicker?.let { b ->
        BilletPicker(game, b, onPick = { id -> onAppoint(b, id); billetPicker = null }, onVacate = { onVacate(b); billetPicker = null }, onDismiss = { billetPicker = null })
    }
}

@Composable
private fun CadetRow(game: GameState, c: Cadet, billet: Billet?, onClick: () -> Unit) {
    val extra = LocalAcademyColors.current
    StoneCard(Modifier.clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CadetPortrait(c, CadetLook.of(game, c), 52.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(c.fullName, style = MaterialTheme.typography.titleSmall)
                Text("${UniformRules.rankOf(game, c).title} · ${c.classYear.title} · ${c.company.title} Co.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 2.dp)) {
                    billet?.let { Pill(if (it == Billet.FIRST_CAPTAIN) "First Captain" else "Co. Commander", extra.brass) }
                    if (c.onProbation) Pill("Probation", extra.negative)
                    if (c.demerits >= 8) Pill("${c.demerits} demerits", extra.warning)
                    if (c.morale < 35) Pill("Low morale", extra.warning)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${c.overall.roundToInt()}", style = MaterialTheme.typography.headlineSmall)
                Text("OVR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DossierDialog(game: GameState, c: Cadet, billet: Billet?, onMentor: (Attribute) -> Unit, onDismiss: () -> Unit) {
    val extra = LocalAcademyColors.current
    val mentoredNow = c.lastMentoredTurn == game.academy.turn
    val canMentor = game.academy.mentorshipsLeft > 0 && !mentoredNow
    var mode by remember { mutableStateOf(UniformMode.PARADE) }
    val look = CadetLook.of(game, c, mode)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        title = null,
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CadetFigure(c, look, 150.dp)
                        TextButton(onClick = { mode = if (mode == UniformMode.PARADE) UniformMode.FIELD else UniformMode.PARADE }) {
                            Text(if (mode == UniformMode.PARADE) "Show field" else "Show parade", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(look.rank.title, style = MaterialTheme.typography.labelMedium, color = extra.brass)
                        Text(c.fullName, style = MaterialTheme.typography.headlineSmall)
                        Text("${c.classYear.formal} (${c.classYear.title})", style = MaterialTheme.typography.bodyMedium)
                        Text("${c.company.title} Company · ${c.hometown}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        billet?.let { Text(it.title, style = MaterialTheme.typography.labelMedium, color = extra.brass) }
                    }
                }
                Spacer(Modifier.height(12.dp))
                SectionLabel("Service Attributes")
                Attribute.entries.forEach { a ->
                    StatBar(a.title, c.attr(a))
                    Spacer(Modifier.height(4.dp))
                }
                Spacer(Modifier.height(6.dp))
                SectionLabel("Condition")
                StatBar("Morale", c.morale, color = if (c.morale >= 45) extra.positive else extra.warning)
                Spacer(Modifier.height(4.dp))
                StatBar("Fatigue", c.fatigue, color = if (c.fatigue > 60) extra.negative else extra.warning)
                Spacer(Modifier.height(8.dp))
                Text("Overall ${c.overall.roundToInt()} · Potential: ${c.potentialLabel}", style = MaterialTheme.typography.bodyMedium)
                Text("Best fit: ${c.bestBranch.title}", style = MaterialTheme.typography.bodyMedium)
                Text("Demerits this term: ${c.demerits} of ${AcademySimulationEngine.DEMERIT_LIMIT}", style = MaterialTheme.typography.bodyMedium,
                    color = if (c.demerits >= 10) extra.negative else MaterialTheme.colorScheme.onSurface)
                val exam = AcademySimulationEngine.examScore(c)
                Text(
                    "Expected exam mark ${exam.roundToInt()} (pass ${AcademySimulationEngine.PROBATION_SCORE.roundToInt()})" + if (c.onProbation) " · ON PROBATION" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (c.onProbation || exam < AcademySimulationEngine.PROBATION_SCORE + 5) extra.negative else MaterialTheme.colorScheme.onSurface
                )
                val held = c.awards.filterValues { it > 0 }
                if (held.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    SectionLabel("Awards")
                    held.forEach { (award, n) ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                            com.example.ui.screens.AwardIcon(award, n, 36.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(award.title + when {
                                award == com.example.domain.model.Award.MARKSMANSHIP -> " (${com.example.domain.AwardRules.gradeTitle(n)})"
                                n > 1 -> " ×$n"
                                else -> ""
                            }, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                HorizontalDivider()
                SectionLabel("Mentor this cadet")
                Text(
                    when {
                        mentoredNow -> "Already mentored this week."
                        game.academy.mentorshipsLeft == 0 -> "No sessions left this week."
                        else -> "One-on-one session: a boost to one attribute and +${AcademyActions.MENTOR_MORALE.roundToInt()} morale."
                    },
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Attribute.entries.forEach { a ->
                        OutlinedButton(onClick = { onMentor(a) }, enabled = canMentor) { Text(a.title) }
                    }
                }
            }
        }
    )
}

@Composable
private fun BilletPicker(game: GameState, billet: Billet, onPick: (String) -> Unit, onVacate: () -> Unit, onDismiss: () -> Unit) {
    val candidates = AcademyActions.eligibleFor(game, billet).filter { !it.onProbation }
    val current = game.academy.billets[billet]
    val billetOf = game.academy.billets.entries.associate { it.value to it.key }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(billet.title) },
        text = {
            Column {
                Text(
                    if (billet == Billet.FIRST_CAPTAIN) "Leads the whole corps. Their leadership lifts corps morale and honor."
                    else "Leads ${billet.company?.title} Company. Their leadership lifts the company's morale.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 380.dp)) {
                    items(candidates, key = { it.id }) { c ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable { onPick(c.id) }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CadetPortrait(c, CadetLook.of(game, c), 40.dp, framed = false)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(c.fullName + if (c.id == current) " (current)" else "", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                val other = billetOf[c.id]?.takeIf { it != billet }
                                Text("${c.classYear.title} · ${c.company.title}" + (other?.let { " · now ${it.title}" } ?: ""),
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("LDR ${c.leadership.roundToInt()}", style = MonoStyle)
                        }
                    }
                }
                if (candidates.isEmpty()) Text("No eligible firsties or second classmen.", style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        dismissButton = if (current != null) ({ TextButton(onClick = onVacate) { Text("Vacate billet") } }) else null
    )
}
