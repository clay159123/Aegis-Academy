package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import com.example.domain.UniformRules
import com.example.domain.model.Award
import com.example.domain.model.Belts
import com.example.domain.model.Cadet
import com.example.domain.model.CadetRank
import com.example.domain.model.FieldCover
import com.example.domain.model.FieldPattern
import com.example.domain.model.GameState
import com.example.domain.model.Headgear
import com.example.domain.model.UniformConfig
import com.example.domain.model.UniformMode
import kotlin.math.cos
import kotlin.math.sin

/** Figure height divided by width. */
const val FIGURE_ASPECT = 2.4f
/** Where the top of the head sits, as a fraction of figure height. */
const val HEAD_TOP = 0.065f
/** Breast pocket centers, from the figure's middle. */
private const val PARADE_POCKET_DX = 0.105f

/** Everything about how one cadet is dressed: the academy's uniform, their rank and which uniform they wear. */
data class CadetLook(
    val uniform: UniformConfig,
    val rank: CadetRank,
    val mode: UniformMode = UniformMode.PARADE,
    val headgear: Boolean = true,
    val specialty: com.example.domain.model.Specialty? = null,
    /** Company letter worn on the shoulder boards. */
    val company: com.example.domain.model.Company? = null,
    /** Corps staff (Commander, Deputy, Command Sergeant Major): gold shoulder boards and a gold aiguillette. */
    val corpsStaff: Boolean = false,
    /** The Corps Commander wears the academy's Commander's mark on top of the Corps Staff regalia. */
    val commander: Boolean = false,
    /** Cadet officers wear gold cuff braid instead of sleeve chevrons. */
    val officerInsignia: com.example.domain.model.OfficerInsignia = com.example.domain.model.OfficerInsignia.CUFF_BRAID,
    /** Officers in cuff braid wear no service hashmarks: rank is read at the wrist. */
    val officerHashmarks: Boolean = false
) {
    /** Officer seniority for braid and pips: Lieutenant 1 up to First Captain 5; 0 for NCOs. */
    val officerLevel: Int get() = if (rank.isOfficer) rank.ordinal - com.example.domain.model.CadetRank.LIEUTENANT.ordinal + 1 else 0
    val pips: Boolean get() = officerLevel > 0 && (officerInsignia == com.example.domain.model.OfficerInsignia.PIPS || officerInsignia == com.example.domain.model.OfficerInsignia.BOTH)
    val braid: Boolean get() = officerLevel > 0 && (officerInsignia == com.example.domain.model.OfficerInsignia.CUFF_BRAID || officerInsignia == com.example.domain.model.OfficerInsignia.BOTH)
    val chevrons: Boolean get() = officerLevel == 0 || officerInsignia == com.example.domain.model.OfficerInsignia.CHEVRONS
    companion object {
        fun of(state: GameState, c: Cadet, mode: UniformMode = UniformMode.PARADE): CadetLook {
            val billet = state.academy.billets.entries.firstOrNull { it.value == c.id }?.key
            return CadetLook(state.uniform, UniformRules.rankOf(state, c), mode, specialty = c.specialty,
                company = c.company, corpsStaff = billet != null && billet.company == null,
                commander = billet == com.example.domain.model.Billet.CORPS_COMMANDER)
        }
    }
}

private fun c(argb: Long) = Color(argb)
private val Brass = Color(0xFFD9AE4F)
private val BrassDark = Color(0xFF9A7124)
private val ShoeBlack = Color(0xFF141416)
private val White = Color(0xFFF4F2EE)
private val WhiteShade = Color(0xFFD9D6CF)

/**
 * Draws a standing cadet inside [box] (width:height 1:2.4), front view, arms at the sides.
 * Parade: West Point–style dress coatee with a single column of brass buttons, standing collar, sleeve chevrons
 * for rank and service hashmarks for class year, belts, officer sash and sabre, trousers and headgear
 * with plume. Field: camouflage blouse and trousers, boots and a field cover.
 */
