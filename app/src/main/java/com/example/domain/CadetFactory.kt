package com.example.domain

import com.example.domain.model.Cadet
import com.example.domain.model.ClassYear
import com.example.domain.model.Company
import com.example.domain.model.SkinTone
import kotlin.random.Random

/** Builds new cadets: names, looks, hometowns and starting attributes. */
object CadetFactory {
    internal val maleFirst = listOf(
        "James", "Marcus", "Ethan", "Daniel", "Elijah", "Owen", "Caleb", "Mateo", "Jonah", "Isaiah",
        "Samuel", "Wyatt", "Andre", "Kenji", "Diego", "Theo", "Rafael", "Malik", "Connor", "Nathan",
        "Gabriel", "Tobias", "Arjun", "Silas", "Reid", "Julian", "Dominic", "Hector", "Quinn", "Victor",
        "Benjamin", "Lucas", "Isaac", "Jaden", "Kwame", "Liam", "Mason", "Nikolai", "Omar", "Patrick",
        "Ravi", "Sebastian", "Thomas", "Ulysses", "Wesley", "Xavier", "Zachary", "Adrian", "Beckett", "Desmond",
        "Aaron", "Abel", "Ahmed", "Alden", "Alonso", "Amir", "Anton", "Ash", "August", "Bao",
        "Bennett", "Brooks", "Callum", "Cyrus", "Dante", "Darius", "Declan", "Elias", "Emeka", "Emil",
        "Ezra", "Felix", "Finn", "Garrett", "Grant", "Hamza", "Hugo", "Ian", "Ignacio", "Jasper",
        "Javier", "Joel", "Jun", "Kai", "Kofi", "Lars", "Leon", "Levi", "Luca", "Magnus",
        "Marco", "Miles", "Nico", "Noah", "Oscar", "Pablo", "Paxton", "Pedro", "Rhys", "Rowan",
        "Ruben", "Santiago", "Soren", "Tariq", "Tate", "Tomas", "Trent", "Vikram", "Wade", "Warren",
        "Yusuf", "Zane", "Rohan", "Callan"
    )
    internal val lastNames = listOf(
        "Hale", "Mercer", "Okafor", "Reyes", "Thornton", "Nakamura", "Castillo", "Brennan", "Whitaker", "Adebayo",
        "Lindqvist", "Ortega", "Vance", "Sullivan", "Park", "Delgado", "Fairbanks", "Kowalski", "Ashford", "Mendez",
        "Calloway", "Novak", "Harrington", "Osei", "Bishop", "Navarro", "Kincaid", "Sato", "Montgomery", "Rhee",
        "Garrison", "Petrov", "Abernathy", "Quintero", "Holloway", "Achebe", "Sterling", "Duarte", "Whitlock", "Chen",
        "Mackenzie", "Ibarra", "Prescott", "Haddad", "Redmond", "Varga", "Lockhart", "Santiago", "Ellison", "Tran",
        "Aldridge", "Ambrose", "Arceneaux", "Atwood", "Bakshi", "Balogun", "Barrow", "Beaumont", "Bellamy", "Blackwood",
        "Bolton", "Boyce", "Bradford", "Callahan", "Carrow", "Castell", "Chandler", "Coburn", "Corrigan", "Crane",
        "Crawford", "Dalton", "Danforth", "Darrow", "Davenport", "Dempsey", "Donnelly", "Drummond", "Dumont", "Eastwood",
        "Easton", "Emerson", "Escobar", "Everett", "Falkner", "Farrow", "Fenwick", "Finch", "Fitzgerald", "Fletcher",
        "Forsythe", "Galloway", "Gentry", "Gideon", "Goodwin", "Gorski", "Graves", "Greer", "Hadley", "Halvorsen",
        "Hammond", "Harlan", "Hartley", "Hawthorne", "Hayward", "Hendricks", "Hollis", "Horvath", "Huxley", "Iwasaki",
        "Jansen", "Jaramillo", "Keane", "Kessler", "Kimura", "Kingsley", "Kirkland", "Kozlov", "Langford", "Larkin",
        "Lassiter", "Lennox", "Lowell", "Lucero", "Maddox", "Malone", "Marlowe", "Mathers", "Maxwell", "McAllister",
        "Merritt", "Mbeki", "Molina", "Moreau", "Morrow", "Mwangi", "Nash", "Nguyen", "Norcross", "Nwosu",
        "Oakley", "Okonkwo", "Oyelaran", "Paxton", "Pendleton", "Pierce", "Porter", "Quaid", "Radcliffe", "Ramsey",
        "Ransom", "Ravel", "Rivera", "Rockwell", "Rourke", "Ruiz", "Salazar", "Sandoval", "Sawyer", "Selby",
        "Shaw", "Sinclair", "Singh", "Slade", "Stanton", "Stokes", "Strand", "Sutton", "Takeda", "Talbot",
        "Tanaka", "Tate", "Templeton", "Thorne", "Tolliver", "Torres", "Underwood", "Valdez", "Vasquez", "Voss",
        "Wakefield", "Walcott", "Warrick", "Weston", "Wilder", "Winslow", "Wolfe", "Yamada", "Yates", "Yeager",
        "Zamora", "Zielinski", "Kaminski", "Oduya", "Brandt", "Cardenas", "Ellsworth", "Fontaine", "Grady", "Ingram",
        "Kovac", "Lyle", "Mancini", "Ostrowski"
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
    fun create(rng: Random, id: String, year: ClassYear, company: Company, quality: Double = 0.0, taken: Set<String> = emptySet()): Cadet {
        val first = maleFirst[rng.nextInt(maleFirst.size)]
        // No two cadets in the corps share a surname while there are names to spare
        var last = lastNames[rng.nextInt(lastNames.size)]
        repeat(40) { if (last in taken) last = lastNames[rng.nextInt(lastNames.size)] }
        val base = baseFor(year) + quality
        fun roll() = (base + rng.nextDouble(-9.0, 12.0)).coerceIn(5.0, 95.0)
        // One standout strength makes rosters read as individuals.
        val standout = rng.nextInt(5)
        val values = DoubleArray(5) { roll() }
        values[standout] = (values[standout] + rng.nextDouble(6.0, 14.0)).coerceAtMost(98.0)
        val cadet = Cadet(
            id = id,
            firstName = first,
            lastName = last,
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
        // Some arrive already set on a specialty; it still needs the Superintendent's approval.
        return if (rng.nextInt(100) < SpecialtyRules.ENROLL_DECLARED_PCT) cadet.copy(declared = SpecialtyRules.preference(cadet, rng)) else cadet
    }

    /** Applicant quality from prestige: a 250-prestige academy draws an average class. */
    fun intakeQuality(prestige: Int): Double = ((prestige - 250) / 50.0).coerceIn(-5.0, 14.0)

    /** How many plebes report each summer, scaled by prestige. */
    fun intakeSize(prestige: Int): Int = (20 + prestige / 60).coerceIn(20, 34)
}
