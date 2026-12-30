package com.example.frostkeys

import android.content.Context

class WordPredictor(private val context: Context) {

    data class SuggestionResult(
        val items: List<String>,
        val hasSuggestions: Boolean,
        val isTypingWord: Boolean,
        val rawTypedWord: String
    )

    private val defaultStart = listOf("I", "The", "I'm")

    private val baseDictionary: List<String> = (
        "the be to of and a in that have I it for not on with he as you do at this but his by from " +
        "they we say her she or an will my one all would there their what so up out if about who get " +
        "which go me when make can like time no just him know take people into year your good some " +
        "could them see other than then now look only come its over think also back after use two how " +
        "our work first well way even new want because any these give day most us I'm you're he's " +
        "she's it's we're they're don't doesn't didn't won't can't couldn't wouldn't shouldn't isn't " +
        "aren't wasn't weren't haven't hasn't hadn't I'll you'll he'll she'll we'll they'll I've " +
        "you've we've they've I'd you'd that's what's who's where's there's here's let's " +
        "hello hey hi thanks thank please sorry okay ok yes yeah nope sure great awesome nice cool " +
        "love miss need call text message send check wait coming home soon today tomorrow tonight " +
        "morning afternoon evening night weekend week month year minute hour second right left " +
        "better best worse worst big small long short high low fast slow easy hard happy sad angry " +
        "tired busy free ready done finished start stop open close play watch listen read write " +
        "talk speak tell ask answer help try keep let put bring buy pay cost money price phone " +
        "number email photo video picture music movie game food water coffee tea lunch dinner " +
        "breakfast friend friends family mom dad brother sister baby dog cat house room car bus " +
        "train flight trip travel city place school college office work job meeting class exam " +
        "project code app keyboard screen battery wifi internet link site page account password " +
        "login update download install file folder save delete edit copy paste share print search " +
        "find show hide change move add remove create build test fix problem issue error question " +
        "idea plan life world country state weather rain sun hot cold warm snow wind " +
        "always never sometimes often usually maybe probably definitely actually really very pretty " +
        "quite almost already still yet again too enough much many few little more less every each " +
        "both either neither someone anyone everyone nobody something anything everything nothing " +
        "somewhere anywhere everywhere before during while since until though although whether " +
        "however therefore instead through between among around without within against toward " +
        "under above below near behind beside across along inside outside forward backward " +
        "about above accept account across act action activity actually address admit adult affect " +
        "afford afraid agree ahead allow almost alone already although always amazing among amount " +
        "animal another answer anyone anything anyway appear apply approach area argue arm around " +
        "arrive art article artist assume attack attention available avoid away baby back bad bag " +
        "ball bank bar base beat beautiful because become bed before begin behavior behind believe " +
        "benefit best better between beyond bill bit black blood blue board body book born both box " +
        "boy break bring brother budget build building business buy call camera campaign car card " +
        "care career carry case catch cause cell center central century certain certainly chair " +
        "challenge chance change character charge check child choice choose city claim class clear " +
        "clearly close coach cold collection college color come common community company compare " +
        "computer concern condition consider contain continue control cost could country couple " +
        "course court cover create culture cup current customer cut dark data daughter day dead " +
        "deal death debate decide decision deep defense degree describe design despite detail " +
        "determine develop die difference different difficult dinner direction discover discuss " +
        "doctor dog door down draw dream drive drop during each early east easy eat edge education " +
        "effect effort eight either else end energy enjoy enough enter entire especially establish " +
        "even evening event ever every everybody everyone everything evidence exactly example exist " +
        "expect experience expert explain eye face fact factor fail fall family far fast father " +
        "fear feel feeling few field fight figure fill film final finally financial find fine finger " +
        "finish fire firm first fish five floor fly focus follow food foot force forget form former " +
        "forward four free friend from front full fund future game garden gas general get girl give " +
        "glass go goal good government great green ground group grow growth guess guy hair half hand " +
        "hang happen happy hard have head health hear heart heat heavy help her here high him his " +
        "history hit hold home hope hospital hot hotel hour house how however huge human hundred " +
        "idea identify image imagine impact important improve include increase indeed indicate " +
        "industry information inside instead interest interesting into involve issue item itself job " +
        "join just keep key kid kind kitchen know knowledge land language large last late later laugh " +
        "law lay lead leader learn least leave left leg legal less let letter level lie life light " +
        "like likely line list listen little live local long look lose loss lot love low machine " +
        "main maintain major make man manage manager many market marriage material matter may maybe " +
        "mean measure media meet meeting member memory mention message method middle might million " +
        "mind minute miss mission model modern moment money month more morning most mother mouth " +
        "move movement movie much music must myself name nation natural nature near nearly necessary " +
        "need network never new news next nice night none north note nothing notice number occur off " +
        "offer office officer official often okay old once only onto open operation option order " +
        "other others outside over own owner page pain paper parent part partner party pass past " +
        "patient pattern pay peace people perform perhaps period person personal phone physical pick " +
        "picture piece place plan plant play player point police poor popular position positive " +
        "possible power practice prepare present pressure pretty prevent price private probably " +
        "problem process produce product professional program project property protect prove provide " +
        "public pull purpose push put quality question quickly quite race radio raise range rate " +
        "rather reach read ready real reality realize really reason receive recent recently recognize " +
        "record red reduce reflect region relate remain remember remove report represent require " +
        "research resource respond response rest result return reveal rich right rise risk road rock " +
        "role room rule run safe same save say scene school science score sea season seat second " +
        "section security see seek seem sell send senior sense series serious serve service set seven " +
        "several shake share she shoot short shot should shoulder show side sign similar simple " +
        "simply since sing single sister sit site situation six size skill skin small smile social " +
        "society some somebody someone something sometimes son song soon sort sound source south " +
        "space speak special specific speech spend sport spring staff stage stand standard star start " +
        "state statement station stay step still stock stop store story strategy street strong " +
        "structure student study stuff style subject success successful such suddenly suggest summer " +
        "support sure surface system table take talk task tax teach teacher team technology tell ten " +
        "term test than thank that their them themselves then theory there these they thing think " +
        "third this those though thought thousand three through throw thus time today together " +
        "tonight too top total tough toward town trade training travel treat tree trial trip trouble " +
        "true truth try turn two type under understand unit until upon usually value various very " +
        "view visit voice vote wait walk wall want war watch water way wear week weight well west " +
        "what whatever when where whether which while white who whole whom whose why wide wife will " +
        "win wind window wish with within without woman wonder word work worker world worry would " +
        "write writer wrong yard yeah year yes yet young your yourself bro dude bhai yaar awesome " +
        "congrats birthday party frost keys star cupertino"
    ).split(" ").distinct()

