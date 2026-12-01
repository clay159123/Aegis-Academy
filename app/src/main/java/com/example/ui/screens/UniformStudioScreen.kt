package com.example.ui.screens

import androidx.compose.material3.TextButton
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.Lock
import com.example.domain.UniformRules
import com.example.domain.model.Belts
import com.example.domain.model.ButtonStyle
import com.example.domain.model.Cadet
import com.example.domain.model.CadetRank
import com.example.domain.model.ClassYear
import com.example.domain.model.CoatColor
import com.example.domain.model.Company
import com.example.domain.model.FieldCover
import com.example.domain.model.FieldPattern
import com.example.domain.model.GameState
import com.example.domain.model.Headgear
import com.example.domain.model.InsigniaColor
import com.example.domain.model.Plume
import com.example.domain.model.RankRegalia
import com.example.domain.model.Sash
import com.example.domain.model.SkinTone
import com.example.domain.model.TrimColor
import com.example.domain.model.Trousers
import com.example.domain.model.UniformConfig
import com.example.domain.model.UniformMode
import com.example.domain.model.UniformOption
import com.example.ui.components.CadetFigure
import com.example.ui.components.CadetLook
import com.example.ui.components.Pill
import com.example.ui.components.SectionLabel
import com.example.ui.components.StatBar
import com.example.ui.components.StoneCard
import com.example.ui.components.money
import com.example.ui.theme.LocalAcademyColors
import com.example.ui.theme.MonoStyle
import kotlin.math.roundToInt

