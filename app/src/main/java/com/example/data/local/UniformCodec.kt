package com.example.data.local

import com.example.domain.model.Dress
import com.example.domain.model.RankGroup
import com.example.domain.model.RankRegalia
import com.example.domain.model.UniformConfig

/**
 * Uniform orders as "key=VALUE;..." with one entry per group:
 * "group.PLEBE=coat,trim,buttons,trousers,headgear,belts,plume,sash,sabre,insignia". Unknown values fall back to defaults.
 */
object UniformCodec {
    private inline fun <reified E : Enum<E>> e(v: String?, d: E): E = enumValues<E>().firstOrNull { it.name == v } ?: d

    fun encode(u: UniformConfig): String = buildList {
        add("field=${u.fieldPattern.name}"); add("cover=${u.fieldCover.name}"); add("cmd=${u.commanderMark.name}")
        RankGroup.entries.forEach { g ->
            val d = u.dress(g); val r = d.regalia
            add("group.${g.name}=" + listOf(d.coat.name, d.trim.name, d.buttons.name, d.trousers.name, d.headgear.name, d.belts.name,
                r.plume.name, r.sash.name, r.sabre.toString(), r.insignia.name, d.specialtyMark.name).joinToString(","))
        }
    }.joinToString(";")

    fun decode(csv: String): UniformConfig {
        val m = csv.split(";").filter { "=" in it }.associate { it.substringBefore("=") to it.substringAfter("=") }
        val d = UniformConfig()
        return UniformConfig(
            fieldPattern = e(m["field"], d.fieldPattern), fieldCover = e(m["cover"], d.fieldCover),
            commanderMark = e(m["cmd"], d.commanderMark),
            groups = RankGroup.entries.associateWith { g ->
                val def = d.dress(g)
                val p = m["group.${g.name}"]?.split(",") ?: return@associateWith def
                Dress(
                    coat = e(p.getOrNull(0), def.coat), trim = e(p.getOrNull(1), def.trim), buttons = e(p.getOrNull(2), def.buttons),
                    trousers = e(p.getOrNull(3), def.trousers), headgear = e(p.getOrNull(4), def.headgear), belts = e(p.getOrNull(5), def.belts),
                    regalia = RankRegalia(
                        plume = e(p.getOrNull(6), def.regalia.plume), sash = e(p.getOrNull(7), def.regalia.sash),
                        sabre = p.getOrNull(8)?.toBooleanStrictOrNull() ?: def.regalia.sabre, insignia = e(p.getOrNull(9), def.regalia.insignia)
                    ),
                    specialtyMark = e(p.getOrNull(10), def.specialtyMark)
                )
            }
        )
    }
}
