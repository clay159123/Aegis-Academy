package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AcademySimulationEngine
import com.example.domain.model.Attribute
import com.example.domain.model.Cadet
import com.example.domain.model.ClassYear
import com.example.domain.model.Company
import com.example.domain.model.Curriculum
import com.example.domain.model.GameState
import com.example.domain.model.Pillar
import com.example.domain.model.Specialty
import com.example.domain.model.Rigor
import com.example.domain.model.SkinTone
import com.example.ui.components.Pill
import com.example.ui.components.StatBar
import com.example.ui.components.StoneCard
import com.example.ui.components.signed
import com.example.ui.theme.LocalAcademyColors
import com.example.ui.theme.MonoStyle
import kotlin.math.roundToInt

@Composable
fun AcademicsScreen(
    game: GameState,
    contentPadding: PaddingValues,
    onSetCore: (Pillar, Int) -> Unit,
    onSetTrack: (Specialty?, Pillar, Int) -> Unit,
    onResetTrack: (Specialty?) -> Unit,
    onSetRigor: (Rigor) -> Unit
) {
    val c = game.curriculum
    val extra = LocalAcademyColors.current
    // Tracks start collapsed; the projection follows whichever track is picked
    val open = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateMapOf<String, Boolean>() }
    var projected by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf<String?>(null) }
    val tracks: List<Specialty?> = listOf<Specialty?>(null) + Specialty.entries
    LazyColumn(
        Modifier.fillMaxSize().padding(contentPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("CURRICULUM DESIGNER", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text("Every cadet takes the core curriculum, plus the track for his specialty; cadets without one take General Studies. Changes take effect when the week advances.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            StoneCard(title = "Core Curriculum", trailing = {
                Pill("${c.coreTotal} / ${Curriculum.CORE_HOURS} h", if (c.coreTotal == Curriculum.CORE_HOURS) extra.brass else MaterialTheme.colorScheme.onSurfaceVariant)
            }) {
                Text("Taken by the whole corps. Drill & Honor here sets the honor the corps settles toward.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Pillar.entries.forEach { p ->
                    Spacer(Modifier.height(10.dp))
                    PillarRow(p, c.core[p] ?: 0, canAdd = (c.core[p] ?: 0) < Curriculum.MAX_CORE_PILLAR && c.coreTotal < Curriculum.CORE_HOURS, detail = true) { onSetCore(p, it) }
                }
            }
        }
        item {
            Text("SPECIALTY TRACKS", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Text("${Curriculum.TRACK_HOURS} more hours a week, set for each specialty. Each starts from a recommended mix for what its officers need.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        tracks.forEach { sp ->
            val key = sp?.name ?: "GENERAL"
            item(key = "track_$key") {
                val t = c.track(sp)
                val total = t.values.sum()
                val cadets = game.cadets.count { it.specialty == sp }
                val isOpen = open[key] == true
                StoneCard(
                    title = sp?.title ?: "General Studies",
                    trailing = { Pill("$cadets cadets", MaterialTheme.colorScheme.onSurfaceVariant) },
                    collapsed = !isOpen, onToggle = { open[key] = !isOpen },
                    subtitle = "$total / ${Curriculum.TRACK_HOURS} h · " + summary(t)
                ) {
                    Text(if (sp == null) "For cadets who haven't chosen a specialty, mostly plebes." else "Trains ${sp.keyAttributes.joinToString { it.title.lowercase() }} most.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Pillar.entries.forEach { p ->
                        Spacer(Modifier.height(6.dp))
                        PillarRow(p, t[p] ?: 0, canAdd = (t[p] ?: 0) < Curriculum.MAX_TRACK_PILLAR && total < Curriculum.TRACK_HOURS, detail = false) { onSetTrack(sp, p, it) }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.TextButton(onClick = { onResetTrack(sp) }, enabled = t != Curriculum.recommended(sp)) { Text("Reset to recommended") }
                        androidx.compose.material3.TextButton(onClick = { projected = key }) { Text("Project this track") }
                    }
                }
            }
        }
        item {
            StoneCard(title = "Academic Rigor") {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    Rigor.entries.forEachIndexed { i, r ->
                        SegmentedButton(
                            selected = c.rigor == r,
                            onClick = { onSetRigor(r) },
                            shape = SegmentedButtonDefaults.itemShape(i, Rigor.entries.size)
                        ) { Text(r.title) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Academy-wide. Growth ×${c.rigor.growth} · Fatigue ×${c.rigor.fatigue} · Cost ×${AcademySimulationEngine.rigorCost(c.rigor)}. " +
                        "Exhausted cadets (fatigue over 60) lose 8 points on final exams.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item { ProjectionCard(game, tracks.firstOrNull { (it?.name ?: "GENERAL") == projected }) }
    }
}

/** A track's hours in short: "Tac 4 · Field 4 · Phys 2". */
private fun summary(t: Map<Pillar, Int>): String =
    t.entries.filter { it.value > 0 }.sortedByDescending { it.value }.joinToString(" · ") { "${short(it.key)} ${it.value}" }.ifEmpty { "no hours set" }

private fun short(p: Pillar) = when (p) {
    Pillar.TACTICAL_COMMAND -> "Tac"
    Pillar.STRATEGY_ETHICS -> "Strat"
    Pillar.PHYSICAL_READINESS -> "Phys"
    Pillar.DRILL_HONOR -> "Drill"
    Pillar.FIELD_DOCTRINE -> "Field"
}

@Composable
private fun PillarRow(p: Pillar, h: Int, canAdd: Boolean, detail: Boolean, onSet: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(p.title, style = MaterialTheme.typography.titleSmall)
            if (detail) Text(p.blurb, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                p.trains.entries.joinToString("  ") { (a, w) -> "${a.short} ${(w * 100).roundToInt()}%" },
                style = MaterialTheme.typography.labelSmall, color = LocalAcademyColors.current.brass
            )
        }
        FilledTonalIconButton(onClick = { onSet(h - 1) }, enabled = h > 0) { Icon(Icons.Filled.Remove, contentDescription = "Fewer ${p.title} hours") }
        Text("$h", style = MonoStyle.copy(fontWeight = FontWeight.Bold), modifier = Modifier.width(28.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        FilledTonalIconButton(onClick = { onSet(h + 1) }, enabled = canAdd) { Icon(Icons.Filled.Add, contentDescription = "More ${p.title} hours") }
    }
}

@Composable
private fun ProjectionCard(game: GameState, sp: Specialty?) {
    val extra = LocalAcademyColors.current
    val cadets = game.cadets
    fun avg(f: (Cadet) -> Double) = if (cadets.isEmpty()) 45.0 else cadets.sumOf(f) / cadets.size
    // A representative cadet built from corps averages.
    val typical = Cadet(
        id = "avg", firstName = "", lastName = "", skinTone = SkinTone.MEDIUM, faceSeed = 0, hometown = "",
        classYear = ClassYear.YEARLING, company = Company.ALPHA,
        leadership = avg { it.leadership }, tactics = avg { it.tactics }, academics = avg { it.academics },
        fitness = avg { it.fitness }, discipline = avg { it.discipline },
        morale = game.corpsMorale, fatigue = game.corpsFatigue, potential = 1.0
    )
    val hours = AcademySimulationEngine.trainingHours(game, sp)
    val settle = AcademySimulationEngine.projectedFatigue(game.curriculum, typical.fitness, com.example.domain.CampusRules.recoveryBonus(game.academy), sp)
    val ledger = AcademySimulationEngine.ledger(game)
    StoneCard(title = "Projected Weekly Gains") {
        Text("For a typical cadet at today's corps averages, on the core plus ${sp?.title ?: "General Studies"} (${game.curriculum.totalFor(sp)} h). Tap \"Project this track\" on any track to compare.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Attribute.entries.forEach { a ->
            val g = AcademySimulationEngine.growth(typical, a, hours.getValue(a), game.curriculum.rigor)
            StatBar(a.title, typical.attr(a), color = MaterialTheme.colorScheme.secondary, suffix = "+%.2f".format(g))
            Spacer(Modifier.height(4.dp))
        }
        Spacer(Modifier.height(6.dp))
        val fatigueColor = when { settle > 60 -> extra.negative; settle > 40 -> extra.warning; else -> extra.positive }
        StatBar("Fatigue", game.corpsFatigue, color = fatigueColor, suffix = game.corpsFatigue.roundToInt().toString())
        Text("Corps fatigue settles near ${settle.roundToInt()} on this timetable.", style = MaterialTheme.typography.bodySmall, color = fatigueColor)
        Spacer(Modifier.height(4.dp))
        Text("Curriculum cost ${signed(-ledger.curriculum)} per week.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}


/** The Academics tab: the curriculum, or the faculty who teach it. */
@Composable
fun AcademicsTab(
    game: GameState,
    contentPadding: PaddingValues,
    onSetCore: (Pillar, Int) -> Unit,
    onSetTrack: (Specialty?, Pillar, Int) -> Unit,
    onResetTrack: (Specialty?) -> Unit,
    onSetRigor: (Rigor) -> Unit,
    onHire: (String) -> Unit,
    onDismissStaff: (String) -> Unit,
    onToggleSeminar: (String) -> Unit
) {
    var faculty by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding())) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(16.dp, 12.dp, 16.dp, 0.dp)) {
            listOf(false to "Curriculum", true to "Faculty").forEachIndexed { i, (f, label) ->
                SegmentedButton(selected = faculty == f, onClick = { faculty = f }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(label) }
            }
        }
        androidx.compose.foundation.layout.Box(Modifier.weight(1f)) {
            val inner = PaddingValues(bottom = contentPadding.calculateBottomPadding())
            if (faculty) FacultyScreen(game, inner, onHire, onDismissStaff, onToggleSeminar)
            else AcademicsScreen(game, inner, onSetCore, onSetTrack, onResetTrack, onSetRigor)
        }
    }
}
