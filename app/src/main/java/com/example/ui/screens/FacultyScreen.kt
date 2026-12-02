package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.StaffRules
import com.example.domain.model.GameState
import com.example.domain.model.OpsAwards
import com.example.domain.model.StaffMember
import com.example.domain.model.StaffRole
import com.example.ui.components.KeepBarsHidden
import com.example.ui.components.Pill
import com.example.ui.components.SectionLabel
import com.example.ui.components.StaffFigure
import com.example.ui.components.StaffPortrait
import com.example.ui.components.StoneCard
import com.example.ui.components.money
import com.example.ui.theme.LocalAcademyColors
import com.example.ui.theme.MonoStyle

private fun stars(q: Int) = "★".repeat(q) + "☆".repeat(5 - q)

/** What an empty post costs the academy. */
private fun vacancyNote(r: StaffRole) = when {
    r == StaffRole.DEAN -> "Strategic Studies and exams suffer."
    r == StaffRole.COMMANDANT -> "Honor and good order suffer."
    r.isHead -> "${r.pillar!!.title} is taught 12% less well."
    else -> "${r.company!!.title} Company: more incidents, lower morale, more doubters."
}

/** One line on what he does for the academy. */
private fun effectNote(m: StaffMember): String {
    val d = m.quality - 3
    fun pct(x: Int) = if (x >= 0) "+$x%" else "$x%"
    return when {
        m.role == StaffRole.DEAN -> "Strategic Studies ${pct(d * 3)} · exams ${if (d >= 0) "+" else ""}${"%.1f".format(1.5 * d)}"
        m.role == StaffRole.COMMANDANT -> "Honor ${if (d >= 0) "+" else ""}${"%.1f".format(1.5 * d)} · incidents ${pct(-d * 3)}"
        m.role.isHead -> "${m.role.pillar!!.title} ${pct(d * 6)}"
        else -> "${m.role.company!!.title}: incidents ${pct(-d * 6)} · morale ${if (d >= 0) "+" else ""}${"%.1f".format(0.5 * d)}"
    }
}

