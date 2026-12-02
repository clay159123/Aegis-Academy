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
import androidx.compose.foundation.layout.safeDrawingPadding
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
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.AssistChip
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
import com.example.domain.model.Company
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

/** Quick filters for the roster. */
private enum class Quick(val title: String) { LEADERSHIP("Leadership"), CORPS_STAFF("Corps Staff"), AT_RISK("At risk"), PROBATION("Probation"), UNDECLARED("Undeclared") }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CorpsScreen(
    game: GameState,
    contentPadding: PaddingValues,
    onMentor: (String, Attribute) -> Unit,
    onAppoint: (Billet, String) -> Unit,
    onVacate: (Billet) -> Unit,
    onApprove: (String) -> Unit = {},
    onDeny: (String) -> Unit = {},
    onAssign: (String, com.example.domain.model.Specialty) -> Unit = { _, _ -> },
    onSeparate: (String) -> Unit = {},
    onCounsel: (String, com.example.domain.model.Specialty) -> Unit = { _, _ -> },
    onTalkWavering: (String) -> Unit = {},
    onLighten: (String) -> Unit = {},
    onGrantDenied: (String) -> Unit = {},
    onSettleBilletReview: (Int, com.example.domain.model.BilletVerdict) -> Unit = { _, _ -> }
) {
    var filter by rememberSaveable { mutableStateOf<ClassYear?>(null) }
    var chainCollapsed by rememberSaveable { mutableStateOf(true) }
    var companiesCollapsed by rememberSaveable { mutableStateOf(true) }
    var companyFilter by rememberSaveable { mutableStateOf<com.example.domain.model.Company?>(null) }
    var specialtyFilter by rememberSaveable { mutableStateOf<com.example.domain.model.Specialty?>(null) }
    var quick by rememberSaveable { mutableStateOf<Quick?>(null) }
    var photo by rememberSaveable { mutableStateOf<com.example.domain.model.Company?>(null) }
    var sort by rememberSaveable { mutableStateOf(SortBy.OVERALL) }
    var dossierId by rememberSaveable { mutableStateOf<String?>(null) }
    var billetPicker by rememberSaveable { mutableStateOf<Billet?>(null) }
    val extra = LocalAcademyColors.current
    val billetOf = game.academy.billets.entries.associate { it.value to it.key }
    val staff = com.example.domain.ChainOfCommand.staffIds(game.academy)

    val shown = game.cadets
        .filter { filter == null || it.classYear == filter }
        .filter { companyFilter == null || (it.company == companyFilter && it.id !in staff) }
        .filter { specialtyFilter == null || it.specialty == specialtyFilter }
        .filter { c ->
            when (quick) {
                null -> true
                Quick.LEADERSHIP -> c.id in billetOf
                Quick.CORPS_STAFF -> c.id in staff
                Quick.AT_RISK -> c.wavering != null
                Quick.PROBATION -> c.onProbation
                Quick.UNDECLARED -> c.specialty == null
            }
        }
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
                Pill("Office hours ${game.academy.officeHours} left", extra.brass)
            }
        }
        if (game.academy.billetReviews.isNotEmpty()) item { LeadershipDesk(game, onSettleBilletReview) }
        if (com.example.domain.AttritionRules.wavering(game).isNotEmpty()) item { WaveringDesk(game, onTalkWavering, onLighten, onGrantDenied) }
        if (com.example.domain.SpecialtyRules.pending(game).isNotEmpty() || com.example.domain.SpecialtyRules.overdue(game).isNotEmpty()) item {
            SpecialtyDesk(game, onApprove, onDeny, onAssign, onSeparate, onCounsel)
        }
        item {
            StoneCard(title = "Chain of Command", trailing = { Pill("${game.academy.billets.size} of ${Billet.entries.size}", extra.brass) },
                collapsed = chainCollapsed, onToggle = { chainCollapsed = !chainCollapsed }) {
                val sections = listOf("Corps Staff" to Billet.entries.filter { it.company == null }) +
                    com.example.domain.model.Company.entries.map { co -> "${co.title} Company" to Billet.entries.filter { it.company == co } }
                sections.forEach { (title, billets) ->
                    SectionLabel(title)
                    billets.forEach { b ->
                        val holder = game.cadet(game.academy.billets[b])
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { billetPicker = b }.padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (holder != null) CadetPortrait(holder, CadetLook.of(game, holder), 36.dp)
                            else Spacer(Modifier.width(36.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(if (b.squad != null) "${com.example.domain.model.Billet.squadName(b.squad)} Squad Leader" else b.role.title, style = MaterialTheme.typography.labelSmall, color = extra.brass)
                                Text(holder?.let { "${it.fullName} · ${it.classYear.title}" } ?: if (b.squad != null && game.academy.semester == com.example.domain.model.Semester.FALL) "Chosen at mid-year" else "Vacant · tap to appoint", style = MaterialTheme.typography.bodySmall,
                                    color = if (holder == null) extra.warning else MaterialTheme.colorScheme.onSurface)
                            }
                            if (holder != null) Text("fit ${com.example.domain.ChainOfCommand.fit(b.role, holder).roundToInt()}", style = MonoStyle)
                        }
                    }
                }
            }
        }
        item {
            StoneCard(title = "Companies", trailing = { Pill("Year ${game.academy.year} standings", extra.brass) },
                collapsed = companiesCollapsed, onToggle = { companiesCollapsed = !companiesCollapsed }) {
                val pts = game.academy.companyPoints
                Company.entries.sortedByDescending { pts[it] ?: 0 }.forEachIndexed { rank, co ->
                    val wins = game.academy.streamers[co] ?: emptyList()
                    Row(Modifier.fillMaxWidth().clickable { photo = co }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        com.example.ui.components.Guidon(co, wins.size, 52.dp)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${co.title} Company · ${co.nickname}", style = MaterialTheme.typography.titleSmall)
                            Text("\u201C${co.motto}\u201D", style = MaterialTheme.typography.bodySmall, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
                            Text("Known for ${co.trait.title} (+${(Company.TRAIT_BONUS * 100).roundToInt()}%) · ${com.example.domain.ChainOfCommand.members(game, co).size} cadets" +
                                if (wins.isNotEmpty()) " · Honor Company ${wins.joinToString { "Y$it" }}" else "",
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${pts[co] ?: 0}", style = MaterialTheme.typography.headlineSmall, color = if (rank == 0 && (pts[co] ?: 0) > 0) extra.brass else MaterialTheme.colorScheme.onSurface)
                            Text("pts", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (staff.isNotEmpty()) Text("Corps Staff: ${staff.mapNotNull { game.cadet(it)?.lastName }.joinToString(", ")}. They serve apart from the companies and rejoin one when they leave the staff.",
                    style = MaterialTheme.typography.bodySmall, color = extra.brass, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
                Text("Intramural points come from each term's inspection, Field Day, exams and conduct. The year's leader is Honor Company. Tap a company for its photo.",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            // One compact row of drop-down filters instead of a wall of chips
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterMenu("Class", filter, ClassYear.entries, { "${it.title} (${game.cadets.count { c -> c.classYear == it }})" }) { filter = it }
                FilterMenu("Company", companyFilter, com.example.domain.model.Company.entries, { "${it.title} · ${it.nickname}" }) { companyFilter = it }
                FilterMenu("Specialty", specialtyFilter, com.example.domain.model.Specialty.entries, { it.title }) { specialtyFilter = it }
                FilterMenu("Show", quick, Quick.entries, { it.title }) { quick = it }
                FilterMenu("Sort", sort, SortBy.entries, { it.title }, allowNone = false) { if (it != null) sort = it }
                if (filter != null || companyFilter != null || specialtyFilter != null || quick != null)
                    AssistChip(onClick = { filter = null; companyFilter = null; specialtyFilter = null; quick = null }, label = { Text("Clear") })
            }
        }
        item {
            Text("${shown.size} of ${game.cadets.size} cadets", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        companyFilter?.let { co ->
            item(key = "photo_$co") { com.example.ui.components.CompanyPhoto(game, co, Modifier.fillMaxWidth().clickable { photo = co }) }
        }
        items(shown, key = { it.id }) { c -> CadetRow(game, c, billetOf[c.id]) { dossierId = c.id } }
    }

    photo?.let { co ->
        androidx.compose.ui.window.Dialog(onDismissRequest = { photo = null }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) { com.example.ui.components.KeepBarsHidden()
            androidx.compose.material3.Surface(Modifier.fillMaxWidth().safeDrawingPadding().padding(8.dp), shape = MaterialTheme.shapes.medium) {
                Column(Modifier.padding(8.dp)) {
                    com.example.ui.components.CompanyPhoto(game, co, Modifier.fillMaxWidth())
                    TextButton(onClick = { photo = null }, modifier = Modifier.align(Alignment.End)) { Text("Close") }
                }
            }
        }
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
                Text("${UniformRules.rankOf(game, c).title} · ${c.classYear.title} · ${com.example.domain.ChainOfCommand.unitLabel(game, c)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 2.dp)) {
                    if (c.wavering != null) Pill("Wavering", extra.negative)
                    c.specialty?.let { Pill(it.short, specialtyInk(it)) }
                    if (c.declared != null || c.specialtyOverdue) Pill(if (c.specialtyOverdue) "No specialty" else "Declared", extra.warning)
                    billet?.let { Pill(it.role.short, extra.brass) }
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
    val canMentor = game.academy.officeHours > 0 && !mentoredNow
    var mode by remember { mutableStateOf(UniformMode.PARADE) }
    var full by remember { mutableStateOf(false) }
    val look = CadetLook.of(game, c, mode)
    if (full) {
        // Full-size view: tap anywhere to close
        androidx.compose.ui.window.Dialog(onDismissRequest = { full = false }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
            com.example.ui.components.KeepBarsHidden()
            androidx.compose.material3.Surface(Modifier.fillMaxWidth().clickable { full = false }, color = MaterialTheme.colorScheme.background) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CadetFigure(c, look, 520.dp)
                    Text("${look.rank.title} ${c.fullName}", style = MaterialTheme.typography.titleMedium)
                    Text("Tap to close", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        title = null,
        text = { com.example.ui.components.KeepBarsHidden(); 
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CadetFigure(c, look, 150.dp, Modifier.clickable { full = true })
                        Text("Tap to enlarge", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { mode = if (mode == UniformMode.PARADE) UniformMode.FIELD else UniformMode.PARADE }) {
                            Text(if (mode == UniformMode.PARADE) "Show field" else "Show parade", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(look.rank.title, style = MaterialTheme.typography.labelMedium, color = extra.brass)
                        Text(c.fullName, style = MaterialTheme.typography.headlineSmall)
                        Text("${c.classYear.formal} (${c.classYear.title})", style = MaterialTheme.typography.bodyMedium)
                        Text("${if (c.id in com.example.domain.ChainOfCommand.staffIds(game.academy)) "Corps Staff" else "${c.company.title} Company"} · ${c.hometown}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                Text(
                    when {
                        c.specialty != null -> "Specialty: ${c.specialty.title}"
                        c.declared != null -> "Declared ${c.declared.title}, awaiting your approval"
                        c.specialtyOverdue -> "Undeclared past the deadline (on your desk)"
                        else -> "Undeclared · leans ${c.bestSpecialty.title}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (c.specialtyOverdue) extra.warning else MaterialTheme.colorScheme.onSurface
                )
                c.wavering?.let { w -> Text("Thinking of leaving: ${w.detail} (week ${c.waverWeeks + 1})", style = MaterialTheme.typography.bodyMedium, color = extra.negative) }
                if (c.specialty != null && c.specialty != c.bestSpecialty) Text("Best fit on current form: ${c.bestSpecialty.title}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        game.academy.officeHours == 0 -> "No office hours left this week."
                        else -> "One office hour: a boost to one attribute and +${AcademyActions.MENTOR_MORALE.roundToInt()} morale."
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
    val current = game.academy.billets[billet]
    val billetOf = game.academy.billets.entries.associate { it.value to it.key }
    // Cadets holding another billet aren't offered; vacate that billet first to move him
    val candidates = AcademyActions.eligibleFor(game, billet).filter { billetOf[it.id] == null || billetOf[it.id] == billet }
    val best = com.example.domain.ChainOfCommand.bestPick(billet, candidates)?.id
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(billet.title) },
        text = { com.example.ui.components.KeepBarsHidden(); 
            Column {
                Text(roleBlurb(billet.role), style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(candidates, key = { it.id }) { c ->
                        CandidateRow(game, billet, c, billetOf[c.id]?.takeIf { it != billet }, isRecommended = c.id == best, selected = c.id == current) { onPick(c.id) }
                    }
                }
                if (candidates.isEmpty()) Text("No eligible cadet.", style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        dismissButton = if (current != null) ({ TextButton(onClick = onVacate) { Text("Vacate billet") } }) else null
    )
}

/** Text color for a specialty pill: its branch color, lightened when too dark to read. */
@Composable
fun specialtyInk(sp: com.example.domain.model.Specialty): androidx.compose.ui.graphics.Color {
    val c = androidx.compose.ui.graphics.Color(sp.color)
    return if (sp == com.example.domain.model.Specialty.RECON) androidx.compose.ui.graphics.Color(sp.cordAccent) else c
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpecialtyDesk(
    game: GameState,
    onApprove: (String) -> Unit,
    onDeny: (String) -> Unit,
    onAssign: (String, com.example.domain.model.Specialty) -> Unit,
    onSeparate: (String) -> Unit,
    onCounsel: (String, com.example.domain.model.Specialty) -> Unit
) {
    var talking by remember { mutableStateOf<Cadet?>(null) }
    val extra = LocalAcademyColors.current
    val pending = com.example.domain.SpecialtyRules.pending(game)
    val overdue = com.example.domain.SpecialtyRules.overdue(game)
    var choosing by remember { mutableStateOf<Cadet?>(null) }
    var separating by remember { mutableStateOf<Cadet?>(null) }
    StoneCard(title = "Specialties", trailing = { Pill("${pending.size + overdue.size} waiting", extra.warning) }) {
        var showAll by remember { mutableStateOf(false) }
        if (pending.isNotEmpty()) {
            SectionLabel("Declarations to approve")
            val goodFits = pending.filter { it.declared == it.bestSpecialty }
            if (goodFits.size > 1) androidx.compose.material3.FilledTonalButton(onClick = { goodFits.forEach { onApprove(it.id) } }) {
                Text("Approve all ${goodFits.size} good fits")
            }
        }
        (if (showAll) pending else pending.take(4)).forEach { c ->
            val sp = c.declared!!
            val fit = c.bestSpecialty == sp
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                CadetPortrait(c, CadetLook.of(game, c), 44.dp, framed = false)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(c.fullName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("${c.classYear.title} · requests ${sp.title}", style = MaterialTheme.typography.bodySmall)
                    Text(if (fit) "A good fit for his strengths" else "Best fit is ${c.bestSpecialty.title}",
                        style = MaterialTheme.typography.labelSmall, color = if (fit) extra.positive else extra.warning)
                }
            }
            val talkedThisWeek = c.counseledTurn == game.academy.turn
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.FilledTonalButton(onClick = { onApprove(c.id) }) { Text("Approve") }
                OutlinedButton(onClick = { onDeny(c.id) }) { Text("Deny") }
                TextButton(onClick = { talking = c }, enabled = !talkedThisWeek && game.academy.officeHours > 0) {
                    Text(if (talkedThisWeek) "Talked this week" else "Talk with him")
                }
            }
        }
        if (pending.size > 4) TextButton(onClick = { showAll = !showAll }) { Text(if (showAll) "Show fewer" else "Show all ${pending.size} requests") }
        if (overdue.isNotEmpty()) SectionLabel("Past the deadline")
        overdue.forEach { c ->
            val rec = c.bestSpecialty
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                CadetPortrait(c, CadetLook.of(game, c), 44.dp, framed = false)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(c.fullName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("${c.classYear.title} · no specialty after Yearling year", style = MaterialTheme.typography.bodySmall, color = extra.warning)
                    Text("Recommended: ${rec.title}", style = MaterialTheme.typography.labelSmall, color = extra.brass)
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.FilledTonalButton(onClick = { onAssign(c.id, rec) }) { Text("Assign ${rec.short}") }
                OutlinedButton(onClick = { choosing = c }) { Text("Choose…") }
                TextButton(onClick = { separating = c }) { Text("Separate", color = extra.negative) }
            }
        }
    }
    talking?.let { c ->
        val asked = c.declared
        AlertDialog(
            onDismissRequest = { talking = null },
            title = { Text("Talk with ${c.formalName}") },
            text = { com.example.ui.components.KeepBarsHidden(); 
                Column {
                    Text("He requests ${asked?.title}. Steer him toward another specialty? This takes an hour of your office hours (${game.academy.officeHours} left).",
                        style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    com.example.domain.model.Specialty.entries.filter { it != asked }.sortedByDescending { it.fit(c) }.forEach { sp ->
                        val chance = (com.example.domain.SpecialtyRules.persuadeChance(c, sp) * 100).roundToInt()
                        TextButton(onClick = { onCounsel(c.id, sp); talking = null }, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.weight(1f)) {
                                Text(sp.title, style = MaterialTheme.typography.bodyMedium)
                                Text(if (sp == c.bestSpecialty) "His best fit" else "Fit ${sp.fit(c).roundToInt()} vs ${asked?.fit(c)?.roundToInt()} for his choice",
                                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("$chance%", style = MonoStyle, color = if (chance >= 50) extra.positive else extra.warning)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { talking = null }) { Text("Not now") } }
        )
    }
    choosing?.let { c ->
        AlertDialog(
            onDismissRequest = { choosing = null },
            title = { Text("Assign ${c.formalName}") },
            text = { com.example.ui.components.KeepBarsHidden(); 
                Column {
                    com.example.domain.model.Specialty.entries.sortedByDescending { it.fit(c) }.forEach { sp ->
                        TextButton(onClick = { onAssign(c.id, sp); choosing = null }, modifier = Modifier.fillMaxWidth()) {
                            Text(sp.title, modifier = Modifier.weight(1f))
                            Text("fit ${sp.fit(c).roundToInt()}", style = MonoStyle)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { choosing = null }) { Text("Cancel") } }
        )
    }
    separating?.let { c ->
        AlertDialog(
            onDismissRequest = { separating = null },
            title = { Text("Separate ${c.formalName}?") },
            text = { com.example.ui.components.KeepBarsHidden();  Text("He leaves the academy. Prestige −${com.example.domain.SpecialtyRules.SEPARATE_PRESTIGE}.") },
            confirmButton = { TextButton(onClick = { onSeparate(c.id); separating = null }) { Text("Separate") } },
            dismissButton = { TextButton(onClick = { separating = null }) { Text("Keep him") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LeadershipDesk(game: GameState, onSettle: (Int, com.example.domain.model.BilletVerdict) -> Unit) {
    val extra = LocalAcademyColors.current
    val list = game.academy.billetReviews
    StoneCard(title = "Leadership Reviews", trailing = { Pill("${list.size}", extra.warning) }) {
        Text("Cadets in leadership positions who have slipped. The Commandant's staff gives its advice; the call is yours. " +
            "A warning costs him morale but sharpens his discipline. Relieving him opens the billet.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        list.forEachIndexed { i, r ->
            val c = game.cadet(r.cadetId) ?: return@forEachIndexed
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CadetPortrait(c, CadetLook.of(game, c), 44.dp, framed = false)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(c.fullName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("${r.billet.title} · ${r.cause.title}: ${r.reason}", style = MaterialTheme.typography.bodySmall, color = extra.warning)
                    Text("Staff advice: ${r.advice.title.lowercase()}.", style = MaterialTheme.typography.labelSmall, color = extra.brass)
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                com.example.domain.model.BilletVerdict.entries.forEach { v ->
                    if (v == r.advice) androidx.compose.material3.FilledTonalButton(onClick = { onSettle(i, v) }) { Text(v.title) }
                    else OutlinedButton(onClick = { onSettle(i, v) }) { Text(v.title) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WaveringDesk(game: GameState, onTalk: (String) -> Unit, onLighten: (String) -> Unit, onGrant: (String) -> Unit) {
    val extra = LocalAcademyColors.current
    val list = com.example.domain.AttritionRules.wavering(game)
    val toSee = list.count { it.counseledTurn != game.academy.turn }
    StoneCard(title = "Wavering Cadets", trailing = { Pill(if (toSee > 0) "$toSee to see" else "Seen this week", if (toSee > 0) extra.negative else extra.brass) }) {
        Text("These cadets are thinking of leaving. Each week one may resign, or steady on his own. Step in while you can.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        list.forEach { c ->
            val w = c.wavering!!
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CadetPortrait(c, CadetLook.of(game, c), 44.dp, framed = false)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(c.fullName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("${c.classYear.title} · ${w.title}: ${w.detail}", style = MaterialTheme.typography.bodySmall, color = extra.negative)
                    Text("Week ${c.waverWeeks + 1} of ${com.example.domain.AttritionRules.MAX_WAVER_WEEKS} · morale ${c.morale.roundToInt()}",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            val talked = c.counseledTurn == game.academy.turn
            val chance = (com.example.domain.AttritionRules.talkChance(c) * 100).roundToInt()
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.FilledTonalButton(onClick = { onTalk(c.id) }, enabled = !talked && game.academy.officeHours > 0) {
                    Text(if (talked) "Talked this week" else "Talk with him · $chance%")
                }
                when (w) {
                    com.example.domain.model.WaverReason.SPECIALTY -> c.deniedSpecialty?.let { sp ->
                        OutlinedButton(onClick = { onGrant(c.id) }) { Text("Grant ${sp.title}") }
                    }
                    com.example.domain.model.WaverReason.PERSONAL -> OutlinedButton(onClick = { onLighten(c.id) }) { Text("Compassionate leave") }
                    else -> OutlinedButton(onClick = { onLighten(c.id) }) { Text("Excused week") }
                }
            }
            if (w != com.example.domain.model.WaverReason.SPECIALTY) Text(
                "Leave or an excused week keeps him, but he misses training (all attributes −${com.example.domain.AttritionRules.LIGHTEN_TRAINING_COST}).",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}


/** A filter chip that opens a short menu. Shows the choice when one is set. */
@Composable
private fun <T> FilterMenu(label: String, value: T?, options: List<T>, title: (T) -> String, allowNone: Boolean = true, onPick: (T?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = value != null && allowNone,
            onClick = { open = true },
            label = { Text(if (value == null) label else if (allowNone) title(value).substringBefore(" (").substringBefore(" ·") else "$label: ${title(value)}") },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) }
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            if (allowNone) DropdownMenuItem(text = { Text("All") }, onClick = { onPick(null); open = false })
            options.forEach { o ->
                DropdownMenuItem(text = { Text(title(o), fontWeight = if (o == value) FontWeight.Bold else FontWeight.Normal) }, onClick = { onPick(o); open = false })
            }
        }
    }
}
