package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.example.domain.model.Building
import com.example.domain.model.Semester

/** Campus map units: the grounds are drawn in a 200 x 330 grid scaled to the card width. */
const val CAMPUS_W = 200f
const val CAMPUS_H = 330f

/** A fixed plot on the campus map, in map units. */
data class CampusPlot(val building: Building, val x: Float, val y: Float, val w: Float, val h: Float)

/**
 * River along the north edge, the Superintendent's Hall at the head of the grounds, the Parade Plain at the
 * center between Barracks and Mess Hall, support buildings below, then the Gymnasium and the ranges by the
 * south wall and the Main Gate.
 */
val CAMPUS_PLOTS = listOf(
    CampusPlot(Building.ACADEMIC_HALL, 8f, 28f, 58f, 60f),
    CampusPlot(Building.SUPERINTENDENTS_HALL, 71f, 28f, 58f, 60f),
    CampusPlot(Building.HERITAGE_HALL, 134f, 28f, 58f, 60f),
    CampusPlot(Building.BARRACKS, 8f, 94f, 50f, 80f),
    CampusPlot(Building.PARADE_PLAIN, 63f, 94f, 74f, 80f),
    CampusPlot(Building.MESS_HALL, 142f, 94f, 50f, 80f),
    CampusPlot(Building.TACTICS_CENTER, 8f, 180f, 58f, 60f),
    CampusPlot(Building.QUARTERMASTER, 71f, 180f, 58f, 60f),
    CampusPlot(Building.INFIRMARY, 134f, 180f, 58f, 60f),
    CampusPlot(Building.GYMNASIUM, 8f, 246f, 70f, 62f),
    CampusPlot(Building.FIELD_TRAINING, 83f, 246f, 109f, 62f)
)

/** Three-quarter view campus art: every structure shows its roof and front wall and casts a shadow to the right. */
object CampusArt {
    // Palette
    private val Limestone = Color(0xFFD9CFBC)
    private val LimestoneDark = Color(0xFFB9AE98)
    private val Marble = Color(0xFFEDE8DC)
    private val Column = Color(0xFFF7F4EC)
    private val Slate = Color(0xFF4C5563)
    private val SlateLight = Color(0xFF66707F)
    private val Verdigris = Color(0xFF6FA394)
    private val Glass = Color(0xFF34404F)
    private val GlassLit = Color(0xFFE8C97A)
    private val Door = Color(0xFF4A3426)
    private val Gravel = Color(0xFFCBBF9F)
    private val Dirt = Color(0xFF9C8460)
    private val Water = Color(0xFF4F7C93)
    private val Shadow = Color(0xFF1E2418)
    private val Crimson = Color(0xFF8C1D28)
    private val Brass = Color(0xFFD9AE4F)
    private val Wood = Color(0xFF7A5A3C)

    // Each building's own stone or brick
    private val Sandstone = Color(0xFFD8B98F)
    private val Ivory = Color(0xFFE8E2D2)
    private val Granite = Color(0xFFA9A79F)
    private val Brick = Color(0xFFA65A44)
    private val BrickDark = Color(0xFF8F5A43)
    private val BlueStone = Color(0xFFB3B8B4)
    private val Whitewash = Color(0xFFF1EEE6)
    private val Shutter = Color(0xFF4F7A5A)
    private val TanBrick = Color(0xFFC49A6C)
    /** Tier 4 marble keeps a hint of the building's own stone. */
    private fun marble(of: Color) = lerp(Marble, of, 0.3f)

    fun grass(sem: Semester) = if (sem == Semester.FALL) Color(0xFF7A8450) else Color(0xFF68874A)
    private fun grassDark(sem: Semester) = lerp(grass(sem), Color.Black, 0.18f)

    private fun lighter(c: Color, f: Float = 0.18f) = lerp(c, Color.White, f)
    private fun darker(c: Color, f: Float = 0.2f) = lerp(c, Color.Black, f)

    /** A plot's drawing frame: plot-local map units to pixels. */
    class Lot(val rect: Rect, val u: Float) {
        fun x(v: Float) = rect.left + v * u
        fun y(v: Float) = rect.top + v * u
        fun o(px: Float, py: Float) = Offset(x(px), y(py))
        val w get() = rect.width / u
        val h get() = rect.height / u
        /** Ground line for the main building's front wall (leaves room for the label). */
        val base get() = h - 12f
    }

    // ---------- The grounds ----------

    /** Walks: one in front of every row, side walks along the walls joining them, and the gate path. */
    private val WALK_ROWS = listOf(88f, 174f, 240f, 309f)

    fun DrawScope.drawGrounds(u: Float, sem: Semester) {
        drawRect(grass(sem))
        // River and the far bank (Kestrel Air Institute's side)
        drawRect(Color(0xFF708A55), Offset.Zero, Size(CAMPUS_W * u, 7f * u))
        drawRect(Water, Offset(0f, 7f * u), Size(CAMPUS_W * u, 11f * u))
        for (i in 0 until 9) drawLine(lighter(Water, 0.25f), Offset((8f + i * 22f) * u, (11f + (i % 2) * 3f) * u), Offset((16f + i * 22f) * u, (11f + (i % 2) * 3f) * u), strokeWidth = 0.6f * u, cap = StrokeCap.Round)
        drawRect(LimestoneDark, Offset(2f * u, 21f * u), Size(196f * u, 306f * u), style = Stroke(2.2f * u))
        // Walk network
        WALK_ROWS.forEach { y -> drawRect(Gravel, Offset(3.5f * u, y * u), Size(193f * u, 5f * u)) }
        drawRect(Gravel, Offset(3.5f * u, 88f * u), Size(4f * u, 226f * u))
        drawRect(Gravel, Offset(192.5f * u, 88f * u), Size(4f * u, 226f * u))
        drawRect(Gravel, Offset(96.5f * u, 309f * u), Size(7f * u, 21f * u))
        // Main Gate: two stone piers and an iron arch
        val gx = 100f
        for (s in listOf(-1f, 1f)) {
            drawRect(Limestone, Offset((gx + s * 10f - 2.5f) * u, 315f * u), Size(5f * u, 10f * u))
            drawRect(darker(Limestone, 0.15f), Offset((gx + s * 10f - 3f) * u, 314f * u), Size(6f * u, 2f * u))
            drawCircle(Brass, radius = 1.2f * u, center = Offset((gx + s * 10f) * u, 313f * u))
        }
        drawArc(Color(0xFF2B2B2E), 180f, 180f, false, Offset((gx - 8f) * u, 313f * u), Size(16f * u, 8f * u), style = Stroke(0.8f * u))
        // Trees, colored by the semester
        val leaves = if (sem == Semester.FALL) listOf(Color(0xFFC0642B), Color(0xFFD99A2B), Color(0xFF9E3F22), Color(0xFF7C7A2E))
            else listOf(Color(0xFF3F6B35), Color(0xFF4E7D3D), Color(0xFF365E2E), Color(0xFFE3B8C2))
        val trees = listOf(12f to 26f, 60f to 26f, 140f to 26f, 188f to 26f, 30f to 322f, 70f to 322f, 130f to 322f, 170f to 322f)
        trees.forEachIndexed { i, (tx, ty) -> tree(Offset(tx * u, ty * u), u, leaves[i % leaves.size]) }
    }

