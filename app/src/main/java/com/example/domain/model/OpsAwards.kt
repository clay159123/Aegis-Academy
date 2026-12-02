package com.example.domain.model

/**
 * Service awards from Aegis Ops, worn by the academy's officers: what a career in the field leaves on a
 * coat. Ribbon stripes are Ops' own. Cadets earn academy awards; their officers wear these.
 */
enum class OpsBadgeShape { WINGS, SENIOR_WINGS, MASTER_WINGS, AIR_ASSAULT, RIFLE, CIB, CAB, COMBAT_MEDICAL, MEDICAL, EOD, TORCH, STAFF_CREST }

data class OpsAward(val id: String, val name: String, val stripes: List<Long>, val badge: OpsBadgeShape? = null, val colors: List<Long> = stripes)

object OpsAwards {
    /** Ribbons in order of precedence, highest first. */
    val RIBBONS = listOf(
        OpsAward("medal_defense_superior", "Defense Superior Service Medal", listOf(0xFF214A7A, 0xFFEBE4D1, 0xFFD8B24C, 0xFFEBE4D1, 0xFF214A7A)),
        OpsAward("medal_silver_vanguard", "Silver Vanguard Star", listOf(0xFF284878, 0xFFFFFFFF, 0xFF8C2525, 0xFFFFFFFF, 0xFF284878)),
        OpsAward("medal_bronze_valor", "Aegis Bronze Valor Star", listOf(0xFF9C2D2D, 0xFFE6C86E, 0xFF9C2D2D, 0xFF283E5E, 0xFF9C2D2D)),
        OpsAward("medal_purple_shield", "Purple Shield of Sacrifice", listOf(0xFFFFFFFF, 0xFF5A2B6E, 0xFF7B4194, 0xFF5A2B6E, 0xFFFFFFFF)),
        OpsAward("medal_meritorious", "Army Meritorious Service Medal", listOf(0xFF7D2E35, 0xFFEBE4D1, 0xFF7D2E35, 0xFFEBE4D1, 0xFF7D2E35)),
        OpsAward("medal_air_medal", "Air Medal", listOf(0xFF1D3A8A, 0xFFF2B33D, 0xFF1D3A8A, 0xFFF2B33D, 0xFF1D3A8A)),
        OpsAward("medal_army_commendation", "Army Commendation Medal", listOf(0xFF2B5B3F, 0xFFFFFFFF, 0xFF2B5B3F, 0xFFFFFFFF, 0xFF2B5B3F)),
        OpsAward("medal_good_conduct", "Army Good Conduct Ribbon", listOf(0xFF75262B, 0xFFFFFFFF, 0xFF75262B, 0xFFFFFFFF, 0xFF75262B)),
        OpsAward("medal_national_defense", "National Defense Service Medal", listOf(0xFF8C1D2C, 0xFFF2C744, 0xFF8C1D2C, 0xFFFFFFFF, 0xFF1F3A73, 0xFFFFFFFF, 0xFF8C1D2C, 0xFFF2C744, 0xFF8C1D2C)),
        OpsAward("medal_expeditionary", "Overseas Expeditionary Ribbon", listOf(0xFF2D4F38, 0xFFD8B24C, 0xFF1F3654, 0xFFD8B24C, 0xFF2D4F38)),
        OpsAward("medal_night_owl", "Night Ops Qualification Ribbon", listOf(0xFF1A233A, 0xFF3E6C8E, 0xFFD9E4EC, 0xFF3E6C8E, 0xFF1A233A)),
        OpsAward("medal_basic_training", "Army Service Ribbon", listOf(0xFF28466E, 0xFFD8B24C, 0xFF8C3131, 0xFF326B46, 0xFF28466E))
    )

    /** Skill and combat badges, worn above the ribbons (the staff crest on the right pocket). */
    val BADGES = listOf(
        OpsAward("insig_cib", "Combat Infantryman Badge", emptyList(), OpsBadgeShape.CIB, listOf(0xFF2C6FB8, 0xFFDDE3EC, 0xFFC9A44A)),
        OpsAward("insig_combat_medic", "Combat Medical Badge", emptyList(), OpsBadgeShape.COMBAT_MEDICAL, listOf(0xFF2E4D3B, 0xFF7FD1AE, 0xFFC9A44A)),
        OpsAward("insig_cab", "Combat Action Badge", emptyList(), OpsBadgeShape.CAB, listOf(0xFF3B3F46, 0xFFC9D1DC)),
        OpsAward("insig_eib_rifle", "Expert Infantryman Badge", emptyList(), OpsBadgeShape.RIFLE, listOf(0xFF2C6FB8, 0xFFDDE3EC)),
        OpsAward("insig_cmb_medic", "Expert Field Medical Badge", emptyList(), OpsBadgeShape.MEDICAL, listOf(0xFF2E4D3B, 0xFF7FD1AE)),
        OpsAward("insig_eod_badge", "Explosive Ordnance Disposal Badge", emptyList(), OpsBadgeShape.EOD, listOf(0xFFDDE3EC, 0xFF9C2D2D)),
        OpsAward("insig_master_para", "Master Parachutist Wings", emptyList(), OpsBadgeShape.MASTER_WINGS, listOf(0xFFDDE3EC, 0xFFF2D272)),
        OpsAward("insig_senior_para", "Senior Parachutist Wings", emptyList(), OpsBadgeShape.SENIOR_WINGS, listOf(0xFFDDE3EC, 0xFFF2D272)),
        OpsAward("insig_parachutist", "Basic Parachutist Wings", emptyList(), OpsBadgeShape.WINGS, listOf(0xFFDDE3EC)),
        OpsAward("insig_air_assault", "Air Assault Wings", emptyList(), OpsBadgeShape.AIR_ASSAULT, listOf(0xFFDDE3EC)),
        OpsAward("insig_pathfinder", "Pathfinder Torch Crest", emptyList(), OpsBadgeShape.TORCH, listOf(0xFFE5C158, 0xFF8C2D2D)),
        OpsAward("insig_staff_crest", "War College & General Staff Crest", emptyList(), OpsBadgeShape.STAFF_CREST, listOf(0xFF111622, 0xFFF2D272, 0xFF8C2525))
    )

    fun ribbon(id: String) = RIBBONS.firstOrNull { it.id == id }
    fun badge(id: String) = BADGES.firstOrNull { it.id == id }
    fun byId(id: String) = ribbon(id) ?: badge(id)
}
