package com.example.domain

import com.example.domain.model.Cadet
import com.example.domain.model.ClassYear
import com.example.domain.model.Company
import com.example.domain.model.Gender
import com.example.domain.model.SkinTone
import kotlin.random.Random

/** Builds new cadets: names, looks, hometowns and starting attributes. */
object CadetFactory {
    private val maleFirst = listOf(
        "James", "Marcus", "Ethan", "Daniel", "Elijah", "Owen", "Caleb", "Mateo", "Jonah", "Isaiah",
        "Samuel", "Wyatt", "Andre", "Kenji", "Diego", "Theo", "Rafael", "Malik", "Connor", "Nathan",
        "Gabriel", "Tobias", "Arjun", "Silas", "Reid", "Julian", "Dominic", "Hector", "Quinn", "Victor"
    )
    private val femaleFirst = listOf(
        "Avery", "Olivia", "Maya", "Hannah", "Grace", "Sofia", "Elena", "Naomi", "Claire", "Riley",
        "Imani", "Lucia", "Harper", "Mei", "Jasmine", "Leah", "Camila", "Nora", "Priya", "Reagan",
        "Tessa", "Adaeze", "Morgan", "Valeria", "Sloane", "Keira", "Amara", "Delaney", "Rosa", "Ingrid"
    )
    private val lastNames = listOf(
        "Hale", "Mercer", "Okafor", "Reyes", "Thornton", "Nakamura", "Castillo", "Brennan", "Whitaker", "Adebayo",
        "Lindqvist", "Ortega", "Vance", "Sullivan", "Park", "Delgado", "Fairbanks", "Kowalski", "Ashford", "Mendez",
        "Calloway", "Novak", "Harrington", "Osei", "Bishop", "Navarro", "Kincaid", "Sato", "Montgomery", "Rhee",
        "Garrison", "Petrov", "Abernathy", "Quintero", "Holloway", "Achebe", "Sterling", "Duarte", "Whitlock", "Chen",
        "Mackenzie", "Ibarra", "Prescott", "Haddad", "Redmond", "Varga", "Lockhart", "Santiago", "Ellison", "Tran"
    )
    private val hometowns = listOf(
        "Port Halden", "Redmarsh", "New Carrick", "Ashvale", "Stonebridge", "Kestrel Bay", "Iron Falls",
        "Westmere", "Granite Point", "Lowell Crossing", "Sable Ridge", "Brightwater", "Fort Aldane",
        "Cedar Hollow", "Marrow Coast", "Vantage City", "Highmoor", "Saltford", "Thornfield", "Dunmore"
    )

    /** Starting attribute ranges by class year, so seniors start ahead of plebes. */
    private fun baseFor(year: ClassYear): Double = when (year) {
        ClassYear.PLEBE -> 30.0
        ClassYear.YEARLING -> 38.0
        ClassYear.SECOND_CLASS -> 46.0
        ClassYear.FIRSTIE -> 54.0
    }

    /**
     * A new cadet. [quality] shifts the whole profile up or down (prestige drives applicant quality),
     * around 0 for an average intake.
     */
    fun create(rng: Random, id: String, year: ClassYear, company: Company, quality: Double = 0.0): Cadet {
        val gender = if (rng.nextInt(100) < 38) Gender.FEMALE else Gender.MALE
        val first = (if (gender == Gender.FEMALE) femaleFirst else maleFirst).let { it[rng.nextInt(it.size)] }
        val base = baseFor(year) + quality
        fun roll() = (base + rng.nextDouble(-9.0, 12.0)).coerceIn(5.0, 95.0)
        // One standout strength makes rosters read as individuals.
        val standout = rng.nextInt(5)
        val values = DoubleArray(5) { roll() }
        values[standout] = (values[standout] + rng.nextDouble(6.0, 14.0)).coerceAtMost(98.0)
        return Cadet(
            id = id,
            firstName = first,
            lastName = lastNames[rng.nextInt(lastNames.size)],
            gender = gender,
            skinTone = SkinTone.entries[rng.nextInt(SkinTone.entries.size)],
            faceSeed = rng.nextInt(1_000_000),
            hometown = hometowns[rng.nextInt(hometowns.size)],
            classYear = year,
            company = company,
            leadership = values[0],
            tactics = values[1],
            academics = values[2],
            fitness = values[3],
            discipline = values[4],
            morale = rng.nextDouble(62.0, 80.0),
            fatigue = rng.nextDouble(5.0, 15.0),
            potential = rng.nextDouble(0.78, 1.28)
        )
    }

    /** Applicant quality from prestige: a 250-prestige academy draws an average class. */
    fun intakeQuality(prestige: Int): Double = ((prestige - 250) / 50.0).coerceIn(-5.0, 14.0)

    /** How many plebes report each summer, scaled by prestige. */
    fun intakeSize(prestige: Int): Int = (14 + prestige / 60).coerceIn(12, 30)
}
