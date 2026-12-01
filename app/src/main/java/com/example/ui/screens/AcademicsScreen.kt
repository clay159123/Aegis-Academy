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
    onSetHours: (Pillar, Int) -> Unit,
    onSetRigor: (Rigor) -> Unit
) {
    val c = game.curriculum
    val extra = LocalAcademyColors.current
    LazyColumn(
        Modifier.fillMaxSize().padding(contentPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("CURRICULUM DESIGNER", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text("Set the weekly timetable for the whole corps. Changes take effect when the week advances.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            StoneCard(title = "Weekly Hours", trailing = {
                Pill("${c.totalHours} / ${Curriculum.MAX_TOTAL_HOURS} h", if (c.totalHours == Curriculum.MAX_TOTAL_HOURS) extra.brass else MaterialTheme.colorScheme.onSurfaceVariant)
            }) {
                Pillar.entries.forEachIndexed { i, p ->
                    if (i > 0) Spacer(Modifier.height(10.dp))
                    PillarRow(p, c, onSetHours)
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
                    "Growth ×${c.rigor.growth} · Fatigue ×${c.rigor.fatigue} · Cost ×${AcademySimulationEngine.rigorCost(c.rigor)}. " +
                        "Exhausted cadets (fatigue over 60) lose 8 points on final exams.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item { ProjectionCard(game) }
    }
}

@Composable
private fun PillarRow(p: Pillar, c: Curriculum, onSetHours: (Pillar, Int) -> Unit) {
    val h = c.hoursFor(p)
    val canAdd = h < Curriculum.MAX_PILLAR_HOURS && c.totalHours < Curriculum.MAX_TOTAL_HOURS
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(p.title, style = MaterialTheme.typography.titleSmall)
            Text(p.blurb, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                p.trains.entries.joinToString("  ") { (a, w) -> "${a.short} ${(w * 100).roundToInt()}%" },
                style = MaterialTheme.typography.labelSmall, color = LocalAcademyColors.current.brass
            )
        }
        FilledTonalIconButton(onClick = { onSetHours(p, h - 1) }, enabled = h > 0) { Icon(Icons.Filled.Remove, contentDescription = "Fewer ${p.title} hours") }
        Text("$h", style = MonoStyle.copy(fontWeight = FontWeight.Bold), modifier = Modifier.width(28.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        FilledTonalIconButton(onClick = { onSetHours(p, h + 1) }, enabled = canAdd) { Icon(Icons.Filled.Add, contentDescription = "More ${p.title} hours") }
    }
}

@Composable
private fun ProjectionCard(game: GameState) {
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
    val hours = AcademySimulationEngine.attributeHours(game.curriculum, com.example.domain.UniformRules.fieldKitMultiplier(game.uniform))
    val settle = AcademySimulationEngine.projectedFatigue(game.curriculum, typical.fitness)
    val ledger = AcademySimulationEngine.ledger(game)
    StoneCard(title = "Projected Weekly Gains") {
        Text("For a typical cadet at today's corps averages.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