    private fun DrawScope.tree(c: Offset, u: Float, leaf: Color) {
        drawOval(Shadow.copy(alpha = 0.22f), Offset(c.x - 1f * u, c.y - 0.5f * u), Size(6f * u, 2f * u))
        drawRect(Wood, Offset(c.x - 0.5f * u, c.y - 3f * u), Size(1f * u, 3f * u))
        drawCircle(leaf, radius = 3.2f * u, center = Offset(c.x, c.y - 5f * u))
        drawCircle(lighter(leaf, 0.2f), radius = 1.4f * u, center = Offset(c.x - 1f * u, c.y - 6.2f * u))
    }

    // ---------- Structure helpers ----------

    private fun DrawScope.shadow(l: Lot, x: Float, base: Float, w: Float, d: Float, h: Float) {
        val sh = (h * 0.4f).coerceAtLeast(1.5f)
        val p = Path().apply {
            moveTo(l.x(x + w), l.y(base)); lineTo(l.x(x + w + sh), l.y(base - sh * 0.35f))
            lineTo(l.x(x + w + sh), l.y(base - d - sh * 0.35f)); lineTo(l.x(x + w), l.y(base - d)); close()
        }
        drawPath(p, Shadow.copy(alpha = 0.26f))
    }

    enum class Roof { GABLE, STEEP, FLAT, CRENELLATED, ARCH }

    /** A building block: roof above, front wall below. Returns the front wall in pixels. */
    private fun DrawScope.block(l: Lot, x: Float, base: Float, w: Float, d: Float, h: Float, wall: Color, roof: Roof, roofColor: Color = Slate, coursing: Boolean = true): Rect {
        shadow(l, x, base, w, d, h)
        val front = Rect(l.o(x, base - h), Size(w * l.u, h * l.u))
        when (roof) {
            Roof.GABLE, Roof.STEEP -> {
                val rise = if (roof == Roof.STEEP) d * 1.5f else d
                drawRect(lighter(roofColor, 0.14f), l.o(x - 0.8f, base - h - rise), Size((w + 1.6f) * l.u, rise * 0.5f * l.u))
                drawRect(roofColor, l.o(x - 0.8f, base - h - rise * 0.5f), Size((w + 1.6f) * l.u, (rise * 0.5f + 0.8f) * l.u))
                drawLine(darker(roofColor, 0.35f), l.o(x - 0.8f, base - h - rise * 0.5f), l.o(x + w + 0.8f, base - h - rise * 0.5f), strokeWidth = 0.5f * l.u)
                drawRect(wall, front.topLeft, front.size)
            }
            Roof.FLAT, Roof.CRENELLATED -> {
                drawRect(darker(wall, 0.1f), l.o(x, base - h - d), Size(w * l.u, d * l.u))
                drawRect(lighter(wall, 0.2f), l.o(x, base - h - d), Size(w * l.u, d * l.u), style = Stroke(0.5f * l.u))
                drawRect(wall, front.topLeft, front.size)
                if (roof == Roof.CRENELLATED) {
                    val n = (w / 3.2f).toInt().coerceAtLeast(3)
                    val mw = w / (n * 2 - 1)
                    for (i in 0 until n) drawRect(wall, l.o(x + i * 2 * mw, base - h - 1.8f), Size(mw * l.u, 1.8f * l.u))
                }
            }
            Roof.ARCH -> {
                // A barrel roof: the arch outline repeated behind and above, the band between them is the roof
                val top = base - h * 1.35f
                fun arch(dy: Float) = Path().apply {
                    moveTo(l.x(x), l.y(base - dy)); lineTo(l.x(x), l.y(base - h * 0.55f - dy))
                    cubicTo(l.x(x), l.y(top - h * 0.12f - dy), l.x(x + w), l.y(top - h * 0.12f - dy), l.x(x + w), l.y(base - h * 0.55f - dy))
                    lineTo(l.x(x + w), l.y(base - dy)); close()
                }
                drawPath(arch(d), roofColor)
                for (i in 1 until 5) drawPath(arch(d * i / 5f), lighter(roofColor, 0.06f * (i % 2)), style = Stroke(0.25f * l.u))
                drawPath(arch(d * 0.55f), lighter(roofColor, 0.12f))
                val endWall = arch(0f)
                drawPath(endWall, wall)
                drawPath(endWall, darker(wall, 0.3f), style = Stroke(0.4f * l.u))
                return front
            }
        }
        if (coursing) for (i in 1 until (h / 3f).toInt()) drawLine(darker(wall, 0.08f), l.o(x, base - i * 3f), l.o(x + w, base - i * 3f), strokeWidth = 0.2f * l.u)
        drawRect(darker(wall, 0.25f), front.topLeft, front.size, style = Stroke(0.35f * l.u))
        return front
    }

    enum class Win { SQUARE, ARCHED, POINTED, TALL }

    private fun DrawScope.windows(l: Lot, front: Rect, cols: Int, rows: Int, style: Win = Win.SQUARE, skipCenter: Boolean = true, shutters: Color? = null) {
        val u = l.u
        val ww = (if (style == Win.TALL) 1.8f else 2.2f) * u
        val wh = (if (style == Win.TALL) 5f else 3f) * u
        val gapX = (front.width - cols * ww) / (cols + 1)
        val rowH = front.height / (rows + 0.5f)
        for (r in 0 until rows) for (c in 0 until cols) {
            if (skipCenter && r == rows - 1 && cols % 2 == 1 && c == cols / 2) continue
            val left = front.left + gapX + c * (ww + gapX)
            val top = front.top + rowH * (r + 0.4f)
            val glass = if ((r * 3 + c) % 5 == 0) GlassLit else Glass
            drawRect(glass, Offset(left, top), Size(ww, wh))
            when (style) {
                Win.ARCHED, Win.TALL -> drawArc(glass, 180f, 180f, true, Offset(left, top - ww / 2), Size(ww, ww))
                Win.POINTED -> drawPath(Path().apply { moveTo(left, top); lineTo(left + ww / 2, top - ww * 0.9f); lineTo(left + ww, top); close() }, glass)
                Win.SQUARE -> Unit
            }
            if (shutters != null) {
                drawRect(shutters, Offset(left - 0.8f * u, top), Size(0.7f * u, wh))
                drawRect(shutters, Offset(left + ww + 0.1f * u, top), Size(0.7f * u, wh))
            }
        }
    }