fun DrawScope.drawCadetFigure(box: Rect, cadet: Cadet, look: CadetLook) {
    val W = box.width; val H = box.height
    fun x(f: Float) = box.left + W * f
    fun y(f: Float) = box.top + H * f
    val skin = Color(cadet.skinTone.argb)
    val skinShadow = Color(cadet.skinTone.shadowArgb)
    val u = look.uniform.worn(look.rank)
    val field = look.mode == UniformMode.FIELD

    // ---- Shapes shared by both uniforms ----
    fun leg(left: Boolean): Path = Path().apply {
        val (a, b) = if (left) 0.315f to 0.495f else 0.505f to 0.685f
        moveTo(x(a), y(0.44f)); lineTo(x(b), y(0.44f))
        lineTo(x(if (left) b - 0.01f else b - 0.02f), y(0.95f))
        lineTo(x(if (left) a + 0.02f else a + 0.01f), y(0.95f)); close()
    }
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
        lineTo(x(0.70f), y(0.30f))
        lineTo(x(0.68f), y(0.435f))
        lineTo(x(0.5f), y(if (field) 0.47f else 0.46f))
        lineTo(x(0.32f), y(0.435f))
        lineTo(x(0.30f), y(0.30f))
        close()
    }

    // ---- Legs and feet ----
    if (field) {
        for (l in listOf(true, false)) drawCamo(leg(l), u.fieldPattern, cadet.faceSeed + if (l) 11 else 23, W)
        // Boots
        for (l in listOf(true, false)) {
            val cx = if (l) 0.40f else 0.60f
            drawRoundRect(Color(0xFF3A2E22), Offset(x(cx - 0.095f), y(0.865f)), Size(W * 0.19f, H * 0.12f), androidx.compose.ui.geometry.CornerRadius(W * 0.03f))
            drawRect(Color(0xFF2A2119), Offset(x(cx - 0.095f), y(0.965f)), Size(W * 0.2f, H * 0.018f))
        }
    } else {
        val t = u.trousers
        for (l in listOf(true, false)) {
            drawPath(leg(l), c(t.argb))
            // The stripe runs from the coat's hem to the shoe, kept within the leg
            clipPath(leg(l)) {
                if (t.stripeArgb == null) drawLine(WhiteShade, Offset(x(if (l) 0.472f else 0.528f), y(0.43f)), Offset(x(if (l) 0.465f else 0.535f), y(0.94f)), strokeWidth = W * 0.012f)
                else drawLine(c(t.stripeArgb), Offset(x(if (l) 0.327f else 0.673f), y(0.43f)), Offset(x(if (l) 0.338f else 0.662f), y(0.945f)), strokeWidth = W * 0.022f)
            }
        }
        // Shined shoes
        for (l in listOf(true, false)) {
            val cx = if (l) 0.395f else 0.605f
            drawOval(ShoeBlack, Offset(x(cx - 0.1f), y(0.94f)), Size(W * 0.2f, H * 0.045f))
            drawOval(Color.White.copy(alpha = 0.35f), Offset(x(cx - 0.05f), y(0.948f)), Size(W * 0.06f, H * 0.01f))
        }
    }

    val regalia = u.regalia(look.rank)

    // ---- Coat or blouse ----
    val coat = c(u.coat.argb)
    val coatShade = c(u.coat.shadeArgb)
    val trim = c(u.trim.argb)
    if (field) {
        for (l in listOf(true, false)) drawCamo(sleeve(l), u.fieldPattern, cadet.faceSeed + if (l) 3 else 5, W)
        drawCamo(torso, u.fieldPattern, cadet.faceSeed + 7, W)
    } else {
        // Soft shading: light falls from the viewer's left, so the far side of the coat eases darker
        for (l in listOf(true, false)) drawPath(sleeve(l), if (l) coat else lerp(coat, coatShade, 0.45f))
        drawPath(torso, coat)
        clipPath(torso) {
            drawRect(
                androidx.compose.ui.graphics.Brush.horizontalGradient(
                    listOf(Color.Transparent, coatShade.copy(alpha = 0.5f)), startX = x(0.56f), endX = x(0.80f)
                ),
                Offset(x(0.5f), y(0.18f)), Size(W * 0.32f, H * 0.3f)
            )
        }
    }

    // Hands
    for (l in listOf(true, false)) {
        val hx = if (l) 0.225f else 0.775f
        if (!field) drawRect(trim, Offset(x(hx - 0.055f), y(0.455f)), Size(W * 0.11f, H * 0.016f))
        val gloved = !field && look.commander && look.uniform.commanderMark == com.example.domain.model.CommanderMark.WHITE_GLOVES
        drawOval(if (gloved) White else skin, Offset(x(hx - 0.045f), y(0.47f)), Size(W * 0.09f, H * 0.045f))
        drawOval((if (gloved) WhiteShade else skinShadow).copy(alpha = 0.4f), Offset(x(hx - 0.045f), y(0.495f)), Size(W * 0.09f, H * 0.02f))
    }

    // Neck: visible between the chin and the collar, as in Aegis Ops
    drawRect(skinShadow, Offset(x(0.445f), y(0.16f)), Size(W * 0.11f, H * 0.04f))

    if (field) {
        drawFieldDetails(box, look); drawFieldBadges(box, cadet)
        // Specialty tab on the upper right sleeve (viewer's left)
        look.specialty?.let { sp ->
            val tl = Offset(x(0.17f), y(0.245f))
            drawRect(Color(sp.color), tl, Size(W * 0.07f, H * 0.018f))
            drawRect(Color.Black.copy(alpha = 0.3f), tl, Size(W * 0.07f, H * 0.018f), style = Stroke(W * 0.003f))
            drawEmblem(Offset(tl.x + W * 0.035f, tl.y + H * 0.009f), W * 0.01f, sp.emblem, if (sp == com.example.domain.model.Specialty.RECON) Brass else Color(0xFFF4F2EE))
        }
    } else drawParadeDetails(box, cadet, look, trim)

    // ---- Head and headgear ----
    // Head proportions follow Aegis Ops: shoulders about 2.5 head-widths across
    val headW = W * 0.228f
    val headH = headW * 1.19f
    val headBox = Rect(Offset(box.center.x - headW / 2, y(HEAD_TOP)), Size(headW, headH))
    val covered = look.headgear
    with(CadetFace) { drawHead(headBox, cadet, skin, skinShadow, covered) }
    if (covered) {
        if (field) drawFieldCover(headBox, u.fieldCover, u.fieldPattern, cadet.faceSeed, W)
        else drawParadeHeadgear(headBox, u, look, W)
    }
}

