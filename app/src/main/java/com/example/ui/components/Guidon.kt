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
        CompanyEmblem.GRIFFIN -> drawPath(griffinPath(c, r), col)
        CompanyEmblem.WATCHTOWER -> {
            // A crenellated tower with a lit window and a door
            drawRect(col, Offset(c.x - r * 0.4f, c.y - r * 0.55f), Size(r * 0.8f, r * 1.5f))
            for (i in 0..2) drawRect(col, Offset(c.x - r * 0.5f + i * r * 0.4f, c.y - r * 0.85f), Size(r * 0.2f, r * 0.35f))
            drawRect(col, Offset(c.x - r * 0.55f, c.y - r * 0.6f), Size(r * 1.1f, r * 0.15f))
            drawRect(Color.Black.copy(alpha = 0.3f), Offset(c.x - r * 0.1f, c.y - r * 0.3f), Size(r * 0.2f, r * 0.3f))
            drawArc(Color.Black.copy(alpha = 0.3f), 180f, 180f, true, Offset(c.x - r * 0.18f, c.y + r * 0.45f), Size(r * 0.36f, r * 0.36f))
            drawRect(Color.Black.copy(alpha = 0.3f), Offset(c.x - r * 0.18f, c.y + r * 0.63f), Size(r * 0.36f, r * 0.32f))
        }
        CompanyEmblem.RAVEN -> drawPath(ravenPath(c, r), col)
    }
}

/** Builds a silhouette from points in a unit box (x right, y down, -1..1) scaled to [r] around [c]. */
private class Sil(val c: Offset, val r: Float) {
    val p = Path()
    fun x(v: Float) = c.x + v * r
    fun y(v: Float) = c.y + v * r
    fun m(a: Float, b: Float) = p.moveTo(x(a), y(b))
    fun l(a: Float, b: Float) = p.lineTo(x(a), y(b))
    fun q(a: Float, b: Float, e: Float, f: Float) = p.quadraticTo(x(a), y(b), x(e), y(f))
    fun cu(a: Float, b: Float, c2: Float, d: Float, e: Float, f: Float) = p.cubicTo(x(a), y(b), x(c2), y(d), x(e), y(f))
}

/** A seated griffin facing right: eagle head and hooked beak, raised wing, lion haunches, curled tail. */
fun griffinPath(c: Offset, r: Float): Path = Sil(c, r).run {
    // Body: from the base of the front leg, up the chest and neck to the head
    m(0.30f, 0.80f)
    l(0.30f, 0.30f)
    cu(0.34f, 0.10f, 0.40f, -0.10f, 0.34f, -0.28f)          // chest
    cu(0.30f, -0.38f, 0.30f, -0.46f, 0.36f, -0.52f)         // throat
    l(0.52f, -0.50f)                                        // under the beak
    q(0.62f, -0.46f, 0.58f, -0.38f)                         // hooked beak tip
    q(0.66f, -0.52f, 0.56f, -0.60f)                         // upper beak
    cu(0.48f, -0.70f, 0.30f, -0.72f, 0.22f, -0.62f)         // crown
    l(0.12f, -0.72f)                                        // ear tuft
    l(0.16f, -0.56f)
    cu(0.08f, -0.44f, 0.06f, -0.30f, 0.04f, -0.18f)         // back of the neck
    // Wing: rises behind the shoulders, feathered along its trailing edge
    cu(-0.02f, -0.46f, -0.28f, -0.82f, -0.62f, -0.96f)      // leading edge sweeping up to the tip
    q(-0.56f, -0.70f, -0.42f, -0.60f)                       // primaries, in broad scallops
    l(-0.62f, -0.56f)
    q(-0.46f, -0.40f, -0.32f, -0.32f)
    l(-0.52f, -0.24f)
    q(-0.34f, -0.10f, -0.18f, -0.06f)
    l(-0.34f, 0.02f)
    q(-0.24f, 0.08f, -0.12f, 0.06f)
    // Back and haunch
    cu(-0.30f, 0.12f, -0.52f, 0.24f, -0.56f, 0.48f)
    cu(-0.58f, 0.62f, -0.50f, 0.72f, -0.40f, 0.74f)
    // Tail: sweeps out behind and curls up to a tuft
    cu(-0.62f, 0.76f, -0.86f, 0.66f, -0.88f, 0.42f)
    cu(-0.90f, 0.24f, -0.86f, 0.14f, -0.78f, 0.08f)
    l(-0.80f, -0.06f)                                       // the tuft
    l(-0.66f, 0.00f)
    l(-0.58f, -0.06f)
    l(-0.66f, 0.10f)
    l(-0.72f, 0.14f)
    cu(-0.80f, 0.22f, -0.80f, 0.40f, -0.76f, 0.52f)
    cu(-0.70f, 0.64f, -0.56f, 0.70f, -0.40f, 0.70f)
    // Haunch down to the hind paw and along the ground
    l(-0.36f, 0.80f)
    l(0.10f, 0.80f)
    q(0.14f, 0.70f, 0.04f, 0.66f)
    l(0.16f, 0.66f)
    l(0.18f, 0.80f)
    p.close(); p
}

/** A raven perched, facing right: heavy beak, ruffled throat, folded wing and long tail. */
fun ravenPath(c: Offset, r: Float): Path = Sil(c, r).run {
    m(0.92f, -0.30f)                                        // beak tip
    q(0.70f, -0.26f, 0.52f, -0.22f)                         // under the beak
    cu(0.50f, -0.10f, 0.42f, 0.02f, 0.36f, 0.08f)           // ruffled throat
    l(0.40f, 0.14f)
    cu(0.34f, 0.30f, 0.18f, 0.44f, -0.04f, 0.50f)           // breast
    l(0.02f, 0.72f)                                         // leg
    l(0.14f, 0.80f)
    l(-0.08f, 0.80f)
    l(-0.10f, 0.54f)
    cu(-0.28f, 0.56f, -0.48f, 0.56f, -0.62f, 0.58f)         // belly to the tail
    l(-0.98f, 0.82f)                                        // long wedge tail
    l(-0.90f, 0.62f)
    l(-0.96f, 0.56f)
    cu(-0.70f, 0.42f, -0.46f, 0.18f, -0.30f, -0.02f)        // folded wing's upper edge
    cu(-0.14f, -0.22f, 0.10f, -0.34f, 0.26f, -0.40f)        // back to the head
    cu(0.38f, -0.48f, 0.52f, -0.46f, 0.60f, -0.40f)         // crown
    q(0.78f, -0.40f, 0.92f, -0.30f)                         // upper beak
    p.close(); p
}

/** A small guidon for lists and cards. */
@Composable
fun Guidon(company: Company, streamers: Int, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(width = size, height = size)) {
        val w = this.size.width * 0.78f
        drawGuidon(Rect(Offset(this.size.width * 0.02f, this.size.height * 0.12f), Size(w, w * 0.5f)), company, streamers)
    }
}
