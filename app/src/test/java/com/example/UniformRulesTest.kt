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
        assertTrue(UniformRules.regaliaScore(u) in 60..90)
    }

    @Test fun `dressing plebes like officers breaks the chain of command`() {
        val u = UniformConfig()
        val flat = u.copy(ranks = u.ranks + (CadetRank.PRIVATE.group to RankRegalia(Plume.CRIMSON, Sash.CRIMSON, sabre = true)))
        assertTrue(UniformRules.hierarchy(flat) < UniformRules.hierarchy(u))
    }

    @Test fun `uniform bill is charged in the weekly ledger`() {
        val s = newAcademy(1)
        val l = AcademySimulationEngine.ledger(s)
        assertEquals(UniformRules.weeklyCost(s), l.uniforms)
        val fancier = s.copy(uniform = s.uniform.copy(coat = CoatColor.GRANITE))
        assertEquals(l.uniforms + s.cadets.size, AcademySimulationEngine.ledger(fancier).uniforms)
    }

    @Test fun `better field kit boosts field doctrine`() {
        val basic = UniformConfig(fieldPattern = FieldPattern.WOODLAND, fieldCover = FieldCover.BOONIE)
        val best = UniformConfig(fieldPattern = FieldPattern.AEGIS_DIGITAL, fieldCover = FieldCover.HELMET)
        assertTrue(UniformRules.fieldKitMultiplier(best) > UniformRules.fieldKitMultiplier(basic))
    }

    @Test fun `uniform survives a save round trip`() {
        val u = UniformConfig(coat = CoatColor.MIDNIGHT, headgear = Headgear.KEPI).let {
            it.copy(ranks = it.ranks + (CadetRank.SERGEANT.group to RankRegalia(Plume.BRASS, Sash.BRASS, sabre = true)))
        }
        assertEquals(u, UniformCodec.decode(UniformCodec.encode(u)))
        assertEquals(UniformConfig(), UniformCodec.decode(""))
    }
}