private fun DrawScope.drawParadeDetails(box: Rect, cadet: Cadet, look: CadetLook, trim: Color) {
    val W = box.width; val H = box.height
    fun x(f: Float) = box.left + W * f
    fun y(f: Float) = box.top + H * f
    val u = look.uniform.worn(look.rank)
    val regalia = u.regalia(look.rank)
    val button = Color(u.buttons.argb)

    // Standing collar in the trim color, with brass crest pins
    val collar = Path().apply {
        moveTo(x(0.40f), y(0.212f)); lineTo(x(0.43f), y(0.186f)); lineTo(x(0.57f), y(0.186f)); lineTo(x(0.60f), y(0.212f)); close()
    }
    val sp = look.specialty
    val branch = sp?.let { Color(it.color) }
    drawPath(collar, if (branch != null && u.specialtyMark == com.example.domain.model.SpecialtyMark.COLORED_COLLAR) branch else trim)
    for (s in listOf(-1f, 1f)) {
        val pin = Offset(x(0.5f + s * 0.05f), y(0.199f))
        if (sp != null && u.specialtyMark == com.example.domain.model.SpecialtyMark.BRASS_AND_CORD) {
            // Branch collar brass: the specialty's emblem on a disc of its color
            drawCircle(branch!!, radius = W * 0.016f, center = pin)
            drawEmblem(pin, W * 0.012f, sp.emblem, Brass)
        } else if (sp != null) drawEmblem(pin, W * 0.012f, sp.emblem, Brass)
        else drawCircle(Brass, radius = W * 0.011f, center = pin)
    }
    // The Corps Commander's collar stars, one at each end of the collar
    if (look.commander && u.commanderMark == com.example.domain.model.CommanderMark.COLLAR_STARS)
        for (s in listOf(-1f, 1f)) drawStar(Offset(x(0.5f + s * 0.078f), y(0.2f)), W * 0.021f, Color(0xFFF0C95C))

    // Founders' Gray: Aegis crimson piping down the front on either side of the buttons and along the hem
    if (u.coat == com.example.domain.model.CoatColor.HERITAGE_GRAY) {
        val piping = Color(0xFF8C1D28)
        for (side in listOf(-1f, 1f)) drawLine(piping, Offset(x(0.5f + side * 0.026f), y(0.214f)), Offset(x(0.5f + side * 0.026f), y(0.455f)), strokeWidth = W * 0.006f)
        drawPath(Path().apply { moveTo(x(0.322f), y(0.437f)); lineTo(x(0.5f), y(0.458f)); lineTo(x(0.678f), y(0.437f)) }, piping, style = Stroke(W * 0.006f))
    }
    // A single column of brass buttons down the center
    for (i in 0 until 7) drawButton(Offset(x(0.5f), y(0.226f + i * 0.031f)), W * 0.017f, button, u.buttons == com.example.domain.model.ButtonStyle.AEGIS_CREST)

    // Rank chevrons on both upper sleeves
    val insignia = Color(regalia.insignia.argb)
    if (look.chevrons) for (left in listOf(true, false)) {
        val cx = if (left) 0.205f else 0.795f
        val tilt = if (left) 0.012f else -0.012f
        drawRankMark(x(cx + tilt), y(if (look.rank.insignia.star) 0.25f else 0.262f), W * 0.045f, H * 0.016f, W * 0.014f, insignia, look.rank.insignia)
    }
    // Officers' cuff braid: one gold ring per grade above the cuff; an Austrian knot for the Major, and a
    // fourth ring with a double knot for the First Captain
    if (look.braid) for (hx in listOf(0.225f, 0.775f)) {
        val rings = when (look.officerLevel) { 1 -> 1; 2 -> 2; 5 -> 4; else -> 3 }
        repeat(rings) { i ->
            val yy = 0.442f - i * 0.0095f
            drawLine(Gold, Offset(x(hx - 0.054f), y(yy)), Offset(x(hx + 0.054f), y(yy)), strokeWidth = H * 0.0055f)
        }
        if (look.officerLevel >= 4) {
            val base = 0.442f - (rings - 1) * 0.0095f - 0.004f
            fun knot(w: Float, h: Float) = Path().apply {
                moveTo(x(hx), y(base))
                cubicTo(x(hx - w), y(base - h * 0.4f), x(hx - w * 0.6f), y(base - h), x(hx), y(base - h * 0.7f))
                cubicTo(x(hx + w * 0.6f), y(base - h), x(hx + w), y(base - h * 0.4f), x(hx), y(base))
            }
            drawPath(knot(0.05f, 0.05f), Gold, style = Stroke(H * 0.0038f))
            if (look.officerLevel == 5) drawPath(knot(0.034f, 0.078f), Gold, style = Stroke(H * 0.0038f))
        }
    }
    // Service hashmarks on the left cuff: one per year completed (above the braid when an officer wears it)
    if (!look.braid || look.officerHashmarks) repeat(cadet.classYear.stripes) { i ->
        val yy = (if (look.braid) 0.40f else 0.43f) - i * 0.014f
        drawLine(trim, Offset(x(0.19f), y(yy + 0.008f)), Offset(x(0.26f), y(yy - 0.004f)), strokeWidth = W * 0.012f)
    }

    // Belts
    val beltColor = if (u.belts == Belts.BLACK_LEATHER) ShoeBlack else White
    drawRect(beltColor, Offset(x(0.315f), y(0.415f)), Size(W * 0.37f, H * 0.022f))
    drawRect(Brass, Offset(x(0.465f), y(0.413f)), Size(W * 0.07f, H * 0.026f))

    // Breast pockets: pointed flaps with a small button, pocket seams below
    for (s in listOf(-1f, 1f)) {
        val pcx = 0.5f + s * PARADE_POCKET_DX
        val seam = lerp(Color(u.coat.argb), Color.Black, 0.28f)
        drawRect(seam, Offset(x(pcx - 0.058f), y(0.279f)), Size(W * 0.116f, H * 0.056f), style = Stroke(W * 0.005f))
        val flap = Path().apply {
            moveTo(x(pcx - 0.062f), y(0.265f)); lineTo(x(pcx + 0.062f), y(0.265f))
            lineTo(x(pcx + 0.062f), y(0.279f)); lineTo(x(pcx), y(0.287f)); lineTo(x(pcx - 0.062f), y(0.279f)); close()
        }
        drawPath(flap, lerp(Color(u.coat.argb), Color.Black, 0.08f))
        drawPath(flap, seam, style = Stroke(W * 0.005f))
        drawButton(Offset(x(pcx), y(0.279f)), W * 0.011f, button, false)
    }

    drawShoulderBoards(box, look, trim)
    drawParadeAwards(box, cadet)
    // Shoulder cord on the cadet's right shoulder (viewer's left), braided in the branch colors
    if (sp != null && u.specialtyMark == com.example.domain.model.SpecialtyMark.BRASS_AND_CORD) {
        val a1 = Color(sp.color); val a2 = Color(sp.cordAccent)
        for (loop in 0..1) {
            val p = Path().apply {
                moveTo(x(0.255f), y(0.212f))
                cubicTo(x(0.25f - loop * 0.012f), y(0.255f + loop * 0.02f), x(0.31f), y(0.29f + loop * 0.02f), x(0.335f), y(0.245f + loop * 0.012f))
            }
            drawPath(p, a1, style = Stroke(W * 0.014f, cap = StrokeCap.Round))
            drawPath(p, a2, style = Stroke(W * 0.014f, cap = StrokeCap.Round, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(W * 0.012f, W * 0.012f))))
        }
        drawCircle(Brass, radius = W * 0.009f, center = Offset(x(0.335f), y(0.25f)))
    }

    // Officer's sash: around the waist, knotted at the left hip with tassels
    val goldSash = look.commander && look.uniform.commanderMark == com.example.domain.model.CommanderMark.GOLD_SASH
    (if (goldSash) 0xFFE2B84E else regalia.sash.argb)?.let { argb ->
        val sash = Color(argb)
        val dark = lerp(sash, Color.Black, 0.25f)
        drawRect(sash, Offset(x(0.315f), y(0.408f)), Size(W * 0.37f, H * 0.03f))
        for (i in 0..3) drawLine(dark, Offset(x(0.315f), y(0.412f + i * 0.007f)), Offset(x(0.685f), y(0.412f + i * 0.007f)), strokeWidth = W * 0.004f)
        drawRect(Brass, Offset(x(0.465f), y(0.411f)), Size(W * 0.07f, H * 0.024f))
        if (goldSash) {
            drawRect(BrassDark, Offset(x(0.465f), y(0.411f)), Size(W * 0.07f, H * 0.024f), style = Stroke(W * 0.006f))
            drawStar(Offset(x(0.5f), y(0.423f)), W * 0.014f, BrassDark)
        }
        drawCircle(sash, radius = W * 0.03f, center = Offset(x(0.36f), y(0.44f)))
        for (i in 0..1) drawLine(sash, Offset(x(0.35f + i * 0.025f), y(0.445f)), Offset(x(0.345f + i * 0.03f), y(0.53f)), strokeWidth = W * 0.022f, cap = StrokeCap.Round)
    }

    // Officer's sabre, worn in front at the left hip: scabbard angled forward, brass hilt and guard at the belt
    if (regalia.sabre) {
        val hilt = Offset(x(0.405f), y(0.405f))
        val throat = Offset(x(0.385f), y(0.44f))
        val tip = Offset(x(0.30f), y(0.62f))
        drawLine(Color(0xFF26272B), throat, tip, strokeWidth = W * 0.032f, cap = StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.18f), Offset(throat.x + W * 0.006f, throat.y), Offset(tip.x + W * 0.006f, tip.y), strokeWidth = W * 0.006f)
        drawLine(Brass, Offset(x(0.37f), y(0.448f)), Offset(x(0.40f), y(0.452f)), strokeWidth = W * 0.02f, cap = StrokeCap.Round)
        // Grip and pommel
        drawLine(Color(0xFFEDE6D3), throat, hilt, strokeWidth = W * 0.022f, cap = StrokeCap.Round)
        drawCircle(Brass, radius = W * 0.014f, center = hilt)
        // Crossguard and knuckle bow
        drawLine(Brass, Offset(x(0.355f), y(0.432f)), Offset(x(0.42f), y(0.448f)), strokeWidth = W * 0.014f, cap = StrokeCap.Round)
        val bow = Path().apply { moveTo(x(0.415f), y(0.446f)); quadraticTo(x(0.44f), y(0.42f), x(0.412f), y(0.402f)) }
        drawPath(bow, Brass, style = Stroke(W * 0.01f, cap = StrokeCap.Round))
        // Sword knot
        drawLine(Brass, Offset(x(0.40f), y(0.44f)), Offset(x(0.415f), y(0.48f)), strokeWidth = W * 0.006f)
        drawCircle(Brass, radius = W * 0.011f, center = Offset(x(0.416f), y(0.485f)))
    }
}

