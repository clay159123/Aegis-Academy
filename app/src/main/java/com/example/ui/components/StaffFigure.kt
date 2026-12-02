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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import com.example.domain.model.Cadet
import com.example.domain.model.ClassYear
import com.example.domain.model.Company
import com.example.domain.model.OfficerRank
import com.example.domain.model.OpsAwards
import com.example.domain.model.OpsBadgeShape
import com.example.domain.model.StaffMember

/*
 * The academy's officers, drawn as Aegis Ops draws its own: Officer Service Dress Blues with open lapels
 * over a white shirt and tie, gold-bordered shoulder boards carrying the rank device, gold cuff braid,
 * the gold-braided peaked cap, and the ribbons and badges of a career in the field.
 */

// Ops' Officer Service Dress Blues
private val Tunic = Color(0xFF15243D)
private val TunicShade = Color(0xFF0F1B2F)
private val Lapel = Color(0xFF0B1424)
private val Trim = Color(0xFFF0CB65)
private val OpsGold = Color(0xFFF0C64C)
private val OpsSilver = Color(0xFFEAF1FA)
private val Shirt = Color(0xFFF4F2EE)
private val Tie = Color(0xFF101722)
private val CapCrown = Color(0xFF182233)
private val DeviceOutline = Color(0xFF0A101B)

/** A stand-in cadet carrying the officer's face. */
private fun StaffMember.face() = Cadet(
    id = id, firstName = firstName, lastName = lastName, skinTone = skinTone, faceSeed = faceSeed, hometown = "",
    classYear = ClassYear.FIRSTIE, company = Company.ALPHA, leadership = 50.0, tactics = 50.0, academics = 50.0,
    fitness = 50.0, discipline = 50.0, morale = 70.0
)

/** How grey he's gone: nothing at seven years, mostly grey by thirty. */
private fun StaffMember.grey() = ((yearsService - 7) / 22f).coerceIn(0f, 0.85f)

