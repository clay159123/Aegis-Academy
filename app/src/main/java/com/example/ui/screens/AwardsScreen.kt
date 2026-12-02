package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Button
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.AcademySimulationEngine
import com.example.domain.AwardRules
import com.example.domain.model.Award
import com.example.domain.model.AwardKind
import com.example.domain.model.Cadet
import com.example.domain.model.GameState
import com.example.ui.components.CadetLook
import com.example.ui.components.CadetPortrait
import com.example.ui.components.Pill
import com.example.ui.components.SectionLabel
import com.example.ui.components.StoneCard
import com.example.ui.components.drawBadge
import com.example.ui.components.drawRibbonBar
import com.example.ui.components.drawStar
import com.example.ui.theme.LocalAcademyColors
import com.example.ui.theme.MonoStyle
import kotlin.math.roundToInt

/** An award's ribbon, badge or medal, drawn at a readable size. */
@Composable
fun AwardIcon(award: Award, count: Int = 1, width: Dp = 44.dp) {
    Canvas(Modifier.size(width = width, height = width * 0.5f)) {
        val w = size.width; val h = size.height
        when (award.kind) {
            AwardKind.BADGE -> drawBadge(Offset(w / 2, h * 0.42f), h * 0.36f, award, count.coerceAtLeast(1))
            AwardKind.MEDAL -> {
                drawRibbonBar(Offset(w * 0.3f, 0f), Size(w * 0.4f, h * 0.38f), award, 1)
                drawCircle(androidx.compose.ui.graphics.Color(0xFFD9AE4F), radius = h * 0.3f, center = Offset(w / 2, h * 0.68f))
                drawStar(Offset(w / 2, h * 0.68f), h * 0.2f, androidx.compose.ui.graphics.Color(0xFF9A7124))
            }
            else -> drawRibbonBar(Offset(w * 0.1f, h * 0.2f), Size(w * 0.8f, h * 0.6f), award, count)
        }
    }
}

fun bonusText(a: Award): String = buildList {
    add("Morale +${a.moraleOnAward.roundToInt()} on award")
    if (a.prestigeOnAward > 0) add("Prestige +${a.prestigeOnAward}")
    if (a.honorOnAward > 0) add("Honor +${a.honorOnAward}")
    add("worn with pride (+1 morale) and counted at inspection")
}.joinToString(" · ")

@Composable
fun AwardsScreen(
    game: GameState,
    contentPadding: PaddingValues,
    onConfer: (Award, String) -> Unit,
    onSettleReview: (Int, Boolean) -> Unit,
    onAdjourn: () -> Unit = {}
) {
    val extra = LocalAcademyColors.current
    val a = game.academy
    val inSession = AwardRules.boardInSession(a)
    var confirmAdjourn by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    LazyColumn(
        Modifier.fillMaxSize().padding(contentPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (a.reviews.isNotEmpty()) item {
            StoneCard(title = "Conduct Reviews", trailing = { Pill("${a.reviews.size} open", extra.warning) }) {
                Text("An award holder has fallen short of what the award stands for. Revoking upholds the standard (Honor +${AwardRules.REVOKE_HONOR.roundToInt()}, the cadet's morale −${AwardRules.REVOKE_MORALE.roundToInt()}); letting it stand costs Honor −${AwardRules.STAND_HONOR.roundToInt()}.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                a.reviews.forEachIndexed { i, r ->
                    val c = game.cadet(r.cadetId) ?: return@forEachIndexed
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CadetPortrait(c, CadetLook.of(game, c), 48.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.fullName, style = MaterialTheme.typography.titleSmall)
                            Text("${r.award.title}: ${r.reason}", style = MaterialTheme.typography.bodySmall, color = extra.warning)
                            val revoke = AwardRules.adviseRevoke(c, r)
                            Text(if (revoke) "Staff advice: revoke." else "Staff advice: let it stand. A first slip.", style = MaterialTheme.typography.labelSmall, color = extra.brass)
                        }
                    }
                    val revoke = AwardRules.adviseRevoke(c, r)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                        if (revoke) FilledTonalButton(onClick = { onSettleReview(i, true) }) { Text("Revoke") } else OutlinedButton(onClick = { onSettleReview(i, true) }) { Text("Revoke") }
                        if (!revoke) FilledTonalButton(onClick = { onSettleReview(i, false) }) { Text("Let it stand") } else OutlinedButton(onClick = { onSettleReview(i, false) }) { Text("Let it stand") }
                    }
                }
            }
        }
        item {
            Text("AWARDS BOARD", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            if (inSession) {
                StoneCard(title = "The Board Is in Session") {
                    Text("Choose this year's recipients from each short list, up to each award's allotment. When you're done, adjourn the board. Unused allotments lapse, and Commissioning follows.",
                        style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = { confirmAdjourn = true }, modifier = Modifier.padding(top = 8.dp)) { Text("Adjourn the Board") }
                }
            } else Text(
                if (a.boardAdjourned) "This year's board has adjourned. It meets again in the final week of next year's Spring term."
                else "The Awards Board meets once a year, in the final week of the Spring term (Week 12), just before Commissioning. Until then, these are the cadets in the running.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Award.entries.filter { it.isBoard }.forEach { award ->
            item(key = award.name) { BoardCard(game, award, inSession, onConfer) }
        }
        item {
            StoneCard(title = "Registry of Awards") {
                Text("Earned automatically at term finals and the Spring qualifications.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Award.entries.filter { !it.isBoard }.forEach { award ->
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        AwardIcon(award, if (award == Award.MARKSMANSHIP) 3 else 1)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(award.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Text("${game.cadets.count { it.holds(award) }} wear", style = MonoStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(award.kind.title + placement(award.kind), style = MaterialTheme.typography.labelSmall, color = extra.brass)
                            Text(award.criteria, style = MaterialTheme.typography.bodySmall)
                            Text(bonusText(award), style = MaterialTheme.typography.bodySmall, color = extra.positive)
                        }
                    }
                }
            }
        }
    }
    if (confirmAdjourn) {
        val unused = Award.entries.filter { it.isBoard }.sumOf { AwardRules.remaining(a, it) }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmAdjourn = false },
            title = { Text("Adjourn the Awards Board?") },
            text = { com.example.ui.components.KeepBarsHidden();  Text(if (unused > 0) "$unused ${if (unused == 1) "award goes" else "awards go"} unconferred this year and will lapse." else "Every award this year has been conferred.") },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { confirmAdjourn = false; onAdjourn() }) { Text("Adjourn") } },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { confirmAdjourn = false }) { Text("Keep deliberating") } }
        )
    }
}