private fun DrawScope.drawFieldDetails(box: Rect, look: CadetLook) {
    val W = box.width; val H = box.height
    fun x(f: Float) = box.left + W * f
    fun y(f: Float) = box.top + H * f
    val shade = Color.Black.copy(alpha = 0.22f)
    // Fold-down collar
    val collarL = Path().apply { moveTo(x(0.40f), y(0.19f)); lineTo(x(0.5f), y(0.24f)); lineTo(x(0.43f), y(0.245f)); lineTo(x(0.36f), y(0.205f)); close() }
    val collarR = Path().apply { moveTo(x(0.60f), y(0.19f)); lineTo(x(0.5f), y(0.24f)); lineTo(x(0.57f), y(0.245f)); lineTo(x(0.64f), y(0.205f)); close() }
    drawPath(collarL, shade); drawPath(collarR, shade)
    // Zip line, chest pockets and name tape
    drawLine(shade, Offset(x(0.5f), y(0.24f)), Offset(x(0.5f), y(0.46f)), strokeWidth = W * 0.008f)
    for (s in listOf(-1f, 1f)) {
        drawRect(shade, Offset(x(0.5f + s * 0.12f - 0.065f), y(0.27f)), Size(W * 0.13f, H * 0.055f), style = Stroke(W * 0.006f))
        drawLine(shade, Offset(x(0.5f + s * 0.12f - 0.065f), y(0.283f)), Offset(x(0.5f + s * 0.12f + 0.065f), y(0.283f)), strokeWidth = W * 0.006f)
    }
    drawRect(Color(0xFF2F332E), Offset(x(0.565f), y(0.255f)), Size(W * 0.11f, H * 0.011f))
    // Rank tab on the chest: a solid tab with bold black chevrons, readable at a glance
    val tabTop = 0.296f
    val tabH = 0.052f
    val ink = Color(0xFF151614)
    // The tab is part of the uniform: the camo's base color, a touch lighter, with a faint stitched seam
    val tabFill = lerp(Color(look.uniform.fieldPattern.base), Color.White, 0.16f)
    drawRect(tabFill, Offset(x(0.458f), y(tabTop)), Size(W * 0.084f, H * tabH))
    drawRect(Color.Black.copy(alpha = 0.22f), Offset(x(0.458f), y(tabTop)), Size(W * 0.084f, H * tabH), style = Stroke(W * 0.003f))
    val n = look.rank.chevrons
    val ins = look.rank.insignia
    val units = ins.chevrons + ins.rockers + ins.bars + (if (ins.diamond) 0.9f else 0f) + (if (ins.star) 1f else 0f)
    val step = minOf(0.0095f, (tabH - 0.012f) / units.coerceAtLeast(1f))
    if (n > 0) drawRankMark(x(0.5f), y(tabTop + (tabH - step * units) / 2f), W * 0.032f, H * step, W * 0.009f, ink, ins)
    if (n == 0) {
        // Cadet Private: the academy disc
        drawCircle(ink, radius = W * 0.014f, center = Offset(x(0.5f), y(tabTop + tabH / 2)), style = Stroke(W * 0.006f))
        drawCircle(ink, radius = W * 0.005f, center = Offset(x(0.5f), y(tabTop + tabH / 2)))
    }
    // Rigger's belt
    drawRect(Color(0xFF1E201D), Offset(x(0.315f), y(0.42f)), Size(W * 0.37f, H * 0.018f))
    drawRect(Color(0xFF55585A), Offset(x(0.48f), y(0.419f)), Size(W * 0.04f, H * 0.02f))
}

