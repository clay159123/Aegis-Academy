package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.Cadet
import kotlin.math.abs

/** Cadet faces in the Aegis Ops style: fixed from the cadet's seed; the mouth follows morale. */
object CadetFace {
    enum class HeadShape { OVAL, ROUND, SQUARE, LONG, HEART }
    enum class Hair { BUZZ, HIGH_AND_TIGHT, CREW, SIDE_PART, FLAT_TOP }

    data class Traits(
        val head: HeadShape,
        val earScale: Float,
        val browStyle: Int,
        val eyeStyle: Int,
        val noseStyle: Int,
        val mouthStyle: Int,
        val hair: Hair,
        val hairColor: Color,
        val freckles: Boolean,
        val mole: Boolean
    )

    private val DARK_HAIR = listOf(0xFF141210, 0xFF1E1813, 0xFF2A1E16)
    private val ANY_HAIR = listOf(0xFF141210, 0xFF2A1E16, 0xFF3B2A1E, 0xFF5A3E28, 0xFF7A5634, 0xFFB08A52, 0xFFD2B27A, 0xFF8E3E22)

    class Seq(seed: Int) {
        private var s = seed.toLong() xor 0x5DEECE66DL
        fun next(n: Int): Int {
            s = (s * 6364136223846793005L + 1442695040888963407L)
            return abs((s ushr 33).toInt()) % n
        }
        fun chance(pct: Int) = next(100) < pct
    }

    fun traits(c: Cadet): Traits {
        val r = Seq(c.id.hashCode() * 31 + c.faceSeed * 7919)
        val dark = c.skinTone.ordinal >= 3
        val palette = if (dark) DARK_HAIR else ANY_HAIR
        val weights = listOf(20, 24, 26, 22, 8)
        var roll = r.next(weights.sum())
        var i = 0
        while (roll >= weights[i]) { roll -= weights[i]; i++ }
        return Traits(
            head = HeadShape.entries[r.next(5)],
            earScale = 0.85f + r.next(4) * 0.1f,
            browStyle = r.next(4),
            eyeStyle = r.next(4),
            noseStyle = r.next(4),
            mouthStyle = r.next(3),
            hair = Hair.entries[i],
            hairColor = Color(palette[r.next(palette.size)]),
            freckles = c.skinTone.ordinal <= 1 && r.chance(25),
            mole = r.chance(12)
        )
    }

