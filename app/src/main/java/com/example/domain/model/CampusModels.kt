package com.example.domain.model

/**
 * The campus: eleven buildings on fixed plots. Six stand at Tier 1 when the academy opens; the other five
 * are empty lots the Superintendent builds. Each rises through four tiers. No building may stand higher
 * than Superintendent's Hall.
 */
enum class Building(
    val title: String,
    val subtitle: String,
    /** Tier at the start of a career: 1 = standing, 0 = an empty lot. */
    val startTier: Int,
    /** What each tier does, Tier 1 to Tier 4. */
    val tierEffects: List<String>
) {
    SUPERINTENDENTS_HALL(
        "Superintendent's Hall", "Command of the academy", 1,
        listOf(
            "Seat of command. Other buildings can rise no higher than this hall.",
            "+1 office hour a week.",
            "A second construction crew: two projects at once.",
            "+1 Commandant's Commendation a year and +1 office hour a week."
        )
    ),
    BARRACKS(
        "Cadet Barracks", "Quarters of the Corps", 1,
        listOf(
            "Houses the corps.",
            "Larger plebe intake (+3 a year).",
            "Better rest: fatigue recovers faster.",
            "Larger intake again (+6 a year) and corps morale +2."
        )
    ),
    ACADEMIC_HALL(
        "Academic Hall", "Lecture halls and library", 1,
        listOf(
            "Classrooms for Strategic Studies & Ethics.",
            "Strategic Studies & Ethics +10%.",
            "Tutoring rooms: exam marks +3.",
            "Strategic Studies & Ethics +20%; exam marks +5."
        )
    ),
    PARADE_PLAIN(
        "Parade Plain", "Drill field and reviewing stand", 1,
        listOf(
            "The drill field.",
            "Drill & Honor +10%; Midterm Inspection +3.",
            "Reviewing stand: the corps' Honor settles 3 higher.",
            "Drill & Honor +20%; Inspection +6; Prestige +1 from each fortnightly parade."
        )
    ),
    MESS_HALL(
        "Mess Hall", "Founders' dining hall", 1,
        listOf(
            "Feeds the corps.",
            "Better rations: corps morale +2.",
            "Corps morale +4.",
            "Corps morale +6."
        )
    ),
    QUARTERMASTER(
        "Quartermaster & Tailor", "Uniforms, kit and stores", 1,
        listOf(
            "Issues the standard uniform: kepi, woodland camo and patrol cap.",
            "Uniform bill −15%; unlocks sabres, the peaked cap, Aegis Granite, crimson trim, crest buttons, crimson-stripe trousers, arid camo and the boonie hat.",
            "Unlocks the tall shako, Midnight Slate, brass trim, silver buttons, parade whites, Aegis Gray Digital camo and the combat helmet.",
            "Uniform bill −30%; unlocks brass plumes and brass sashes."
        )
    ),
    TACTICS_CENTER(
        "Tactics & Wargaming Center", "Map rooms and sand tables", 0,
        listOf(
            "Tactical Command +5%.",
            "Tactical Command +10%.",
            "Wargame cells: Tactical Command +15% and leadership grows in the exercises.",
            "Tactical Command +20%."
        )
    ),
    GYMNASIUM(
        "Gymnasium", "Halls, pool and track", 0,
        listOf(
            "Physical Readiness +5%; fatigue recovers a little faster.",
            "Physical Readiness +10%.",
            "Field house: Physical Readiness +15%. Home of the future varsity program.",
            "Physical Readiness +20%; fatigue recovers faster."
        )
    ),
    FIELD_TRAINING(
        "Field Training Area & Range", "Ranges, lanes and bivouac sites", 0,
        listOf(
            "Aegis Field Doctrine +5%; range qualification scores +2.",
            "Field Doctrine +10%; range +4.",
            "Field Doctrine +15%; range +6; the Field Doctrine Badge comes easier.",
            "Field Doctrine +20%; range +8."
        )
    ),
    INFIRMARY(
        "Infirmary", "Sick call and recovery wards", 0,
        listOf(
            "Fatigue recovers faster.",
            "Fatigue recovers faster still.",
            "Counselors: resignations halved.",
            "Fatigue recovers fastest; corps morale +1."
        )
    ),
    HERITAGE_HALL(
        "Heritage Hall", "Museum of the academy's honors", 0,
        listOf(
            "The academy's story on display: Prestige +1 every four weeks. Founders' Seal buttons.",
            "Decorated graduates bring 50% more Prestige at Commissioning. Founders' Gray coat.",
            "Prestige +1 every two weeks. Founders' Shako.",
            "Trophy hall: applicants are drawn from a stronger pool."
        )
    );

    val maxTier: Int get() = 4
}

/** A building rising to [toTier], with [weeksLeft] to go. */
data class Project(val building: Building, val toTier: Int, val weeksLeft: Int)
