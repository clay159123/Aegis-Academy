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
import com.example.domain.model.RankGroup
import com.example.domain.model.Dress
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
    var selected by rememberSaveable { mutableStateOf(RankGroup.PLEBE) }
    // Cards start collapsed; tap a title to open it
    var coatOpen by rememberSaveable { mutableStateOf(false) }
    var kitOpen by rememberSaveable { mutableStateOf(false) }
    var regaliaOpen by rememberSaveable { mutableStateOf(false) }
    var markingsOpen by rememberSaveable { mutableStateOf(false) }
    var fieldOpen by rememberSaveable { mutableStateOf(false) }
    val qm = com.example.domain.CampusRules.qmTier(game.academy)
    val heritage = com.example.domain.CampusRules.heritageTier(game.academy)
    val counts = UniformRules.groupCounts(game)
    val d = u.dress(selected)
    fun setDress(n: Dress) = onChange(u.withDress(selected, n))
    val pts: (UniformOption) -> String = { o -> if (UniformRules.isHeritage(o)) "${o.smart} pts · heritage" else "${o.smart} pts" }

    LazyColumn(
        Modifier.fillMaxSize().padding(contentPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("UNIFORM STUDIO", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text("Dress each group of the corps as you see fit. Uniforms are paid per cadet each week, so the big junior groups cost the most to dress finely.",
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
                val bad = UniformRules.outranked(u)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    val groups = RankGroup.entries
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
                                corpsStaff = r.group == RankGroup.CORPS_STAFF, commander = r == CadetRank.FIRST_CAPTAIN), 150.dp)
                            Text(r.short, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                bad.forEach { (lo, hi) ->
                    Text("⚠ ${lo.title} are dressed finer than ${hi.title} (${"%.1f".format(UniformRules.finery(u.dress(lo)))} against ${"%.1f".format(UniformRules.finery(u.dress(hi)))}). The chain of command loses 10 points until no group out-dresses the one above it.",
                        style = MaterialTheme.typography.bodySmall, color = extra.warning, modifier = Modifier.padding(top = 4.dp))
                }
                Text(selected.who, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (mode == UniformMode.PARADE) {
                    SectionLabel("Copy another group's dress")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RankGroup.entries.filter { it != selected }.forEach { g ->
                            androidx.compose.material3.AssistChip(onClick = { setDress(u.dress(g).copy(regalia = d.regalia)) }, label = { Text(g.short) })
                        }
                        androidx.compose.material3.AssistChip(onClick = { onChange(u.copy(groups = RankGroup.entries.associateWith { g -> d.copy(regalia = u.regalia(g)) })) },
                            label = { Text("Give all groups this dress") })
                    }
                    Text("Copies the six pieces; each group keeps its own regalia.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { ScoreCard(game) }
        if (mode == UniformMode.PARADE) {
            val who = "${selected.title} (${counts[selected] ?: 0})"
            val bill = "${money(UniformRules.groupCost(game, selected))}/wk"
            item {
                StoneCard(title = "Dress Coat · ${selected.short}", trailing = { Pill(bill, extra.brass) }, collapsed = !coatOpen, onToggle = { coatOpen = !coatOpen }) {
                    Text("$who · ${UniformRules.dressPoints(d)} pts · smartness ${UniformRules.smartness(d).roundToInt()}/70", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OptionGroup("Coat", CoatColor.entries, d.coat, qm, heritage, pts) { setDress(d.copy(coat = it)) }
                    OptionGroup("Collar & cuff trim", TrimColor.entries, d.trim, qm, heritage, pts) { setDress(d.copy(trim = it)) }
                    OptionGroup("Buttons", ButtonStyle.entries, d.buttons, qm, heritage, pts) { setDress(d.copy(buttons = it)) }
                }
            }
            item {
                StoneCard(title = "Parade Kit · ${selected.short}", collapsed = !kitOpen, onToggle = { kitOpen = !kitOpen }) {
                    OptionGroup("Headgear", Headgear.entries, d.headgear, qm, heritage, pts) { setDress(d.copy(headgear = it)) }
                    OptionGroup("Belt", Belts.entries, d.belts, qm, heritage, pts) { setDress(d.copy(belts = it)) }
                    OptionGroup("Trousers", Trousers.entries, d.trousers, qm, heritage, pts) { setDress(d.copy(trousers = it)) }
                    Text("Founders' pieces come from the Heritage Hall. They score a little lower than the finest modern kit, but the corps' honor rises with its history, and inspectors notice.",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                }
            }
            item {
                val g = d.regalia
                fun set(n: RankRegalia) = onChange(u.withRegalia(selected, n))
                StoneCard(title = "Regalia · ${selected.short}", collapsed = !regaliaOpen, onToggle = { regaliaOpen = !regaliaOpen }) {
                    selected.ranks.forEach { r -> Text(rankNote(r), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    Text("Distinction for the chain of command: plume +1, sash +2, sabre +1, colored insignia +1. This group: ${UniformRules.distinction(UniformRules.worn(d))}.",
                        style = MaterialTheme.typography.bodySmall, color = extra.brass, modifier = Modifier.padding(top = 4.dp))
                    Spacer(Modifier.height(6.dp))
                    if (selected == RankGroup.CORPS_STAFF) {
                        OptionGroup("Corps Commander's mark", com.example.domain.model.CommanderMark.entries, u.commanderMark, qm, heritage) { onChange(u.copy(commanderMark = it)) }
                        Text("Worn by the First Captain alone, on top of the Corps Staff regalia.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (d.headgear == Headgear.PEAKED_CAP) Text("Plume: a peaked cap takes no plume.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                    else OptionGroup("Plume", Plume.entries, g.plume, qm, heritage, { if (it == Plume.NONE) null else "+1" }) { set(g.copy(plume = it)) }
                    OptionGroup("Sash", Sash.entries, g.sash, qm, heritage, { if (it == Sash.NONE) null else "+2" }) { set(g.copy(sash = it)) }
                    // Officers show rank with gold cuff braid; chevron color matters for the NCO groups
                    OptionGroup(if (selected.isOfficer) "Insignia color (cuff braid stays gold)" else "Chevrons", InsigniaColor.entries, g.insignia, qm, heritage,
                        { if (it == InsigniaColor.BLACK) null else "+1" }) { set(g.copy(insignia = it)) }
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
            item {
                StoneCard(title = "Specialty Markings · ${selected.short}", collapsed = !markingsOpen, onToggle = { markingsOpen = !markingsOpen }) {
                    Text("How a cadet's specialty shows on this group's parade uniform. Undeclared cadets wear plain brass.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OptionGroup("Style", com.example.domain.model.SpecialtyMark.entries, d.specialtyMark, qm, heritage) { setDress(d.copy(specialtyMark = it)) }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        com.example.domain.model.Specialty.entries.forEach { sp -> Pill(sp.title, specialtyInk(sp)) }
                    }
                }
            }
        } else {
            item {
                StoneCard(title = "Field Uniform", collapsed = !fieldOpen, onToggle = { fieldOpen = !fieldOpen }) {
                    Text("Academy-wide: every cadet wears the same field uniform.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OptionGroup("Pattern", FieldPattern.entries, u.fieldPattern, qm, heritage, { "${it.smart} pts" }) { onChange(u.copy(fieldPattern = it)) }
                    OptionGroup("Cover", FieldCover.entries, u.fieldCover, qm, heritage, { "${it.smart} pts" }) { onChange(u.copy(fieldCover = it)) }
                    Text(
                        "Better field kit makes Aegis Field Doctrine training land harder: +%d%% now (up to +10%%).".format(((UniformRules.fieldKitMultiplier(u) - 1) * 100).toInt()),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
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
    val score = UniformRules.regaliaScore(game)
    val morale = UniformRules.moraleEffect(game)
    val counts = UniformRules.groupCounts(game)
    var open by rememberSaveable { mutableStateOf(false) }
    StoneCard(title = "Regalia Score", trailing = { Pill("$score / 100", extra.brass) }, collapsed = !open, onToggle = { open = !open }) {
        val smart = UniformRules.paradeSmartness(u, counts)
        StatBar("Smartness", smart / 70.0 * 100, suffix = "${smart.roundToInt()}/70")
        Text("Each group's dress, weighted by how many cadets wear it: " +
            RankGroup.entries.joinToString(" · ") { "${it.short} ${UniformRules.smartness(u.dress(it)).roundToInt()} (${counts[it] ?: 0})" } + ".",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        val h = UniformRules.hierarchyParts(u)
        StatBar("Chain of cmd", h.total / 30.0 * 100, suffix = "${h.total.roundToInt()}/30")
        @Composable fun part(t: String, v: Double, hint: String) = Text("${if (v >= 10.0) "✓" else "·"} $t ${v.roundToInt()}/10${if (v < 10.0) " — $hint" else ""}",
            style = MaterialTheme.typography.bodySmall, color = if (v >= 10.0) extra.positive else MaterialTheme.colorScheme.onSurfaceVariant)
        part("No group dressed finer than the one above", h.stepsUp, "a group out-dresses the one above it")
        part("Officers clearly marked", h.officersMarked, "give Officers and Corps Staff more regalia (4 distinction for full marks)")
        part("Officers stand apart from NCOs", h.officersApart, "dress the officer groups finer than the NCOs")
        val her = UniformRules.heritage(game)
        if (her > 0) Text("Heritage: ${"%.1f".format(her)} founders' pieces per cadet. Honor +${"%.1f".format(UniformRules.heritageHonor(game))}, inspections +${"%.1f".format(UniformRules.heritageShowing(game))}.",
            style = MaterialTheme.typography.bodySmall, color = extra.brass, modifier = Modifier.padding(top = 4.dp))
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
private fun <T : UniformOption> OptionGroup(label: String, options: List<T>, selected: T, qmTier: Int, heritageTier: Int, points: (T) -> String? = { null }, onPick: (T) -> Unit) {
    SectionLabel(label)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { o ->
            val need = UniformRules.qmTierFor(o)
            val needHeritage = UniformRules.heritageTierFor(o)
            val locked = need > qmTier || needHeritage > heritageTier
            FilterChip(
                selected = o == selected,
                onClick = { onPick(o) },
                enabled = !locked,
                leadingIcon = if (locked) ({ androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Filled.Lock, contentDescription = "Locked", modifier = Modifier.padding(0.dp)) }) else null,
                label = {
                    val parts = listOfNotNull(o.title,
                        if (needHeritage > heritageTier) "Heritage Hall Tier $needHeritage" else if (need > qmTier) "QM Tier $need" else if (o.cost > 0) "${o.cost}/wk" else null,
                        points(o))
                    Text(parts.joinToString(" · "))
                }
            )
        }
    }
}
