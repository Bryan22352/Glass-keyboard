package com.example.glasskeyboard

import android.content.Context

class WordPredictor(private val context: Context) {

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
        "analysis animal another answer anyone anything anyway appear apply approach area argue " +
        "arm around arrive art article artist assume attack attention attorney audience author " +
        "available avoid away baby back bad bag ball bank bar base beat beautiful because become " +
        "bed before begin behavior behind believe benefit best better between beyond bill billion " +
        "bit black blood blue board body book born both box boy break bring brother budget build " +
        "building business buy call camera campaign cancer candidate capital car card care career " +
        "carry case catch cause cell center central century certain certainly chair challenge chance " +
        "change character charge check child choice choose church citizen city civil claim class " +
        "clear clearly close coach cold collection college color come commercial common community " +
        "company compare computer concern condition conference Congress consider consumer contain " +
        "continue control cost could country couple course court cover create crime cultural culture " +
        "cup current customer cut dark data daughter day dead deal death debate decade decide " +
        "decision deep defense degree democrat democratic describe design despite detail determine " +
        "develop development die difference different difficult dinner direction director discover " +
        "discuss discussion disease doctor dog door down draw dream drive drop drug during each " +
        "early east easy eat economic economy edge education effect effort eight either election " +
        "else employee end energy enjoy enough enter entire environment environmental especially " +
        "establish even evening event ever every everybody everyone everything evidence exactly " +
        "example executive exist expect experience expert explain eye face fact factor fail fall " +
        "family far fast father fear federal feel feeling few field fight figure fill film final " +
        "finally financial find fine finger finish fire firm first fish five floor fly focus follow " +
        "food foot force foreign forget form former forward four free friend from front full fund " +
        "future game garden gas general generation get girl give glass go goal good government " +
        "great green ground group grow growth guess gun guy hair half hand hang happen happy hard " +
        "have head health hear heart heat heavy help her here herself high him himself his history " +
        "hit hold home hope hospital hot hotel hour house how however huge human hundred husband " +
        "idea identify image imagine impact important improve include including increase indeed " +
        "indicate individual industry information inside instead institution interest interesting " +
        "international interview into investment involve issue item itself job join just keep key " +
        "kid kill kind kitchen know knowledge land language large last late later laugh law lawyer " +
        "lay lead leader learn least leave left leg legal less let letter level lie life light like " +
        "likely line list listen little live local long look lose loss lot love low machine magazine " +
        "main maintain major majority make man manage management manager many market marriage " +
        "material matter may maybe mean measure media medical meet meeting member memory mention " +
        "message method middle might military million mind minute miss mission model modern moment " +
        "money month more morning most mother mouth move movement movie much music must myself name " +
        "nation national natural nature near nearly necessary need network never new news newspaper " +
        "next nice night none north note nothing notice number occur off offer office officer " +
        "official often oil okay old once only onto open operation opportunity option order " +
        "organization other others outside over own owner page pain painting paper parent part " +
        "participant particular particularly partner party pass past patient pattern pay peace " +
        "people perform performance perhaps period person personal phone physical pick picture piece " +
        "place plan plant play player point police policy political politics poor popular population " +
        "position positive possible power practice prepare present president pressure pretty prevent " +
        "price private probably problem process produce product production professional professor " +
        "program project property protect prove provide public pull purpose push put quality " +
        "question quickly quite race radio raise range rate rather reach read ready real reality " +
        "realize really reason receive recent recently recognize record red reduce reflect region " +
        "relate relationship religious remain remember remove report represent require research " +
        "resource respond response responsibility rest result return reveal rich right rise risk " +
        "road rock role room rule run safe same save say scene school science scientist score sea " +
        "season seat second section security see seek seem sell send senior sense series serious " +
        "serve service set seven several shake share she shoot short shot should shoulder show side " +
        "sign significant similar simple simply since sing single sister sit site situation six size " +
        "skill skin small smile social society soldier some somebody someone something sometimes son " +
        "song soon sort sound source south southern space speak special specific speech spend sport " +
        "spring staff stage stand standard star start state statement station stay step still stock " +
        "stop store story strategy street strong structure student study stuff style subject success " +
        "successful such suddenly suffer suggest summer support sure surface system table take talk " +
        "task tax teach teacher team technology television tell ten tend term test than thank that " +
        "their them themselves then theory there these they thing think third this those though " +
        "thought thousand threat three through throughout throw thus time today together tonight too " +
        "top total tough toward town trade traditional training travel treat treatment tree trial " +
        "trip trouble true truth try turn two type under understand unit until upon usually value " +
        "various very victim view violence visit voice vote wait walk wall want war watch water way " +
        "weapon wear week weight well west western what whatever when where whether which while " +
        "white who whole whom whose why wide wife will win wind window wish with within without " +
        "woman wonder word work worker world worry would write writer wrong yard yeah year yes yet " +
        "young your yourself bro dude bhai yaar awesome congrats birthday party"
    ).split(" ").distinct()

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

    private val learnedWords = KeyboardPrefs.getLearnedWords(context)

    fun learn(word: String) {
        val clean = word.trim()
        if (clean.length >= 2 && clean.all { it.isLetter() || it == '\'' }) {
            learnedWords.add(clean)
            KeyboardPrefs.learnWord(context, clean)
        }
    }

    fun getSuggestions(textBeforeCursor: String): List<String> {
        if (textBeforeCursor.isBlank()) {
            return defaultStart
        }

        val lastChar = textBeforeCursor.last()
        if (lastChar.isWhitespace() || lastChar in listOf('.', '!', '?', ',', ';', ':')) {
            val prevWord = extractLastWord(textBeforeCursor.trimEnd { !it.isLetter() && it != '\'' })
            if (prevWord.isNotEmpty()) {
                val mapped = nextWordMap[prevWord.lowercase()]
                if (mapped != null) return mapped
            }
            return defaultStart
        }

        val currentPrefix = extractLastWord(textBeforeCursor)
        if (currentPrefix.isEmpty()) return defaultStart

        val lowerPrefix = currentPrefix.lowercase()
        val isCapitalized = currentPrefix[0].isUpperCase()
        val isAllCaps = currentPrefix.length > 1 && currentPrefix.all { !it.isLetter() || it.isUpperCase() }

        val matches = LinkedHashSet<String>()

        learnedWords.asSequence()
            .filter { it.lowercase().startsWith(lowerPrefix) && it.lowercase() != lowerPrefix }
            .sortedBy { it.length }
            .take(2)
            .forEach { matches.add(formatCase(it, isCapitalized, isAllCaps)) }

        baseDictionary.asSequence()
            .filter { it.lowercase().startsWith(lowerPrefix) }
            .take(6)
            .forEach { matches.add(formatCase(it, isCapitalized, isAllCaps)) }

        if (matches.size < 3 && lowerPrefix.length >= 2) {
            baseDictionary.asSequence()
                .filter {
                    val lw = it.lowercase()
                    lw.length in (lowerPrefix.length - 1)..(lowerPrefix.length + 2) &&
                        lw.startsWith(lowerPrefix[0]) &&
                        editDistance(lw, lowerPrefix) <= 1
                }
                .take(3)
                .forEach { matches.add(formatCase(it, isCapitalized, isAllCaps)) }
        }

        val result = matches.toMutableList()
        if (result.isEmpty()) {
            result.add(currentPrefix)
        }
        while (result.size < 3) {
            val filler = defaultStart[result.size % defaultStart.size]
            if (!result.contains(filler)) result.add(filler) else result.add("")
        }
        return result.take(3)
    }

    fun extractCurrentWord(textBeforeCursor: String): String {
        if (textBeforeCursor.isEmpty()) return ""
        val last = textBeforeCursor.last()
        if (!last.isLetter() && last != '\'') return ""
        return extractLastWord(textBeforeCursor)
    }

    private fun extractLastWord(text: String): String {
        var idx = text.length - 1
        while (idx >= 0 && (text[idx].isLetter() || text[idx] == '\'')) {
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