fun DrawScope.drawStaffFigure(box: Rect, m: StaffMember, covered: Boolean) {
    val W = box.width; val H = box.height
    fun x(f: Float) = box.left + W * f
    fun y(f: Float) = box.top + H * f
    val face = m.face()
    val skin = Color(m.skinTone.argb)
    val skinShadow = Color(m.skinTone.shadowArgb)

    // ---- Tunic ----
    fun sleeve(left: Boolean): Path = Path().apply {
        if (left) {
            moveTo(x(0.215f), y(0.215f)); quadraticTo(x(0.15f), y(0.24f), x(0.155f), y(0.30f))
            lineTo(x(0.175f), y(0.47f)); lineTo(x(0.275f), y(0.47f)); lineTo(x(0.30f), y(0.27f)); close()
        } else {
            moveTo(x(0.785f), y(0.215f)); quadraticTo(x(0.85f), y(0.24f), x(0.845f), y(0.30f))
            lineTo(x(0.825f), y(0.47f)); lineTo(x(0.725f), y(0.47f)); lineTo(x(0.70f), y(0.27f)); close()
        }
    }
    val torso = Path().apply {
        moveTo(x(0.215f), y(0.215f))
        quadraticTo(x(0.30f), y(0.195f), x(0.40f), y(0.19f))
        lineTo(x(0.60f), y(0.19f))
        quadraticTo(x(0.70f), y(0.195f), x(0.785f), y(0.215f))
        lineTo(x(0.70f), y(0.30f)); lineTo(x(0.69f), y(0.47f)); lineTo(x(0.31f), y(0.47f)); lineTo(x(0.30f), y(0.30f)); close()
    }
    for (l in listOf(true, false)) drawPath(sleeve(l), if (l) Tunic else lerp(Tunic, TunicShade, 0.6f))
    drawPath(torso, Tunic)
    clipPath(torso) {
        drawRect(Brush.horizontalGradient(listOf(Color.Transparent, TunicShade.copy(alpha = 0.6f)), startX = x(0.56f), endX = x(0.80f)),
            Offset(x(0.5f), y(0.18f)), Size(W * 0.32f, H * 0.3f))
    }

    // Cuff braid: one gold band for company grade, a band and a fine line for field grade (as Ops)
    for (hx in listOf(0.225f, 0.775f)) {
        drawLine(Trim, Offset(x(hx - 0.052f), y(0.452f)), Offset(x(hx + 0.052f), y(0.452f)), strokeWidth = H * 0.005f)
        if (m.rank.fieldGrade) drawLine(Trim.copy(alpha = 0.88f), Offset(x(hx - 0.052f), y(0.443f)), Offset(x(hx + 0.052f), y(0.443f)), strokeWidth = H * 0.0025f)
    }
    // Hands
    for (hx in listOf(0.225f, 0.775f)) {
        drawOval(skin, Offset(x(hx - 0.045f), y(0.47f)), Size(W * 0.09f, H * 0.045f))
        drawOval(skinShadow.copy(alpha = 0.4f), Offset(x(hx - 0.045f), y(0.495f)), Size(W * 0.09f, H * 0.02f))
    }
    // Neck
    drawRect(skinShadow, Offset(x(0.445f), y(0.16f)), Size(W * 0.11f, H * 0.04f))

    // Shirt and tie in the open V, with a brass tie clasp
    val vee = Path().apply { moveTo(x(0.43f), y(0.19f)); lineTo(x(0.57f), y(0.19f)); lineTo(x(0.5f), y(0.30f)); close() }
    drawPath(vee, Shirt)
    drawPath(Path().apply { moveTo(x(0.43f), y(0.19f)); lineTo(x(0.5f), y(0.205f)); lineTo(x(0.465f), y(0.215f)); close() }, Color(0xFFE2DED6))
    drawPath(Path().apply { moveTo(x(0.57f), y(0.19f)); lineTo(x(0.5f), y(0.205f)); lineTo(x(0.535f), y(0.215f)); close() }, Color(0xFFE2DED6))
    drawPath(Path().apply {
        moveTo(x(0.49f), y(0.203f)); lineTo(x(0.51f), y(0.203f)); lineTo(x(0.515f), y(0.27f)); lineTo(x(0.5f), y(0.29f)); lineTo(x(0.485f), y(0.27f)); close()
    }, Tie)
    drawRect(OpsGold, Offset(x(0.482f), y(0.245f)), Size(W * 0.036f, H * 0.0035f))

    // Open lapels, notched, in the darker facing
    for (s in listOf(-1f, 1f)) {
        fun sx(f: Float) = x(0.5f + s * (f - 0.5f))
        val lapel = Path().apply {
            moveTo(sx(0.43f), y(0.19f)); lineTo(sx(0.405f), y(0.195f)); lineTo(sx(0.40f), y(0.228f))
            lineTo(sx(0.385f), y(0.233f)); lineTo(sx(0.465f), y(0.322f)); lineTo(sx(0.5f), y(0.33f)); close()
        }
        drawPath(lapel, Lapel)
        drawPath(lapel, Color.White.copy(alpha = 0.06f), style = Stroke(W * 0.004f))
    }
    // Collar brass: the Aegis crest above, the branch emblem below
    for (s in listOf(-1f, 1f)) {
        drawCircle(OpsGold, radius = W * 0.012f, center = Offset(x(0.5f + s * 0.082f), y(0.212f)))
        drawStar(Offset(x(0.5f + s * 0.082f), y(0.212f)), W * 0.0075f, Color(0xFF8A6A1C))
        drawCircle(OpsGold, radius = W * 0.013f, center = Offset(x(0.5f + s * 0.062f), y(0.255f)))
        drawEmblem(Offset(x(0.5f + s * 0.062f), y(0.255f)), W * 0.0085f, m.branch.emblem, Color(0xFF6E5216))
    }
    // Four gilt buttons below the lapels
    for (i in 0 until 4) {
        val c = Offset(x(0.5f), y(0.345f + i * 0.033f))
        drawCircle(OpsGold, radius = W * 0.015f, center = c)
        drawCircle(Color(0xFF9A7124), radius = W * 0.015f, center = c, style = Stroke(W * 0.003f))
    }
    // Pockets: flapped breast pockets and lower pockets
    for (s in listOf(-1f, 1f)) {
        val pcx = x(0.5f + s * 0.132f)
        drawRect(Lapel.copy(alpha = 0.55f), Offset(pcx - W * 0.055f, y(0.272f)), Size(W * 0.11f, H * 0.045f), style = Stroke(W * 0.004f))
        drawPath(Path().apply { moveTo(pcx - W * 0.057f, y(0.268f)); lineTo(pcx + W * 0.057f, y(0.268f)); lineTo(pcx + W * 0.057f, y(0.279f)); lineTo(pcx, y(0.284f)); lineTo(pcx - W * 0.057f, y(0.279f)); close() }, lerp(Tunic, Color.Black, 0.18f))
        drawCircle(OpsGold, radius = W * 0.007f, center = Offset(pcx, y(0.278f)))
        val lcx = x(0.5f + s * 0.115f)
        drawPath(Path().apply { moveTo(lcx - W * 0.07f, y(0.405f)); lineTo(lcx + W * 0.07f, y(0.405f)); lineTo(lcx + W * 0.07f, y(0.417f)); lineTo(lcx, y(0.422f)); lineTo(lcx - W * 0.07f, y(0.417f)); close() }, lerp(Tunic, Color.Black, 0.18f))
    }

    // Shoulder boards: the lapel facing, edged in gold, carrying the rank device
    for (s in listOf(-1f, 1f)) {
        fun sx(f: Float) = x(0.5f + s * (f - 0.5f))
        val board = Path().apply {
            moveTo(sx(0.245f), y(0.207f)); lineTo(sx(0.39f), y(0.192f)); lineTo(sx(0.395f), y(0.205f)); lineTo(sx(0.25f), y(0.222f)); close()
        }
        drawPath(board, Lapel)
        drawPath(board, Trim, style = Stroke(W * (if (m.rank.fieldGrade) 0.005f else 0.004f)))
        drawOfficerDevice(m.rank, Offset(sx(0.31f), y(0.2075f)), W * 0.075f, H * 0.014f)
    }

    // Ribbons on the left breast (viewer's right), three to a row, building upward from the pocket
    val ribbons = m.ribbons.mapNotNull { OpsAwards.ribbon(it) }
    val rw = W * 0.042f; val rh = H * 0.0055f; val gap = W * 0.0028f; val gapY = H * 0.0015f
    val baseY = y(0.262f)
    val rows = ribbons.chunked(3)
    rows.forEachIndexed { row, chunk ->
        val rowW = chunk.size * rw + (chunk.size - 1) * gap
        val left = x(0.645f) - rowW / 2
        chunk.forEachIndexed { i, a -> drawOpsRibbon(Offset(left + i * (rw + gap), baseY - (row + 1) * (rh + gapY)), Size(rw, rh), a.stripes) }
    }
    // Badges above the ribbons; the staff crest on the right breast pocket
    val above = m.badges.mapNotNull { OpsAwards.badge(it) }.filter { it.badge != OpsBadgeShape.STAFF_CREST }.take(2)
    var badgeY = baseY - rows.size * (rh + gapY) - H * 0.012f
    above.forEach { b ->
        drawOpsBadge(b.badge!!, Offset(x(0.645f), badgeY), W * 0.11f, H * 0.011f, b.colors)
        badgeY -= H * 0.018f
    }
    if ("insig_staff_crest" in m.badges) drawOpsBadge(OpsBadgeShape.STAFF_CREST, Offset(x(0.368f), y(0.297f)), W * 0.05f, H * 0.014f, listOf(0xFF111622, 0xFFF2D272, 0xFF8C2525))

    // ---- Head and cap ----
    val headW = W * 0.228f
    val headH = headW * 1.19f
    val headBox = Rect(Offset(box.center.x - headW / 2, y(HEAD_TOP)), Size(headW, headH))
    with(CadetFace) { drawHead(headBox, face, skin, skinShadow, covered, greying = m.grey()) }
    if (covered) drawOfficerCap(headBox, m.rank.fieldGrade)
}