private fun placement(k: AwardKind) = when (k) {
    AwardKind.RIBBON -> " · left breast"
    AwardKind.BADGE -> " · left breast, cloth on field uniform"
    AwardKind.UNIT -> " · right breast"
    AwardKind.MEDAL -> " · worn at the neck"
}

@Composable
private fun BoardCard(game: GameState, award: Award, inSession: Boolean, onConfer: (Award, String) -> Unit) {
    val extra = LocalAcademyColors.current
    val left = AwardRules.remaining(game.academy, award)
    val candidates = AwardRules.candidates(game, award)
    // Once an award's allotment is filled at the board, its card folds away; tap the title to reopen it
    val filled = inSession && left == 0
    var open by androidx.compose.runtime.remember(filled) { androidx.compose.runtime.mutableStateOf(!filled) }
    StoneCard(title = award.title, trailing = { Pill(if (filled) "Conferred" else "$left of ${award.annualMax} left", if (left > 0) extra.brass else extra.positive) },
        collapsed = if (inSession) !open else null, onToggle = { open = !open }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AwardIcon(award, width = 56.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(award.criteria, style = MaterialTheme.typography.bodySmall)
                Text(bonusText(award), style = MaterialTheme.typography.bodySmall, color = extra.positive)
            }
        }
        val holders = game.cadets.filter { it.holds(award) }
        if (holders.isNotEmpty()) Text("Worn by ${holders.joinToString { it.formalName }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        SectionLabel(if (inSession) "Board's short list" else "In the running")
        if (candidates.isEmpty()) Text("No cadet currently meets the criteria.", style = MaterialTheme.typography.bodyMedium)
        candidates.forEach { c ->
            Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                CadetPortrait(c, CadetLook.of(game, c), 40.dp, framed = false)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(c.fullName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("${c.classYear.title} · ${com.example.domain.ChainOfCommand.unitLabel(game, c)} · ${standing(award, c)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (inSession) FilledTonalButton(onClick = { onConfer(award, c.id) }, enabled = left > 0) { Text("Confer") }
            }
        }
        if (left == 0 && inSession) Text("This year's allotment is used.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun standing(award: Award, c: Cadet): String = when (award) {
    Award.SUPERINTENDENTS_LAUREL -> "exam mark ${AcademySimulationEngine.examScore(c).roundToInt()}"
    Award.COMMANDANTS_COMMENDATION -> "DIS ${c.discipline.roundToInt()} · LDR ${c.leadership.roundToInt()}"
    else -> "OVR ${c.overall.roundToInt()} · ${c.demerits} demerits"
}
