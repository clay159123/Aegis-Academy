package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.UniformRules
import com.example.domain.model.Cadet
import com.example.domain.model.ClassYear
import com.example.domain.model.Company
import com.example.domain.model.GameState
import com.example.ui.theme.CinzelFont

/** Figures per row in the photo. */
private const val PER_ROW = 8
/** Units of figure height. */
private const val FRONT_VISIBLE = 0.50f
private const val ROW_STEP = 0.17f
private const val HEADROOM = 0.07f
private const val CAPTION = 0.10f

/**
 * A company's group photograph on the stone steps: Firsties in front with the Company Commander at the
 * center, then Second Classmen, Yearlings and Plebes rising behind, everyone in parade dress, and the
 * company guidon at the side.
 */
@Composable
fun CompanyPhoto(game: GameState, company: Company, modifier: Modifier = Modifier) {
    val members = game.cadets.filter { it.company == company }
    val commanderId = game.academy.billets[com.example.domain.model.Billet.of(com.example.domain.model.BilletRole.COMPANY_COMMANDER, company)]
    // Rows front to back: Firsties first, commander in the middle of the front row.
    val rows: List<List<Cadet>> = ClassYear.entries.reversed().flatMap { y ->
        val cls = members.filter { it.classYear == y }.sortedByDescending { it.overall }.toMutableList()
        if (y == ClassYear.FIRSTIE) commanderId?.let { id -> cls.firstOrNull { it.id == id }?.let { cls.remove(it); cls.add(0, it) } }
        cls.chunked(PER_ROW).map { centerOut(it) }
    }.ifEmpty { listOf(emptyList()) }
    val n = rows.size
    // Photo height in units of figure height; figure height = width-units below.
    val figW = 1f / (PER_ROW * 0.62f + 0.6f)
    val figH = figW * FIGURE_ASPECT
    val heightPerWidth = figH * (FRONT_VISIBLE + (n - 1) * ROW_STEP + HEADROOM) + CAPTION
    val measurer = rememberTextMeasurer()
    Column(modifier.clip(MaterialTheme.shapes.medium).background(Color(0xFF2B2722))) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f / heightPerWidth)) {
            Canvas(Modifier.fillMaxSize()) {
                val W = size.width
                val H = size.height
                val fw = figW * W
                val fh = figH * W
                val captionH = CAPTION * W
                // Backdrop: a columned facade above stone steps
                drawRect(Brush.verticalGradient(listOf(Color(0xFFE4DCCB), Color(0xFFCFC4AE)), startY = captionH, endY = H), Offset(0f, captionH), Size(W, H - captionH))
                val colW = W / 14f
                for (i in 0 until 8) {
                    val cx = W * (i + 0.5f) / 8f
                    drawRect(Color(0xFFF2EEE4), Offset(cx - colW / 2, captionH), Size(colW, H * 0.5f))
                    drawRect(Color(0xFFD8D0BF), Offset(cx + colW * 0.15f, captionH), Size(colW * 0.2f, H * 0.5f))
                }
                drawRect(Color(0xFFEAE4D6), Offset(0f, captionH), Size(W, fh * 0.06f))
                // Steps under each row
                for (r in 0 until n) {
                    val baseY = H - fh * (FRONT_VISIBLE + r * ROW_STEP) + fh * 0.42f
                    drawRect(Color(0xFFBDB29C).copy(alpha = 0.55f), Offset(0f, baseY), Size(W, fh * 0.02f))
                }
                // Guidon on the right: a swallowtail flag in crimson
                val poleX = W - fw * 0.22f
                drawLine(Color(0xFF8A6A3F), Offset(poleX, captionH + fh * 0.04f), Offset(poleX, H), strokeWidth = W * 0.006f)
                drawCircle(Color(0xFFD9AE4F), radius = W * 0.008f, center = Offset(poleX, captionH + fh * 0.04f))
                val flag = Path().apply {
                    moveTo(poleX, captionH + fh * 0.06f); lineTo(poleX - fw * 0.9f, captionH + fh * 0.06f)
                    lineTo(poleX - fw * 0.65f, captionH + fh * 0.16f); lineTo(poleX - fw * 0.9f, captionH + fh * 0.26f)
                    lineTo(poleX, captionH + fh * 0.26f); close()
                }
                drawPath(flag, Color(0xFF8C1D28))
                drawPath(flag, Color(0xFFD9AE4F), style = Stroke(W * 0.003f))
                val letter = measurer.measure(company.title.first().toString(), TextStyle(fontFamily = CinzelFont, fontWeight = FontWeight.Bold, fontSize = (fh * 0.12f / density).sp, color = Color(0xFFF2E3BC)))
                drawText(letter, topLeft = Offset(poleX - fw * 0.42f - letter.size.width / 2f, captionH + fh * 0.16f - letter.size.height / 2f))
                // Rows, back to front so the front rows stand before those behind
                for (r in (n - 1) downTo 0) {
                    val row = rows[r]
                    val scale = 1f - r * 0.025f
                    val w = fw * scale; val h = fh * scale
                    val top = H - fh * (FRONT_VISIBLE + r * ROW_STEP) - h * 0.02f
                    val spacing = w * 0.62f
                    val offset = if (r % 2 == 1) spacing / 2 else 0f
                    val rowW = spacing * (row.size - 1)
                    val startX = W / 2 - rowW / 2 + offset - w / 2 - fw * 0.08f
                    row.forEachIndexed { i, c ->
                        val look = CadetLook(game.uniform, UniformRules.rankOf(game, c), specialty = c.specialty)
                        val box = Rect(Offset(startX + i * spacing, top), Size(w, h))
                        // Waist-up, as in every portrait: the row in front hides the rest
                        clipRect(top = captionH, bottom = top + h * 0.53f) { drawCadetFigure(box, c, look) }
                    }
                }
            }
            // Caption plate and the company letter on the guidon
            Text(
                "${company.title.uppercase()} COMPANY · YEAR ${game.academy.year}",
                fontFamily = CinzelFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFFF2E3BC),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp)
            )
        }
        val commander = game.cadet(commanderId)
        Text(
            (commander?.let { "Commander: ${UniformRules.rankOf(game, it).title} ${it.fullName}" } ?: "No commander appointed") + " · ${members.size} cadets",
            style = MaterialTheme.typography.labelMedium, color = Color(0xFFE8E0CF),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

/** Places the first (most senior) cadet in the middle of the row and the rest alternating outward. */
private fun <T> centerOut(list: List<T>): List<T> {
    val out = ArrayDeque<T>()
    list.forEachIndexed { i, x -> if (i % 2 == 0) out.addLast(x) else out.addFirst(x) }
    return out.toList()
}