    private fun DrawScope.door(l: Lot, front: Rect, w: Float = 3f, h: Float = 5f, color: Color = Door, cx: Float = front.center.x) {
        drawRect(color, Offset(cx - w * l.u / 2, front.bottom - h * l.u), Size(w * l.u, h * l.u))
        drawArc(color, 180f, 180f, true, Offset(cx - w * l.u / 2, front.bottom - h * l.u - w * l.u / 2), Size(w * l.u, w * l.u))
    }

    /** Gravel path from a door to the walk in front of the row. */
    private fun DrawScope.walkTo(l: Lot, x: Float, w: Float = 3f) {
        drawRect(Gravel, l.o(x - w / 2, l.base), Size(w * l.u, (l.h - l.base + 0.5f) * l.u))
    }

    private fun DrawScope.flag(l: Lot, x: Float, top: Float, h: Float = 9f) {
        drawLine(Color(0xFFDADADA), l.o(x, top + h), l.o(x, top), strokeWidth = 0.4f * l.u)
        drawRect(Crimson, l.o(x, top), Size(4f * l.u, 2.6f * l.u))
        drawCircle(Brass, radius = 0.5f * l.u, center = l.o(x + 2f, top + 1.3f))
    }

    private fun DrawScope.chimney(l: Lot, x: Float, top: Float, color: Color) {
        drawRect(color, l.o(x, top), Size(2.2f * l.u, 5f * l.u))
        drawRect(darker(color, 0.3f), l.o(x - 0.3f, top), Size(2.8f * l.u, 0.8f * l.u))
    }

    private fun DrawScope.buttresses(l: Lot, front: Rect, n: Int, color: Color) {
        for (i in 0..n) {
            val bx = front.left + i * front.width / n - 0.6f * l.u
            drawRect(darker(color, 0.12f), Offset(bx, front.top + front.height * 0.15f), Size(1.2f * l.u, front.height * 0.85f))
        }
    }

    private fun DrawScope.clockFace(c: Offset, r: Float) {
        drawCircle(Column, radius = r, center = c)
        drawCircle(darker(Column, 0.35f), radius = r, center = c, style = Stroke(r * 0.12f))
        drawLine(Color.Black, c, Offset(c.x, c.y - r * 0.7f), strokeWidth = r * 0.12f)
        drawLine(Color.Black, c, Offset(c.x + r * 0.5f, c.y), strokeWidth = r * 0.12f)
    }

    enum class Cap { CRENEL, SPIRE, PYRAMID, DECK }

    /** A tower rising from [base]; returns its front. */
    private fun DrawScope.tower(l: Lot, cx: Float, base: Float, w: Float, h: Float, wall: Color, cap: Cap, clock: Boolean = false): Rect {
        val f = block(l, cx - w / 2, base, w, 3.5f, h, wall, if (cap == Cap.CRENEL) Roof.CRENELLATED else Roof.FLAT)
        when (cap) {
            Cap.SPIRE -> drawPath(Path().apply { moveTo(l.x(cx - w / 2 - 0.5f), l.y(base - h - 2f)); lineTo(l.x(cx), l.y(base - h - w * 2.2f)); lineTo(l.x(cx + w / 2 + 0.5f), l.y(base - h - 2f)); close() }, Slate)
            Cap.PYRAMID -> drawPath(Path().apply { moveTo(l.x(cx - w / 2 - 0.6f), l.y(base - h - 2f)); lineTo(l.x(cx), l.y(base - h - w)); lineTo(l.x(cx + w / 2 + 0.6f), l.y(base - h - 2f)); close() }, Slate)
            Cap.DECK -> {
                for (i in 0..4) drawLine(Color(0xFF3A3A3A), l.o(cx - w / 2 + i * w / 4, base - h - 3.5f), l.o(cx - w / 2 + i * w / 4, base - h - 5.5f), strokeWidth = 0.3f * l.u)
                drawLine(Color(0xFF3A3A3A), l.o(cx - w / 2, base - h - 5.5f), l.o(cx + w / 2, base - h - 5.5f), strokeWidth = 0.3f * l.u)
            }
            Cap.CRENEL -> Unit
        }
        if (clock) clockFace(Offset(f.center.x, f.top + w * 0.55f * l.u), w * 0.32f * l.u)
        else windows(l, Rect(f.left, f.top + 1.5f * l.u, f.right, f.bottom - 1.5f * l.u), 1, (h / 9f).toInt().coerceAtLeast(1), Win.ARCHED, skipCenter = false)
        return f
    }

    private fun DrawScope.dome(l: Lot, cx: Float, top: Float, r: Float, color: Color = Verdigris, drum: Color = Marble) {
        drawRect(drum, l.o(cx - r * 0.8f, top - r * 0.5f), Size(r * 1.6f * l.u, r * 0.5f * l.u))
        for (i in 0 until 5) drawRect(Column, l.o(cx - r * 0.7f + i * r * 0.35f, top - r * 0.5f), Size(0.4f * l.u, r * 0.5f * l.u))
        drawArc(color, 180f, 180f, true, l.o(cx - r * 0.85f, top - r * 1.3f), Size(r * 1.7f * l.u, r * 1.6f * l.u))
        drawArc(lighter(color, 0.25f), 200f, 50f, true, l.o(cx - r * 0.85f, top - r * 1.3f), Size(r * 1.7f * l.u, r * 1.6f * l.u))
        drawLine(Brass, l.o(cx, top - r * 1.3f), l.o(cx, top - r * 1.9f), strokeWidth = 0.4f * l.u)
        drawCircle(Brass, radius = 0.6f * l.u, center = l.o(cx, top - r * 1.95f))
    }

    private fun DrawScope.cupola(l: Lot, cx: Float, top: Float, bell: Boolean = false) {
        drawRect(Marble, l.o(cx - 2.5f, top - 4f), Size(5f * l.u, 4f * l.u))
        if (bell) drawArc(Brass, 0f, 180f, true, l.o(cx - 1.2f, top - 3.6f), Size(2.4f * l.u, 2.4f * l.u))
        else {
            drawRect(Glass, l.o(cx - 1.4f, top - 3.2f), Size(1f * l.u, 2.4f * l.u))
            drawRect(Glass, l.o(cx + 0.4f, top - 3.2f), Size(1f * l.u, 2.4f * l.u))
        }
        drawPath(Path().apply { moveTo(l.x(cx - 3.2f), l.y(top - 4f)); lineTo(l.x(cx), l.y(top - 8f)); lineTo(l.x(cx + 3.2f), l.y(top - 4f)); close() }, Slate)
        drawLine(Brass, l.o(cx, top - 8f), l.o(cx, top - 10f), strokeWidth = 0.35f * l.u)
    }