/** Stand-in cadets used to model each rank in the studio, so previews stay steady as the corps changes. */
private fun mannequin(rank: CadetRank): Cadet {
    val year = when (rank) {
        CadetRank.PRIVATE -> ClassYear.PLEBE
        CadetRank.CORPORAL -> ClassYear.YEARLING
        CadetRank.SERGEANT -> ClassYear.SECOND_CLASS
        else -> ClassYear.FIRSTIE
    }
    return Cadet(
        id = "model_${rank.name}", firstName = "", lastName = rank.title, skinTone = SkinTone.entries[(rank.ordinal * 2 + 1) % SkinTone.entries.size],
        faceSeed = 4100 + rank.ordinal * 37, hometown = "", classYear = year, company = Company.ALPHA,
        leadership = 50.0, tactics = 50.0, academics = 50.0, fitness = 50.0, discipline = 50.0, morale = 60.0
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UniformStudioScreen(game: GameState, contentPadding: PaddingValues, onChange: (UniformConfig) -> Unit) {
    val u = game.uniform
    val extra = LocalAcademyColors.current
    var mode by rememberSaveable { mutableStateOf(UniformMode.PARADE) }
    var selected by rememberSaveable { mutableStateOf(com.example.domain.model.RankGroup.OFFICER) }
    val qm = com.example.domain.CampusRules.qmTier(game.academy)
    val year = game.academy.year
    var confirm by remember { mutableStateOf<Pair<String, UniformConfig>?>(null) }
    // Tradition over novelty: retiring a piece the corps has worn for years asks first
    fun change(p: com.example.domain.model.ParadePiece, next: UniformConfig) {
        if (next.piece(p) == u.piece(p)) return
        val t = UniformRules.tradition(u, p, year)
        if (t > 0) confirm = "Retire the ${u.piece(p).title} ${p.title.lowercase()}? It carries $t ${if (t == 1) "year" else "years"} of tradition (+$t pts). The new piece starts with none, and the corps loses ${"%.1f".format(t * UniformRules.CHANGE_MORALE_PER_POINT)} morale." to next
        else onChange(next)
    }
    fun pts(p: com.example.domain.model.ParadePiece): (UniformOption) -> String = { o ->
        val t = UniformRules.tradition(u, p, year)
        if (o == u.piece(p) && t > 0) "${o.smart} pts +$t tradition" else "${o.smart} pts"
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(contentPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("UNIFORM STUDIO", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text("Set the academy's uniform for every rank. Cadets wear Parade dress daily and Field uniform on exercises.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                UniformMode.entries.forEachIndexed { i, m ->
                    SegmentedButton(selected = mode == m, onClick = { mode = m }, shape = SegmentedButtonDefaults.itemShape(i, UniformMode.entries.size)) { Text(m.title) }
                }
            }
        }
        item {
            StoneCard(title = "The Corps on Parade".takeIf { mode == UniformMode.PARADE } ?: "Field Exercise") {
                // Five uniform groups instead of a long scroll through eleven ranks
                val bad = UniformRules.outranked(u)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    val groups = com.example.domain.model.RankGroup.entries
                    groups.forEachIndexed { i, g ->
                        SegmentedButton(selected = selected == g, onClick = { selected = g }, shape = SegmentedButtonDefaults.itemShape(i, groups.size), icon = {}) {
                            Text((if (bad.any { it.first == g }) "⚠ " else "") + g.short, style = MaterialTheme.typography.labelSmall, maxLines = 1,
                                color = if (bad.any { it.first == g }) extra.warning else androidx.compose.ui.graphics.Color.Unspecified)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    selected.ranks.forEach { r ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CadetFigure(mannequin(r), CadetLook(u, r, mode, specialty = com.example.domain.model.Specialty.entries.getOrNull(r.ordinal % 7 - 1), company = Company.entries[r.ordinal % 4],
                                corpsStaff = r.group == com.example.domain.model.RankGroup.CORPS_STAFF, commander = r == CadetRank.FIRST_CAPTAIN), 150.dp)
                            Text(r.short, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                bad.forEach { (lo, hi) ->
                    Text("⚠ ${lo.title} out-dress ${hi.title} (${UniformRules.distinction(u.regalia(lo))} distinction against ${UniformRules.distinction(u.regalia(hi))}). The chain of command loses 10 points until no group out-dresses the one above it.",
                        style = MaterialTheme.typography.bodySmall, color = extra.warning, modifier = Modifier.padding(top = 4.dp))
                }
                Text(selected.who + " Set their regalia below.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item { ScoreCard(game) }
        if (mode == UniformMode.PARADE) {
            item {
                StoneCard(title = "Dress Coat") {
                    OptionGroup("Coat", CoatColor.entries, u.coat, qm, points = pts(com.example.domain.model.ParadePiece.COAT)) { change(com.example.domain.model.ParadePiece.COAT, u.copy(coat = it)) }
                    OptionGroup("Collar & cuff trim", TrimColor.entries, u.trim, qm, points = pts(com.example.domain.model.ParadePiece.TRIM)) { change(com.example.domain.model.ParadePiece.TRIM, u.copy(trim = it)) }
                    OptionGroup("Buttons", ButtonStyle.entries, u.buttons, qm, points = pts(com.example.domain.model.ParadePiece.BUTTONS)) { change(com.example.domain.model.ParadePiece.BUTTONS, u.copy(buttons = it)) }
                }
            }
            item {
                StoneCard(title = "Specialty Markings") {
                    Text("How each cadet's specialty shows on parade. Undeclared cadets wear plain brass.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OptionGroup("Style", com.example.domain.model.SpecialtyMark.entries, u.specialtyMark, qm) { onChange(u.copy(specialtyMark = it)) }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        com.example.domain.model.Specialty.entries.forEach { sp -> Pill(sp.title, specialtyInk(sp)) }
                    }
                }
            }
            item {
                StoneCard(title = "Parade Kit") {
                    OptionGroup("Headgear", Headgear.entries, u.headgear, qm, points = pts(com.example.domain.model.ParadePiece.HEADGEAR)) { change(com.example.domain.model.ParadePiece.HEADGEAR, u.copy(headgear = it)) }
                    OptionGroup("Belts", Belts.entries, u.belts, qm, points = pts(com.example.domain.model.ParadePiece.BELTS)) { change(com.example.domain.model.ParadePiece.BELTS, u.copy(belts = it)) }
                    OptionGroup("Trousers", Trousers.entries, u.trousers, qm, points = pts(com.example.domain.model.ParadePiece.TROUSERS)) { change(com.example.domain.model.ParadePiece.TROUSERS, u.copy(trousers = it)) }
                }
            }
            item {
                val done = UniformRules.completeSets(u)
                StoneCard(title = "Matching Sets") {
                    Text("Pieces that look right together earn bonus points.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    UniformRules.SETS.forEach { set ->
                        val have = set.pieces.count { o -> com.example.domain.model.ParadePiece.entries.any { u.piece(it) == o } }
                        val complete = set in done
                        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text((if (complete) "✓ " else "") + set.title, style = MaterialTheme.typography.titleSmall, color = if (complete) extra.positive else MaterialTheme.colorScheme.onSurface)
                                Text(set.pieces.joinToString(" · ") { it.title }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(if (complete) "+${set.bonus} pts" else "$have/${set.pieces.size} · +${set.bonus}", style = MonoStyle, color = if (complete) extra.positive else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item {
                val g = u.regalia(selected)
                fun set(n: RankRegalia) = onChange(u.copy(ranks = u.ranks + (selected to n)))
                StoneCard(title = "${selected.title} Regalia", trailing = { Pill("${UniformRules.costPerCadet(u, selected.ranks.first())}/wk each", extra.brass) }) {
                    selected.ranks.forEach { r -> Text(rankNote(r), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    Text("Each piece adds distinction for the chain-of-command score: plume +1, sash +2, sabre +1, brass or crimson chevrons +1. This group: ${UniformRules.distinction(g)}.",
                        style = MaterialTheme.typography.bodySmall, color = extra.brass, modifier = Modifier.padding(top = 4.dp))
                    Spacer(Modifier.height(6.dp))
                    if (selected == com.example.domain.model.RankGroup.CORPS_STAFF) {
                        OptionGroup("Corps Commander's mark", com.example.domain.model.CommanderMark.entries, u.commanderMark, qm) { onChange(u.copy(commanderMark = it)) }
                        Text("Worn by the First Captain alone, on top of the Corps Staff regalia.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OptionGroup("Plume (shako and kepi)", Plume.entries, g.plume, qm, points = { if (it == Plume.NONE) null else "+1" }) { set(g.copy(plume = it)) }
                    OptionGroup("Sash", Sash.entries, g.sash, qm, points = { if (it == Sash.NONE) null else "+2" }) { set(g.copy(sash = it)) }
                    OptionGroup("Chevrons", InsigniaColor.entries, g.insignia, qm, points = { if (it == InsigniaColor.BLACK) null else "+1" }) { set(g.copy(insignia = it)) }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text("Sabre", style = MaterialTheme.typography.titleSmall)
                            Text("+${UniformRules.SABRE_COST}/wk per cadet · +1 distinction", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        val sabreLocked = qm < UniformRules.SABRE_QM_TIER
                        if (sabreLocked) Text("QM Tier ${UniformRules.SABRE_QM_TIER}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 8.dp))
                        Switch(checked = g.sabre, onCheckedChange = { set(g.copy(sabre = it)) }, enabled = !sabreLocked)
                    }
                }
            }
        } else {
            item {
                StoneCard(title = "Field Uniform") {
                    OptionGroup("Pattern", FieldPattern.entries, u.fieldPattern, qm, points = { "${it.smart} pts" }) { onChange(u.copy(fieldPattern = it)) }
                    OptionGroup("Cover", FieldCover.entries, u.fieldCover, qm, points = { "${it.smart} pts" }) { onChange(u.copy(fieldCover = it)) }
                    Text(
                        "Better field kit makes Aegis Field Doctrine training land harder: +%d%% now (up to +10%%).".format(((UniformRules.fieldKitMultiplier(u) - 1) * 100).toInt()),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
    confirm?.let { (text, next) ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("Break with tradition?") },
            text = { com.example.ui.components.KeepBarsHidden(); Text(text) },
            confirmButton = { TextButton(onClick = { onChange(next); confirm = null }) { Text("Issue the new piece") } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Keep it") } }
        )
    }
}

private fun rankNote(r: CadetRank): String {
    val who = when (r) {
        CadetRank.PRIVATE -> "Plebes"
        CadetRank.CORPORAL -> "Yearlings"
        CadetRank.SERGEANT -> "Second Classmen"
        CadetRank.STAFF_SERGEANT -> "Squad Leaders"
        CadetRank.FIRST_SERGEANT -> "Company First Sergeants"
        CadetRank.COMMAND_SERGEANT_MAJOR -> "The Command Sergeant Major"
        CadetRank.LIEUTENANT -> "Firsties"
        CadetRank.FIRST_LIEUTENANT -> "Company Executive Officers"
        CadetRank.CAPTAIN -> "Company Commanders"
        CadetRank.MAJOR -> "The Deputy Corps Commander"
        CadetRank.FIRST_CAPTAIN -> "The Corps Commander"
    }
    val i = r.insignia
    val marks = buildList {
        add(if (i.chevrons == 0) "no chevrons" else "${i.chevrons} chevrons")
        if (i.rockers > 0) add("${i.rockers} ${if (i.rockers == 1) "rocker" else "rockers"}")
        if (i.bars > 0) add("${i.bars} ${if (i.bars == 1) "bar" else "bars"}")
        if (i.diamond) add("a diamond")
        if (i.star) add("a star")
    }
    return "$who. " + marks.joinToString(", ").replaceFirstChar { it.uppercase() } + "."
}

@Composable
private fun ScoreCard(game: GameState) {
    val u = game.uniform
    val extra = LocalAcademyColors.current
    val year = game.academy.year
    val score = UniformRules.regaliaScore(u, year)
    val morale = UniformRules.moraleEffect(u, year)
    StoneCard(title = "Regalia", trailing = { Pill("Score $score / 100", extra.brass) }) {
        val pieces = com.example.domain.model.ParadePiece.entries.sumOf { u.piece(it).smart }
        val sets = UniformRules.completeSets(u).sumOf { it.bonus }
        val trad = UniformRules.tradition(u, year)
        val smart = UniformRules.paradeSmartness(u, year)
        StatBar("Smartness", smart / 70.0 * 100, suffix = "${smart.roundToInt()}/70")
        Text("Pieces $pieces + sets $sets + tradition $trad = ${pieces + sets + trad} pts. Smartness counts from ${UniformRules.SMART_FLOOR} and is full at ${UniformRules.SMART_FLOOR + UniformRules.SMART_SPAN}. Each piece gains a tradition point a year, up to ${UniformRules.MAX_TRADITION}.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        val h = UniformRules.hierarchyParts(u)
        StatBar("Chain of cmd", h.total / 30.0 * 100, suffix = "${h.total.roundToInt()}/30")
        @Composable fun part(t: String, v: Double, hint: String) = Text("${if (v >= 10.0) "✓" else "·"} $t ${v.roundToInt()}/10${if (v < 10.0) " — $hint" else ""}",
            style = MaterialTheme.typography.bodySmall, color = if (v >= 10.0) extra.positive else MaterialTheme.colorScheme.onSurfaceVariant)
        part("Each group at least as distinguished as the one below", h.stepsUp, "a group out-dresses the one above it")
        part("Officers clearly marked", h.officersMarked, "give Officers and Corps Staff more pieces (4 distinction for full marks)")
        part("Officers stand apart from NCOs", h.officersApart, "widen the gap between the officer and NCO groups")
        Spacer(Modifier.height(6.dp))
        Text("Counts for a fifth of the Midterm Inspection. Corps morale ${if (morale >= 0) "+" else ""}${"%.1f".format(morale)}.",
            style = MaterialTheme.typography.bodySmall, color = if (morale >= 0) extra.positive else extra.warning)
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            Text("Weekly uniform bill (${game.cadets.size} cadets)", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text("-${money(UniformRules.weeklyCost(game))}", style = MonoStyle)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T : UniformOption> OptionGroup(label: String, options: List<T>, selected: T, qmTier: Int, points: (T) -> String? = { null }, onPick: (T) -> Unit) {
    SectionLabel(label)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { o ->
            val need = UniformRules.qmTierFor(o)
            val locked = need > qmTier
            FilterChip(
                selected = o == selected,
                onClick = { onPick(o) },
                enabled = !locked,
                leadingIcon = if (locked) ({ androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Filled.Lock, contentDescription = "Locked", modifier = Modifier.padding(0.dp)) }) else null,
                label = {
                    val parts = listOfNotNull(o.title, if (locked) "QM Tier $need" else if (o.cost > 0) "${o.cost}/wk" else null, points(o))
                    Text(parts.joinToString(" · "))
                }
            )
        }
    }
}