/** Ops ribbon: equal stripes edge to edge, with a fine dark frame. */
private fun DrawScope.drawOpsRibbon(topLeft: Offset, size: Size, stripes: List<Long>) {
    val sw = size.width / stripes.size
    stripes.forEachIndexed { i, c -> drawRect(Color(c), Offset(topLeft.x + i * sw, topLeft.y), Size(sw + 0.5f, size.height)) }
    drawRect(Color.Black.copy(alpha = 0.35f), topLeft, size, style = Stroke(0.6f))
}

/** Ops officer rank devices on the shoulder board: captain's twin silver bars, oak leaves, the eagle. */
private fun DrawScope.drawOfficerDevice(rank: OfficerRank, c: Offset, boxW: Float, boxH: Float) {
    val stroke = (boxH * 0.08f).coerceIn(0.6f, 1.4f)
    when (rank) {
        OfficerRank.CPT -> {
            val barW = boxW * 0.09f; val barH = boxH * 0.9f; val spacing = boxW * 0.09f
            for (bx in listOf(c.x - spacing / 2 - barW, c.x + spacing / 2)) {
                drawRoundRect(OpsSilver, Offset(bx, c.y - barH / 2), Size(barW, barH), CornerRadius(1f))
                drawRoundRect(DeviceOutline.copy(alpha = 0.7f), Offset(bx, c.y - barH / 2), Size(barW, barH), CornerRadius(1f), style = Stroke(stroke))
            }
            drawRect(OpsSilver, Offset(c.x - spacing / 2, c.y - barH * 0.32f), Size(spacing, barH * 0.12f))
            drawRect(OpsSilver, Offset(c.x - spacing / 2, c.y + barH * 0.2f), Size(spacing, barH * 0.12f))
        }
        OfficerRank.MAJ, OfficerRank.LTC -> {
            val metal = if (rank == OfficerRank.MAJ) OpsGold else OpsSilver
            val hw = boxW * 0.16f; val hh = boxH * 0.55f
            val leaf = Path().apply {
                moveTo(c.x, c.y - hh)
                cubicTo(c.x + hw * 0.34f, c.y - hh * 0.88f, c.x + hw * 0.62f, c.y - hh * 0.60f, c.x + hw * 0.58f, c.y - hh * 0.36f)
                lineTo(c.x + hw * 0.30f, c.y - hh * 0.22f)
                cubicTo(c.x + hw * 0.96f, c.y - hh * 0.24f, c.x + hw * 1.02f, c.y + hh * 0.14f, c.x + hw * 0.88f, c.y + hh * 0.28f)
                lineTo(c.x + hw * 0.44f, c.y + hh * 0.32f)
                cubicTo(c.x + hw * 0.84f, c.y + hh * 0.42f, c.x + hw * 0.74f, c.y + hh * 0.70f, c.x + hw * 0.40f, c.y + hh * 0.70f)
                lineTo(c.x + hw * 0.10f, c.y + hh * 0.68f); lineTo(c.x + hw * 0.08f, c.y + hh * 0.96f)
                lineTo(c.x - hw * 0.08f, c.y + hh * 0.96f); lineTo(c.x - hw * 0.10f, c.y + hh * 0.68f)
                lineTo(c.x - hw * 0.40f, c.y + hh * 0.70f)
                cubicTo(c.x - hw * 0.74f, c.y + hh * 0.70f, c.x - hw * 0.84f, c.y + hh * 0.42f, c.x - hw * 0.44f, c.y + hh * 0.32f)
                lineTo(c.x - hw * 0.88f, c.y + hh * 0.28f)
                cubicTo(c.x - hw * 1.02f, c.y + hh * 0.14f, c.x - hw * 0.96f, c.y - hh * 0.24f, c.x - hw * 0.30f, c.y - hh * 0.22f)
                lineTo(c.x - hw * 0.58f, c.y - hh * 0.36f)
                cubicTo(c.x - hw * 0.62f, c.y - hh * 0.60f, c.x - hw * 0.34f, c.y - hh * 0.88f, c.x, c.y - hh)
                close()
            }
            drawPath(leaf, metal)
            drawPath(leaf, DeviceOutline.copy(alpha = 0.7f), style = Stroke(stroke, join = StrokeJoin.Round))
        }
        OfficerRank.COL -> {
            val hw = boxW * 0.24f; val hh = boxH * 0.55f
            val eagle = Path().apply {
                moveTo(c.x - hw * 0.02f, c.y - hh * 0.92f); lineTo(c.x + hw * 0.11f, c.y - hh * 0.68f); lineTo(c.x + hw * 0.12f, c.y - hh * 0.28f)
                lineTo(c.x + hw * 0.98f, c.y - hh * 0.64f); lineTo(c.x + hw * 0.86f, c.y - hh * 0.18f); lineTo(c.x + hw * 0.68f, c.y + hh * 0.06f)
                lineTo(c.x + hw * 0.42f, c.y + hh * 0.24f); lineTo(c.x + hw * 0.18f, c.y + hh * 0.26f); lineTo(c.x + hw * 0.24f, c.y + hh * 0.86f)
                lineTo(c.x, c.y + hh * 0.96f); lineTo(c.x - hw * 0.24f, c.y + hh * 0.86f); lineTo(c.x - hw * 0.18f, c.y + hh * 0.26f)
                lineTo(c.x - hw * 0.42f, c.y + hh * 0.24f); lineTo(c.x - hw * 0.68f, c.y + hh * 0.06f); lineTo(c.x - hw * 0.86f, c.y - hh * 0.18f)
                lineTo(c.x - hw * 0.98f, c.y - hh * 0.64f); lineTo(c.x - hw * 0.12f, c.y - hh * 0.28f); lineTo(c.x - hw * 0.14f, c.y - hh * 0.62f)
                lineTo(c.x - hw * 0.22f, c.y - hh * 0.68f); close()
            }
            drawPath(eagle, OpsSilver)
            drawPath(eagle, DeviceOutline.copy(alpha = 0.75f), style = Stroke(stroke, join = StrokeJoin.Round))
        }
    }
}

