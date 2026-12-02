package com.example.data.local

import com.example.domain.model.OfficerRank
import com.example.domain.model.Seminar
import com.example.domain.model.SkinTone
import com.example.domain.model.Specialty
import com.example.domain.model.StaffMember
import com.example.domain.model.StaffRole
import com.example.domain.model.StaffTrait

/** Staff as text: one officer per line, fields split by "^", ribbons and badges by ",". Unreadable lines are skipped. */
object StaffCodec {
    private fun clean(s: String) = s.replace(Regex("[\\^\\n,]"), " ")
    private inline fun <reified E : Enum<E>> e(v: String?): E? = enumValues<E>().firstOrNull { it.name == v }

    fun encode(list: List<StaffMember>): String = list.joinToString("\n") { m ->
        listOf(m.id, clean(m.firstName), clean(m.lastName), m.rank.name, m.skinTone.name, m.faceSeed.toString(), m.quality.toString(),
            m.trait.name, m.seminar?.name ?: "", m.seminarOn.toString(), m.yearsService.toString(), m.salary.toString(), m.role.name,
            m.branch.name, m.ribbons.joinToString(","), m.badges.joinToString(","), m.retiring.toString()).joinToString("^")
    }

    fun decode(text: String): List<StaffMember> = text.split("\n").filter { it.isNotBlank() }.mapNotNull { line ->
        val f = line.split("^")
        if (f.size < 17) return@mapNotNull null
        StaffMember(
            id = f[0], firstName = f[1], lastName = f[2],
            rank = e<OfficerRank>(f[3]) ?: return@mapNotNull null,
            skinTone = e<SkinTone>(f[4]) ?: return@mapNotNull null,
            faceSeed = f[5].toIntOrNull() ?: 0,
            quality = f[6].toIntOrNull() ?: 3,
            trait = e<StaffTrait>(f[7]) ?: return@mapNotNull null,
            seminar = e<Seminar>(f[8]), seminarOn = f[9] == "true",
            yearsService = f[10].toIntOrNull() ?: 10, salary = f[11].toIntOrNull() ?: 300,
            role = e<StaffRole>(f[12]) ?: return@mapNotNull null,
            branch = e<Specialty>(f[13]) ?: return@mapNotNull null,
            ribbons = f[14].split(",").filter { it.isNotBlank() }, badges = f[15].split(",").filter { it.isNotBlank() },
            retiring = f[16] == "true"
        )
    }
}