    private val dictByFirstChar: Map<Char, List<Pair<String, String>>> =
        baseDictionary.map { it to it.lowercase() }.groupBy { it.second[0] }

    private val nextWordMap: Map<String, List<String>> = mapOf(
        "i" to listOf("am", "have", "think"),
        "i'm" to listOf("on", "not", "going"),
        "the" to listOf("best", "new", "same"),
        "how" to listOf("are", "do", "much"),
        "what" to listOf("are", "is", "do"),
        "where" to listOf("are", "is", "do"),
        "when" to listOf("are", "will", "do"),
        "are" to listOf("you", "we", "they"),
        "do" to listOf("you", "not", "it"),
        "can" to listOf("you", "I", "we"),
        "will" to listOf("be", "you", "do"),
        "good" to listOf("morning", "night", "luck"),
        "thank" to listOf("you", "so", "god"),
        "thanks" to listOf("a", "for", "so"),
        "see" to listOf("you", "what", "if"),
        "let" to listOf("me", "us", "it"),
        "let's" to listOf("go", "do", "meet"),
        "on" to listOf("my", "the", "time"),
        "my" to listOf("way", "phone", "friend"),
        "in" to listOf("the", "a", "my"),
        "to" to listOf("be", "do", "get"),
        "for" to listOf("the", "you", "me"),
        "happy" to listOf("birthday", "to", "new"),
        "have" to listOf("a", "to", "you"),
        "need" to listOf("to", "a", "some"),
        "want" to listOf("to", "a", "some"),
        "going" to listOf("to", "home", "out"),
        "please" to listOf("let", "send", "check"),
        "sorry" to listOf("for", "about", "I"),
        "hey" to listOf("there", "how", "what's"),
        "hello" to listOf("there", "everyone", "how")
    )

    @Volatile private var cachedPredictionsEnabled: Boolean = true
    @Volatile private var cachedAutoHideEmpty: Boolean = true
    @Volatile private var cachedSnippets: Map<String, String> = emptyMap()
    @Volatile private var cachedLearnedWords: List<Pair<String, String>> = emptyList()

    init {
        refreshCache()
    }

    fun refreshCache() {
        cachedPredictionsEnabled = FrostPrefs.isPredictionsEnabled(context)
        cachedAutoHideEmpty = FrostPrefs.isAutoHideSugBarEnabled(context)
        cachedSnippets = FrostPrefs.getSnippets(context)
        cachedLearnedWords = FrostPrefs.getLearnedWords(context)
            .map { it to it.lowercase() }
            .sortedBy { it.first.length }
    }

    fun learn(word: String) {
        FrostPrefs.learnWord(context, word)
        val clean = word.trim()
        if (clean.length in 2..24 && clean.all { it.isLetter() || it == '\'' }) {
            val lower = clean.lowercase()
            if (cachedLearnedWords.none { it.second == lower }) {
                cachedLearnedWords = (cachedLearnedWords + (clean to lower)).sortedBy { it.first.length }
            }
        }
    }

    fun findExactSnippet(word: String): String? {
        if (word.isBlank()) return null
        val snips = cachedSnippets
        return snips[word.lowercase()] ?: snips[word]
    }

