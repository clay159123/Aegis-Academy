package com.example.data.local

import com.example.domain.model.Award
import com.example.domain.model.CadetRank
import com.example.domain.model.Ceremony
import com.example.domain.model.CeremonyKind
import com.example.domain.model.ClassYear
import com.example.domain.model.Company
import com.example.domain.model.Semester
import com.example.domain.model.Sitter
import com.example.domain.model.SkinTone
import com.example.domain.model.Specialty

/**
 * Ceremonies as text: one per line, "KIND|year|SEMESTER" then each sitter after a "~", its fields split by
 * "^" and its awards as "AWARD:n,AWARD:n". Anything unreadable is skipped.
 */
object CeremonyCodec {
    private fun clean(s: String) = s.replace(Regex("[~^|\\n,:]"), " ")
    private inline fun <reified E : Enum<E>> e(v: String?): E? = enumValues<E>().firstOrNull { it.name == v }

    fun encode(c: Ceremony?): String = c?.let { listOf(it) }?.let(::encodeAll) ?: ""

    fun encodeAll(list: List<Ceremony>): String = list.joinToString("\n") { c ->
        (listOf("${c.kind.name}|${c.year}|${c.semester.name}") + c.sitters.map { s ->
            listOf(clean(s.firstName), clean(s.lastName), s.skinTone.name, s.faceSeed.toString(), s.classYear.name, s.company.name,
                s.specialty?.name ?: "", s.awards.entries.joinToString(",") { "${it.key.name}:${it.value}" }, s.rank.name,
                s.corpsStaff.toString(), s.commander.toString(), clean(s.caption)).joinToString("^")
        }).joinToString("~")
    }

    fun decode(text: String): Ceremony? = decodeAll(text).firstOrNull()

    fun decodeAll(text: String): List<Ceremony> = text.split("\n").filter { it.isNotBlank() }.mapNotNull { line ->
        val parts = line.split("~")
        val head = parts[0].split("|")
        val kind = e<CeremonyKind>(head.getOrNull(0)) ?: return@mapNotNull null
        val year = head.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
        val semester = e<Semester>(head.getOrNull(2)) ?: return@mapNotNull null
        val sitters = parts.drop(1).mapNotNull { p ->
            val f = p.split("^")
            if (f.size < 12) return@mapNotNull null
            Sitter(
                firstName = f[0], lastName = f[1],
                skinTone = e<SkinTone>(f[2]) ?: return@mapNotNull null,
                faceSeed = f[3].toIntOrNull() ?: 0,
                classYear = e<ClassYear>(f[4]) ?: return@mapNotNull null,
                company = e<Company>(f[5]) ?: return@mapNotNull null,
                specialty = e<Specialty>(f[6]),
                awards = f[7].split(",").filter { ":" in it }.mapNotNull { a ->
                    val award = e<Award>(a.substringBefore(":")) ?: return@mapNotNull null
                    award to (a.substringAfter(":").toIntOrNull() ?: 1)
                }.toMap(),
                rank = e<CadetRank>(f[8]) ?: return@mapNotNull null,
                corpsStaff = f[9] == "true", commander = f[10] == "true", caption = f[11]
            )
        }
        Ceremony(kind, year, semester, sitters)
    }
}