    /** A columned portico with pediment and steps, standing in front of a wall. */
    private fun DrawScope.portico(l: Lot, cx: Float, base: Float, w: Float, colH: Float, columns: Int, stone: Color, pediment: Boolean = true) {
        val px = cx - w / 2
        drawRect(darker(stone, 0.12f), l.o(px, base - colH), Size(w * l.u, colH * l.u))
        door(l, Rect(l.o(px, base - colH), Size(w * l.u, colH * l.u)), 3.2f, 5.5f)
        for (i in 0 until columns) {
            val x = px + 0.8f + i * (w - 1.6f) / (columns - 1)
            drawRect(Column, l.o(x - 0.65f, base - colH), Size(1.3f * l.u, colH * l.u))
            drawLine(darker(Column, 0.14f), l.o(x + 0.3f, base - colH), l.o(x + 0.3f, base), strokeWidth = 0.25f * l.u)
            drawRect(Column, l.o(x - 1f, base - colH), Size(2f * l.u, 0.7f * l.u))
            drawRect(Column, l.o(x - 1f, base - 0.7f), Size(2f * l.u, 0.7f * l.u))
        }
        drawRect(Column, l.o(px - 1f, base - colH - 2f), Size((w + 2f) * l.u, 2f * l.u))
        if (pediment) {
            val ped = Path().apply { moveTo(l.x(px - 1.5f), l.y(base - colH - 2f)); lineTo(l.x(cx), l.y(base - colH - 2f - w * 0.17f)); lineTo(l.x(px + w + 1.5f), l.y(base - colH - 2f)); close() }
            drawPath(ped, Column)
            drawPath(ped, darker(Column, 0.2f), style = Stroke(0.3f * l.u))
            drawCircle(Brass, radius = 0.9f * l.u, center = l.o(cx, base - colH - 2f - w * 0.07f))
        }
        for (i in 0..2) drawRect(lerp(Column, Gravel, i * 0.2f), l.o(px - 1f - i, base + i * 0.8f), Size((w + 2f + i * 2f) * l.u, 0.8f * l.u))
    }

    /** Tier 4 body: a marble block with a balustrade; the caller adds the portico and crown. */
    private fun DrawScope.classicalBlock(l: Lot, x: Float, base: Float, w: Float, d: Float, h: Float, stone: Color, rows: Int = 2): Rect {
        val f = block(l, x, base, w, d, h, stone, Roof.FLAT, coursing = false)
        for (i in 0..(w / 1.6f).toInt()) drawRect(Column, l.o(x + i * 1.6f, base - h - 1.4f), Size(0.6f * l.u, 1.4f * l.u))
        drawRect(Column, l.o(x, base - h - 1.6f), Size(w * l.u, 0.4f * l.u))
        drawRect(Column, l.o(x, base - h), Size(w * l.u, 1f * l.u))
        windows(l, f, (w / 4.2f).toInt().coerceAtLeast(3), rows, Win.ARCHED, skipCenter = false)
        return f
    }

    // ---------- Plots ----------

