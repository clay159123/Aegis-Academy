package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.AcademySimulationEngine
import com.example.domain.Dilemmas
import com.example.domain.model.AcademyState
import com.example.domain.model.Billet
import com.example.domain.model.GameState
import com.example.domain.model.Semester
import com.example.domain.model.WeeklyReport
import com.example.ui.components.AcademyCrest
import com.example.ui.components.Kpi
import com.example.ui.components.Pill
import com.example.ui.components.SectionLabel
import com.example.ui.components.StoneCard
import com.example.ui.components.ToneDot
import com.example.ui.components.money
import com.example.ui.components.signed
import com.example.ui.components.toneColor
import com.example.ui.theme.LocalAcademyColors
import com.example.ui.theme.MonoStyle
import kotlin.math.roundToInt

@Composable
fun CommandScreen(
    game: GameState,
    reports: List<WeeklyReport>,
    contentPadding: PaddingValues,
    onAdvance: () -> Unit,
    onResolveDilemma: (Int) -> Unit,
    onOpenReport: (WeeklyReport) -> Unit,
    onOpenCorps: () -> Unit,
    onOpenAwards: () -> Unit,
    onNewCareer: () -> Unit,
    testing: Boolean = false,
    onTesting: (Boolean) -> Unit = {},
    onGrantTreasury: () -> Unit = {},
    onGrantPrestige: () -> Unit = {},
    onGrantHonor: () -> Unit = {},
    onAnswerInbox: (Int, Int) -> Unit = { _, _ -> },
    onBookEvent: (com.example.domain.model.EventType, Int) -> Unit = { _, _ -> },
    onCancelEvent: (Int) -> Unit = {}
) {
    val a = game.academy
    val extra = LocalAcademyColors.current
    val pending = Dilemmas.decode(a.pendingDilemmaId, game)
    val boardOpen = com.example.domain.AwardRules.boardInSession(a)
    var ceremony by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<com.example.domain.model.Ceremony?>(null) }
    ceremony?.let { c -> com.example.ui.components.CeremonyDialog(game, c) { ceremony = null } }
    Column(Modifier.fillMaxSize().padding(contentPadding)) {
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Header(a, onNewCareer, testing, onTesting) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Kpi("Treasury", money(a.treasury), Modifier.weight(1f), tint = if (a.treasury < 0) extra.negative else MaterialTheme.colorScheme.onSurface, onClick = if (testing) onGrantTreasury else null)
                        Kpi("Prestige", "${a.prestige} · ${prestigeTier(a.prestige)}", Modifier.weight(1f), tint = extra.brass, onClick = if (testing) onGrantPrestige else null)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val m = game.corpsMorale
                        Kpi("Corps Morale", "${m.roundToInt()}", Modifier.weight(1f), tint = band(m))
                        Kpi("Honor", "${a.honor.roundToInt()}", Modifier.weight(1f), tint = band(a.honor), onClick = if (testing) onGrantHonor else null)
                        Kpi("Corps", "${game.cadets.size}", Modifier.weight(1f))
                    }
                }
            }
            item { Timeline(a) }
            if (pending != null) item {
                StoneCard(title = "On Your Desk") {
                    Text(pending.dilemma.title, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(6.dp))
                    Text(pending.dilemma.body(game, pending.cadet), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(10.dp))
                    pending.dilemma.choices.forEachIndexed { i, ch ->
                        val affordable = ch.cost <= a.treasury
                        OutlinedButton(
                            onClick = { onResolveDilemma(i) },
                            enabled = affordable,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).heightIn(min = 48.dp)
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                Text(ch.label, style = MaterialTheme.typography.labelLarge)
                                Text(ch.preview, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            // Cadets you've already talked with this week drop off; the card goes once you've seen them all
            val waverers = com.example.domain.AttritionRules.wavering(game).count { it.counseledTurn != a.turn }
            if (waverers > 0) item {
                StoneCard(title = "Cadets at Risk") {
                    Text("$waverers ${if (waverers == 1) "cadet is" else "cadets are"} thinking of leaving the academy.", style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = onOpenCorps) { Text("Step in") }
                }
            }
            val specialtyWaiting = com.example.domain.SpecialtyRules.pending(game).size + com.example.domain.SpecialtyRules.overdue(game).size
            if (specialtyWaiting > 0) item {
                StoneCard(title = "Specialties") {
                    Text("$specialtyWaiting ${if (specialtyWaiting == 1) "cadet awaits" else "cadets await"} your decision on a specialty.", style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = onOpenCorps) { Text("Open the Corps tab") }
                }
            }
            if (a.billetReviews.isNotEmpty()) item {
                StoneCard(title = "Leadership Reviews", trailing = { Pill("${a.billetReviews.size}", LocalAcademyColors.current.warning) }) {
                    val relieve = a.billetReviews.count { it.advice == com.example.domain.model.BilletVerdict.RELIEVE }
                    Text("${a.billetReviews.size} ${if (a.billetReviews.size == 1) "cadet in a leadership position has" else "cadets in leadership positions have"} slipped" +
                        (if (relieve > 0) ". The staff advises relieving $relieve." else "."), style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = onOpenCorps) { Text("Review them") }
                }
            }
            if (a.reviews.isNotEmpty()) item {
                StoneCard(title = "Conduct Reviews") {
                    Text("${a.reviews.size} award ${if (a.reviews.size == 1) "holder's conduct is" else "holders' conduct is"} under review. Decide whether to revoke.",
                        style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = onOpenAwards) { Text("Open reviews") }
                }
            }
            if (boardOpen) item {
                StoneCard(title = "The Annual Awards Board") {
                    Text("The year's end has come. Before Commissioning, choose who receives the Cadet of the Year Medal, the Superintendent's Laurel and the Commandant's Commendation.",
                        style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = onOpenAwards, modifier = Modifier.padding(top = 8.dp)) { Text("Convene the Awards Board") }
                }
            }
            val vacant = Billet.entries.filter { it !in a.billets && (it.squad == null || a.semester == com.example.domain.model.Semester.SPRING) }
            if (vacant.isNotEmpty()) item {
                StoneCard(title = "Vacant Billets") {
                    Text(
                        "${vacant.size} ${if (vacant.size == 1) "billet is" else "billets are"} unfilled, including the ${vacant.first().title}. Units without leaders lose morale every week.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    TextButton(onClick = onOpenCorps) { Text("Appoint leaders") }
                }
            }
            // Things that need doing come first; the inbox and calendar follow
            item { InboxCard(game, onAnswerInbox) }
            item { CalendarCard(game, onBookEvent, onCancelEvent) }
            item { LedgerCard(game) }
            item {
                StoneCard(title = "Briefings") {
                    // Ceremonies, most recent first, to look back on
                    if (a.ceremonies.isNotEmpty()) {
                        SectionLabel("Ceremonies")
                        a.ceremonies.reversed().forEach { c ->
                            TextButton(onClick = { ceremony = c }, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.fillMaxWidth()) {
                                    Text(c.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${c.kind.place} · ${c.sitters.size} honored", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        SectionLabel("Weekly")
                    }
                    if (reports.isEmpty()) Text("No briefings yet. Advance the week to receive your first report.", style = MaterialTheme.typography.bodyMedium)
                    reports.take(6).forEach { r ->
                        TextButton(onClick = { onOpenReport(r) }, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.fillMaxWidth()) {
                                Text(r.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    "Treasury ${signed(r.treasuryDelta)} · Prestige ${signed(r.prestigeDelta)} · Honor ${signed(r.honorDelta.roundToInt())}",
                                    style = MonoStyle, color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            if (game.alumni.isNotEmpty()) item {
                StoneCard(title = "Commissioning Ledger", trailing = { Pill("${a.commissionedTotal} officers", extra.brass) }) {
                    game.alumni.groupBy { it.gradYear }.toSortedMap(compareByDescending { it }).entries.take(3).forEach { (yr, list) ->
                        SectionLabel("Class of Year $yr")
                        list.sortedBy { it.classRank }.take(5).forEach { al ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                Text("#${al.classRank}", style = MonoStyle, modifier = Modifier.width(36.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(al.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(al.specialty.title + if (al.honors.isNotBlank()) " · ${al.honors}" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("${al.overall}", style = MonoStyle)
                            }
                        }
                    }
                }
            }
        }
        // Advance Week command bar
        Box(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 16.dp, vertical = 10.dp)) {
            Button(
                onClick = if (boardOpen && pending == null) onOpenAwards else onAdvance,
                enabled = pending == null,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    when {
                        a.sortingPending -> "Sort the new plebes"
                        a.appointmentsPending -> "Make the year's appointments"
                        a.squadLeadersPending -> "Choose the squad leaders"
                        pending != null -> "Settle the decision on your desk"
                        boardOpen -> "Convene the Awards Board"
                        else -> advanceLabel(a)
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

private fun advanceLabel(a: AcademyState): String = when {
    a.week == AcademyState.MIDTERM_WEEK -> "Advance · Midterm Inspection"
    a.week == AcademyState.WEEKS_PER_SEMESTER && a.semester == Semester.SPRING -> "Advance · Finals & Commissioning"
    a.week == AcademyState.WEEKS_PER_SEMESTER -> "Advance · Final Examinations"
    else -> "Advance Week"
}

fun prestigeTier(p: Int) = when {
    p >= 800 -> "Illustrious"
    p >= 600 -> "Renowned"
    p >= 400 -> "Respected"
    p >= 200 -> "Established"
    else -> "Fledgling"
}

@Composable
private fun band(v: Double) = LocalAcademyColors.current.let { x ->
    when {
        v >= 65 -> x.positive
        v >= 45 -> MaterialTheme.colorScheme.onSurface
        v >= 30 -> x.warning
        else -> x.negative
    }
}

@Composable
private fun Header(a: AcademyState, onNewCareer: () -> Unit, testing: Boolean, onTesting: (Boolean) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        AcademyCrest(56.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("AEGIS ACADEMY", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(a.dateLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Box {
            IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "Academy menu") }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text(if (testing) "Testing mode: On" else "Testing mode: Off") }, onClick = { menu = false; onTesting(!testing) })
                DropdownMenuItem(text = { Text("Start a new career") }, onClick = { menu = false; confirm = true })
            }
        }
    }
    if (confirm) androidx.compose.material3.AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Start a new career?") },
        text = { com.example.ui.components.KeepBarsHidden();  Text("This erases the current academy, its corps and its Commissioning Ledger. It can't be undone.") },
        confirmButton = { TextButton(onClick = { confirm = false; onNewCareer() }) { Text("Erase and restart") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Keep my academy") } }
    )
}

@Composable
private fun Timeline(a: AcademyState) {
    val extra = LocalAcademyColors.current
    StoneCard(title = "${a.semester.label} Semester · Year ${a.year}") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (w in 1..AcademyState.WEEKS_PER_SEMESTER) {
                val milestone = w == AcademyState.MIDTERM_WEEK || w == AcademyState.WEEKS_PER_SEMESTER
                val color = when {
                    w < a.week -> MaterialTheme.colorScheme.primary
                    w == a.week -> extra.brass
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(if (milestone) 16.dp else 12.dp).clip(CircleShape).background(color))
                    Text("$w", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        val next = when {
            a.week < AcademyState.MIDTERM_WEEK -> "Midterm Inspection in ${AcademyState.MIDTERM_WEEK - a.week + 1} weeks"
            a.week == AcademyState.MIDTERM_WEEK -> "Midterm Inspection this week"
            a.week < AcademyState.WEEKS_PER_SEMESTER -> "Final Examinations in ${AcademyState.WEEKS_PER_SEMESTER - a.week + 1} weeks"
            a.semester == Semester.SPRING -> "Finals and Commissioning this week"
            else -> "Final Examinations this week"
        }
        Text(next, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun LedgerCard(game: GameState) {
    val l = AcademySimulationEngine.ledger(game)
    val extra = LocalAcademyColors.current
    StoneCard(title = "Weekly Ledger") {
        @Composable
        fun row(label: String, v: Int) = Row(Modifier.fillMaxWidth().padding(vertical = 1.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(signed(v), style = MonoStyle, color = if (v >= 0) extra.positive else MaterialTheme.colorScheme.onSurface)
        }
        row("Aegis Command appropriation", l.appropriation)
        row("Faculty payroll", -l.payroll)
        row("Cadet upkeep (${game.cadets.size})", -l.upkeep)
        row("Curriculum (${game.curriculum.averageTotal(game.cadets).roundToInt()} h, ${game.curriculum.rigor.title})", -l.curriculum)
        row("Uniforms & regalia", -l.uniforms)
        if (l.campus > 0) row("Campus upkeep", -l.campus)
        Box(Modifier.padding(vertical = 4.dp).fillMaxWidth().height(1.dp).background(extra.stoneLine))
        Row(Modifier.fillMaxWidth()) {
            Text("Net per week", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text(signed(l.net), style = MonoStyle.copy(fontWeight = FontWeight.Bold), color = if (l.net >= 0) extra.positive else extra.negative)
        }
    }
}

/** Full briefing, shown after a week resolves or from the briefing list. */
@Composable
fun BriefingDialog(report: WeeklyReport, onDismiss: () -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AcademyCrest(32.dp)
                Spacer(Modifier.width(10.dp))
                Text(report.title, style = MaterialTheme.typography.titleLarge)
            }
        },
        text = { com.example.ui.components.KeepBarsHidden(); 
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Kpi("Treasury", signed(report.treasuryDelta), Modifier.weight(1f))
                        Kpi("Prestige", signed(report.prestigeDelta), Modifier.weight(1f))
                        Kpi("Honor", signed(report.honorDelta.roundToInt()), Modifier.weight(1f))
                    }
                }
                items(report.lines.size) { i ->
                    val line = report.lines[i]
                    Row {
                        ToneDot(line.tone)
                        Spacer(Modifier.width(8.dp))
                        Text(line.text, style = MaterialTheme.typography.bodyMedium, color = if (line.tone == com.example.domain.model.ReportTone.NEUTRAL) MaterialTheme.colorScheme.onSurface else toneColor(line.tone))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Dismissed") } }
    )
}


/** The Superintendent's inbox: this week's requests and reports, each answered with one tap. */
@Composable
private fun InboxCard(game: GameState, onAnswer: (Int, Int) -> Unit) {
    val a = game.academy
    val extra = LocalAcademyColors.current
    val items = com.example.domain.Inbox.open(game)
    StoneCard(title = "Inbox", trailing = { Pill("${a.officeHours} office ${if (a.officeHours == 1) "hour" else "hours"} left", extra.brass) }) {
        if (items.isEmpty()) {
            Text("Nothing waiting. New letters and requests arrive each week.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@StoneCard
        }
        Text("Office hours are your time this week: mentoring, talking with cadets and some replies here all take an hour. Unanswered items expire.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        items.forEach { o ->
            val index = a.inbox.indexOf(o.entry)
            androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 8.dp))
            val left = com.example.domain.Inbox.weeksLeft(o.entry, a)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(o.item.from.title.uppercase(), style = MaterialTheme.typography.labelSmall, color = extra.brass, modifier = Modifier.weight(1f))
                Text(if (left <= 1) "Expires this week" else "$left weeks left", style = MaterialTheme.typography.labelSmall,
                    color = if (left <= 1) extra.warning else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(o.item.title, style = MaterialTheme.typography.titleMedium)
            Text(o.item.body(game, o.cadet), style = MaterialTheme.typography.bodyMedium)
            val clash = if (o.item.invite != null) com.example.domain.Calendar.bookingAt(a, o.entry.arg) else null
            if (o.item.invite != null) Text("For week ${com.example.domain.Calendar.weekOf(a, o.entry.arg)} of this term.", style = MaterialTheme.typography.labelMedium, color = extra.brass)
            if (clash != null) Text("Week ${com.example.domain.Calendar.weekOf(a, o.entry.arg)} already has ${clash.type.title}. Cancel it on the calendar to accept this.",
                style = MaterialTheme.typography.bodySmall, color = extra.warning)
            Spacer(Modifier.height(6.dp))
            o.item.options.forEachIndexed { i, opt ->
                if (!opt.available(game, o.cadet)) return@forEachIndexed
                val enabled = opt.hours <= a.officeHours && opt.cost <= a.treasury && !(opt.schedules && clash != null)
                OutlinedButton(onClick = { onAnswer(index, i) }, enabled = enabled, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp).heightIn(min = 48.dp)) {
                    Column(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(opt.label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                            if (opt.hours > 0) Text("${opt.hours} hr", style = MaterialTheme.typography.labelLarge, color = extra.brass, modifier = Modifier.padding(start = 6.dp))
                            if (opt.cost > 0) Text("−${money(opt.cost)}", style = MonoStyle, modifier = Modifier.padding(start = 6.dp))
                        }
                        Text(opt.preview, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}


/** The term calendar: fixed milestones, booked events and accepted invitations, week by week. */
@Composable
private fun CalendarCard(game: GameState, onBook: (com.example.domain.model.EventType, Int) -> Unit, onCancel: (Int) -> Unit) {
    val a = game.academy
    val extra = LocalAcademyColors.current
    var collapsed by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    var booking by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Int?>(null) }
    val own = com.example.domain.Calendar.ownThisTerm(a).size
    StoneCard(title = "${a.semester.label} Calendar", trailing = { Pill("$own of ${com.example.domain.Calendar.BOOKINGS_PER_TERM} booked", extra.brass) },
        collapsed = collapsed, onToggle = { collapsed = !collapsed }) {
        Text("Book up to ${com.example.domain.Calendar.BOOKINGS_PER_TERM} events a term. Invitations arrive in the inbox and don't count toward the limit. Events are paid when booked.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        (a.week..AcademyState.WEEKS_PER_SEMESTER).forEach { w ->
            val turn = com.example.domain.Calendar.turnOf(a, w)
            val b = com.example.domain.Calendar.bookingAt(a, turn)
            val fixed = com.example.domain.Calendar.milestone(w)
            Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Wk ${w.toString().padStart(2)}", style = MonoStyle, color = if (w == a.week) extra.brass else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(56.dp))
                Column(Modifier.weight(1f)) {
                    when {
                        b != null -> {
                            Text(b.type.title, style = MaterialTheme.typography.titleSmall)
                            Text((if (b.invited) "Invitation accepted · " else "") + b.type.blurb, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        fixed != null -> Text(fixed, style = MaterialTheme.typography.bodyMedium, color = extra.brass)
                        else -> Text(if (w == a.week) "This week" else "Open", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                when {
                    b != null && w > a.week -> TextButton(onClick = { onCancel(turn) }) { Text("Cancel") }
                    b == null && fixed == null && w > a.week && own < com.example.domain.Calendar.BOOKINGS_PER_TERM -> TextButton(onClick = { booking = w }) { Text("Book") }
                }
            }
        }
    }
    booking?.let { w ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { booking = null },
            title = { Text("Week $w") },
            text = {
                com.example.ui.components.KeepBarsHidden()
                LazyColumn(Modifier.heightIn(max = 460.dp)) {
                    items(com.example.domain.model.EventType.entries.filter { !it.invitationOnly }) { t ->
                        val why = com.example.domain.Calendar.blocker(a, t, w)
                        OutlinedButton(onClick = { onBook(t, w); booking = null }, enabled = why == null, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                            Column(Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(t.title, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                                    Text("−${money(t.cost)}", style = MonoStyle)
                                }
                                Text(why ?: t.blurb, style = MaterialTheme.typography.bodySmall, color = if (why != null) extra.warning else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { booking = null }) { Text("Close") } }
        )
    }
}
