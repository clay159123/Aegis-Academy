package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import com.example.domain.model.Company
import com.example.domain.model.CompanyEmblem

private val GuidonGold = Color(0xFFD9AE4F)
private val Parchment = Color(0xFFF2E3BC)

/**
 * A company guidon: a swallowtail flag in the company color, gold-edged, with its emblem; one streamer
 * hangs from the finial for each year the company was Honor Company. [flag] is the flag's rectangle; the
 * pole runs down its right edge.
 */
fun DrawScope.drawGuidon(flag: Rect, company: Company, streamers: Int, poleBottom: Float? = null) {
    val w = flag.width; val h = flag.height
    val poleX = flag.right + w * 0.02f
    drawLine(Color(0xFF8A6A3F), Offset(poleX, flag.top - h * 0.12f), Offset(poleX, poleBottom ?: (flag.bottom + h * 2.2f)), strokeWidth = w * 0.035f)
    drawCircle(GuidonGold, radius = w * 0.045f, center = Offset(poleX, flag.top - h * 0.14f))
    // Streamers: crimson and gold ribbons from the finial, one per Honor Company year (up to six shown)
    repeat(streamers.coerceAtMost(6)) { i ->
        val sx = poleX + w * (0.03f + i * 0.035f)
        val col = if (i % 2 == 0) Color(0xFF8C1D28) else GuidonGold
        drawLine(col, Offset(poleX, flag.top - h * 0.1f), Offset(sx, flag.top + h * (0.9f + i * 0.12f)), strokeWidth = w * 0.03f)
    }
    val p = Path().apply {
        moveTo(flag.right, flag.top); lineTo(flag.left, flag.top)
        lineTo(flag.left + w * 0.22f, flag.center.y); lineTo(flag.left, flag.bottom)
        lineTo(flag.right, flag.bottom); close()
    }
    drawPath(p, Color(company.color))
    drawPath(p, GuidonGold, style = Stroke(w * 0.025f))
    drawEmblem(Offset(flag.left + w * 0.62f, flag.center.y), h * 0.32f, company.emblem, Parchment)
}