/** Ops skill and combat badges, simplified to read at chest size. */
private fun DrawScope.drawOpsBadge(shape: OpsBadgeShape, c: Offset, w: Float, h: Float, colors: List<Long>) {
    val silver = Color(0xFFDDE3EC)
    val gold = Color(0xFFF2D272)
    fun wings(col: Color) {
        for (s in listOf(-1f, 1f)) {
            val p = Path().apply {
                moveTo(c.x + s * w * 0.06f, c.y)
                quadraticTo(c.x + s * w * 0.28f, c.y - h * 0.9f, c.x + s * w * 0.5f, c.y - h * 0.6f)
                quadraticTo(c.x + s * w * 0.3f, c.y + h * 0.1f, c.x + s * w * 0.06f, c.y + h * 0.45f)
                close()
            }
            drawPath(p, col)
        }
    }
    fun wreath(col: Color, r: Float) {
        drawArc(col, 20f, 140f, false, Offset(c.x - r, c.y - r * 0.6f), Size(r * 2, r * 1.6f), style = Stroke(h * 0.22f, cap = StrokeCap.Round))
    }
    when (shape) {
        OpsBadgeShape.WINGS, OpsBadgeShape.SENIOR_WINGS, OpsBadgeShape.MASTER_WINGS -> {
            wings(silver)
            drawArc(silver, 180f, 180f, true, Offset(c.x - w * 0.07f, c.y - h * 0.8f), Size(w * 0.14f, h * 1.1f))
            if (shape != OpsBadgeShape.WINGS) drawStar(Offset(c.x, c.y - h * 1.15f), h * 0.45f, gold)
            if (shape == OpsBadgeShape.MASTER_WINGS) wreath(gold, h * 0.8f)
        }
        OpsBadgeShape.AIR_ASSAULT -> {
            wings(silver)
            drawRect(silver, Offset(c.x - w * 0.05f, c.y - h * 0.45f), Size(w * 0.1f, h * 0.7f))
            drawLine(silver, Offset(c.x - w * 0.12f, c.y - h * 0.65f), Offset(c.x + w * 0.12f, c.y - h * 0.65f), strokeWidth = h * 0.15f)
        }
        OpsBadgeShape.RIFLE, OpsBadgeShape.CIB -> {
            drawRect(Color(colors[0]), Offset(c.x - w * 0.42f, c.y - h * 0.45f), Size(w * 0.84f, h * 0.9f))
            drawLine(silver, Offset(c.x - w * 0.36f, c.y), Offset(c.x + w * 0.36f, c.y), strokeWidth = h * 0.22f)
            if (shape == OpsBadgeShape.CIB) wreath(silver, w * 0.32f)
        }
        OpsBadgeShape.COMBAT_MEDICAL, OpsBadgeShape.MEDICAL -> {
            drawRect(Color(colors[0]), Offset(c.x - w * 0.3f, c.y - h * 0.45f), Size(w * 0.6f, h * 0.9f))
            drawRect(Color(colors[1]), Offset(c.x - h * 0.12f, c.y - h * 0.4f), Size(h * 0.24f, h * 0.8f))
            drawRect(Color(colors[1]), Offset(c.x - h * 0.4f, c.y - h * 0.12f), Size(h * 0.8f, h * 0.24f))
            if (shape == OpsBadgeShape.COMBAT_MEDICAL) wreath(silver, w * 0.3f)
        }
        OpsBadgeShape.CAB -> {
            drawStar(Offset(c.x, c.y - h * 0.1f), h * 0.6f, silver)
            wreath(silver, w * 0.22f)
        }
        OpsBadgeShape.EOD -> {
            drawCircle(silver, radius = h * 0.5f, center = Offset(c.x, c.y))
            drawLine(silver, Offset(c.x, c.y - h * 0.4f), Offset(c.x, c.y - h * 1.0f), strokeWidth = h * 0.2f)
            wreath(silver, w * 0.24f)
        }
        OpsBadgeShape.TORCH -> {
            drawRect(gold, Offset(c.x - h * 0.12f, c.y - h * 0.2f), Size(h * 0.24f, h * 0.9f))
            drawCircle(Color(0xFF8C2D2D), radius = h * 0.35f, center = Offset(c.x, c.y - h * 0.45f))
            wings(gold)
        }
        OpsBadgeShape.STAFF_CREST -> {
            val s = Path().apply {
                moveTo(c.x - w * 0.45f, c.y - h * 0.6f); lineTo(c.x + w * 0.45f, c.y - h * 0.6f); lineTo(c.x + w * 0.45f, c.y + h * 0.1f)
                quadraticTo(c.x + w * 0.4f, c.y + h * 0.6f, c.x, c.y + h * 0.85f); quadraticTo(c.x - w * 0.4f, c.y + h * 0.6f, c.x - w * 0.45f, c.y + h * 0.1f); close()
            }
            drawPath(s, Color(colors[0]))
            drawPath(s, gold, style = Stroke(h * 0.12f))
            drawStar(Offset(c.x, c.y - h * 0.05f), h * 0.32f, gold)
        }
    }
}

