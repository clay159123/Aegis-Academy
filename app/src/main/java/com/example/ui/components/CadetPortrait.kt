package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.Cadet
import com.example.domain.model.ClassYear
import com.example.domain.model.Gender
import kotlin.math.abs

/**
 * Cadet head-and-shoulders portraits. Faces follow the Aegis Ops style (fixed from the cadet's seed;
 * the mouth follows morale) and wear a first-pass Aegis Academy dress tunic: granite-gray coat, crimson
 * standing collar, brass buttons, and shoulder boards that show class year. The full Uniform Studio will
 * replace the tunic drawing later.
 */
object CadetFace {
    enum class HeadShape { OVAL, ROUND, SQUARE, LONG, HEART }
    enum class Hair { BUZZ, HIGH_AND_TIGHT, CREW, SIDE_PART, FLAT_TOP, BUN, LOW_BUN, PIXIE, BRAIDED_BUN }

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

    private class Seq(seed: Int) {
        private var s = seed.toLong() xor 0x5DEECE66DL
        fun next(n: Int): Int {
            s = (s * 6364136223846793005L + 1442695040888963407L)
            return abs((s ushr 33).toInt()) % n
        }
        fun chance(pct: Int) = next(100) < pct
    }

    private fun pick(r: Seq, options: List<Hair>, weights: List<Int>): Hair {
        var roll = r.next(weights.sum())
        var i = 0
        while (roll >= weights[i]) { roll -= weights[i]; i++ }
        return options[i]
    }

    fun traits(c: Cadet): Traits {
        val r = Seq(c.id.hashCode() * 31 + c.faceSeed * 7919)
        val dark = c.skinTone.ordinal >= 3
        val light = c.skinTone.ordinal <= 1
        val palette = if (dark) DARK_HAIR else ANY_HAIR
        val hair = if (c.gender == Gender.FEMALE)
            pick(r, listOf(Hair.BUN, Hair.LOW_BUN, Hair.PIXIE, Hair.BRAIDED_BUN), listOf(40, 25, 15, if (dark) 30 else 8))
        else pick(r, listOf(Hair.BUZZ, Hair.HIGH_AND_TIGHT, Hair.CREW, Hair.SIDE_PART, Hair.FLAT_TOP), listOf(20, 24, 26, 22, 8))
        return Traits(
            head = HeadShape.entries[r.next(5)],
            earScale = 0.85f + r.next(4) * 0.1f,
            browStyle = r.next(4),
            eyeStyle = r.next(4),
            noseStyle = r.next(4),
            mouthStyle = r.next(3),
            hair = hair,
            hairColor = Color(palette[r.next(palette.size)]),
            freckles = light && r.chance(25),
            mole = r.chance(12)
        )
    }

    /** Draws hair behind the head (buns sit behind). Call before [drawHead]. */
    fun DrawScope.drawHairBack(box: Rect, t: Traits) {
        val W = box.width; val H = box.height; val cx = box.center.x
        when (t.hair) {
            Hair.BUN, Hair.BRAIDED_BUN -> drawCircle(t.hairColor, radius = W * 0.2f, center = Offset(cx, box.top + H * 0.02f))
            Hair.LOW_BUN -> drawOval(t.hairColor, Offset(cx + W * 0.28f, box.top + H * 0.34f), Size(W * 0.3f, H * 0.26f))
            else -> Unit
        }
    }