/** The company emblems, as simple heraldic silhouettes. */
fun DrawScope.drawEmblem(c: Offset, r: Float, e: CompanyEmblem, col: Color) {
    when (e) {
        CompanyEmblem.GAUNTLET -> {
            // An armored fist raised: cuff, fist, knuckles, thumb
            drawRect(col, Offset(c.x - r * 0.45f, c.y + r * 0.35f), Size(r * 0.9f, r * 0.6f))
            drawRoundRect(col, Offset(c.x - r * 0.6f, c.y - r * 0.45f), Size(r * 1.2f, r * 0.85f), androidx.compose.ui.geometry.CornerRadius(r * 0.2f))
            for (i in 0..3) drawCircle(col, radius = r * 0.17f, center = Offset(c.x - r * 0.45f + i * r * 0.3f, c.y - r * 0.5f))
            drawLine(Color.Black.copy(alpha = 0.25f), Offset(c.x - r * 0.6f, c.y + r * 0.05f), Offset(c.x + r * 0.6f, c.y + r * 0.05f), strokeWidth = r * 0.08f)
            drawLine(Color.Black.copy(alpha = 0.25f), Offset(c.x - r * 0.45f, c.y + r * 0.55f), Offset(c.x + r * 0.45f, c.y + r * 0.55f), strokeWidth = r * 0.08f)
        }
        CompanyEmblem.GRIFFIN -> {
            // A rampant griffin: body, raised wing, eagle head and beak, a raised foreleg
            drawOval(col, Offset(c.x - r * 0.55f, c.y - r * 0.1f), Size(r * 1.0f, r * 0.7f))
            drawPath(Path().apply { moveTo(c.x - r * 0.3f, c.y); lineTo(c.x - r * 0.1f, c.y - r * 1.0f); lineTo(c.x + r * 0.25f, c.y - r * 0.15f); close() }, col)
            drawCircle(col, radius = r * 0.25f, center = Offset(c.x + r * 0.45f, c.y - r * 0.35f))
            drawPath(Path().apply { moveTo(c.x + r * 0.65f, c.y - r * 0.4f); lineTo(c.x + r * 0.95f, c.y - r * 0.3f); lineTo(c.x + r * 0.65f, c.y - r * 0.22f); close() }, col)
            drawLine(col, Offset(c.x + r * 0.3f, c.y + r * 0.2f), Offset(c.x + r * 0.7f, c.y - r * 0.05f), strokeWidth = r * 0.16f)
            drawLine(col, Offset(c.x - r * 0.3f, c.y + r * 0.5f), Offset(c.x - r * 0.4f, c.y + r * 0.95f), strokeWidth = r * 0.16f)
            drawLine(col, Offset(c.x + r * 0.15f, c.y + r * 0.5f), Offset(c.x + r * 0.2f, c.y + r * 0.95f), strokeWidth = r * 0.16f)
        }
        CompanyEmblem.WATCHTOWER -> {
            // A crenellated tower with a lit window and a door
            drawRect(col, Offset(c.x - r * 0.4f, c.y - r * 0.55f), Size(r * 0.8f, r * 1.5f))
            for (i in 0..2) drawRect(col, Offset(c.x - r * 0.5f + i * r * 0.4f, c.y - r * 0.85f), Size(r * 0.2f, r * 0.35f))
            drawRect(col, Offset(c.x - r * 0.55f, c.y - r * 0.6f), Size(r * 1.1f, r * 0.15f))
            drawRect(Color.Black.copy(alpha = 0.3f), Offset(c.x - r * 0.1f, c.y - r * 0.3f), Size(r * 0.2f, r * 0.3f))
            drawArc(Color.Black.copy(alpha = 0.3f), 180f, 180f, true, Offset(c.x - r * 0.18f, c.y + r * 0.45f), Size(r * 0.36f, r * 0.36f))
            drawRect(Color.Black.copy(alpha = 0.3f), Offset(c.x - r * 0.18f, c.y + r * 0.63f), Size(r * 0.36f, r * 0.32f))
        }
        CompanyEmblem.RAVEN -> {
            // A raven in profile: body, head, beak, folded wing, tail and legs
            drawOval(col, Offset(c.x - r * 0.6f, c.y - r * 0.2f), Size(r * 1.1f, r * 0.6f))
            drawCircle(col, radius = r * 0.26f, center = Offset(c.x + r * 0.45f, c.y - r * 0.35f))
            drawPath(Path().apply { moveTo(c.x + r * 0.65f, c.y - r * 0.42f); lineTo(c.x + r * 1.0f, c.y - r * 0.3f); lineTo(c.x + r * 0.65f, c.y - r * 0.24f); close() }, col)
            drawPath(Path().apply { moveTo(c.x - r * 0.5f, c.y + r * 0.05f); lineTo(c.x - r * 1.0f, c.y + r * 0.35f); lineTo(c.x - r * 0.45f, c.y + r * 0.3f); close() }, col)
            drawPath(Path().apply { moveTo(c.x - r * 0.35f, c.y - r * 0.15f); lineTo(c.x + r * 0.25f, c.y - r * 0.05f); lineTo(c.x - r * 0.45f, c.y + r * 0.25f); close() }, Color.Black.copy(alpha = 0.2f))
            drawLine(col, Offset(c.x, c.y + r * 0.35f), Offset(c.x - r * 0.05f, c.y + r * 0.7f), strokeWidth = r * 0.1f)
            drawLine(col, Offset(c.x + r * 0.2f, c.y + r * 0.35f), Offset(c.x + r * 0.2f, c.y + r * 0.7f), strokeWidth = r * 0.1f)
            drawCircle(Color.Black.copy(alpha = 0.6f), radius = r * 0.05f, center = Offset(c.x + r * 0.52f, c.y - r * 0.4f))
        }
    }
}

/** A small guidon for lists and cards. */
@Composable
fun Guidon(company: Company, streamers: Int, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(width = size, height = size)) {
        val w = this.size.width * 0.78f
        drawGuidon(Rect(Offset(this.size.width * 0.02f, this.size.height * 0.12f), Size(w, w * 0.5f)), company, streamers)
    }
}
