package com.example.data.local

import com.example.domain.StarterAcademy
import com.example.domain.model.AcademyState
import com.example.domain.model.Alumnus
import com.example.domain.model.Award
import com.example.domain.model.AwardReview
import com.example.domain.model.Billet
import com.example.domain.model.Building
import com.example.domain.model.Project
import com.example.domain.model.Specialty
import com.example.domain.model.Cadet
import com.example.domain.model.ClassYear
import com.example.domain.model.Company
import com.example.domain.model.Curriculum
import com.example.domain.model.GameState
import com.example.domain.model.Pillar
import com.example.domain.model.ReportLine
import com.example.domain.model.ReportTone
import com.example.domain.model.Rigor
import com.example.domain.model.Semester
import com.example.domain.model.SkinTone
import com.example.domain.model.WeeklyReport

/** Loads and saves the whole academy on the device. The ViewModel keeps the live copy in memory. */
class AcademyRepository(private val dao: AcademyDao) {

    /** The saved academy, or a fresh starter academy (saved immediately) on first launch. */
    suspend fun loadOrCreate(): GameState {
        val a = dao.academy()
        if (a != null) return GameState(
            academy = a.toModel(),
            curriculum = a.toCurriculum(),
            uniform = UniformCodec.decode(a.uniformCsv),
            cadets = dao.cadets().map { it.toModel() },
            alumni = dao.alumni().map { it.toModel() }
        )
        val fresh = StarterAcademy.create()
        save(fresh, null)
        return fresh
    }

    suspend fun recentReports(limit: Int = 30): List<WeeklyReport> = dao.recentReports(limit).map { it.toModel() }

    suspend fun save(state: GameState, report: WeeklyReport?) {
        dao.saveAll(
            academy = state.toEntity(),
            cadets = state.cadets.map { it.toEntity() },
            alumni = state.alumni.map { it.toEntity() },
            report = report?.toEntity()
        )
    }

    suspend fun startNewCareer(): GameState {
        dao.wipe()
        val fresh = StarterAcademy.create()
        save(fresh, null)
        return fresh
    }