private fun DrawScope.drawParadeHeadgear(head: Rect, u: com.example.domain.model.Worn, look: CadetLook, figureW: Float) {
    val hw = head.width; val hh = head.height; val cx = head.center.x
    val black = Color(0xFF17171A)
    val brow = head.top + hh * 0.30f
    val plume = u.regalia(look.rank).plume.argb?.let { Color(it) }
    fun visor(color: Color) = drawArc(color, 0f, 180f, true, Offset(cx - hw * 0.46f, brow - hh * 0.06f), Size(hw * 0.92f, hh * 0.16f))
    when (u.headgear) {
        Headgear.SHAKO, Headgear.HERITAGE_SHAKO -> {
            // The Founders' Shako stands taller and flares more, with a pompom when no plume is worn
            val founders = u.headgear == Headgear.HERITAGE_SHAKO
            val top = brow - hh * (if (founders) 0.74f else 0.62f)
            val flare = if (founders) 0.58f else 0.53f
            val body = Path().apply {
                moveTo(cx - hw * 0.47f, brow); lineTo(cx - hw * flare, top); lineTo(cx + hw * flare, top); lineTo(cx + hw * 0.47f, brow); close()
            }
            drawPath(body, black)
            if (founders) {
                // Brass cords looped across the front
                val cord = Path().apply { moveTo(cx - hw * 0.5f, top + hh * 0.18f); quadraticTo(cx, top + hh * 0.42f, cx + hw * 0.5f, top + hh * 0.18f) }
                drawPath(cord, Brass, style = Stroke(hh * 0.025f))
                if (plume == null) drawCircle(Color(u.trim.argb).takeIf { u.trim != com.example.domain.model.TrimColor.BLACK } ?: White, radius = hw * 0.11f, center = Offset(cx, top - hh * 0.06f))
            }
            drawRect(Color(u.trim.argb).takeIf { u.trim != com.example.domain.model.TrimColor.BLACK } ?: Brass, Offset(cx - hw * flare, top), Size(hw * flare * 2, hh * 0.05f))
            drawRect(Color.White.copy(alpha = 0.08f), Offset(cx - hw * 0.36f, top + hh * 0.06f), Size(hw * 0.12f, hh * 0.5f))
            // Brass Aegis plate: shield with a star
            drawShield(Offset(cx, brow - hh * 0.3f), hw * 0.26f, Brass)
            drawStar(Offset(cx, brow - hh * 0.32f), hw * 0.07f, BrassDark)
            // Chin scale strap and visor
            drawLine(Brass, Offset(cx - hw * 0.47f, brow - hh * 0.02f), Offset(cx + hw * 0.47f, brow - hh * 0.02f), strokeWidth = hh * 0.03f)
            visor(black)
            plume?.let { col ->
                val p = Path().apply {
                    moveTo(cx, top + hh * 0.02f)
                    cubicTo(cx - hw * 0.16f, top - hh * 0.18f, cx - hw * 0.08f, top - hh * 0.42f, cx, top - hh * 0.5f)
                    cubicTo(cx + hw * 0.08f, top - hh * 0.42f, cx + hw * 0.16f, top - hh * 0.18f, cx, top + hh * 0.02f)
                    close()
                }
                drawPath(p, col)
                drawLine(Color.Black.copy(alpha = 0.18f), Offset(cx, top), Offset(cx, top - hh * 0.46f), strokeWidth = hw * 0.015f)
            }
        }
        Headgear.KEPI -> {
            val top = brow - hh * 0.36f
            val crown = Path().apply {
                moveTo(cx - hw * 0.47f, brow); lineTo(cx - hw * 0.40f, top); lineTo(cx + hw * 0.52f, top - hh * 0.05f); lineTo(cx + hw * 0.47f, brow); close()
            }
            drawPath(crown, Color(u.coat.argb))
            drawRect(Color(u.trim.argb), Offset(cx - hw * 0.47f, brow - hh * 0.09f), Size(hw * 0.94f, hh * 0.09f))
            drawStar(Offset(cx, brow - hh * 0.2f), hw * 0.08f, Brass)
            visor(black)
            plume?.let { drawCircle(it, radius = hw * 0.09f, center = Offset(cx, top - hh * 0.06f)) }
        }
        Headgear.PEAKED_CAP -> {
            drawOval(Color(u.coat.argb), Offset(cx - hw * 0.62f, brow - hh * 0.34f), Size(hw * 1.24f, hh * 0.22f))
            drawRect(Color(u.trim.argb), Offset(cx - hw * 0.47f, brow - hh * 0.16f), Size(hw * 0.94f, hh * 0.16f))
            drawShield(Offset(cx, brow - hh * 0.2f), hw * 0.16f, Brass)
            visor(black)
            drawLine(Brass, Offset(cx - hw * 0.4f, brow + hh * 0.005f), Offset(cx + hw * 0.4f, brow + hh * 0.005f), strokeWidth = hh * 0.02f)
        }
    }
}

private fun DrawScope.drawFieldCover(head: Rect, cover: FieldCover, pattern: FieldPattern, seed: Int, figureW: Float) {
    val hw = head.width; val hh = head.height; val cx = head.center.x
    val brow = head.top + hh * 0.30f
    when (cover) {
        FieldCover.PATROL_CAP -> {
            val p = Path().apply {
                moveTo(cx - hw * 0.48f, brow); lineTo(cx - hw * 0.46f, brow - hh * 0.32f); lineTo(cx + hw * 0.46f, brow - hh * 0.32f); lineTo(cx + hw * 0.48f, brow); close()
            }
            drawCamo(p, pattern, seed + 31, figureW)
            drawArc(Color(pattern.spots[2]), 0f, 180f, true, Offset(cx - hw * 0.42f, brow - hh * 0.05f), Size(hw * 0.84f, hh * 0.14f))
        }
        FieldCover.BOONIE -> {
            val crown = Path().apply {
                moveTo(cx - hw * 0.47f, brow); quadraticTo(cx - hw * 0.5f, brow - hh * 0.34f, cx, brow - hh * 0.36f)
                quadraticTo(cx + hw * 0.5f, brow - hh * 0.34f, cx + hw * 0.47f, brow); close()
            }
            val brim = Path().apply { addOval(Rect(cx - hw * 0.78f, brow - hh * 0.07f, cx + hw * 0.78f, brow + hh * 0.09f)) }
            drawCamo(brim, pattern, seed + 41, figureW)
            drawCamo(crown, pattern, seed + 43, figureW)
            drawLine(Color.Black.copy(alpha = 0.25f), Offset(cx - hw * 0.47f, brow - hh * 0.06f), Offset(cx + hw * 0.47f, brow - hh * 0.06f), strokeWidth = hh * 0.03f)
        }
        FieldCover.HELMET -> {
            val dome = Path().apply {
                moveTo(cx - hw * 0.6f, brow + hh * 0.08f)
                cubicTo(cx - hw * 0.66f, brow - hh * 0.55f, cx + hw * 0.66f, brow - hh * 0.55f, cx + hw * 0.6f, brow + hh * 0.08f)
                close()
            }
            drawCamo(dome, pattern, seed + 51, figureW)
            drawLine(Color.Black.copy(alpha = 0.3f), Offset(cx - hw * 0.6f, brow + hh * 0.07f), Offset(cx + hw * 0.6f, brow + hh * 0.07f), strokeWidth = hh * 0.025f)
            for (s in listOf(-1f, 1f)) drawLine(Color(0xFF2A2A28), Offset(cx + s * hw * 0.5f, brow + hh * 0.08f), Offset(cx + s * hw * 0.32f, head.bottom - hh * 0.12f), strokeWidth = hh * 0.025f)
        }
    }
}