    /** Draws ears, head, hair and face inside [box]. When [covered], only the hair below a cap shows. */
    fun DrawScope.drawHead(box: Rect, c: Cadet, skin: Color, shadow: Color, covered: Boolean, greying: Float = 0f) {
        val base = traits(c)
        // Older faces: hair and brows go grey toward [greying], and a few lines show
        val t = if (greying > 0f) base.copy(hairColor = androidx.compose.ui.graphics.lerp(base.hairColor, Color(0xFFBEB9B1), greying)) else base
        val W = box.width; val H = box.height; val cx = box.center.x; val T = box.top
        fun x(f: Float) = cx + W * f
        fun y(f: Float) = T + H * f
        val line = shadow.copy(alpha = 0.95f)
        val featureDark = Color(0xFF241C18)

        val earH = H * 0.24f * t.earScale
        val earW = W * 0.11f * t.earScale
        drawOval(shadow, Offset(x(-0.5f) - earW * 0.45f, y(0.42f)), Size(earW, earH))
        drawOval(shadow, Offset(x(0.5f) - earW * 0.55f, y(0.42f)), Size(earW, earH))

        val (jawHalf, jawY, chinHalf) = when (t.head) {
            HeadShape.OVAL -> Triple(0.44f, 0.80f, 0.20f)
            HeadShape.ROUND -> Triple(0.48f, 0.78f, 0.27f)
            HeadShape.SQUARE -> Triple(0.47f, 0.86f, 0.30f)
            HeadShape.LONG -> Triple(0.40f, 0.84f, 0.17f)
            HeadShape.HEART -> Triple(0.38f, 0.78f, 0.11f)
        }
        val head = Path().apply {
            moveTo(box.left, y(0.5f))
            arcTo(Rect(box.left, T, box.right, T + H), 180f, 180f, false)
            cubicTo(box.right, y(0.62f), x(jawHalf + 0.02f), y(jawY - 0.08f), x(jawHalf), y(jawY))
            quadraticTo(x(chinHalf + 0.06f), y(0.99f), x(chinHalf * 0.6f), y(1.0f))
            lineTo(x(-chinHalf * 0.6f), y(1.0f))
            quadraticTo(x(-chinHalf - 0.06f), y(0.99f), x(-jawHalf), y(jawY))
            cubicTo(x(-jawHalf - 0.02f), y(jawY - 0.08f), box.left, y(0.62f), box.left, y(0.5f))
            close()
        }
        drawPath(head, skin)

        // Hair
        val short = t.hair == Hair.BUZZ || t.hair == Hair.HIGH_AND_TIGHT
        val sideW = if (short) 0.05f else 0.08f
        val sideTop = if (covered) 0.30f else 0.28f
        drawRect(t.hairColor, Offset(x(-0.5f) + W * 0.01f, y(sideTop)), Size(W * sideW, H * (0.44f - sideTop)))
        drawRect(t.hairColor, Offset(x(0.5f) - W * (0.01f + sideW), y(sideTop)), Size(W * sideW, H * (0.44f - sideTop)))
        if (!covered) {
            val crown = when (t.hair) { Hair.BUZZ -> 0.18f; Hair.HIGH_AND_TIGHT -> 0.20f; Hair.FLAT_TOP -> 0.26f; else -> 0.24f }
            val crownPath = Path().apply {
                moveTo(box.left + W * 0.04f, y(0.34f))
                arcTo(Rect(box.left, T - H * if (t.hair == Hair.FLAT_TOP) 0.06f else 0f, box.right, T + H * 0.9f), 180f, 180f, false)
                lineTo(box.right - W * 0.04f, y(0.34f))
                quadraticTo(cx, y(0.06f + crown), box.left + W * 0.04f, y(0.34f))
                close()
            }
            drawPath(crownPath, if (short) t.hairColor.copy(alpha = 0.75f) else t.hairColor)
            if (t.hair == Hair.SIDE_PART) drawLine(skin.copy(alpha = 0.6f), Offset(x(-0.18f), y(0.03f)), Offset(x(-0.24f), y(0.22f)), strokeWidth = W * 0.015f)
        }

        // Brows and eyes
        val eyeY = y(0.47f)
        val eyeDx = W * if (t.eyeStyle == 3) 0.19f else 0.165f
        val browY = y(0.385f)
        val bw = W * (if (t.browStyle == 1) 0.035f else 0.022f)
        for (s in listOf(-1f, 1f)) {
            val inner = Offset(cx + s * W * 0.08f, browY + if (t.browStyle == 2) H * 0.01f else 0f)
            val outer = Offset(cx + s * W * 0.25f, browY - if (t.browStyle == 2) H * 0.02f else 0f)
            if (t.browStyle == 3) drawArc(t.hairColor, if (s < 0) 200f else 280f, 60f, false,
                Offset(cx + s * W * 0.165f - W * 0.09f, browY - H * 0.02f), Size(W * 0.18f, H * 0.08f), style = Stroke(bw, cap = StrokeCap.Round))
            else drawLine(t.hairColor, inner, outer, strokeWidth = bw, cap = StrokeCap.Round)
        }
        for (s in listOf(-1f, 1f)) {
            val e = Offset(cx + s * eyeDx, eyeY)
            when (t.eyeStyle) {
                1 -> {
                    drawOval(Color(0xFFF4F1EC), Offset(e.x - W * 0.055f, e.y - H * 0.025f), Size(W * 0.11f, H * 0.05f))
                    drawCircle(featureDark, radius = W * 0.028f, center = e)
                }
                2 -> {
                    drawCircle(featureDark, radius = W * 0.030f, center = Offset(e.x, e.y + H * 0.004f))
                    drawLine(line, Offset(e.x - W * 0.05f, e.y - H * 0.016f), Offset(e.x + W * 0.05f, e.y - H * 0.016f), strokeWidth = W * 0.016f, cap = StrokeCap.Round)
                }
                else -> drawCircle(featureDark, radius = W * 0.034f, center = e)
            }
        }

        // Nose
        val noseTop = y(0.50f); val noseBot = y(0.63f)
        when (t.noseStyle) {
            0 -> drawLine(line, Offset(cx + W * 0.01f, noseTop), Offset(cx + W * 0.035f, noseBot), strokeWidth = W * 0.018f, cap = StrokeCap.Round)
            1 -> {
                drawLine(line, Offset(cx, noseTop), Offset(cx, noseBot), strokeWidth = W * 0.016f, cap = StrokeCap.Round)
                drawLine(line, Offset(cx - W * 0.03f, noseBot), Offset(cx + W * 0.03f, noseBot), strokeWidth = W * 0.016f, cap = StrokeCap.Round)
            }
            2 -> {
                drawLine(line, Offset(cx, noseTop + H * 0.03f), Offset(cx, noseBot - H * 0.02f), strokeWidth = W * 0.016f, cap = StrokeCap.Round)
                drawCircle(line, radius = W * 0.014f, center = Offset(cx - W * 0.035f, noseBot))
                drawCircle(line, radius = W * 0.014f, center = Offset(cx + W * 0.035f, noseBot))
            }
            else -> drawArc(line, 270f, 160f, false, Offset(cx - W * 0.02f, noseTop), Size(W * 0.06f, noseBot - noseTop), style = Stroke(W * 0.018f, cap = StrokeCap.Round))
        }

        // Years of service: lines at the eyes and beside the mouth
        if (greying > 0.3f) {
            val crease = line.copy(alpha = 0.35f)
            for (s in listOf(-1f, 1f)) {
                val ex = cx + s * (eyeDx + W * 0.075f)
                drawLine(crease, Offset(ex, eyeY - H * 0.012f), Offset(ex + s * W * 0.035f, eyeY - H * 0.022f), strokeWidth = W * 0.01f, cap = StrokeCap.Round)
                drawLine(crease, Offset(ex, eyeY + H * 0.008f), Offset(ex + s * W * 0.035f, eyeY + H * 0.016f), strokeWidth = W * 0.01f, cap = StrokeCap.Round)
                drawLine(crease, Offset(cx + s * W * 0.085f, y(0.62f)), Offset(cx + s * W * 0.12f, y(0.74f)), strokeWidth = W * 0.012f, cap = StrokeCap.Round)
            }
        }

        // Mouth follows morale
        val mY = T + H * 0.75f
        val mHalf = W * when (t.mouthStyle) { 0 -> 0.07f; 1 -> 0.085f; else -> 0.10f }
        val mCol = featureDark.copy(alpha = 0.85f)
        val mStroke = Stroke(W * 0.02f, cap = StrokeCap.Round)
        when {
            c.morale >= 70 -> drawArc(mCol, 20f, 140f, false, Offset(cx - mHalf, mY - H * 0.04f), Size(mHalf * 2, H * 0.06f), style = mStroke)
            c.morale >= 45 -> drawLine(mCol, Offset(cx - mHalf, mY), Offset(cx + mHalf, mY), strokeWidth = W * 0.02f, cap = StrokeCap.Round)
            c.morale >= 25 -> drawArc(mCol, 205f, 130f, false, Offset(cx - mHalf, mY), Size(mHalf * 2, H * 0.03f), style = mStroke)
            else -> drawArc(mCol, 200f, 140f, false, Offset(cx - mHalf, mY), Size(mHalf * 2, H * 0.06f), style = mStroke)
        }
        if (t.freckles) listOf(-0.22f to 0.57f, -0.17f to 0.60f, -0.25f to 0.61f, 0.22f to 0.57f, 0.17f to 0.60f, 0.25f to 0.61f).forEach { (fx, fy) ->
            drawCircle(shadow.copy(alpha = 0.7f), radius = W * 0.011f, center = Offset(x(fx), y(fy)))
        }
        if (t.mole) drawCircle(featureDark.copy(alpha = 0.6f), radius = W * 0.014f, center = Offset(x(0.24f), y(0.68f)))
    }
}