    fun DrawScope.drawHead(box: Rect, c: Cadet, skin: Color, shadow: Color) {
        val t = traits(c)
        val W = box.width; val H = box.height; val cx = box.center.x; val T = box.top
        fun x(f: Float) = cx + W * f
        fun y(f: Float) = T + H * f
        val line = shadow.copy(alpha = 0.95f)
        val featureDark = Color(0xFF241C18)

        drawHairBack(box, t)

        // Ears
        val earH = H * 0.24f * t.earScale
        val earW = W * 0.11f * t.earScale
        drawOval(shadow, Offset(x(-0.5f) - earW * 0.45f, y(0.42f)), Size(earW, earH))
        drawOval(shadow, Offset(x(0.5f) - earW * 0.55f, y(0.42f)), Size(earW, earH))

        // Head and jaw
        val (jawHalf, jawY, chinHalf) = when (t.head) {
            HeadShape.OVAL -> Triple(0.44f, 0.80f, 0.20f)
            HeadShape.ROUND -> Triple(0.48f, 0.78f, 0.27f)
            HeadShape.SQUARE -> Triple(0.47f, 0.86f, 0.30f)
            HeadShape.LONG -> Triple(0.40f, 0.84f, 0.17f)
            HeadShape.HEART -> Triple(0.38f, 0.78f, 0.11f)
        }.let { (j, jy, ch) -> if (c.gender == Gender.FEMALE) Triple(j - 0.03f, jy - 0.02f, ch - 0.03f) else Triple(j, jy, ch) }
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

        // Hair on top
        val hairCol = t.hairColor
        val short = t.hair == Hair.BUZZ || t.hair == Hair.HIGH_AND_TIGHT
        val sideW = if (short) 0.05f else 0.08f
        // Sideburns: start where the skull curve meets the sides so nothing pokes above the head
        drawRect(hairCol, Offset(x(-0.5f) + W * 0.01f, y(0.28f)), Size(W * sideW, H * 0.16f))
        drawRect(hairCol, Offset(x(0.5f) - W * (0.01f + sideW), y(0.28f)), Size(W * sideW, H * 0.16f))
        val crown = when (t.hair) {
            Hair.BUZZ -> 0.18f; Hair.HIGH_AND_TIGHT -> 0.20f; Hair.FLAT_TOP -> 0.26f
            Hair.BUN, Hair.LOW_BUN, Hair.BRAIDED_BUN -> 0.27f; Hair.PIXIE -> 0.30f; else -> 0.24f
        }
        val crownPath = Path().apply {
            moveTo(box.left + W * 0.04f, y(0.34f))
            arcTo(Rect(box.left, T - H * if (t.hair == Hair.FLAT_TOP) 0.06f else 0f, box.right, T + H * 0.9f), 180f, 180f, false)
            lineTo(box.right - W * 0.04f, y(0.34f))
            quadraticTo(cx, y(0.06f + crown), box.left + W * 0.04f, y(0.34f))
            close()
        }
        drawPath(crownPath, if (short) hairCol.copy(alpha = 0.75f) else hairCol)
        when (t.hair) {
            Hair.SIDE_PART -> drawLine(skin.copy(alpha = 0.6f), Offset(x(-0.18f), y(0.03f)), Offset(x(-0.24f), y(0.22f)), strokeWidth = W * 0.015f)
            Hair.BUN, Hair.LOW_BUN, Hair.BRAIDED_BUN -> {
                // Hair swept smoothly back: a few comb lines
                for (i in -1..1) drawLine(Color.White.copy(alpha = 0.10f), Offset(x(i * 0.14f), y(0.06f)), Offset(x(i * 0.22f), y(0.26f)), strokeWidth = W * 0.012f)
                if (t.hair == Hair.BRAIDED_BUN) for (i in 0..2) drawCircle(Color.Black.copy(alpha = 0.18f), radius = W * 0.05f, center = Offset(cx + (i - 1) * W * 0.09f, T + H * 0.02f), style = Stroke(W * 0.012f))
            }
            Hair.PIXIE -> drawArc(hairCol, 160f, 80f, true, Offset(x(-0.46f), y(0.12f)), Size(W * 0.5f, H * 0.3f))
            else -> Unit
        }

        // Brows and eyes
        val eyeY = y(0.47f)
        val eyeDx = W * if (t.eyeStyle == 3) 0.19f else 0.165f
        val browY = y(0.385f)
        val bw = W * (if (t.browStyle == 1) 0.035f else 0.022f) * if (c.gender == Gender.FEMALE) 0.8f else 1f
        for (s in listOf(-1f, 1f)) {
            val inner = Offset(cx + s * W * 0.08f, browY + if (t.browStyle == 2) H * 0.01f else 0f)
            val outer = Offset(cx + s * W * 0.25f, browY - if (t.browStyle == 2) H * 0.02f else 0f)
            if (t.browStyle == 3) drawArc(hairCol, if (s < 0) 200f else 280f, 60f, false,
                Offset(cx + s * W * 0.165f - W * 0.09f, browY - H * 0.02f), Size(W * 0.18f, H * 0.08f), style = Stroke(bw, cap = StrokeCap.Round))
            else drawLine(hairCol, inner, outer, strokeWidth = bw, cap = StrokeCap.Round)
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
            if (c.gender == Gender.FEMALE) drawLine(featureDark, Offset(e.x + s * W * 0.03f, e.y - H * 0.02f), Offset(e.x + s * W * 0.06f, e.y - H * 0.035f), strokeWidth = W * 0.012f, cap = StrokeCap.Round)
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

        // Mouth follows morale
        val mY = T + H * 0.75f
        val mHalf = W * when (t.mouthStyle) { 0 -> 0.07f; 1 -> 0.085f; else -> 0.10f }
        val mCol = if (c.gender == Gender.FEMALE) Color(0xFF7A3A36) else featureDark.copy(alpha = 0.85f)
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

private val TunicGray = Color(0xFF4A5261)
private val TunicShade = Color(0xFF3A414E)
private val CollarCrimson = Color(0xFF8C1D28)
private val BrassButton = Color(0xFFD9AE4F)
private val BrassDark = Color(0xFF9A7124)

/** Draws the bust: tunic, collar, buttons and class-year shoulder boards. */
fun DrawScope.drawCadetBust(c: Cadet, holdsBillet: Boolean) {
    val W = size.width; val H = size.height
    val skin = Color(c.skinTone.argb)
    val shadow = Color(c.skinTone.shadowArgb)
    val cx = W / 2

    // Shoulders and tunic
    val shoulderY = H * 0.78f
    val tunic = Path().apply {
        moveTo(W * 0.02f, H)
        lineTo(W * 0.06f, shoulderY + H * 0.05f)
        quadraticTo(W * 0.12f, shoulderY - H * 0.03f, W * 0.34f, shoulderY - H * 0.06f)
        lineTo(W * 0.66f, shoulderY - H * 0.06f)
        quadraticTo(W * 0.88f, shoulderY - H * 0.03f, W * 0.94f, shoulderY + H * 0.05f)
        lineTo(W * 0.98f, H)
        close()
    }
    drawPath(tunic, TunicGray)
    // Neck
    drawRect(shadow, Offset(cx - W * 0.09f, H * 0.58f), Size(W * 0.18f, H * 0.16f))
    // Standing crimson collar with brass piping
    val collar = Path().apply {
        moveTo(cx - W * 0.16f, shoulderY - H * 0.06f)
        lineTo(cx - W * 0.13f, H * 0.66f)
        lineTo(cx + W * 0.13f, H * 0.66f)
        lineTo(cx + W * 0.16f, shoulderY - H * 0.06f)
        lineTo(cx, shoulderY + H * 0.02f)
        close()
    }
    drawPath(collar, CollarCrimson)
    drawLine(BrassButton, Offset(cx - W * 0.13f, H * 0.66f), Offset(cx + W * 0.13f, H * 0.66f), strokeWidth = W * 0.012f)
    // Placket and brass buttons
    drawLine(TunicShade, Offset(cx, shoulderY + H * 0.02f), Offset(cx, H), strokeWidth = W * 0.012f)
    for (i in 0..2) drawCircle(BrassButton, radius = W * 0.018f, center = Offset(cx, shoulderY + H * (0.07f + i * 0.07f)))
    // Shoulder boards: crimson with brass class stripes
    for (s in listOf(-1f, 1f)) {
        val bx = cx + s * W * 0.27f - W * 0.09f
        val by = shoulderY - H * 0.045f
        drawRoundRect(if (holdsBillet) BrassDark else CollarCrimson, Offset(bx, by), Size(W * 0.18f, H * 0.04f), CornerRadius(W * 0.02f))
        repeat(c.classYear.stripes) { i ->
            val sx = bx + W * (0.04f + i * 0.045f)
            drawLine(BrassButton, Offset(sx, by + H * 0.007f), Offset(sx, by + H * 0.033f), strokeWidth = W * 0.016f)
        }
        if (c.classYear == ClassYear.PLEBE) drawCircle(BrassButton, radius = W * 0.012f, center = Offset(bx + W * 0.09f, by + H * 0.02f))
    }

    // Head
    val headW = W * 0.42f
    val headH = H * 0.5f
    val box = Rect(cx - headW / 2, H * 0.14f, cx + headW / 2, H * 0.14f + headH)
    with(CadetFace) { drawHead(box, c, skin, shadow) }
}

@Composable
fun CadetPortrait(cadet: Cadet, size: Dp, modifier: Modifier = Modifier, holdsBillet: Boolean = false, framed: Boolean = true) {
    val bg = remember { Brush.verticalGradient(listOf(Color(0xFFE9E1D0), Color(0xFFCFC3AA))) }
    Canvas(modifier.size(size)) {
        val clip = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, 0f, this@Canvas.size.width, this@Canvas.size.height, CornerRadius(this@Canvas.size.width * 0.14f))) }
        clipPath(clip) {
            drawRect(bg)
            drawCadetBust(cadet, holdsBillet)
        }
        if (framed) drawPath(clip, Color(0xFFB5852A), style = Stroke(width = this.size.width * 0.03f))
    }
}
