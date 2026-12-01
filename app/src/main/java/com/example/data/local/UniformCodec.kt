package com.example.data.local

import com.example.domain.model.ButtonStyle
import com.example.domain.model.RankGroup
import com.example.domain.model.CommanderMark
import com.example.domain.model.ParadePiece
import com.example.domain.model.CoatColor
import com.example.domain.model.FieldCover
import com.example.domain.model.FieldPattern
import com.example.domain.model.Headgear
import com.example.domain.model.InsigniaColor
import com.example.domain.model.Plume
import com.example.domain.model.RankRegalia
import com.example.domain.model.Sash
import com.example.domain.model.SpecialtyMark
import com.example.domain.model.Belts
import com.example.domain.model.TrimColor
import com.example.domain.model.Trousers
import com.example.domain.model.UniformConfig

/** Uniform config as "key=VALUE;..." with per-group entries "group.PLEBE=plume,sash,sabre,insignia". Unknown values fall back to defaults. */
object UniformCodec {
    private inline fun <reified E : Enum<E>> e(v: String?, d: E): E = enumValues<E>().firstOrNull { it.name == v } ?: d

    fun encode(u: UniformConfig): String = buildList {
        add("coat=${u.coat.name}"); add("trim=${u.trim.name}"); add("buttons=${u.buttons.name}")
        add("trousers=${u.trousers.name}"); add("headgear=${u.headgear.name}"); add("belts=${u.belts.name}")
        add("field=${u.fieldPattern.name}"); add("cover=${u.fieldCover.name}"); add("mark=${u.specialtyMark.name}"); add("cmd=${u.commanderMark.name}")
        ParadePiece.entries.forEach { p -> add("since.${p.name}=${u.adopted(p)}") }
        RankGroup.entries.forEach { r ->
            val g = u.regalia(r)
            add("group.${r.name}=${g.plume.name},${g.sash.name},${g.sabre},${g.insignia.name}")
        }
    }.joinToString(";")

    fun decode(csv: String): UniformConfig {
        val m = csv.split(";").filter { "=" in it }.associate { it.substringBefore("=") to it.substringAfter("=") }
        val d = UniformConfig()
        return UniformConfig(
            coat = e(m["coat"], d.coat), trim = e(m["trim"], d.trim), buttons = e(m["buttons"], d.buttons), trousers = e(m["trousers"], d.trousers), headgear = e(m["headgear"], d.headgear),
            belts = e(m["belts"], d.belts), specialtyMark = e(m["mark"], d.specialtyMark), fieldPattern = e(m["field"], d.fieldPattern), fieldCover = e(m["cover"], d.fieldCover),
            commanderMark = e(m["cmd"], d.commanderMark),
            since = ParadePiece.entries.associateWith { p -> m["since.${p.name}"]?.toIntOrNull() ?: d.adopted(p) },
            ranks = RankGroup.entries.associateWith { r ->
                val def = d.regalia(r)
                val p = m["group.${r.name}"]?.split(",") ?: return@associateWith def
                RankRegalia(
                    plume = e(p.getOrNull(0), def.plume), sash = e(p.getOrNull(1), def.sash),
                    sabre = p.getOrNull(2)?.toBooleanStrictOrNull() ?: def.sabre, insignia = e(p.getOrNull(3), def.insignia)
                )
            }
        )
    }
}