private val PortraitBg = Brush.verticalGradient(listOf(Color(0xFFE9E1D0), Color(0xFFCFC3AA)))

/** A head-and-shoulders crop of the cadet's full figure, so portraits always show the current uniform. */
@Composable
fun CadetPortrait(cadet: Cadet, look: CadetLook, size: Dp, modifier: Modifier = Modifier, framed: Boolean = true) {
    Canvas(modifier.size(size)) {
        val s = this.size.width
        val clip = Path().apply { addRoundRect(RoundRect(0f, 0f, s, this@Canvas.size.height, CornerRadius(s * 0.14f))) }
        clipPath(clip) {
            drawRect(PortraitBg)
            val fw = s * 1.75f
            val fh = fw * FIGURE_ASPECT
            val box = Rect(Offset(s / 2 - fw / 2, s * 0.16f - fh * HEAD_TOP), Size(fw, fh))
            drawCadetFigure(box, cadet, look.copy(headgear = false))
        }
        if (framed) drawPath(clip, if (look.rank.isOfficer) Color(0xFFD9AE4F) else Color(0xFFB5852A), style = Stroke(width = s * if (look.rank.isOfficer) 0.045f else 0.03f))
    }
}

/** Part of the figure shown in game: from just above the plume to just below the belt, sash and hands. */
private const val VIEW_TOP = -0.045f
private const val VIEW_BOTTOM = 0.54f

/** The cadet from the waist up, as in Aegis Ops. [height] is the visible height. */
@Composable
fun CadetFigure(cadet: Cadet, look: CadetLook, height: Dp, modifier: Modifier = Modifier) {
    val span = VIEW_BOTTOM - VIEW_TOP
    Canvas(modifier.size(width = height / span / FIGURE_ASPECT, height = height)) {
        val fh = this.size.height / span
        val fw = fh / FIGURE_ASPECT
        val box = Rect(Offset((this.size.width - fw) / 2, -VIEW_TOP * fh), Size(fw, fh))
        clipRect { drawCadetFigure(box, cadet, look) }
    }
}
