package com.example.ui.screens

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.CompanySorting
import com.example.domain.model.Company
import com.example.domain.model.GameState
import com.example.ui.components.CadetLook
import com.example.ui.components.CadetPortrait
import com.example.ui.components.Guidon
import com.example.ui.components.Pill
import com.example.ui.theme.LocalAcademyColors
import com.example.ui.theme.MonoStyle
import kotlin.math.roundToInt

/** Sorting the incoming plebes into companies, at the start of each year and of a career. */
@Composable
fun CompanySortingScreen(game: GameState, onConfirm: (Map<String, Company>) -> Unit) {
    val extra = LocalAcademyColors.current
    val plebes = remember(game.cadets) { CompanySorting.plebes(game).sortedBy { it.lastName } }
    val placement = remember { mutableStateMapOf<String, Company>() }
    val cap = CompanySorting.cap(game)
    // Drawn in the main window (not a dialog), so the phone's own insets keep the buttons clear of the navigation bar
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        androidx.activity.compose.BackHandler {}
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                Column(Modifier.padding(16.dp)) {
                    Text("THE NEW PLEBES", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Sort ${plebes.size} plebes into the four companies. Each company is known for one thing and trains it a little harder; a plebe does best where his strengths fit. Up to $cap to a company.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Company.entries.forEach { co ->
                            val n = placement.values.count { it == co }
                            Column(Modifier.weight(1f).clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.surfaceVariant).padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                Guidon(co, game.academy.streamers[co]?.size ?: 0, 34.dp)
                                Text(co.title, style = MaterialTheme.typography.labelMedium)
                                Text(co.trait.title.substringBefore(" &").substringBefore(" Studies"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 1)
                                Text("$n / $cap", style = MonoStyle, color = if (n >= cap) extra.warning else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { placement.clear(); placement.putAll(CompanySorting.recommend(game)) }) { Text("Sort by best fit") }
                        Pill("${placement.size} of ${plebes.size} placed", if (placement.size == plebes.size) extra.positive else extra.brass)
                    }
                }
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 16.dp)) {
                    items(plebes, key = { it.id }) { c ->
                        val best = CompanySorting.bestFit(c)
                        Column(Modifier.padding(vertical = 6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CadetPortrait(c, CadetLook.of(game, c).copy(company = placement[c.id]), 40.dp, framed = false)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(c.fullName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text("DIS ${c.discipline.roundToInt()} · FIT ${c.fitness.roundToInt()} · TAC ${c.tactics.roundToInt()} · ACA ${c.academics.roundToInt()}",
                                        style = MonoStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Pill("Best: ${best.title}", Color(best.color).let { if (best == Company.DELTA) extra.brass else it })
                            }
                            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Company.entries.forEach { co ->
                                    val chosen = placement[c.id] == co
                                    val full = !chosen && placement.values.count { it == co } >= cap
                                    Box(
                                        Modifier.weight(1f).clip(MaterialTheme.shapes.small)
                                            .background(if (chosen) Color(co.color) else MaterialTheme.colorScheme.surface)
                                            .border(1.dp, Color(co.color).copy(alpha = if (full) 0.25f else 0.8f), MaterialTheme.shapes.small)
                                            .clickable(enabled = !full) { placement[c.id] = co }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("${co.title} ${co.fit(c).roundToInt()}" + if (co == best) " ★" else "",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (chosen) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = if (full) 0.4f else 1f))
                                    }
                                }
                            }
                        }
                        HorizontalDivider()
                    }
                }
                Box(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(16.dp)) {
                    Button(onClick = { onConfirm(placement.toMap()) }, enabled = placement.size == plebes.size, modifier = Modifier.fillMaxWidth()) {
                        Text(if (placement.size == plebes.size) "Confirm the companies" else "Place every plebe (${plebes.size - placement.size} left)")
                    }
                }
            }
        }
    }
}