    fun getSuggestionResult(textBeforeCursor: String): SuggestionResult {
        if (!cachedPredictionsEnabled) {
            return SuggestionResult(listOf("", "", ""), false, false, "")
        }

        // Empty text field: collapse suggestion bar cleanly when Auto-Hide is ON!
        if (textBeforeCursor.isBlank()) {
            return if (cachedAutoHideEmpty) {
                SuggestionResult(listOf("", "", ""), false, false, "")
            } else {
                SuggestionResult(defaultStart, true, false, "")
            }
        }

        val lastChar = textBeforeCursor.last()
        if (lastChar.isWhitespace() || lastChar in listOf('.', '!', '?', ',', ';', ':')) {
            val prevWord = extractLastWord(textBeforeCursor.trimEnd { !it.isLetter() && it != '\'' })
            if (prevWord.isNotEmpty()) {
                val mapped = nextWordMap[prevWord.lowercase()]
                if (mapped != null) return SuggestionResult(mapped, true, false, "")
            }
            return if (cachedAutoHideEmpty) {
                SuggestionResult(listOf("", "", ""), false, false, "")
            } else {
                SuggestionResult(defaultStart, true, false, "")
            }
        }

        val currentPrefix = extractLastWord(textBeforeCursor)
        if (currentPrefix.isEmpty()) {
            return if (cachedAutoHideEmpty) {
                SuggestionResult(listOf("", "", ""), false, false, "")
            } else {
                SuggestionResult(defaultStart, true, false, "")
            }
        }

        val lowerPrefix = currentPrefix.lowercase()
        val firstChar = lowerPrefix[0]
        val isCapitalized = currentPrefix[0].isUpperCase()
        val isAllCaps = currentPrefix.length > 1 && currentPrefix.all { !it.isLetter() || it.isUpperCase() }

        val predictions = LinkedHashSet<String>(4)

        val snips = cachedSnippets
        snips[lowerPrefix]?.let { predictions.add(it) }
        if (predictions.size < 2) {
            for ((k, v) in snips) {
                val lk = k.lowercase()
                if (lk.startsWith(lowerPrefix) && lk != lowerPrefix) {
                    predictions.add(v)
                    break
                }
            }
        }

        if (predictions.size < 2) {
            for ((orig, low) in cachedLearnedWords) {
                if (low.startsWith(lowerPrefix) && low != lowerPrefix) {
                    predictions.add(formatCase(orig, isCapitalized, isAllCaps))
                    if (predictions.size >= 2) break
                }
            }
        }

        val bucket = dictByFirstChar[firstChar]
        if (bucket != null && predictions.size < 2) {
            for ((orig, low) in bucket) {
                if (low.startsWith(lowerPrefix) && low != lowerPrefix) {
                    predictions.add(formatCase(orig, isCapitalized, isAllCaps))
                    if (predictions.size >= 2) break
                }
            }
        }

        if (bucket != null && predictions.size < 2 && lowerPrefix.length >= 2) {
            val minLen = lowerPrefix.length - 1
            val maxLen = lowerPrefix.length + 2
            for ((orig, low) in bucket) {
                if (low != lowerPrefix && low.length in minLen..maxLen && editDistance(low, lowerPrefix) <= 1) {
                    predictions.add(formatCase(orig, isCapitalized, isAllCaps))
                    if (predictions.size >= 2) break
                }
            }
        }

        // If user typed something with ZERO matching word suggestions and Auto-Hide is ON -> smoothly slide bar down!
        if (predictions.isEmpty() && cachedAutoHideEmpty) {
            return SuggestionResult(listOf("", "", ""), false, true, currentPrefix)
        }

        val predList = predictions.toList()
        val slot1 = "\u201C$currentPrefix\u201D"
        val slot2 = predList.getOrElse(0) { "" }
        val slot3 = predList.getOrElse(1) { "" }
        return SuggestionResult(listOf(slot1, slot2, slot3), true, true, currentPrefix)
    }

    fun extractCurrentWord(textBeforeCursor: String): String {
        if (textBeforeCursor.isEmpty()) return ""
        val last = textBeforeCursor.last()
        if (!last.isLetter() && last != '\'' && last != '@') return ""
        return extractLastWord(textBeforeCursor)
    }

    private fun extractLastWord(text: String): String {
        var idx = text.length - 1
        while (idx >= 0 && (text[idx].isLetter() || text[idx] == '\'' || text[idx] == '@')) {
            idx--
        }
        return text.substring(idx + 1)
    }

    private fun formatCase(word: String, capitalizeFirst: Boolean, allCaps: Boolean): String {
        if (word == "I" || word.startsWith("I'")) return if (allCaps) word.uppercase() else word
        return when {
            allCaps -> word.uppercase()
            capitalizeFirst -> word.replaceFirstChar { it.uppercaseChar() }
            else -> word
        }
    }

    private fun editDistance(a: String, b: String): Int {
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val temp = dp[j]
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[j] = minOf(dp[j] + 1, dp[j - 1] + 1, prev + cost)
                prev = temp
            }
        }
        return dp[b.length]
    }
}