    private fun DrawScope.emptyLot(l: Lot) {
        val p = Rect(l.o(5f, 14f), Size((l.w - 10f) * l.u, (l.base - 12f) * l.u))
        drawRect(Dirt.copy(alpha = 0.55f), p.topLeft, p.size)
        drawRect(Wood, p.topLeft, p.size, style = Stroke(0.5f * l.u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f * l.u, 1.5f * l.u))))
        listOf(p.topLeft, Offset(p.right, p.top), Offset(p.left, p.bottom), Offset(p.right, p.bottom)).forEach {
            drawLine(Wood, it, Offset(it.x, it.y - 2.5f * l.u), strokeWidth = 0.6f * l.u)
            drawRect(Crimson, Offset(it.x, it.y - 2.5f * l.u), Size(1.2f * l.u, 0.8f * l.u))
        }
        drawRect(Wood, Offset(p.center.x - 0.3f * l.u, p.center.y - 2f * l.u), Size(0.6f * l.u, 5f * l.u))
        drawRect(Color(0xFFE9DFC8), Offset(p.center.x - 5f * l.u, p.center.y - 5f * l.u), Size(10f * l.u, 4f * l.u))
        drawRect(Wood, Offset(p.center.x - 5f * l.u, p.center.y - 5f * l.u), Size(10f * l.u, 4f * l.u), style = Stroke(0.3f * l.u))
    }

    /** A building site, as in Aegis Ops: scaffolding across the front, a tower crane whose load moves with progress, materials. */
    private fun DrawScope.constructionSite(l: Lot, frac: Float) {
        val b = l.base
        val pole = Color(0xFFC9A55A)
        val plank = Color(0xFF8E6A46)
        val left = 6f; val right = l.w - 18f
        val topY = b - 22f
        var x = left
        while (x <= right + 0.1f) { drawLine(pole, l.o(x, b), l.o(x, topY), strokeWidth = 0.4f * l.u); x += (right - left) / 5f }
        for (y in listOf(b - 7f, b - 14f, topY)) {
            drawLine(pole, l.o(left, y), l.o(right, y), strokeWidth = 0.35f * l.u)
            drawRect(plank, l.o(left, y - 0.6f), Size((right - left) * l.u, 0.7f * l.u))
        }
        for (k in 0 until 5) {
            val x0 = left + k * (right - left) / 5f
            drawLine(pole.copy(alpha = 0.7f), l.o(x0, b - 7f), l.o(x0 + (right - left) / 5f, b - 14f), strokeWidth = 0.25f * l.u)
        }
        val cx = l.w - 9f
        val yellow = Color(0xFFE0B84A)
        val mastTop = 5f
        drawLine(yellow, l.o(cx - 1f, b), l.o(cx - 1f, mastTop), strokeWidth = 0.4f * l.u)
        drawLine(yellow, l.o(cx + 1f, b), l.o(cx + 1f, mastTop), strokeWidth = 0.4f * l.u)
        var y = b - 2f
        while (y > mastTop + 2f) { drawLine(yellow, l.o(cx - 1f, y), l.o(cx + 1f, y - 2f), strokeWidth = 0.25f * l.u); y -= 2f }
        drawRect(Color(0xFF3A3F45), l.o(cx - 1.6f, mastTop - 0.2f), Size(3.2f * l.u, 2.4f * l.u))
        val jibEnd = 8f
        drawLine(yellow, l.o(cx + 4f, mastTop - 0.6f), l.o(jibEnd, mastTop - 0.6f), strokeWidth = 0.6f * l.u)
        drawLine(yellow, l.o(cx, mastTop - 4f), l.o(jibEnd + 6f, mastTop - 0.6f), strokeWidth = 0.25f * l.u)
        drawLine(yellow, l.o(cx, mastTop - 4f), l.o(cx, mastTop - 0.6f), strokeWidth = 0.4f * l.u)
        drawRect(Color(0xFF6E7378), l.o(cx + 2f, mastTop - 0.4f), Size(2.4f * l.u, 1.6f * l.u))
        val hookX = jibEnd + 3f + (cx - jibEnd - 6f) * frac
        drawLine(Color(0xFF2A2E33), l.o(hookX, mastTop - 0.4f), l.o(hookX, topY - 3f), strokeWidth = 0.2f * l.u)
        drawRect(Color(0xFF8E4A2E), l.o(hookX - 1.4f, topY - 3f), Size(2.8f * l.u, 1.2f * l.u))
        block(l, right + 1.5f, b + 0.5f, 4f, 2.5f, 1.6f, Color(0xFFB0A38A), Roof.FLAT, coursing = false)
        block(l, right + 1.5f, b - 2f, 4f, 2.5f, 1.6f, Color(0xFF9DA39A), Roof.FLAT, coursing = false)
        // Progress ring
        val c = l.o(8f, 8f)
        drawCircle(Color.Black.copy(alpha = 0.45f), 6f * l.u, c)
        drawArc(Color(0xFFE0B84A), -90f, 360f * frac, false, Offset(c.x - 4.5f * l.u, c.y - 4.5f * l.u), Size(9f * l.u, 9f * l.u), style = Stroke(1.8f * l.u, cap = StrokeCap.Round))
    }

    /**
     * Draws one plot at [tier]. [progress] is how far construction has come (null when nothing is being built).
     * An empty lot under construction shows only the site.
     */
    fun DrawScope.drawPlot(l: Lot, b: Building, tier: Int, progress: Float?, sem: Semester) {
        if (tier == 0) emptyLot(l) else when (b) {
            Building.SUPERINTENDENTS_HALL -> hq(l, tier)
            Building.ACADEMIC_HALL -> academic(l, tier)
            Building.HERITAGE_HALL -> heritage(l, tier)
            Building.BARRACKS -> barracks(l, tier)
            Building.MESS_HALL -> mess(l, tier)
            Building.QUARTERMASTER -> quartermaster(l, tier)
            Building.TACTICS_CENTER -> tactics(l, tier)
            Building.INFIRMARY -> infirmary(l, tier)
            Building.GYMNASIUM -> gym(l, tier, sem)
            Building.PARADE_PLAIN -> plain(l, tier, sem)
            Building.FIELD_TRAINING -> range(l, tier)
        }
        if (progress != null) constructionSite(l, progress)
    }

    // ---------- The buildings ----------

    private fun DrawScope.hq(l: Lot, tier: Int) {
        val b = l.base; val cx = l.w / 2
        walkTo(l, cx, 4f)
        when (tier) {
            1 -> { val f = block(l, cx - 16f, b, 32f, 9f, 12f, Limestone, Roof.GABLE); windows(l, f, 5, 1); door(l, f); flag(l, cx + 12f, b - 12f - 9f - 7f, 7f) }
            2 -> {
                val f = block(l, cx - 20f, b, 40f, 10f, 18f, Limestone, Roof.GABLE); windows(l, f, 7, 2); door(l, f, 3.4f, 6f)
                tower(l, cx, b - 18f - 5f, 7f, 10f, Limestone, Cap.PYRAMID, clock = true)
            }
            3 -> {
                for (s in listOf(-1f, 1f)) { val wf = block(l, if (s < 0) cx - 27f else cx + 15f, b, 12f, 8f, 14f, Limestone, Roof.GABLE); windows(l, wf, 2, 2, skipCenter = false) }
                val f = block(l, cx - 16f, b, 32f, 10f, 22f, Limestone, Roof.CRENELLATED); windows(l, f, 5, 2, Win.ARCHED); door(l, f, 3.4f, 6f)
                tower(l, cx, b - 22f - 1.8f, 8f, 12f, Limestone, Cap.SPIRE, clock = true)
                flag(l, cx + 13f, b - 22f - 11f)
            }
            else -> {
                val stone = marble(Limestone)
                for (s in listOf(-1f, 1f)) classicalBlock(l, if (s < 0) cx - 27f else cx + 15f, b, 12f, 8f, 16f, stone)
                classicalBlock(l, cx - 15f, b, 30f, 11f, 22f, stone)
                portico(l, cx, b, 16f, 19f, 6, stone)
                dome(l, cx, b - 22f - 2f, 8f)
            }
        }
    }

    private fun DrawScope.academic(l: Lot, tier: Int) {
        val b = l.base; val cx = l.w / 2
        walkTo(l, cx)
        when (tier) {
            1 -> { val f = block(l, cx - 14f, b, 28f, 9f, 11f, Sandstone, Roof.GABLE); windows(l, f, 5, 1, Win.ARCHED); door(l, f); cupola(l, cx, b - 11f - 4.5f, bell = true) }
            2 -> { val f = block(l, cx - 20f, b, 40f, 10f, 18f, Sandstone, Roof.STEEP); windows(l, f, 7, 2, Win.ARCHED); door(l, f, 4f, 7f) }
            3 -> {
                val f = block(l, cx - 21f, b, 34f, 10f, 20f, Sandstone, Roof.STEEP); buttresses(l, f, 6, Sandstone); windows(l, f, 6, 2, Win.POINTED, skipCenter = false)
                door(l, f, 3.4f, 6f, cx = f.center.x)
                tower(l, cx + 18f, b, 8f, 30f, Sandstone, Cap.SPIRE)
            }
            else -> {
                val stone = marble(Sandstone)
                classicalBlock(l, cx - 23f, b, 46f, 11f, 22f, stone)
                portico(l, cx, b, 24f, 19f, 6, stone)
                cupola(l, cx, b - 22f - 6.5f)
            }
        }
    }

    private fun DrawScope.heritage(l: Lot, tier: Int) {
        val b = l.base; val cx = l.w / 2
        walkTo(l, cx)
        when (tier) {
            1 -> { val f = block(l, cx - 9f, b, 18f, 9f, 12f, Ivory, Roof.STEEP); windows(l, f, 3, 1, Win.TALL); door(l, f) }
            2 -> {
                val f = block(l, cx - 14f, b, 24f, 10f, 15f, Ivory, Roof.STEEP); windows(l, f, 4, 1, Win.TALL, skipCenter = false); door(l, f, cx = f.center.x)
                tower(l, cx + 14f, b, 6f, 24f, Ivory, Cap.SPIRE)
            }
            3 -> {
                val f = block(l, cx - 17f, b, 34f, 10f, 18f, Ivory, Roof.FLAT); windows(l, f, 5, 2, Win.ARCHED); door(l, f, 3.4f, 6f)
                dome(l, cx, b - 18f - 2f, 7f, Slate, Ivory)
            }
            else -> {
                // A Pantheon: round hall under a great dome, a deep portico in front
                val stone = marble(Ivory)
                block(l, cx - 16f, b - 3f, 32f, 10f, 18f, stone, Roof.FLAT, coursing = false)
                dome(l, cx, b - 3f - 18f - 1f, 12f)
                portico(l, cx, b, 26f, 17f, 8, stone)
            }
        }
    }

    private fun DrawScope.barracks(l: Lot, tier: Int) {
        val b = l.base; val cx = l.w / 2
        walkTo(l, cx)
        when (tier) {
            1 -> { val f = block(l, cx - 20f, b, 40f, 9f, 10f, Granite, Roof.GABLE); windows(l, f, 7, 1); door(l, f) }
            2 -> { val f = block(l, cx - 21f, b, 42f, 10f, 17f, Granite, Roof.GABLE); windows(l, f, 8, 2, skipCenter = false); door(l, f) }
            3 -> {
                // The Citadel: three storeys, crenellated, corner towers and a sally port
                val f = block(l, cx - 19f, b, 38f, 10f, 24f, Granite, Roof.CRENELLATED); windows(l, f, 7, 3)
                drawArc(Door, 180f, 180f, true, Offset(f.center.x - 2.5f * l.u, f.bottom - 8f * l.u), Size(5f * l.u, 5f * l.u))
                drawRect(Door, Offset(f.center.x - 2.5f * l.u, f.bottom - 5.5f * l.u), Size(5f * l.u, 5.5f * l.u))
                for (s in listOf(-1f, 1f)) tower(l, cx + s * 20f, b, 6f, 30f, darker(Granite, 0.08f), Cap.CRENEL)
                flag(l, cx + 20f, b - 30f - 11f)
            }
            else -> {
                // A long colonnade the length of the building
                val stone = marble(Granite)
                val f = classicalBlock(l, cx - 22f, b, 44f, 11f, 26f, stone, rows = 3)
                for (i in 0 until 9) drawRect(Column, Offset(f.left + (1f + i * 5.1f) * l.u, f.top + 9f * l.u), Size(1.3f * l.u, f.height - 9f * l.u))
                drawRect(Column, Offset(f.left - 1f * l.u, f.top + 8f * l.u), Size(f.width + 2f * l.u, 1.5f * l.u))
                door(l, f, 3.4f, 6f)
                flag(l, cx + 19f, b - 26f - 11f - 9f)
            }
        }
    }

    private fun DrawScope.mess(l: Lot, tier: Int) {
        val b = l.base; val cx = l.w / 2
        walkTo(l, cx)
        when (tier) {
            1 -> { val f = block(l, cx - 17f, b, 34f, 9f, 11f, Brick, Roof.GABLE, coursing = false); windows(l, f, 5, 1); door(l, f); for (s in listOf(-1f, 1f)) chimney(l, cx + s * 12f, b - 11f - 9f - 4f, darker(Brick, 0.1f)) }
            2 -> { val f = block(l, cx - 20f, b, 40f, 10f, 16f, Brick, Roof.GABLE, coursing = false); windows(l, f, 6, 1, Win.TALL, skipCenter = false); door(l, f, 4f, 6f); for (i in -1..1) chimney(l, cx + i * 14f, b - 16f - 10f - 4f, darker(Brick, 0.1f)) }
            3 -> {
                // Great hall: steep roof, buttresses, pointed windows, a louvred lantern
                val f = block(l, cx - 20f, b, 40f, 10f, 18f, Brick, Roof.STEEP, coursing = false); buttresses(l, f, 6, Brick); windows(l, f, 6, 1, Win.POINTED, skipCenter = false); door(l, f, 4f, 6f)
                cupola(l, cx, b - 18f - 15f + 4f)
                for (s in listOf(-1f, 1f)) chimney(l, cx + s * 16f, b - 18f - 15f, darker(Brick, 0.1f))
            }
            else -> {
                val stone = marble(Brick)
                classicalBlock(l, cx - 22f, b, 44f, 11f, 22f, stone)
                portico(l, cx, b, 18f, 19f, 4, stone)
                for (s in listOf(-1f, 1f)) chimney(l, cx + s * 18f, b - 22f - 11f - 4f, Brick)
                cupola(l, cx, b - 22f - 6.5f)
            }
        }
    }

    private fun DrawScope.quartermaster(l: Lot, tier: Int) {
        val b = l.base; val cx = l.w / 2
        walkTo(l, cx - 4f, 5f)
        fun cargoDoor(f: Rect, at: Float) {
            drawRect(Wood, Offset(at - 2.5f * l.u, f.bottom - 6f * l.u), Size(5f * l.u, 6f * l.u))
            drawLine(darker(Wood, 0.3f), Offset(at, f.bottom - 6f * l.u), Offset(at, f.bottom), strokeWidth = 0.3f * l.u)
            drawLine(darker(Wood, 0.3f), Offset(at - 2.5f * l.u, f.bottom - 6f * l.u), Offset(at + 2.5f * l.u, f.bottom), strokeWidth = 0.25f * l.u)
        }
        when (tier) {
            1 -> { val f = block(l, cx - 15f, b, 30f, 9f, 10f, Wood, Roof.GABLE, coursing = false); cargoDoor(f, l.x(cx - 4f)); windows(l, Rect(l.o(cx, b - 10f), Size(14f * l.u, 10f * l.u)), 2, 1, skipCenter = false) }
            2 -> {
                val f = block(l, cx - 19f, b, 38f, 10f, 16f, BrickDark, Roof.GABLE, coursing = false)
                windows(l, Rect(f.left, f.top, f.right, f.top + f.height * 0.5f), 6, 1, skipCenter = false)
                cargoDoor(f, l.x(cx - 9f)); cargoDoor(f, l.x(cx + 1f))
                drawRect(Granite, l.o(cx - 15f, b - 2f), Size(22f * l.u, 2f * l.u))
                drawLine(Wood, l.o(cx + 12f, b - 16f - 3f), l.o(cx + 12f, b - 16f + 1f), strokeWidth = 0.6f * l.u)
            }
            3 -> {
                val f = block(l, cx - 21f, b, 42f, 10f, 20f, BrickDark, Roof.FLAT, coursing = false)
                // Stepped gable with a clock
                val g = Path().apply {
                    moveTo(l.x(cx - 9f), l.y(b - 20f)); lineTo(l.x(cx - 9f), l.y(b - 23f)); lineTo(l.x(cx - 6f), l.y(b - 23f)); lineTo(l.x(cx - 6f), l.y(b - 26f))
                    lineTo(l.x(cx - 3f), l.y(b - 26f)); lineTo(l.x(cx - 3f), l.y(b - 29f)); lineTo(l.x(cx + 3f), l.y(b - 29f)); lineTo(l.x(cx + 3f), l.y(b - 26f))
                    lineTo(l.x(cx + 6f), l.y(b - 26f)); lineTo(l.x(cx + 6f), l.y(b - 23f)); lineTo(l.x(cx + 9f), l.y(b - 23f)); lineTo(l.x(cx + 9f), l.y(b - 20f)); close()
                }
                drawPath(g, BrickDark)
                clockFace(l.o(cx, b - 24.5f), 2.4f * l.u)
                windows(l, Rect(f.left, f.top, f.right, f.top + f.height * 0.55f), 7, 1, Win.ARCHED, skipCenter = false)
                cargoDoor(f, l.x(cx - 9f)); cargoDoor(f, l.x(cx + 9f)); door(l, f, 3f, 5f)
            }
            else -> {
                val stone = marble(BrickDark)
                classicalBlock(l, cx - 22f, b, 44f, 11f, 20f, stone)
                portico(l, cx, b, 16f, 17f, 4, stone)
                clockFace(l.o(cx, b - 20f - 4.5f), 3f * l.u)
            }
        }
    }

    private fun DrawScope.tactics(l: Lot, tier: Int) {
        val b = l.base; val cx = l.w / 2
        walkTo(l, cx)
        fun mast(x: Float, top: Float, h: Float) {
            drawLine(Color(0xFF3A3A3A), l.o(x, top + h), l.o(x, top), strokeWidth = 0.4f * l.u)
            for (i in 1..3) drawLine(Color(0xFF3A3A3A), l.o(x - i * 0.7f, top + i * 2f), l.o(x + i * 0.7f, top + i * 2f), strokeWidth = 0.25f * l.u)
        }
        when (tier) {
            1 -> { val f = block(l, cx - 13f, b, 26f, 9f, 11f, BlueStone, Roof.FLAT); windows(l, f, 4, 1); door(l, f); mast(cx + 9f, b - 11f - 9f - 9f, 9f) }
            2 -> {
                val f = block(l, cx - 18f, b, 36f, 10f, 16f, BlueStone, Roof.FLAT); windows(l, f, 6, 2)
                door(l, f); for (i in 0 until 3) drawRect(Glass.copy(alpha = 0.7f), l.o(cx - 14f + i * 10f, b - 16f - 8f), Size(7f * l.u, 2.5f * l.u))
                mast(cx + 15f, b - 16f - 10f - 10f, 10f)
            }
            3 -> {
                val f = block(l, cx - 21f, b, 34f, 10f, 18f, BlueStone, Roof.CRENELLATED); windows(l, f, 5, 2); door(l, f, cx = f.center.x)
                tower(l, cx + 17f, b, 8f, 30f, BlueStone, Cap.DECK)
            }
            else -> {
                val stone = marble(BlueStone)
                classicalBlock(l, cx - 22f, b, 44f, 11f, 22f, stone)
                portico(l, cx, b, 16f, 19f, 4, stone)
                // Observatory dome with its shutter slot
                dome(l, cx + 12f, b - 22f - 2f, 5.5f, Color(0xFFD8DCE0), stone)
                drawRect(Glass, l.o(cx + 11.6f, b - 22f - 2f - 8.5f), Size(0.9f * l.u, 5f * l.u))
            }
        }
    }

    private fun DrawScope.infirmary(l: Lot, tier: Int) {
        val b = l.base; val cx = l.w / 2
        walkTo(l, cx)
        fun porch(x: Float, w: Float, h: Float) {
            drawRect(darker(Slate, 0.05f), l.o(x - 1f, b - h - 1f), Size((w + 2f) * l.u, 1.4f * l.u))
            var px = x
            while (px <= x + w + 0.1f) { drawRect(Column, l.o(px - 0.3f, b - h), Size(0.6f * l.u, h * l.u)); px += w / 6f }
        }
        when (tier) {
            1 -> { val f = block(l, cx - 13f, b, 26f, 9f, 10f, Whitewash, Roof.GABLE, coursing = false); windows(l, f, 4, 1, shutters = Shutter); door(l, f, color = Shutter) }
            2 -> { val f = block(l, cx - 20f, b, 40f, 10f, 15f, Whitewash, Roof.GABLE, coursing = false); windows(l, f, 6, 2, shutters = Shutter); door(l, f, color = Shutter); porch(cx - 14f, 28f, 6f) }
            3 -> {
                for (s in listOf(-1f, 1f)) { val wx = if (s < 0) cx - 26f else cx + 12f; val wf = block(l, wx, b, 14f, 8f, 11f, Whitewash, Roof.GABLE, coursing = false); windows(l, wf, 2, 1, shutters = Shutter, skipCenter = false); porch(wx, 14f, 5f) }
                val f = block(l, cx - 12f, b, 24f, 10f, 17f, Whitewash, Roof.GABLE, coursing = false); windows(l, f, 4, 2, shutters = Shutter); door(l, f, color = Shutter)
            }
            else -> {
                // Long, low and light, a veranda colonnade across the front
                val stone = marble(Whitewash)
                val f = classicalBlock(l, cx - 26f, b, 52f, 11f, 16f, stone)
                for (i in 0 until 11) drawRect(Column, Offset(f.left + (1f + i * 4.9f) * l.u, f.top + 5f * l.u), Size(0.9f * l.u, f.height - 5f * l.u))
                drawRect(Column, Offset(f.left - 1f * l.u, f.top + 4f * l.u), Size(f.width + 2f * l.u, 1.2f * l.u))
                door(l, f, 3f, 5f, color = Shutter)
                flag(l, cx + 22f, b - 16f - 11f - 9f)
            }
        }
    }

    private fun DrawScope.gym(l: Lot, tier: Int, sem: Semester) {
        val b = l.base
        val hallCx = 24f
        walkTo(l, hallCx)
        if (tier >= 3) {
            drawOval(Color(0xFFA0513A), l.o(l.w - 28f, 8f), Size(25f * l.u, 16f * l.u))
            drawOval(grass(sem), l.o(l.w - 24.5f, 11f), Size(18f * l.u, 10f * l.u))
            for (i in 0 until 3) drawLine(Column.copy(alpha = 0.7f), l.o(l.w - 20f + i * 4f, 9f), l.o(l.w - 20f + i * 4f, 11f), strokeWidth = 0.25f * l.u)
        }
        when (tier) {
            1 -> { val f = block(l, hallCx - 14f, b, 28f, 10f, 12f, TanBrick, Roof.ARCH, roofColor = SlateLight); door(l, f, 4f, 5f); windows(l, Rect(f.left, f.bottom - 6f * l.u, f.right, f.bottom), 4, 1) }
            2 -> {
                val f = block(l, hallCx - 19f, b, 38f, 11f, 16f, TanBrick, Roof.ARCH, roofColor = SlateLight); door(l, f, 4.5f, 6f)
                windows(l, Rect(f.left, f.bottom - 8f * l.u, f.right, f.bottom), 6, 1)
                drawArc(Glass.copy(alpha = 0.75f), 180f, 180f, false, Offset(f.center.x - 9f * l.u, f.top - 3f * l.u), Size(18f * l.u, 9f * l.u), style = Stroke(1.2f * l.u))
            }
            3 -> {
                val f = block(l, hallCx - 20f, b, 40f, 12f, 20f, TanBrick, Roof.ARCH, roofColor = SlateLight); door(l, f, 5f, 7f)
                windows(l, Rect(f.left, f.bottom - 10f * l.u, f.right, f.bottom), 7, 1, Win.ARCHED)
                drawArc(Glass.copy(alpha = 0.75f), 180f, 180f, false, Offset(f.center.x - 12f * l.u, f.top - 6f * l.u), Size(24f * l.u, 12f * l.u), style = Stroke(1.4f * l.u))
            }
            else -> {
                val stone = marble(TanBrick)
                block(l, hallCx - 20f, b - 4f, 40f, 12f, 20f, TanBrick, Roof.ARCH, roofColor = SlateLight)
                classicalBlock(l, hallCx - 20f, b, 40f, 4f, 14f, stone, rows = 1)
                portico(l, hallCx, b, 18f, 12f, 4, stone)
            }
        }
    }

    private fun DrawScope.plain(l: Lot, tier: Int, sem: Semester) {
        val field = Rect(l.o(3f, 4f), Size((l.w - 6f) * l.u, (l.base - 2f) * l.u))
        drawRect(lighter(grass(sem), 0.08f), field.topLeft, field.size)
        var i = 0
        var yy = field.top
        while (yy < field.bottom) { if (i % 2 == 0) drawRect(grassDark(sem).copy(alpha = 0.18f), Offset(field.left, yy), Size(field.width, 4f * l.u)); yy += 4f * l.u; i++ }
        drawRect(Column.copy(alpha = 0.6f), field.topLeft, field.size, style = Stroke(0.4f * l.u))
        walkTo(l, l.w / 2, 5f)
        for (co in 0 until 4) {
            val bx = field.left + (6f + co * 16f) * l.u
            for (r in 0 until 3) for (c in 0 until 3) {
                drawCircle(Color(0xFF6E737B), radius = 0.7f * l.u, center = Offset(bx + c * 2.2f * l.u, field.top + (30f + r * 2.4f) * l.u))
                drawCircle(Color(0xFF1B1B1D), radius = 0.45f * l.u, center = Offset(bx + c * 2.2f * l.u, field.top + (29.4f + r * 2.4f) * l.u))
            }
        }
        val sx = l.w / 2
        when (tier) {
            1 -> flag(l, sx, 8f, 10f)
            2 -> {
                drawRect(Wood, l.o(sx - 9f, 10f), Size(18f * l.u, 5f * l.u))
                drawRect(darker(Wood, 0.25f), l.o(sx - 9f, 8f), Size(18f * l.u, 2f * l.u))
                flag(l, sx + 12f, 4f, 10f)
            }
            3 -> {
                val f = block(l, sx - 11f, 16f, 22f, 4f, 6f, Limestone, Roof.FLAT)
                drawRect(Crimson, Offset(f.left, f.top), Size(f.width, 1.2f * l.u))
                flag(l, sx - 15f, 4f, 10f); flag(l, sx + 15f, 4f, 10f)
            }
            else -> {
                val f = block(l, sx - 14f, 17f, 28f, 4f, 8f, Marble, Roof.FLAT)
                for (c in 0 until 7) drawRect(Column, Offset(f.left + (1f + c * 4.3f) * l.u, f.top), Size(1.1f * l.u, f.height))
                drawRect(Column, Offset(f.left - 1f * l.u, f.top - 1.5f * l.u), Size(f.width + 2f * l.u, 1.5f * l.u))
                val ob = Path().apply { moveTo(l.x(sx - 1.5f), l.y(l.base - 2f)); lineTo(l.x(sx - 0.8f), l.y(l.base - 18f)); lineTo(l.x(sx), l.y(l.base - 20f)); lineTo(l.x(sx + 0.8f), l.y(l.base - 18f)); lineTo(l.x(sx + 1.5f), l.y(l.base - 2f)); close() }
                drawPath(ob, Marble)
                drawPath(ob, darker(Marble, 0.2f), style = Stroke(0.25f * l.u))
                flag(l, sx - 18f, 4f, 10f); flag(l, sx + 18f, 4f, 10f)
            }
        }
    }

    private fun DrawScope.range(l: Lot, tier: Int) {
        val base = l.base
        walkTo(l, 89f)
        val lanes = Rect(l.o(10f, 6f), Size(40f * l.u, (base - 6f) * l.u))
        drawRect(Dirt.copy(alpha = 0.5f), lanes.topLeft, lanes.size)
        for (i in 1 until 5) drawLine(Column.copy(alpha = 0.5f), Offset(lanes.left + i * 8f * l.u, lanes.top), Offset(lanes.left + i * 8f * l.u, lanes.bottom), strokeWidth = 0.3f * l.u)
        drawRect(darker(Dirt, 0.2f), Offset(lanes.left, lanes.top - 3f * l.u), Size(lanes.width, 3f * l.u))
        for (i in 0 until 5) {
            val tx = lanes.left + (4f + i * 8f) * l.u
            drawCircle(Column, radius = 1.4f * l.u, center = Offset(tx, lanes.top + 2.5f * l.u))
            drawCircle(Crimson, radius = 0.6f * l.u, center = Offset(tx, lanes.top + 2.5f * l.u))
        }
        walkTo(l, 30f, 6f)
        if (tier >= 2) {
            drawRect(Wood, l.o(53f, base - 16f), Size(1f * l.u, 16f * l.u))
            drawRect(Wood, l.o(58f, base - 16f), Size(1f * l.u, 16f * l.u))
            block(l, 52f, base - 14f, 8f, 4f, 5f, Wood, Roof.FLAT, coursing = false)
        }
        if (tier >= 3) {
            for (i in 0 until 4) drawRect(Wood, l.o(74f + i * 8f, 9f), Size(4.5f * l.u, 0.8f * l.u))
            for (i in 0 until 3) drawLine(Wood, l.o(75f + i * 10f, 14f), l.o(79f + i * 10f, 18f), strokeWidth = 0.6f * l.u)
            for (i in 0 until 3) {
                val tx = 62f + i * 9f
                drawPath(Path().apply { moveTo(l.x(tx), l.y(26f)); lineTo(l.x(tx + 3.5f), l.y(20f)); lineTo(l.x(tx + 7f), l.y(26f)); close() }, Color(0xFF5D6B45))
            }
        }
        if (tier >= 4) {
            val stone = marble(BlueStone)
            classicalBlock(l, 74f, base, 30f, 8f, 15f, stone, rows = 1)
            portico(l, 89f, base, 12f, 12f, 4, stone)
        } else {
            val f = block(l, 76f, base, 26f, 7f, 10f, Wood, if (tier >= 3) Roof.FLAT else Roof.GABLE, coursing = false)
            windows(l, f, 3, 1); door(l, f, 2.6f, 4.5f)
        }
    }
}
