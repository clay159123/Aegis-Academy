package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CampusRules
import com.example.domain.model.Building
import com.example.domain.model.GameState
import com.example.ui.components.CAMPUS_H
import com.example.ui.components.CAMPUS_PLOTS
import com.example.ui.components.CAMPUS_W
import com.example.ui.components.CampusArt
import com.example.ui.components.Pill
import com.example.ui.components.SectionLabel
import com.example.ui.components.StoneCard
import com.example.ui.components.money
import com.example.ui.theme.LocalAcademyColors
import com.example.ui.theme.MonoStyle

@Composable
fun CampusScreen(game: GameState, contentPadding: PaddingValues, onBuild: (Building) -> Unit, onRush: (Building) -> Unit = {}) {
    var selected by rememberSaveable { mutableStateOf<Building?>(null) }
    val a = game.academy
    val extra = LocalAcademyColors.current
    LazyColumn(
        Modifier.fillMaxSize().padding(contentPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("THE GROUNDS", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Tap a building to inspect or raise it.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Pill("Treasury ${money(a.treasury)}", extra.brass)
            }
        }
        item { CampusMap(game) { selected = it } }
        item {
            StoneCard(title = "Construction", trailing = { Pill("${a.projects.size} of ${CampusRules.crews(a)} crews", extra.brass) }) {
                if (a.projects.isEmpty()) Text("No work under way. Crews stand ready.", style = MaterialTheme.typography.bodyMedium)
                a.projects.forEach { p ->
                    Text("${p.building.title} → Tier ${p.toTier}", style = MaterialTheme.typography.titleSmall)
                    val total = CampusRules.weeks(p.toTier)
                    LinearProgressIndicator(
                        progress = { 1f - p.weeksLeft.toFloat() / total },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        color = extra.brass
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${p.weeksLeft} ${if (p.weeksLeft == 1) "week" else "weeks"} to go", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        val cost = CampusRules.rushCost(p)
                        androidx.compose.material3.FilledTonalButton(onClick = { onRush(p.building) }, enabled = a.prestige >= cost) { Text("Rush ($cost Prestige)") }
                    }
                    Spacer(Modifier.height(6.dp))
                }
                Text("Campus upkeep ${money(CampusRules.weeklyUpkeep(a))} a week.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    selected?.let { b -> BuildingDialog(game, b, onBuild = { onBuild(b); selected = null }, onRush = { onRush(b); selected = null }, onDismiss = { selected = null }) }
}

@Composable
fun CampusMap(game: GameState, onSelect: (Building) -> Unit) {
    val a = game.academy
    val extra = LocalAcademyColors.current
    BoxWithConstraints(
        Modifier.fillMaxWidth().aspectRatio(CAMPUS_W / CAMPUS_H).clip(MaterialTheme.shapes.medium)
    ) {
        val wDp = maxWidth
        val unitDp = wDp / CAMPUS_W
        Canvas(Modifier.fillMaxSize()) {
            val u = size.width / CAMPUS_W
            with(CampusArt) {
                drawGrounds(u, a.semester)
                CAMPUS_PLOTS.forEach { p ->
                    val lot = CampusArt.Lot(Rect(Offset(p.x * u, p.y * u), Size(p.w * u, p.h * u)), u)
                    val project = a.projects.firstOrNull { it.building == p.building }
                    val progress = project?.let { 1f - it.weeksLeft.toFloat() / CampusRules.weeks(it.toTier) }
                    drawPlot(lot, p.building, CampusRules.tier(a, p.building), progress, a.semester)
                }
            }
        }
        CAMPUS_PLOTS.forEach { p ->
            val tier = CampusRules.tier(a, p.building)
            Box(
                Modifier
                    .offset(x = unitDp * p.x, y = unitDp * p.y)
                    .size(width = unitDp * p.w, height = unitDp * p.h)
                    .semantics { contentDescription = "${p.building.title}, tier $tier" }
                    .clickable { onSelect(p.building) }
            ) {
                Column(
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp)
                        .clip(RoundedCornerShape(4.dp)).background(Color(0xCC1B1E24)).padding(horizontal = 4.dp, vertical = 1.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(shortName(p.building), color = Color(0xFFF4EFE4), fontSize = 9.sp, lineHeight = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    TierPips(tier, a.projects.any { it.building == p.building }, extra.brass)
                }
            }
        }
    }
}

@Composable
private fun TierPips(tier: Int, building: Boolean, brass: Color) {
    if (tier == 0 && !building) {
        Text("Empty lot", color = Color(0xFFCFC6B4), fontSize = 8.sp, lineHeight = 9.sp)
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(vertical = 1.dp)) {
        for (t in 1..4) Box(Modifier.size(5.dp).clip(CircleShape).background(if (t <= tier) brass else Color(0x55FFFFFF)))
    }
}

private fun shortName(b: Building) = when (b) {
    Building.SUPERINTENDENTS_HALL -> "Supt's Hall"
    Building.BARRACKS -> "Barracks"
    Building.ACADEMIC_HALL -> "Academic Hall"
    Building.PARADE_PLAIN -> "Parade Plain"
    Building.MESS_HALL -> "Mess Hall"
    Building.QUARTERMASTER -> "QM & Tailor"
    Building.TACTICS_CENTER -> "Tactics Center"
    Building.GYMNASIUM -> "Gymnasium"
    Building.FIELD_TRAINING -> "Field Training & Range"
    Building.INFIRMARY -> "Infirmary"
    Building.HERITAGE_HALL -> "Heritage Hall"
}

@Composable
private fun BuildingDialog(game: GameState, b: Building, onBuild: () -> Unit, onRush: () -> Unit, onDismiss: () -> Unit) {
    val a = game.academy
    val extra = LocalAcademyColors.current
    val tier = CampusRules.tier(a, b)
    val project = a.projects.firstOrNull { it.building == b }
    val blocker = CampusRules.blocker(a, b)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(b.title, style = MaterialTheme.typography.headlineSmall)
                Text(b.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = { com.example.ui.components.KeepBarsHidden(); 
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(if (tier == 0) "Empty lot" else "Tier $tier of 4", style = MaterialTheme.typography.titleSmall, color = extra.brass)
                if (project != null) Text("Rising to Tier ${project.toTier}: ${project.weeksLeft} ${if (project.weeksLeft == 1) "week" else "weeks"} to go.",
                    style = MaterialTheme.typography.bodySmall, color = extra.positive)
                Spacer(Modifier.height(8.dp))
                b.tierEffects.forEachIndexed { i, effect ->
                    val t = i + 1
                    val done = t <= tier
                    Row(Modifier.padding(vertical = 4.dp)) {
                        Box(
                            Modifier.size(22.dp).clip(CircleShape).background(if (done) extra.brass else MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) { Text("$t", style = MaterialTheme.typography.labelSmall, color = if (done) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center) }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(effect, style = MaterialTheme.typography.bodySmall, color = if (done) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                            if (!done && !(t == 1 && b.startTier == 1)) Text(
                                "${money(CampusRules.cost(b, t))} · ${CampusRules.weeks(t)} weeks · upkeep +${money(CampusRules.upkeep(b, t) - CampusRules.upkeep(b, t - 1))}/wk",
                                style = MonoStyle, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (blocker != null && tier < 4 && project == null) {
                    Spacer(Modifier.height(6.dp))
                    Text(blocker, style = MaterialTheme.typography.bodySmall, color = extra.warning)
                }
            }
        },
        confirmButton = {
            if (project != null) {
                val cost = CampusRules.rushCost(project)
                Button(onClick = onRush, enabled = a.prestige >= cost) { Text("Rush ($cost Prestige)") }
            } else if (tier < 4) Button(onClick = onBuild, enabled = blocker == null) {
                Text(if (tier == 0) "Break ground · ${money(CampusRules.cost(b, 1))}" else "Raise to Tier ${tier + 1} · ${money(CampusRules.cost(b, tier + 1))}")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
