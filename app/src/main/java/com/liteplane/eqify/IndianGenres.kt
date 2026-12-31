package com.liteplane.eqify

/**
 * Indian music (FEATURES_BATCH18_PLAN.md A). The four curves are ordinary built-in presets;
 * automatic detection uses them only while the "Indian music genres" setting is on.
 * Pure; unit-tested.
 */
object IndianGenres {
    const val BOLLYWOOD = "Bollywood"
    const val PUNJABI = "Punjabi"
    const val SOUTH = "South Indian"
    const val CLASSICAL = "Indian Classical"
    val NAMES = setOf(BOLLYWOOD, PUNJABI, SOUTH, CLASSICAL)

    /** Most specific first: "Punjabi Pop" is Punjabi, "Indian Classical" isn't Bollywood. */
    private val tags = compile(listOf(
        listOf("punjabi", "bhangra") to PUNJABI,
        listOf("indian classical", "hindustani", "hindustani classical", "carnatic", "raga", "raag", "sitar", "tabla",
            "ghazal", "ghazals", "qawwali", "sufi", "bhajan", "bhajans", "devotional & spiritual") to CLASSICAL,
        listOf("tamil", "telugu", "malayalam", "kannada", "kollywood", "tollywood", "mollywood", "sandalwood") to SOUTH,
        listOf("bollywood", "hindi", "filmi", "indian pop", "desi", "hindi film") to BOLLYWOOD
    ))

    /** Song titles and artists. Names that are also common words elsewhere are left out. */
    private val songs = compile(listOf(
        listOf("punjabi", "bhangra", "sidhu moose wala", "sidhu moosewala", "diljit dosanjh", "ap dhillon", "karan aujla",
            "guru randhawa", "ammy virk", "jass manak", "b praak", "harrdy sandhu", "gurdas maan", "babbu maan",
            "satinder sartaaj", "jasmine sandlas", "gippy grewal", "shubh") to PUNJABI,
        listOf("hindustani", "carnatic", "raga", "raag", "ghazal", "qawwali", "bhajan", "ravi shankar", "anoushka shankar",
            "zakir hussain", "bhimsen joshi", "hariprasad chaurasia", "shivkumar sharma", "bismillah khan",
            "amjad ali khan", "kishori amonkar", "m. s. subbulakshmi", "ms subbulakshmi", "jagjit singh", "ghulam ali",
            "nusrat fateh ali khan") to CLASSICAL,
        listOf("tamil", "telugu", "malayalam", "kannada", "anirudh ravichander", "sid sriram", "ilaiyaraaja", "ilayaraja",
            "yuvan shankar raja", "harris jayaraj", "devi sri prasad", "thaman s", "s. p. balasubrahmanyam",
            "s.p. balasubrahmanyam", "k. j. yesudas", "k.j. yesudas", "k. s. chithra", "k.s. chithra",
            "santhosh narayanan", "sushin shyam", "hesham abdul wahab") to SOUTH,
        listOf("bollywood", "arijit singh", "shreya ghoshal", "pritam", "a.r. rahman", "a. r. rahman", "ar rahman",
            "kishore kumar", "lata mangeshkar", "asha bhosle", "mohammed rafi", "mohd. rafi", "mukesh", "r. d. burman",
            "r.d. burman", "sonu nigam", "neha kakkar", "tony kakkar", "jubin nautiyal", "atif aslam", "sunidhi chauhan",
            "vishal-shekhar", "vishal & shekhar", "amit trivedi", "darshan raval", "armaan malik", "udit narayan",
            "alka yagnik", "kumar sanu", "mohit chauhan", "sachin-jigar", "shankar-ehsaan-loy", "anuv jain",
            "vishal mishra", "sachet tandon", "tulsi kumar", "himesh reshammiya", "badshah") to BOLLYWOOD
    ))

    // Whole words only, as in LocalGenreDetector.
    private fun compile(rules: List<Pair<List<String>, String>>) = rules.map { (words, genre) ->
        Regex("""(^|[^\p{L}\p{N}])(${words.joinToString("|") { Regex.escape(it) }})($|[^\p{L}\p{N}])""") to genre
    }

    private fun find(rules: List<Pair<Regex, String>>, text: String): String? =
        rules.firstOrNull { (regex, _) -> regex.containsMatchIn(text.lowercase()) }?.second

    fun fromTag(tag: String): String? = find(tags, tag)
    fun match(track: String, artist: String): String? = find(songs, "$track\n$artist")
}