/** Ops officer's peaked cap: dark crown, gold chin cord, black visor, gold oak leaves for field grade. */
private fun DrawScope.drawOfficerCap(head: Rect, fieldGrade: Boolean) {
    val hw = head.width; val hh = head.height; val cx = head.center.x
    val brow = head.top + hh * 0.30f
    drawOval(CapCrown, Offset(cx - hw * 0.64f, brow - hh * 0.36f), Size(hw * 1.28f, hh * 0.24f))
    drawRect(CapCrown, Offset(cx - hw * 0.48f, brow - hh * 0.18f), Size(hw * 0.96f, hh * 0.18f))
    drawRect(lerp(CapCrown, Color.Black, 0.3f), Offset(cx - hw * 0.48f, brow - hh * 0.18f), Size(hw * 0.96f, hh * 0.045f))
    // Gold chin cord and the Aegis cap badge
    drawLine(Trim, Offset(cx - hw * 0.46f, brow - hh * 0.035f), Offset(cx + hw * 0.46f, brow - hh * 0.035f), strokeWidth = hh * 0.03f)
    drawCircle(OpsGold, radius = hw * 0.09f, center = Offset(cx, brow - hh * 0.16f))
    drawStar(Offset(cx, brow - hh * 0.16f), hw * 0.055f, Color(0xFF8A6A1C))
    // Visor, with gold oak leaves for majors and above
    drawArc(Color(0xFF0E0F12), 0f, 180f, true, Offset(cx - hw * 0.46f, brow - hh * 0.06f), Size(hw * 0.92f, hh * 0.16f))
    if (fieldGrade) for (s in listOf(-1f, 1f)) for (i in 0..2) {
        drawOval(OpsGold, Offset(cx + s * hw * (0.08f + i * 0.11f) - hw * 0.04f, brow + hh * 0.005f), Size(hw * 0.08f, hh * 0.03f))
    }
}

