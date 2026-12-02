package com.example

import com.example.data.local.UniformCodec
import com.example.domain.AcademySimulationEngine
import com.example.domain.StarterAcademy
import com.example.domain.UniformRules
import com.example.domain.model.Billet
import com.example.domain.model.CadetRank
import com.example.domain.model.ClassYear
import com.example.domain.model.CoatColor
import com.example.domain.model.FieldCover
import com.example.domain.model.FieldPattern
import com.example.domain.model.Headgear
import com.example.domain.model.Plume
import com.example.domain.model.RankRegalia
import com.example.domain.model.Sash
import com.example.domain.model.UniformConfig
import com.example.domain.model.RankGroup
import com.example.domain.model.TrimColor
import com.example.domain.model.ButtonStyle
import com.example.domain.model.Trousers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UniformRulesTest {
    @Test fun `rank follows class year and billet`() {
        assertEquals(CadetRank.PRIVATE, CadetRank.of(ClassYear.PLEBE, null))
        assertEquals(CadetRank.LIEUTENANT, CadetRank.of(ClassYear.FIRSTIE, null))
        assertEquals(CadetRank.CAPTAIN, CadetRank.of(ClassYear.FIRSTIE, Billet.B_CO))
        assertEquals(CadetRank.FIRST_CAPTAIN, CadetRank.of(ClassYear.FIRSTIE, Billet.CORPS_COMMANDER))
        assertEquals(CadetRank.STAFF_SERGEANT, CadetRank.of(ClassYear.YEARLING, Billet.C_SQ2))
        assertEquals(CadetRank.FIRST_SERGEANT, CadetRank.of(ClassYear.SECOND_CLASS, Billet.D_1SG))
        val s = newAcademy(1)
        val fc = s.cadet(s.academy.billets[Billet.CORPS_COMMANDER])!!
        assertEquals(CadetRank.FIRST_CAPTAIN, UniformRules.rankOf(s, fc))
    }

    @Test fun `default uniform shows a full chain of command`() {
        val u = UniformConfig()
        assertEquals(30.0, UniformRules.hierarchy(u), 1e-9)
        assertTrue(UniformRules.regaliaScore(u) in 50..70)
        assertTrue(UniformRules.outranked(u).isEmpty())
    }

    @Test fun `dressing plebes like officers breaks the chain of command`() {
        val u = UniformConfig()
        val flat = u.withRegalia(RankGroup.PLEBE, RankRegalia(Plume.CRIMSON, Sash.CRIMSON, sabre = true))
        assertTrue(UniformRules.hierarchy(flat) < UniformRules.hierarchy(u))
    }

    @Test fun `finer pieces on a lower group than the one above are flagged`() {
        val u = UniformConfig()
        val bad = u.withDress(RankGroup.NCO, u.dress(RankGroup.NCO).copy(coat = CoatColor.CADET_GRAY, trim = TrimColor.BRASS, buttons = ButtonStyle.AEGIS_CREST, trousers = Trousers.WHITE, headgear = Headgear.SHAKO))
        assertEquals(listOf(RankGroup.NCO to RankGroup.SNCO), UniformRules.outranked(bad))
    }

    @Test fun `each Quartermaster tier outscores the one below`() {
        listOf(
            listOf(CoatColor.MIDNIGHT, CoatColor.GRANITE, CoatColor.CADET_GRAY),
            listOf(TrimColor.BLACK, TrimColor.CRIMSON, TrimColor.BRASS),
            listOf(ButtonStyle.BRASS_BALL, ButtonStyle.AEGIS_CREST),
            listOf(Trousers.GRAY_BLACK_STRIPE, Trousers.GRAY_CRIMSON_STRIPE, Trousers.WHITE),
            listOf(Headgear.KEPI, Headgear.PEAKED_CAP, Headgear.SHAKO)
        ).forEach { tiers ->
            tiers.zipWithNext().forEach { (lo, hi) ->
                assertTrue("${hi.title} should outscore ${lo.title}", hi.smart > lo.smart)
                assertTrue(UniformRules.qmTierFor(hi) > UniformRules.qmTierFor(lo))
            }
        }
    }

    @Test fun `uniforms are paid per cadet so the big groups cost most`() {
        val s = newAcademy(1)
        val l = AcademySimulationEngine.ledger(s)
        assertEquals(UniformRules.weeklyCost(s), l.uniforms)
        val all = s.copy(uniform = s.uniform.everyone { it.copy(coat = CoatColor.GRANITE) })
        assertEquals(l.uniforms + s.cadets.size, AcademySimulationEngine.ledger(all).uniforms)
        val plebes = s.copy(uniform = s.uniform.withDress(RankGroup.PLEBE, s.uniform.dress(RankGroup.PLEBE).copy(coat = CoatColor.GRANITE)))
        val staff = s.copy(uniform = s.uniform.withDress(RankGroup.CORPS_STAFF, s.uniform.dress(RankGroup.CORPS_STAFF).copy(coat = CoatColor.GRANITE)))
        assertTrue(AcademySimulationEngine.ledger(plebes).uniforms > AcademySimulationEngine.ledger(staff).uniforms)
    }

    @Test fun `smartness is weighted by how many cadets wear each dress`() {
        val s = newAcademy(1)
        val counts = UniformRules.groupCounts(s)
        val finer = { d: com.example.domain.model.Dress -> d.copy(coat = CoatColor.CADET_GRAY, trousers = Trousers.WHITE) }
        val plebes = s.uniform.withDress(RankGroup.PLEBE, finer(s.uniform.dress(RankGroup.PLEBE)))
        val staff = s.uniform.withDress(RankGroup.CORPS_STAFF, finer(s.uniform.dress(RankGroup.CORPS_STAFF)))
        assertTrue(UniformRules.paradeSmartness(plebes, counts) > UniformRules.paradeSmartness(staff, counts))
    }

    @Test fun `founders' pieces need the Heritage Hall and bring heritage`() {
        val s = newAcademy(1)
        val u = s.uniform.everyone { it.copy(buttons = ButtonStyle.FOUNDERS) }
        assertTrue(com.example.domain.AcademyActions.setUniform(s, u) is com.example.domain.AcademyActions.Outcome.Refused)
        val hall = s.copy(academy = s.academy.copy(campus = s.academy.campus + (com.example.domain.model.Building.HERITAGE_HALL to 1)))
        val worn = (com.example.domain.AcademyActions.setUniform(hall, u) as com.example.domain.AcademyActions.Outcome.Ok).state
        assertEquals(1.0, UniformRules.heritage(worn), 1e-9)
        assertTrue(UniformRules.heritageHonor(worn) > 0)
        assertEquals(0.0, UniformRules.heritage(s), 1e-9)
    }

    @Test fun `a peaked cap takes no plume`() {
        val u = UniformConfig()
        val capped = u.withDress(RankGroup.NCO, u.dress(RankGroup.NCO).copy(headgear = Headgear.PEAKED_CAP))
        assertEquals(Plume.NONE, capped.worn(CadetRank.CORPORAL).regalia.plume)
        assertTrue(UniformRules.distinction(UniformRules.worn(capped.dress(RankGroup.NCO))) < UniformRules.distinction(u.regalia(RankGroup.NCO)))
    }

    @Test fun `specialty markings are set per group`() {
        val u = UniformConfig().withDress(RankGroup.OFFICER, UniformConfig().dress(RankGroup.OFFICER).copy(specialtyMark = com.example.domain.model.SpecialtyMark.COLORED_COLLAR))
        assertEquals(com.example.domain.model.SpecialtyMark.COLORED_COLLAR, u.worn(CadetRank.CAPTAIN).specialtyMark)
        assertEquals(com.example.domain.model.SpecialtyMark.BRASS_AND_CORD, u.worn(CadetRank.PRIVATE).specialtyMark)
    }

    @Test fun `better field kit boosts field doctrine`() {
        val basic = UniformConfig(fieldPattern = FieldPattern.WOODLAND, fieldCover = FieldCover.BOONIE)
        val best = UniformConfig(fieldPattern = FieldPattern.AEGIS_DIGITAL, fieldCover = FieldCover.HELMET)
        assertTrue(UniformRules.fieldKitMultiplier(best) > UniformRules.fieldKitMultiplier(basic))
    }

    @Test fun `uniform survives a save round trip`() {
        val u = UniformConfig().withDress(RankGroup.NCO, com.example.domain.model.Dress(coat = CoatColor.MIDNIGHT, headgear = Headgear.HERITAGE_SHAKO,
            regalia = RankRegalia(Plume.BRASS, Sash.BRASS, sabre = true)))
        assertEquals(u, UniformCodec.decode(UniformCodec.encode(u)))
        assertEquals(UniformConfig(), UniformCodec.decode(""))
    }
}