/** Fills [path] with a camouflage pattern: square pixels for digital, soft blobs otherwise. */
private fun DrawScope.drawCamo(path: Path, pattern: FieldPattern, seed: Int, figureW: Float) {
    val r = CadetFace.Seq(seed * 977 + pattern.ordinal)
    val b = path.getBounds()
    clipPath(path) {
        drawRect(Color(pattern.base), b.topLeft, b.size)
        val n = ((b.width * b.height) / (figureW * figureW) * 90).toInt().coerceIn(6, 160)
        repeat(n) {
            val col = Color(pattern.spots[r.next(pattern.spots.size)])
            val px = b.left + b.width * r.next(1000) / 1000f
            val py = b.top + b.height * r.next(1000) / 1000f
            if (pattern == FieldPattern.AEGIS_DIGITAL) {
                val s = figureW * (0.025f + r.next(3) * 0.012f)
                drawRect(col, Offset(px, py), Size(s * (1 + r.next(2)), s))
            } else {
                val w = figureW * (0.05f + r.next(5) * 0.015f)
                drawOval(col, Offset(px, py), Size(w, w * (0.5f + r.next(5) * 0.1f)))
            }
        }
    }
}

private fun DrawScope.drawButton(center: Offset, r: Float, color: Color, crest: Boolean) {
    drawCircle(lerp(color, Color.Black, 0.35f), radius = r, center = center)
    drawCircle(color, radius = r * 0.85f, center = Offset(center.x - r * 0.08f, center.y - r * 0.08f))
    if (crest) drawCircle(lerp(color, Color.Black, 0.3f), radius = r * 0.35f, center = center)
    else drawCircle(Color.White.copy(alpha = 0.5f), radius = r * 0.25f, center = Offset(center.x - r * 0.3f, center.y - r * 0.3f))
}

fun DrawScope.drawStar(center: Offset, r: Float, color: Color) {
    val p = Path()
    for (i in 0 until 10) {
        val rr = if (i % 2 == 0) r else r * 0.42f
        val a = Math.toRadians(-90.0 + i * 36.0)
        val px = center.x + rr * cos(a).toFloat(); val py = center.y + rr * sin(a).toFloat()
        if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
    }
    p.close()
    drawPath(p, color)
}

private fun DrawScope.drawShield(center: Offset, w: Float, color: Color) {
    val h = w * 1.15f
    val p = Path().apply {
        moveTo(center.x - w / 2, center.y - h / 2); lineTo(center.x + w / 2, center.y - h / 2)
        lineTo(center.x + w / 2, center.y)
        quadraticTo(center.x + w / 2, center.y + h * 0.35f, center.x, center.y + h / 2)
        quadraticTo(center.x - w / 2, center.y + h * 0.35f, center.x - w / 2, center.y)
        close()
    }
    drawPath(p, color)
}

/** Ribbon order of precedence, highest first. */
val RIBBON_ORDER = listOf(
    Award.SUPERINTENDENTS_LAUREL, Award.COMMANDANTS_COMMENDATION, Award.HONOR_CODE,
    Award.DEANS_LIST, Award.LEADERSHIP, Award.IRON_CRUCIBLE
)
val BADGE_ORDER = listOf(Award.MARKSMANSHIP, Award.FIELD_DOCTRINE, Award.PHYSICAL_EXCELLENCE)

/** A ribbon bar: stripes run edge to center and are mirrored. Repeats add small brass stars. */
fun DrawScope.drawRibbonBar(topLeft: Offset, size: Size, award: Award, count: Int) {
    val bands = award.stripes + award.stripes.dropLast(1).reversed()
    val bw = size.width / bands.size
    bands.forEachIndexed { i, argb -> drawRect(Color(argb), Offset(topLeft.x + i * bw, topLeft.y), Size(bw + 0.5f, size.height)) }
    drawRect(Color.Black.copy(alpha = 0.25f), topLeft, size, style = Stroke(size.height * 0.08f))
    val stars = (count - 1).coerceIn(0, 3)
    for (i in 0 until stars) {
        val cx = topLeft.x + size.width * (0.5f + (i - (stars - 1) / 2f) * 0.28f)
        drawStar(Offset(cx, topLeft.y + size.height / 2), size.height * 0.42f, Brass)
    }
}

