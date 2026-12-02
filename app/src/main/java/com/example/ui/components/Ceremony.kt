package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.Cadet
import com.example.domain.model.Ceremony
import com.example.domain.model.CeremonyKind
import com.example.domain.model.Company
import com.example.domain.model.GameState
import com.example.domain.model.Sitter
import com.example.domain.model.UniformMode
import com.example.ui.theme.LocalAcademyColors

/** A stand-in cadet built from a ceremony snapshot, for drawing. */
private fun Sitter.asCadet(i: Int) = Cadet(
    id = "sitter_$i", firstName = firstName, lastName = lastName, skinTone = skinTone, faceSeed = faceSeed, hometown = "",
    classYear = classYear, company = company, leadership = 50.0, tactics = 50.0, academics = 50.0, fitness = 50.0, discipline = 50.0,
    awards = awards, specialty = specialty
)

/**
 * A ceremony picture: the honored cadets standing in rows before the Heritage Hall's banners or on the
 * Parade Plain under the company guidons, each in his current uniform, named beneath.
 */
@Composable
fun CeremonyScene(game: GameState, c: Ceremony, modifier: Modifier = Modifier) {
    val outdoors = c.kind != CeremonyKind.AWARDS
    val perRow = if (c.sitters.size <= 4) 2 else 3
    Box(modifier.fillMaxWidth()) {
        Canvas(Modifier.matchParentSize()) { if (outdoors) drawParadePlain() else drawHall() }
        Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (outdoors) Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                Company.entries.forEach { co -> Guidon(co, game.academy.streamers[co]?.size ?: 0, 46.dp) }
            } else AcademyCrest(56.dp)
            c.sitters.chunked(perRow).forEachIndexed { row, chunk ->
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    chunk.forEachIndexed { i, s ->
                        val look = CadetLook(game.uniform, s.rank, UniformMode.PARADE, specialty = s.specialty, company = s.company,
                            corpsStaff = s.corpsStaff, commander = s.commander)
                        Column(Modifier.width(if (perRow == 2) 150.dp else 104.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            CadetFigure(s.asCadet(row * perRow + i), look, if (perRow == 2) 190.dp else 140.dp)
                            Surface(color = Color.Black.copy(alpha = 0.55f), shape = MaterialTheme.shapes.extraSmall) {
                                Column(Modifier.padding(horizontal = 6.dp, vertical = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${s.rank.short} ${s.lastName}", style = MaterialTheme.typography.labelMedium, color = Color.White, textAlign = TextAlign.Center)
                                    Text(s.caption, style = MaterialTheme.typography.labelSmall, color = Color(0xFFE8D29A), textAlign = TextAlign.Center)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Shows [c] full screen until closed. */
@Composable
fun CeremonyDialog(game: GameState, c: Ceremony, onClose: () -> Unit) {
    val extra = LocalAcademyColors.current
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        KeepBarsHidden()
        Surface(Modifier.fillMaxWidth().padding(8.dp), color = MaterialTheme.colorScheme.background, shape = MaterialTheme.shapes.medium) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(c.kind.title.uppercase(), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                Text("${c.kind.place} · Year ${c.year}, ${c.semester.label} term", style = MaterialTheme.typography.labelMedium, color = extra.brass)
                Text(when (c.kind) {
                    CeremonyKind.AWARDS -> "The year's honors, presented before the corps."
                    CeremonyKind.CHANGE_OF_COMMAND -> "The corps' new leaders take their posts for the year."
                    CeremonyKind.SQUAD_LEADERS -> "Mid-year: the squads receive their leaders."
                }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
                CeremonyScene(game, c)
                Button(onClick = onClose, modifier = Modifier.padding(top = 12.dp)) { Text("Dismissed") }
            }
        }
    }
}

private fun DrawScope.drawHall() {
    val w = size.width; val h = size.height
    // Warm stone wall and a polished floor
    drawRect(Brush.verticalGradient(listOf(Color(0xFFD9CDB4), Color(0xFFC4B595)), endY = h * 0.85f), size = Size(w, h * 0.85f))
    drawRect(Brush.verticalGradient(listOf(Color(0xFF6B5540), Color(0xFF4A3A2B)), startY = h * 0.85f, endY = h), topLeft = Offset(0f, h * 0.85f), size = Size(w, h * 0.15f))
    // Columns with capitals
    val cols = 5
    for (i in 0 until cols) {
        val cx = w * (i + 0.5f) / cols
        val cw = w * 0.055f
        drawRect(Color(0xFFEDE5D2), Offset(cx - cw / 2, h * 0.04f), Size(cw, h * 0.81f))
        drawRect(Color(0xFFBFB091).copy(alpha = 0.5f), Offset(cx + cw * 0.15f, h * 0.04f), Size(cw * 0.35f, h * 0.81f))
        drawRect(Color(0xFFE3D8BE), Offset(cx - cw * 0.8f, h * 0.02f), Size(cw * 1.6f, h * 0.025f))
        drawRect(Color(0xFFE3D8BE), Offset(cx - cw * 0.8f, h * 0.835f), Size(cw * 1.6f, h * 0.02f))
    }
    // Crimson banners between the columns, gold-fringed
    for (i in 0 until cols - 1) {
        val cx = w * (i + 1f) / cols
        val bw = w * 0.07f
        val p = Path().apply {
            moveTo(cx - bw / 2, h * 0.08f); lineTo(cx + bw / 2, h * 0.08f); lineTo(cx + bw / 2, h * 0.34f)
            lineTo(cx, h * 0.38f); lineTo(cx - bw / 2, h * 0.34f); close()
        }
        drawPath(p, Color(0xFF8C1D28))
        drawRect(Color(0xFFD9AE4F), Offset(cx - bw / 2, h * 0.08f), Size(bw, h * 0.008f))
        drawCircle(Color(0xFFD9AE4F), radius = bw * 0.18f, center = Offset(cx, h * 0.2f))
    }
}

private fun DrawScope.drawParadePlain() {
    val w = size.width; val h = size.height
    // Sky, the academy's skyline, and the green of the Plain
    drawRect(Brush.verticalGradient(listOf(Color(0xFF9FB8CF), Color(0xFFDCE6EC)), endY = h * 0.32f), size = Size(w, h * 0.32f))
    val sky = h * 0.32f
    drawRect(Color(0xFF8A8478), Offset(0f, sky - h * 0.06f), Size(w, h * 0.06f))
    for (i in 0..6) {
        val x = w * (i / 6f)
        drawRect(Color(0xFF7A7468), Offset(x - w * 0.035f, sky - h * 0.11f), Size(w * 0.07f, h * 0.05f))
        drawRect(Color(0xFF7A7468), Offset(x - w * 0.012f, sky - h * 0.13f), Size(w * 0.024f, h * 0.02f))
    }
    drawRect(Brush.verticalGradient(listOf(Color(0xFF6F8F4E), Color(0xFF557539)), startY = sky, endY = h), topLeft = Offset(0f, sky), size = Size(w, h - sky))
    // Mown stripes across the Plain
    var y = sky + h * 0.04f
    while (y < h) { drawRect(Color.White.copy(alpha = 0.05f), Offset(0f, y), Size(w, h * 0.03f)); y += h * 0.07f }
}
