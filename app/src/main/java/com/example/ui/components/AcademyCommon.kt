package com.example.ui.components

import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.ReportTone
import com.example.ui.theme.LocalAcademyColors
import com.example.ui.theme.MonoStyle
import kotlin.math.cos
import kotlin.math.sin

/** A carved-stone card: flat surface, a 1dp stone border and a brass hairline under the title. */
@Composable
fun StoneCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    /** When set, the card collapses to its title; tapping the title toggles it. */
    collapsed: Boolean? = null,
    onToggle: () -> Unit = {},
    /** A line under the title that stays visible when the card is collapsed. */
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val extra = LocalAcademyColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, extra.stoneLine)
    ) {
        Column(Modifier.padding(14.dp)) {
            if (title != null) {
                Row(
                    Modifier.then(if (collapsed != null) Modifier.clickable(onClick = onToggle).heightIn(min = 40.dp) else Modifier),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title.uppercase(), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                    trailing?.invoke()
                    if (collapsed != null) androidx.compose.material3.Icon(
                        if (collapsed) androidx.compose.material.icons.Icons.Filled.ExpandMore else androidx.compose.material.icons.Icons.Filled.ExpandLess,
                        contentDescription = if (collapsed) "Expand" else "Collapse", tint = extra.brass, modifier = Modifier.padding(start = 6.dp)
                    )
                }
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.labelMedium, color = extra.brass,
                    modifier = Modifier.then(if (collapsed != null) Modifier.clickable(onClick = onToggle) else Modifier))
                if (collapsed != true) Box(Modifier.padding(top = 6.dp, bottom = 10.dp).fillMaxWidth().height(1.dp).background(extra.brass.copy(alpha = 0.6f)))
            }
            if (collapsed != true) content()
        }
    }
}

@Composable
fun Kpi(label: String, value: String, modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.onSurface, onClick: (() -> Unit)? = null) {
    Column(
        modifier
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(label.uppercase() + if (onClick != null) "  +" else "", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(value, style = MonoStyle.copy(fontWeight = FontWeight.Bold), color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A 0..100 bar with a spring fill. */
@Composable
fun StatBar(label: String, value: Double, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary, suffix: String? = null) {
    val fill by animateFloatAsState((value / 100.0).toFloat().coerceIn(0f, 1f), spring(dampingRatio = 0.8f, stiffness = 200f), label = "bar")
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(88.dp), maxLines = 1)
        Box(
            Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(5.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(Modifier.fillMaxWidth(fill).height(10.dp).clip(RoundedCornerShape(5.dp)).background(color))
        }
        Spacer(Modifier.width(8.dp))
        Text(suffix ?: value.toInt().toString(), style = MonoStyle, modifier = Modifier.width(40.dp), maxLines = 1)
    }
}

@Composable
fun toneColor(t: ReportTone): Color {
    val x = LocalAcademyColors.current
    return when (t) {
        ReportTone.GOOD -> x.positive
        ReportTone.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
        ReportTone.WARN -> x.warning
        ReportTone.BAD -> x.negative
        ReportTone.CEREMONY -> x.brass
    }
}

@Composable
fun ToneDot(t: ReportTone, size: Dp = 8.dp) {
    Box(Modifier.padding(top = 6.dp).size(size).clip(RoundedCornerShape(50)).background(toneColor(t)))
}

@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        modifier = modifier
            .border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        maxLines = 1
    )
}

/** The academy crest: a brass-rimmed crimson shield with a chevron and star. */
@Composable
fun AcademyCrest(size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        fun shield(inset: Float) = Path().apply {
            moveTo(w * 0.5f, h * (0.03f + inset))
            lineTo(w * (0.94f - inset), h * (0.16f + inset))
            lineTo(w * (0.94f - inset), h * 0.52f)
            cubicTo(w * (0.94f - inset), h * 0.76f, w * 0.74f, h * (0.9f - inset), w * 0.5f, h * (0.98f - inset))
            cubicTo(w * 0.26f, h * (0.9f - inset), w * (0.06f + inset), h * 0.76f, w * (0.06f + inset), h * 0.52f)
            lineTo(w * (0.06f + inset), h * (0.16f + inset))
            close()
        }
        drawPath(shield(0f), Color(0xFFB5852A))
        drawPath(shield(0.05f), Color(0xFF8C1D28))
        val gold = Color(0xFFD9AE4F)
        val chevron = Path().apply {
            moveTo(w * 0.24f, h * 0.68f); lineTo(w * 0.5f, h * 0.52f); lineTo(w * 0.76f, h * 0.68f)
            lineTo(w * 0.76f, h * 0.77f); lineTo(w * 0.5f, h * 0.61f); lineTo(w * 0.24f, h * 0.77f); close()
        }
        drawPath(chevron, gold)
        val star = Path()
        val c = Offset(w * 0.5f, h * 0.33f)
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) w * 0.16f else w * 0.065f
            val a = Math.toRadians(-90.0 + i * 36.0)
            val p = Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat())
            if (i == 0) star.moveTo(p.x, p.y) else star.lineTo(p.x, p.y)
        }
        star.close()
        drawPath(star, gold)
        drawPath(shield(0.05f), Color(0x33000000), style = Stroke(w * 0.01f))
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelMedium, color = LocalAcademyColors.current.brass, modifier = modifier.padding(vertical = 4.dp))
}

@Composable
fun SpacedColumn(modifier: Modifier = Modifier, gap: Dp = 12.dp, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap), content = content)

fun signed(n: Int) = if (n >= 0) "+$n" else "$n"
fun money(n: Int): String = "%,d".format(n)