/** Metal skill badge icon. [grade] picks the Marksmanship bar count. */
fun DrawScope.drawBadge(center: Offset, r: Float, award: Award, grade: Int, subdued: Boolean = false) {
    val metal = if (subdued) Color(0xFF2B2E2A) else when (award) {
        Award.MARKSMANSHIP -> Color(0xFFC9CED4)
        Award.FIELD_DOCTRINE -> Color(0xFFB08A4E)
        else -> Brass
    }
    val dark = if (subdued) Color(0xFF151715) else lerp(metal, Color.Black, 0.4f)
    when (award) {
        Award.MARKSMANSHIP -> {
            // Crossed rifles over a target, with a bar per grade below
            drawCircle(metal, radius = r * 0.62f, center = center)
            drawCircle(dark, radius = r * 0.36f, center = center, style = Stroke(r * 0.14f))
            drawCircle(dark, radius = r * 0.12f, center = center)
            drawLine(metal, Offset(center.x - r, center.y - r * 0.7f), Offset(center.x + r, center.y + r * 0.7f), strokeWidth = r * 0.2f)
            drawLine(metal, Offset(center.x + r, center.y - r * 0.7f), Offset(center.x - r, center.y + r * 0.7f), strokeWidth = r * 0.2f)
            repeat(grade.coerceIn(1, 3)) { i ->
                drawLine(metal, Offset(center.x - r * 0.55f, center.y + r * (1.05f + i * 0.3f)), Offset(center.x + r * 0.55f, center.y + r * (1.05f + i * 0.3f)), strokeWidth = r * 0.18f)
            }
        }
        Award.FIELD_DOCTRINE -> {
            // Compass rose
            drawCircle(metal, radius = r * 0.85f, center = center, style = Stroke(r * 0.18f))
            val p = Path().apply {
                moveTo(center.x, center.y - r); lineTo(center.x + r * 0.22f, center.y); lineTo(center.x, center.y + r)
                lineTo(center.x - r * 0.22f, center.y); close()
            }
            drawPath(p, metal)
            drawLine(metal, Offset(center.x - r, center.y), Offset(center.x + r, center.y), strokeWidth = r * 0.16f)
        }
        else -> {
            // Star in a laurel ring
            drawCircle(metal, radius = r * 0.9f, center = center, style = Stroke(r * 0.2f))
            drawStar(center, r * 0.62f, metal)
        }
    }
}

private fun DrawScope.drawParadeAwards(box: Rect, cadet: Cadet) {
    val W = box.width; val H = box.height
    fun x(f: Float) = box.left + W * f
    fun y(f: Float) = box.top + H * f
    // Ribbon rack on the cadet's left breast (viewer's right), three to a row, building upward
    val ribbons = RIBBON_ORDER.filter { cadet.holds(it) }
    // Ribbon proportions follow Aegis Ops: about a fifth of a head wide and 3.5 times wider than tall
    val rw = W * 0.042f; val rh = H * 0.005f; val gap = W * 0.0028f; val gapY = H * 0.0015f
    val baseY = y(0.262f)
    ribbons.chunked(3).forEachIndexed { row, chunk ->
        val rowW = chunk.size * rw + (chunk.size - 1) * gap
        val left = x(0.5f + PARADE_POCKET_DX) - rowW / 2
        chunk.forEachIndexed { i, a ->
            drawRibbonBar(Offset(left + i * (rw + gap), baseY - (row + 1) * (rh + gapY)), Size(rw, rh), a, cadet.awards[a] ?: 0)
        }
    }
    // Skill badges pinned on the left pocket, below the flap
    val badges = BADGE_ORDER.filter { cadet.holds(it) }
    badges.forEachIndexed { i, a ->
        val cx = x(0.5f + PARADE_POCKET_DX) + (i - (badges.size - 1) / 2f) * W * 0.036f
        drawBadge(Offset(cx, y(0.298f)), W * 0.013f, a, cadet.awards[a] ?: 1)
    }
    // Unit award on the right breast (viewer's left), in a brass frame
    if (cadet.holds(Award.HONOR_COMPANY)) {
        val tl = Offset(x(0.5f - PARADE_POCKET_DX) - rw / 2, baseY - rh - gapY)
        drawRect(Brass, Offset(tl.x - W * 0.004f, tl.y - W * 0.004f), Size(rw + W * 0.008f, rh + W * 0.008f))
        drawRibbonBar(tl, Size(rw, rh), Award.HONOR_COMPANY, 1)
    }
    // Cadet of the Year: worn at the neck on a crimson ribbon
    if (cadet.holds(Award.CADET_OF_THE_YEAR)) {
        val crimson = Color(0xFFA6232F)
        drawLine(crimson, Offset(x(0.455f), y(0.2f)), Offset(x(0.5f), y(0.232f)), strokeWidth = W * 0.016f)
        drawLine(crimson, Offset(x(0.545f), y(0.2f)), Offset(x(0.5f), y(0.232f)), strokeWidth = W * 0.016f)
        drawCircle(Brass, radius = W * 0.026f, center = Offset(x(0.5f), y(0.243f)))
        drawStar(Offset(x(0.5f), y(0.243f)), W * 0.018f, BrassDark)
    }
}

/** On the field uniform only skill badges show, as subdued cloth patches above the left pocket. */
private fun DrawScope.drawFieldBadges(box: Rect, cadet: Cadet) {
    val W = box.width; val H = box.height
    val badges = BADGE_ORDER.filter { cadet.holds(it) }
    badges.forEachIndexed { i, a ->
        val cx = box.left + W * (0.62f + (i - (badges.size - 1) / 2f) * 0.042f)
        drawBadge(Offset(cx, box.top + H * 0.241f), W * 0.014f, a, cadet.awards[a] ?: 1, subdued = true)
    }
}

/** A specialty's emblem, drawn small enough for collar brass. */
fun DrawScope.drawEmblem(c: Offset, r: Float, e: com.example.domain.model.Emblem, color: Color) {
    val st = Stroke(r * 0.28f, cap = StrokeCap.Round)
    when (e) {
        com.example.domain.model.Emblem.STAR -> drawStar(c, r, color)
        com.example.domain.model.Emblem.CROSSED_RIFLES -> {
            drawLine(color, Offset(c.x - r, c.y + r * 0.8f), Offset(c.x + r, c.y - r * 0.8f), strokeWidth = r * 0.3f)
            drawLine(color, Offset(c.x + r, c.y + r * 0.8f), Offset(c.x - r, c.y - r * 0.8f), strokeWidth = r * 0.3f)
        }
        com.example.domain.model.Emblem.CASTLE -> {
            drawRect(color, Offset(c.x - r * 0.9f, c.y - r * 0.2f), Size(r * 1.8f, r * 0.9f))
            for (i in 0..2) drawRect(color, Offset(c.x - r * 0.9f + i * r * 0.65f, c.y - r * 0.75f), Size(r * 0.5f, r * 0.6f))
        }
        com.example.domain.model.Emblem.CADUCEUS -> {
            drawLine(color, Offset(c.x, c.y - r), Offset(c.x, c.y + r), strokeWidth = r * 0.25f)
            drawArc(color, 180f, 180f, false, Offset(c.x - r * 0.9f, c.y - r * 0.9f), Size(r * 1.8f, r * 0.8f), style = st)
            drawArc(color, 0f, 180f, false, Offset(c.x - r * 0.5f, c.y - r * 0.2f), Size(r, r * 0.6f), style = st)
        }
        com.example.domain.model.Emblem.LIGHTNING -> {
            val p = Path().apply { moveTo(c.x + r * 0.3f, c.y - r); lineTo(c.x - r * 0.4f, c.y + r * 0.1f); lineTo(c.x + r * 0.1f, c.y + r * 0.1f); lineTo(c.x - r * 0.3f, c.y + r); lineTo(c.x + r * 0.5f, c.y - r * 0.15f); lineTo(c.x, c.y - r * 0.15f); close() }
            drawPath(p, color)
        }
        com.example.domain.model.Emblem.ARROWHEAD -> {
            val p = Path().apply { moveTo(c.x, c.y - r); lineTo(c.x + r * 0.75f, c.y + r * 0.8f); lineTo(c.x, c.y + r * 0.4f); lineTo(c.x - r * 0.75f, c.y + r * 0.8f); close() }
            drawPath(p, color)
        }
    }
}