/** An officer from the waist up, as the cadets are drawn. */
@Composable
fun StaffFigure(m: StaffMember, height: Dp, modifier: Modifier = Modifier, covered: Boolean = true) {
    val span = 0.54f + 0.045f
    Canvas(modifier.size(width = height / span / FIGURE_ASPECT, height = height)) {
        val fh = this.size.height / span
        val fw = fh / FIGURE_ASPECT
        val box = Rect(Offset((this.size.width - fw) / 2, 0.045f * fh), Size(fw, fh))
        clipRect { drawStaffFigure(box, m, covered) }
    }
}

/** Head and shoulders in a framed square, bareheaded. */
@Composable
fun StaffPortrait(m: StaffMember, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val s = this.size.width
        val clip = Path().apply { addRoundRect(RoundRect(0f, 0f, s, this@Canvas.size.height, CornerRadius(s * 0.14f))) }
        clipPath(clip) {
            drawRect(Brush.verticalGradient(listOf(Color(0xFFDCE2EA), Color(0xFFB9C3D0))))
            val fw = s * 1.75f
            val fh = fw * FIGURE_ASPECT
            drawStaffFigure(Rect(Offset(s / 2 - fw / 2, s * 0.16f - fh * HEAD_TOP), Size(fw, fh)), m, covered = false)
        }
        drawPath(clip, Trim, style = Stroke(width = s * 0.035f))
    }
}
