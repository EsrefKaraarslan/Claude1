package com.turkcedinle.core

/**
 * Parçanın yarım kalıp kalmadığına İngilizcesinden bakar. Bütün diller Türkçeye İngilizce
 * üzerinden çevrildiği için bu denetim hepsinde işe yarar.
 */
object English {

    /** Ardından mutlaka bir şey gelecek bir kelimeyle mi bitiyor: "the reason for", "freedom is". */
    fun isCutOff(text: String): Boolean {
        val words = wordsOf(text)
        val last = words.lastOrNull() ?: return true
        val before = words.getOrNull(words.size - 2)
        return last in LEADING || last.substringAfter('\'', "") in LEADING_ENDINGS ||
            last == "own" && before in POSSESSIVES && words.getOrNull(words.size - 3) != "on" ||
            last in NEED_OBJECT && before !in PASSIVE_BEFORE // "it was made" tamdır, "he made" değildir.
    }

    /**
     * Asıl cümlesi "is, are" ile kurulmuş mu: "This is my supermarket". Türkçesi çoğu zaman
     * yüklem eki almadan biter ("Bu benim süpermarketim") ama yarım değildir.
     */
    fun statesWhatIs(text: String): Boolean {
        val words = wordsOf(text).dropWhile { it in CONNECTORS }
        val verb = words.indexOfFirst { it in BE }
        if (verb < 0 || verb == words.lastIndex) return false
        val subject = words.take(verb)
        // "that is good" cümledir, "the thing that is good" ve "if it is good" değildir.
        return subject.drop(1).none { it in SUBORDINATORS } && subject.firstOrNull().let { it !in SUBORDINATORS || it == "that" && verb == 1 }
    }

    private fun wordsOf(text: String) = text.lowercase().replace('’', '\'').split(' ')
        .map { it.trim { c -> !c.isLetterOrDigit() } }.filter { it.isNotEmpty() }

    private val POSSESSIVES = setOf("my", "your", "his", "her", "its", "our", "their")

    private val SUBORDINATORS = setOf(
        "that", "which", "who", "whom", "whose", "what", "where", "when", "why", "how", "if", "because", "since",
        "while", "although", "though", "unless", "until", "as", "whether", "before", "after", "once",
    )

    private val CONNECTORS = setOf("and", "but", "so", "or", "well", "yeah", "yes", "no", "now", "then", "okay", "oh", "because")

    private val BE = setOf(
        "is", "are", "am", "isn't", "aren't", "i'm", "you're", "we're", "they're",
        "it's", "that's", "there's", "here's", "he's", "she's",
    )

    private val LEADING = POSSESSIVES + setOf(
        "the", "a", "an", "some", "any", "every", "each", "no", "either", "neither", "whose",
        "of", "to", "for", "with", "from", "at", "by", "in", "on", "into", "onto", "about", "between", "among", "during",
        "without", "within", "upon", "against", "toward", "towards", "than", "as", "like", "including",
        "is", "are", "was", "were", "am", "be", "been", "being", "has", "have", "had", "do", "does", "did", "not",
        "will", "would", "can", "could", "should", "shall", "may", "might", "must",
        "and", "or", "but", "nor", "so", "because", "if", "when", "while", "although", "though", "that", "which", "who", "whom",
        "what", "whether", "until", "unless", "since", "where", "how", "why", "both", "very", "just", "even", "quite", "really",
        "i", "we", "he", "she", "they", "mr", "mrs", "dr", "same", "other", "another", "most", "hundred", "thousand", "million", "billion",
    )

    /** Nesnesi söylenmeden anlamı tamamlanmayan sık fiiller. */
    private val NEED_OBJECT = setOf(
        "make", "makes", "made", "making", "take", "takes", "took", "taking", "give", "gives", "gave", "giving",
        "get", "gets", "got", "getting", "put", "puts", "putting", "let", "lets", "letting", "want", "wants", "wanted",
        "need", "needs", "needed", "tell", "tells", "told", "call", "calls", "called", "use", "uses", "used", "using",
        "keep", "keeps", "kept", "keeping", "hold", "holds", "held", "holding", "find", "finds", "found", "finding",
        "bring", "brings", "brought", "bringing", "buy", "buys", "bought", "buying", "send", "sends", "sent", "sending",
        "build", "builds", "built", "building", "include", "includes", "included", "become", "becomes", "became",
        "seem", "seems", "seemed", "provide", "provides", "provided", "providing", "allow", "allows", "allowed",
        "cause", "causes", "caused", "causing", "create", "creates", "created", "creating", "mean", "means", "meant",
        "require", "requires", "required", "contain", "contains", "contained", "reach", "reaches", "reached", "try", "trying",
    )

    private val PASSIVE_BEFORE = setOf("is", "are", "was", "were", "be", "been", "being", "am", "ever", "never", "it's", "that's", "get", "got")

    /** "it's", "we're", "I'll", "don't". */
    private val LEADING_ENDINGS = setOf("s", "re", "m", "ve", "ll", "d", "t")
}