@Composable
fun FacultyScreen(game: GameState, contentPadding: PaddingValues, onHire: (String) -> Unit, onDismiss: (String) -> Unit, onToggleSeminar: (String) -> Unit) {
    val a = game.academy
    val extra = LocalAcademyColors.current
    var open by remember { mutableStateOf<String?>(null) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 16.dp + contentPadding.calculateBottomPadding()),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("FACULTY & STAFF", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text("Career Aegis officers: they teach the curriculum, keep the companies in order and set the tone. Payroll ${money(StaffRules.payroll(a))} a week.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        listOf(
            "Senior Staff" to StaffRole.entries.filter { it.senior },
            "Department Heads" to StaffRole.entries.filter { it.isHead },
            "Tactical Officers" to StaffRole.entries.filter { it.isTac }
        ).forEach { (title, roles) ->
            item(key = title) {
                StoneCard(title = title) {
                    roles.forEachIndexed { i, r ->
                        if (i > 0) HorizontalDivider(Modifier.padding(vertical = 6.dp))
                        val m = StaffRules.holder(a, r)
                        if (m == null) Column(Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                            Text(r.title, style = MaterialTheme.typography.labelMedium, color = extra.brass)
                            Text("Vacant. ${vacancyNote(r)} Hire from the applicants below.", style = MaterialTheme.typography.bodySmall, color = extra.warning)
                        } else StaffRow(m, r.title) { open = m.id }
                    }
                }
            }
        }
        item(key = "applicants") {
            StoneCard(title = "Applicants", trailing = { Pill("${a.semester.label} term", extra.brass) }) {
                Text("New applicants each term; better ones as prestige grows. Hiring one replaces whoever holds that post, for a signing fee of ${StaffRules.SIGNING_WEEKS} weeks' pay.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (a.applicants.isEmpty()) Text("No one is applying this term.", style = MaterialTheme.typography.bodyMedium)
                a.applicants.forEach { m ->
                    HorizontalDivider(Modifier.padding(vertical = 6.dp))
                    val current = StaffRules.holder(a, m.role)
                    StaffRow(m, "For ${m.role.title}") { open = m.id }
                    Text(current?.let { "Would replace ${it.name} (${stars(it.quality)})." } ?: "The post is vacant.",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FilledTonalButton(onClick = { onHire(m.id) }, enabled = a.treasury >= StaffRules.signingFee(m), modifier = Modifier.padding(top = 4.dp)) {
                        Text("Hire · ${money(StaffRules.signingFee(m))}")
                    }
                }
            }
        }
    }
    val m = (a.staff + a.applicants).firstOrNull { it.id == open }
    if (m != null) StaffDialog(game, m, hired = m in a.staff, onDismissStaff = { onDismiss(m.id); open = null }, onToggleSeminar = { onToggleSeminar(m.id) }) { open = null }
}

@Composable
private fun StaffRow(m: StaffMember, label: String, onClick: () -> Unit) {
    val extra = LocalAcademyColors.current
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        StaffPortrait(m, 52.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = extra.brass)
            Text(m.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text("${stars(m.quality)} · ${m.trait.title}" + (if (m.retiring) " · retiring" else ""), style = MaterialTheme.typography.labelSmall,
                color = if (m.retiring) extra.warning else MaterialTheme.colorScheme.onSurfaceVariant)
            m.seminar?.let { Text("Seminar: ${it.title} (${it.specialty.short})" + if (m.seminarOn) " · running" else "", style = MaterialTheme.typography.labelSmall,
                color = if (m.seminarOn) extra.positive else MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Text("${money(m.salary)}/wk", style = MonoStyle)
    }
}

@Composable
private fun StaffDialog(game: GameState, m: StaffMember, hired: Boolean, onDismissStaff: () -> Unit, onToggleSeminar: () -> Unit, onClose: () -> Unit) {
    val extra = LocalAcademyColors.current
    var confirm by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } },
        dismissButton = if (hired) ({ TextButton(onClick = { confirm = true }) { Text("Dismiss him", color = extra.negative) } }) else null,
        text = {
            KeepBarsHidden()
            Column(Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                StaffFigure(m, 230.dp)
                Text(m.role.title, style = MaterialTheme.typography.labelMedium, color = extra.brass)
                Text("${m.rank.title} ${m.firstName} ${m.lastName}", style = MaterialTheme.typography.headlineSmall)
                Text("${stars(m.quality)} · ${m.yearsService} years' service · ${m.branch.title}", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.padding(4.dp))
                Column(Modifier.fillMaxWidth()) {
                    Text("${m.trait.title}: ${m.trait.blurb}", style = MaterialTheme.typography.bodySmall)
                    Text(effectNote(m), style = MaterialTheme.typography.bodySmall, color = extra.positive)
                    Text("Salary ${money(m.salary)} a week" + if (!hired) " · signing fee ${money(StaffRules.signingFee(m))}" else "", style = MaterialTheme.typography.bodySmall)
                    if (m.retiring) Text("Retires at the end of the academic year.", style = MaterialTheme.typography.bodySmall, color = extra.warning)
                    m.seminar?.let { s ->
                        SectionLabel("Seminar")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${s.title} for ${s.specialty.title} cadets", style = MaterialTheme.typography.bodyMedium)
                                Text("Their ${s.attribute.title.lowercase()} grows ${6 * m.quality}% faster · ${money(StaffRules.SEMINAR_STIPEND)}/wk", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (hired) Switch(checked = m.seminarOn, onCheckedChange = { onToggleSeminar() })
                        }
                    }
                    SectionLabel("Service record")
                    (m.badges + m.ribbons).mapNotNull { OpsAwards.byId(it) }.forEach { Text("· ${it.name}", style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
    )
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Dismiss ${m.formalName}?") },
        text = { KeepBarsHidden(); Text("The ${m.role.title} post will be vacant until you hire someone, and his cadets won't like it. ${vacancyNote(m.role)}") },
        confirmButton = { TextButton(onClick = { confirm = false; onDismissStaff() }) { Text("Dismiss") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Keep him") } }
    )
}