/**
 * Rank insignia stacked from [top]: a star above, then chevrons, a diamond, rockers (curved) and bars.
 * [halfW] is half a chevron's width; [step] the spacing between marks.
 */
fun DrawScope.drawRankMark(cx: Float, top: Float, halfW: Float, step: Float, stroke: Float, color: Color, ins: com.example.domain.model.RankInsignia) {
    var y = top
    if (ins.star) { drawStar(Offset(cx, y + step * 0.45f), halfW * 0.5f, color); y += step * 1.0f }
    repeat(ins.chevrons) {
        val p = Path().apply { moveTo(cx - halfW, y); lineTo(cx, y + step); lineTo(cx + halfW, y) }
        drawPath(p, color, style = Stroke(stroke))
        y += step
    }
    if (ins.diamond) {
        val d = step * 0.55f
        val p = Path().apply { moveTo(cx, y + step * 0.1f); lineTo(cx + d * 0.7f, y + step * 0.1f + d); lineTo(cx, y + step * 0.1f + d * 2); lineTo(cx - d * 0.7f, y + step * 0.1f + d); close() }
        drawPath(p, color)
        y += step * 0.9f + d
    }
    repeat(ins.rockers) {
        val p = Path().apply { moveTo(cx - halfW, y + step * 0.2f); quadraticTo(cx, y + step * 1.2f, cx + halfW, y + step * 0.2f) }
        drawPath(p, color, style = Stroke(stroke))
        y += step
    }
    repeat(ins.bars) {
        drawLine(color, Offset(cx - halfW * 0.9f, y + step * 0.6f), Offset(cx + halfW * 0.9f, y + step * 0.6f), strokeWidth = stroke)
        y += step
    }
}

private val Gold = Color(0xFFE2B649)
private val GoldDark = Color(0xFFA77B22)

/**
 * Shoulder boards along the top of each shoulder in the company's color. Corps staff wear gold boards and a
 * gold aiguillette looped from the left shoulder (viewer's right).
 */
private fun DrawScope.drawShoulderBoards(box: Rect, look: CadetLook, trim: Color) {
    val W = box.width; val H = box.height
    fun x(f: Float) = box.left + W * f
    fun y(f: Float) = box.top + H * f
    val board = when {
        look.corpsStaff -> Gold
        look.company != null -> Color(look.company.color)
        else -> trim
    }
    val edge = if (look.corpsStaff) GoldDark else Color.Black.copy(alpha = 0.35f)
    for (side in listOf(-1f, 1f)) {
        fun sx(f: Float) = x(0.5f + side * (f - 0.5f))
        val p = Path().apply {
            moveTo(sx(0.245f), y(0.209f)); lineTo(sx(0.385f), y(0.193f))
            lineTo(sx(0.39f), y(0.203f)); lineTo(sx(0.25f), y(0.220f)); close()
        }
        drawPath(p, board)
        drawPath(p, edge, style = Stroke(W * 0.003f))
        drawCircle(if (look.corpsStaff) GoldDark else Brass, radius = W * 0.007f, center = Offset(sx(0.372f), y(0.199f)))
        // Officers' pips along the board: diamonds for company grade, stars for field grade
        if (look.pips) {
            val pip = if (look.corpsStaff) Color(0xFFF4F2EE) else Gold
            val n = if (look.officerLevel <= 3) look.officerLevel else look.officerLevel - 3
            repeat(n) { i ->
                val t = 0.275f + i * 0.036f
                val c = Offset(sx(t), y(0.2135f - (t - 0.245f) * 0.115f))
                if (look.officerLevel <= 3) {
                    val d = W * 0.0125f
                    drawPath(Path().apply { moveTo(c.x, c.y - d); lineTo(c.x + d * 0.7f, c.y); lineTo(c.x, c.y + d); lineTo(c.x - d * 0.7f, c.y); close() }, pip)
                } else drawStar(c, W * 0.016f, pip)
            }
        }
    }
    if (look.corpsStaff) {
        // Gold aiguillette: braided loops from the left shoulder under the arm, with brass-tipped aiglets
        for (loop in 0..2) {
            val p = Path().apply {
                // Looped under the arm, clear of the ribbon rack on the breast
                moveTo(x(0.745f), y(0.208f))
                cubicTo(x(0.775f + loop * 0.006f), y(0.26f + loop * 0.02f), x(0.715f), y(0.30f + loop * 0.016f), x(0.685f - loop * 0.004f), y(0.222f + loop * 0.004f))
            }
            drawPath(p, Gold, style = Stroke(W * 0.010f, cap = StrokeCap.Round))
            drawPath(p, GoldDark, style = Stroke(W * 0.010f, cap = StrokeCap.Round, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(W * 0.006f, W * 0.008f))))
        }
        for (i in 0..1) {
            val tip = Offset(x(0.69f + i * 0.016f), y(0.262f + i * 0.01f))
            drawLine(Gold, Offset(x(0.688f + i * 0.008f), y(0.228f)), tip, strokeWidth = W * 0.008f)
            drawPath(Path().apply { moveTo(tip.x - W * 0.008f, tip.y); lineTo(tip.x, tip.y + H * 0.012f); lineTo(tip.x + W * 0.008f, tip.y); close() }, Brass)
        }
    }
}