    companion object {
        inline fun <reified E : Enum<E>> enumOr(name: String, default: E): E =
            enumValues<E>().firstOrNull { it.name == name } ?: default

        fun GameState.toEntity() = AcademyEntity(
            year = academy.year,
            semesterName = academy.semester.name,
            week = academy.week,
            treasury = academy.treasury,
            prestige = academy.prestige,
            honor = academy.honor,
            commissionedTotal = academy.commissionedTotal,
            pendingDilemmaId = academy.pendingDilemmaId,
            officeHours = academy.officeHours,
            billetsCsv = academy.billets.entries.joinToString(";") { "${it.key.name}=${it.value}" },
            rngSeed = academy.rngSeed,
            // "core.PILLAR=h", "GENERAL.PILLAR=h" and "INFANTRY.PILLAR=h" for each specialty's track
            curriculumCsv = (curriculum.core.entries.map { "core.${it.key.name}=${it.value}" } +
                curriculum.general.entries.map { "GENERAL.${it.key.name}=${it.value}" } +
                curriculum.tracks.flatMap { (sp, t) -> t.entries.map { "${sp.name}.${it.key.name}=${it.value}" } }).joinToString(";"),
            rigorName = curriculum.rigor.name,
            uniformCsv = UniformCodec.encode(uniform),
            boardUsedCsv = encodeAwards(academy.boardUsed),
            boardAdjourned = academy.boardAdjourned,
            appointmentsPending = academy.appointmentsPending,
            squadLeadersPending = academy.squadLeadersPending,
            sortingPending = academy.sortingPending,
            companyPointsCsv = academy.companyPoints.entries.joinToString(";") { "${it.key.name}=${it.value}" },
            streamersCsv = academy.streamers.entries.joinToString(";") { "${it.key.name}=${it.value.joinToString(",")}" },
            recentDilemmasCsv = academy.recentDilemmas.joinToString(","),
            inboxCsv = academy.inbox.joinToString(";") { "${it.key}@${it.expiresTurn}@${it.arg}" },
            calendarCsv = academy.calendar.joinToString(";") { "${it.type.name}@${it.turn}@${if (it.invited) 1 else 0}" },
            boardConferredCsv = academy.boardConferred.joinToString(","),
            pendingCeremonyText = CeremonyCodec.encode(academy.pendingCeremony),
            ceremoniesText = CeremonyCodec.encodeAll(academy.ceremonies),
            staffText = StaffCodec.encode(academy.staff),
            applicantsText = StaffCodec.encode(academy.applicants),
            recentInboxCsv = academy.recentInbox.joinToString(","),
            campusCsv = academy.campus.entries.joinToString(";") { "${it.key.name}=${it.value}" },
            classSizesCsv = academy.classSizes.entries.joinToString(";") { "${it.key}=${it.value}" },
            projectsCsv = academy.projects.joinToString(";") { "${it.building.name}=${it.toTier}:${it.weeksLeft}" },
            reviewsText = academy.reviews.joinToString("\n") { "${it.cadetId}|${it.award.name}|${it.reason.replace("\n", " ").replace("|", "/")}" },
            billetReviewsText = academy.billetReviews.joinToString("\n") { "${it.cadetId}|${it.billet.name}|${it.cause.name}|${it.advice.name}|${it.reason.replace("\n", " ").replace("|", "/")}" }
        )

        fun AcademyEntity.toModel() = AcademyState(
            year = year,
            semester = enumOr(semesterName, Semester.FALL),
            week = week,
            treasury = treasury,
            prestige = prestige,
            honor = honor,
            commissionedTotal = commissionedTotal,
            pendingDilemmaId = pendingDilemmaId,
            officeHours = officeHours,
            billets = pairs(billetsCsv).mapNotNull { (k, v) -> Billet.entries.firstOrNull { it.name == k }?.let { it to v } }.toMap(),
            rngSeed = rngSeed,
            boardUsed = decodeAwards(boardUsedCsv),
            boardAdjourned = boardAdjourned,
            appointmentsPending = appointmentsPending,
            squadLeadersPending = squadLeadersPending,
            sortingPending = sortingPending,
            companyPoints = pairs(companyPointsCsv).mapNotNull { (k, v) -> (Company.entries.firstOrNull { it.name == k } ?: return@mapNotNull null) to (v.toIntOrNull() ?: 0) }.toMap(),
            streamers = pairs(streamersCsv).mapNotNull { (k, v) -> (Company.entries.firstOrNull { it.name == k } ?: return@mapNotNull null) to v.split(",").mapNotNull { it.toIntOrNull() } }.toMap(),
            recentDilemmas = recentDilemmasCsv.split(",").filter { it.isNotBlank() },
            inbox = inboxCsv.split(";").mapNotNull { e ->
                val p = e.split("@")
                val exp = p.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
                com.example.domain.model.InboxEntry(p[0], exp, p.getOrNull(2)?.toIntOrNull() ?: 0)
            },
            boardConferred = boardConferredCsv.split(",").filter { it.isNotBlank() },
            pendingCeremony = CeremonyCodec.decode(pendingCeremonyText),
            ceremonies = CeremonyCodec.decodeAll(ceremoniesText),
            staff = StaffCodec.decode(staffText),
            applicants = StaffCodec.decode(applicantsText),
            calendar = calendarCsv.split(";").mapNotNull { e ->
                val p = e.split("@")
                val type = com.example.domain.model.EventType.entries.firstOrNull { it.name == p.getOrNull(0) } ?: return@mapNotNull null
                val turn = p.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
                com.example.domain.model.Booking(type, turn, p.getOrNull(2) == "1")
            },
            recentInbox = recentInboxCsv.split(",").filter { it.isNotBlank() },
            classSizes = pairs(classSizesCsv).mapNotNull { (k, v) -> (k.toIntOrNull() ?: return@mapNotNull null) to (v.toIntOrNull() ?: return@mapNotNull null) }.toMap(),
            campus = pairs(campusCsv).mapNotNull { (k, v) ->
                val b = Building.entries.firstOrNull { it.name == k } ?: return@mapNotNull null
                b to (v.toIntOrNull()?.coerceIn(0, 4) ?: return@mapNotNull null)
            }.toMap(),
            projects = pairs(projectsCsv).mapNotNull { (k, v) ->
                val b = Building.entries.firstOrNull { it.name == k } ?: return@mapNotNull null
                val to = v.substringBefore(":").toIntOrNull() ?: return@mapNotNull null
                val left = v.substringAfter(":").toIntOrNull() ?: return@mapNotNull null
                Project(b, to, left)
            },
            reviews = reviewsText.split("\n").mapNotNull { line ->
                val p = line.split("|")
                val award = Award.entries.firstOrNull { it.name == p.getOrNull(1) } ?: return@mapNotNull null
                AwardReview(p[0], award, p.getOrNull(2) ?: "")
            },
            billetReviews = billetReviewsText.split("\n").mapNotNull { line ->
                val p = line.split("|")
                val billet = com.example.domain.model.Billet.entries.firstOrNull { it.name == p.getOrNull(1) } ?: return@mapNotNull null
                val cause = com.example.domain.model.BilletLapse.entries.firstOrNull { it.name == p.getOrNull(2) } ?: return@mapNotNull null
                val advice = com.example.domain.model.BilletVerdict.entries.firstOrNull { it.name == p.getOrNull(3) } ?: return@mapNotNull null
                com.example.domain.model.BilletReview(p[0], billet, cause, p.getOrNull(4) ?: "", advice)
            }
        )

        fun AcademyEntity.toCurriculum(): Curriculum {
            val saved = pairs(curriculumCsv).associate { (k, v) -> k to (v.toIntOrNull() ?: 0) }
            val d = Curriculum()
            fun read(prefix: String, def: Map<Pillar, Int>) = Pillar.entries.associateWith { saved["$prefix.${it.name}"] ?: def[it] ?: 0 }
            return Curriculum(
                core = read("core", d.core),
                general = read("GENERAL", d.general),
                tracks = com.example.domain.model.Specialty.entries.associateWith { sp -> read(sp.name, d.track(sp)) },
                rigor = enumOr(rigorName, Rigor.STANDARD)
            )
        }

        fun encodeAwards(m: Map<Award, Int>) = m.filterValues { it > 0 }.entries.joinToString(";") { "${it.key.name}=${it.value}" }
        fun decodeAwards(csv: String): Map<Award, Int> = pairs(csv).mapNotNull { (k, v) ->
            val a = Award.entries.firstOrNull { it.name == k } ?: return@mapNotNull null
            a to (v.toIntOrNull() ?: return@mapNotNull null)
        }.toMap()

        private fun pairs(csv: String): List<Pair<String, String>> =
            csv.split(";").filter { "=" in it }.map { it.substringBefore("=") to it.substringAfter("=") }

        fun Cadet.toEntity() = CadetEntity(
            id, firstName, lastName, skinTone.name, faceSeed, hometown, classYear.name, company.name, squad,
            leadership, tactics, academics, fitness, discipline, morale, fatigue, potential, demerits, onProbation, lastMentoredTurn,
            encodeAwards(awards), cleanTerms, specialty?.name, declared?.name, specialtyOverdue, counseledTurn,
            wavering?.name, waverWeeks, deniedSpecialty?.name
        )

        fun CadetEntity.toModel() = Cadet(
            id = id, firstName = firstName, lastName = lastName,
            skinTone = enumOr(skinToneName, SkinTone.MEDIUM),
            faceSeed = faceSeed, hometown = hometown,
            classYear = enumOr(classYearName, ClassYear.PLEBE), company = enumOr(companyName, Company.ALPHA), squad = squad.coerceIn(1, 2),
            leadership = leadership, tactics = tactics, academics = academics, fitness = fitness, discipline = discipline,
            morale = morale, fatigue = fatigue, potential = potential, demerits = demerits,
            onProbation = onProbation, lastMentoredTurn = lastMentoredTurn,
            awards = decodeAwards(awardsCsv), cleanTerms = cleanTerms,
            specialty = Specialty.entries.firstOrNull { it.name == specialtyName },
            declared = Specialty.entries.firstOrNull { it.name == declaredName },
            specialtyOverdue = specialtyOverdue,
            counseledTurn = counseledTurn,
            wavering = com.example.domain.model.WaverReason.entries.firstOrNull { it.name == waverName },
            waverWeeks = waverWeeks,
            deniedSpecialty = Specialty.entries.firstOrNull { it.name == deniedName }
        )

        fun Alumnus.toEntity() = AlumnusEntity(id, name, gradYear, overall, specialty.name, classRank, honors)
        fun AlumnusEntity.toModel() = Alumnus(id, name, gradYear, overall, enumOr(branchName, Specialty.INFANTRY), classRank, honors)

        fun WeeklyReport.toEntity() = ReportEntity(
            turn = turn, title = title,
            linesText = lines.joinToString("\n") { "${it.tone.name}|${it.text.replace("\n", " ")}" },
            treasuryDelta = treasuryDelta, prestigeDelta = prestigeDelta, honorDelta = honorDelta
        )

        fun ReportEntity.toModel() = WeeklyReport(
            turn = turn, title = title,
            lines = linesText.split("\n").filter { it.isNotBlank() }.map {
                ReportLine(enumOr(it.substringBefore("|"), ReportTone.NEUTRAL), it.substringAfter("|"))
            },
            treasuryDelta = treasuryDelta, prestigeDelta = prestigeDelta, honorDelta = honorDelta
        )
    }
}
