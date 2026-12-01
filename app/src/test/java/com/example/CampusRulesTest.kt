package com.example

import com.example.domain.AcademyActions
import com.example.domain.AcademyActions.Outcome
import com.example.domain.AcademySimulationEngine
import com.example.domain.CampusRules
import com.example.domain.StarterAcademy
import com.example.domain.model.Building
import com.example.domain.model.CoatColor
import com.example.domain.model.GameState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CampusRulesTest {
    private fun rich(): GameState = StarterAcademy.create(5).let { it.copy(academy = it.academy.copy(treasury = 2_000_000, pendingDilemmaId = null)) }
    private fun weeks(s0: GameState, n: Int): GameState {
        var s = s0
        repeat(n) { s = AcademySimulationEngine.resolveWeek(s.copy(academy = s.academy.copy(pendingDilemmaId = null))).state }
        return s
    }

    @Test fun `six buildings stand at the start and five are empty lots`() {
        val a = StarterAcademy.create(1).academy
        assertEquals(6, Building.entries.count { CampusRules.tier(a, it) == 1 })
        assertEquals(5, Building.entries.count { CampusRules.tier(a, it) == 0 })
        assertEquals(0, CampusRules.weeklyUpkeep(a))
    }

    @Test fun `construction costs money, takes weeks, then raises the tier`() {
        val s0 = rich()
        val s1 = (AcademyActions.build(s0, Building.GYMNASIUM) as Outcome.Ok).state
        assertEquals(s0.academy.treasury - CampusRules.cost(Building.GYMNASIUM, 1), s1.academy.treasury)
        val s2 = weeks(s1, CampusRules.weeks(1) - 1)
        assertEquals(0, CampusRules.tier(s2.academy, Building.GYMNASIUM))
        val s3 = weeks(s2, 1)
        assertEquals(1, CampusRules.tier(s3.academy, Building.GYMNASIUM))
        assertTrue(s3.academy.projects.isEmpty())
        assertEquals(CampusRules.upkeep(Building.GYMNASIUM, 1), AcademySimulationEngine.ledger(s3).campus)
    }

    @Test fun `one crew until the Superintendent's Hall reaches Tier 3`() {
        val s1 = (AcademyActions.build(rich(), Building.GYMNASIUM) as Outcome.Ok).state
        assertNotNull(CampusRules.blocker(s1.academy, Building.INFIRMARY))
        val hall3 = rich().let { it.copy(academy = it.academy.copy(campus = mapOf(Building.SUPERINTENDENTS_HALL to 3))) }
        val two = (AcademyActions.build(hall3, Building.GYMNASIUM) as Outcome.Ok).state
        assertNull(CampusRules.blocker(two.academy, Building.INFIRMARY))
    }

    @Test fun `no building outranks the Superintendent's Hall`() {
        val s = rich()
        assertTrue(AcademyActions.build(s, Building.BARRACKS) is Outcome.Refused)
        val hall2 = s.copy(academy = s.academy.copy(campus = mapOf(Building.SUPERINTENDENTS_HALL to 2)))
        assertTrue(AcademyActions.build(hall2, Building.BARRACKS) is Outcome.Ok)
    }

    @Test fun `the Quartermaster gates premium uniform options`() {
        val s = rich()
        assertTrue(AcademyActions.setUniform(s, s.uniform.copy(coat = CoatColor.GRANITE)) is Outcome.Refused)
        val qm2 = s.copy(academy = s.academy.copy(campus = mapOf(Building.QUARTERMASTER to 2)))
        assertTrue(AcademyActions.setUniform(qm2, qm2.uniform.copy(coat = CoatColor.GRANITE)) is Outcome.Ok)
        assertTrue(AcademySimulationEngine.ledger(qm2).uniforms < AcademySimulationEngine.ledger(s).uniforms)
    }

    @Test fun `buildings feed the academy`() {
        val s = rich()
        val built = s.copy(academy = s.academy.copy(campus = mapOf(
            Building.SUPERINTENDENTS_HALL to 4, Building.ACADEMIC_HALL to 4, Building.MESS_HALL to 4, Building.TACTICS_CENTER to 3
        )))
        assertEquals(4, CampusRules.mentorships(built.academy))
        assertTrue(CampusRules.examBonus(built.academy) > 0)
        assertTrue(CampusRules.moraleBonus(built.academy) > CampusRules.moraleBonus(s.academy))
        val before = AcademySimulationEngine.trainingHours(s)
        val after = AcademySimulationEngine.trainingHours(built)
        assertTrue(after.getValue(com.example.domain.model.Attribute.ACADEMICS) > before.getValue(com.example.domain.model.Attribute.ACADEMICS))
        assertTrue(after.getValue(com.example.domain.model.Attribute.LEADERSHIP) > before.getValue(com.example.domain.model.Attribute.LEADERSHIP))
    }

    @Test fun `campus survives a save round trip`() {
        val s = rich().let { it.copy(academy = it.academy.copy(campus = mapOf(Building.GYMNASIUM to 2), projects = listOf(com.example.domain.model.Project(Building.INFIRMARY, 1, 2)))) }
        val e = with(com.example.data.local.AcademyRepository) { s.toEntity() }
        val back = with(com.example.data.local.AcademyRepository) { e.toModel() }
        assertEquals(s.academy.campus, back.campus)
        assertEquals(s.academy.projects, back.projects)
    }

    @Test fun `rushing spends prestige per week left and finishes at once`() {
        val s0 = rich().let { it.copy(academy = it.academy.copy(prestige = 300)) }
        val s1 = (AcademyActions.build(s0, Building.GYMNASIUM) as Outcome.Ok).state
        val cost = CampusRules.rushCost(s1.academy.projects.single())
        assertEquals(CampusRules.weeks(1) * CampusRules.RUSH_PRESTIGE_PER_WEEK, cost)
        val s2 = (AcademyActions.rush(s1, Building.GYMNASIUM) as Outcome.Ok).state
        assertEquals(1, CampusRules.tier(s2.academy, Building.GYMNASIUM))
        assertTrue(s2.academy.projects.isEmpty())
        assertEquals(300 - cost, s2.academy.prestige)
        val poor = s1.copy(academy = s1.academy.copy(prestige = cost - 1))
        assertTrue(AcademyActions.rush(poor, Building.GYMNASIUM) is Outcome.Refused)
    }

    @Test fun `testing grants add resources`() {
        val s = StarterAcademy.create(1)
        assertEquals(s.academy.treasury + AcademyActions.GRANT_TREASURY, AcademyActions.grantTreasury(s).academy.treasury)
        assertEquals(s.academy.prestige + AcademyActions.GRANT_PRESTIGE, AcademyActions.grantPrestige(s).academy.prestige)
    }

    @Test fun `the starting uniform is legal and the shako, digital camo and sabres are earned`() {
        val s = rich()
        assertNull(com.example.domain.UniformRules.lockedItem(s.uniform, 1))
        assertEquals(1.0, com.example.domain.UniformRules.fieldKitMultiplier(s.uniform), 1e-9)
        assertTrue(AcademyActions.setUniform(s, s.uniform.copy(headgear = com.example.domain.model.Headgear.SHAKO)) is Outcome.Refused)
        assertTrue(AcademyActions.setUniform(s, s.uniform.copy(fieldPattern = com.example.domain.model.FieldPattern.AEGIS_DIGITAL)) is Outcome.Refused)
        val withSabres = s.uniform.copy(ranks = s.uniform.ranks + (com.example.domain.model.CadetRank.CAPTAIN to s.uniform.regalia(com.example.domain.model.CadetRank.CAPTAIN).copy(sabre = true)))
        assertTrue(AcademyActions.setUniform(s, withSabres) is Outcome.Refused)
        val qm2 = s.copy(academy = s.academy.copy(campus = mapOf(Building.QUARTERMASTER to 2)))
        assertTrue(AcademyActions.setUniform(qm2, withSabres) is Outcome.Ok)
        val qm3 = s.copy(academy = s.academy.copy(campus = mapOf(Building.QUARTERMASTER to 3)))
        assertTrue(AcademyActions.setUniform(qm3, qm3.uniform.copy(headgear = com.example.domain.model.Headgear.SHAKO)) is Outcome.Ok)
    }
}
