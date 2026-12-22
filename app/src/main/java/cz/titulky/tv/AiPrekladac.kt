package cz.titulky.tv

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * [Fuki] AI překlad s kontextem hry (Google Gemini).
 *
 * 1) Po pár titulcích se AI zeptá (s vyhledáváním Google), o jakou hru jde, a sestaví si
 *    „profil hry“: postavy a jejich rod, místa, termíny, tón, tykání/vykání.
 * 2) Každou repliku pak přeloží s tímto profilem a s posledními replikami (kontext),
 *    takže sedí rod („udělala jsem“), jména a termíny.
 *
 * Klíč a model se berou z local.properties (gemini.key, gemini.model) – viz app/build.gradle.kts.
 * Bez klíče je vypnutý a aplikace funguje jako dřív.
 */
class AiPrekladac(context: Context, private val zapis: (String) -> Unit) {

    private val appContext = context.applicationContext
    /** Klíč z nastavení v telefonu (má přednost), jinak z local.properties při sestavení. */
    private val klic: String get() = klic(appContext)
    private val model = BuildConfig.GEMINI_MODEL.trim().ifEmpty { "gemini-3.5-flash-lite" }

    val zapnuto: Boolean get() = !zavreno && povoleno(appContext) && klic.isNotEmpty()

    private val ui = Handler(Looper.getMainLooper())
    /** Překlady jedním vláknem (kvůli pořadí); profil hry zvlášť, ať nebrzdí titulky. */
    private val prekladVlakno = Executors.newSingleThreadExecutor()
    private val profilVlakno = Executors.newSingleThreadExecutor()
    @Volatile private var zavreno = false

    /** Profil hry (text pro AI), dokud není znám, je prázdný. */
    @Volatile var profil: String = ""
    /** [Fuki] Zpráva o oficiální / komunitní češtině hry (prázdné = žádná nebo nevíme). */
    @Volatile var cestina: String = ""
        private set
    @Volatile var nazevHry: String = ""
        private set

    /** Nejnovější replika, o kterou se žádalo – starší, které čekají ve frontě, se přeskočí. */
    @Volatile private var nejnovejsi = 0L

    /** Posledních pár replik (anglicky → česky) jako kontext. */
    private class Radek(val cislo: Long, val en: String, var cs: String)
    private val historie = ArrayDeque<Radek>()
    /** Anglické repliky pro poznání hry. */
    private val nasbirane = ArrayList<String>()
    private var pokusuOProfil = 0
    @Volatile private var profilBezi = false
    @Volatile private var chybZaSebou = 0
    @Volatile private var pauzaDo = 0L

    /**
     * Přeloží repliky (každá může začínat „Jméno: “) s kontextem. Výsledek (repliky spojené \n)
     * vrací na hlavním vlákně; při chybě nebo přeskočení nevolá nic.
     */
    /**
     * [Fuki] Má hra češtinu? Odpověď AI (CZECH / SOURCE / HOW) → krátká zpráva + podrobnosti (zdroj, jak zapnout).
     * Oficiální jen se zdrojem (odkazem) – bez důkazu se bere jako „není“ (AI si jinak vymýšlí).
     */
    private fun zjistiCestinu(odpoved: String, hra: String) {
        fun radek(k: String) = Regex("(?im)^\\s*\\**$k\\**:\\s*(.+)$").find(odpoved)?.groupValues?.get(1)?.trim()?.trim('*', ' ')
        val r = radek("CZECH") ?: return
        val zdroj = radek("SOURCE")?.takeIf { it.contains("http") || it.contains(".cz") || it.contains(".com") } ?: ""
        val jak = radek("HOW") ?: ""
        val l = r.lowercase()
        cestina = when {
            l.startsWith("official") && zdroj.isNotEmpty() -> "Oficiální čeština – klepni, jak ji zapnout."
            l.startsWith("community") && zdroj.isNotEmpty() -> "Komunitní čeština (${zdroj.substringAfter("://").substringBefore('/').removePrefix("www.")}) – klepni pro víc."
            else -> ""
        }
        val podrobnosti = buildString {
            when {
                cestina.startsWith("Oficiální") -> append("Jak zapnout:\n").append(jak.ifEmpty { "Na Xboxu se jazyk hry většinou řídí jazykem konzole (Nastavení → Systém → Jazyk a oblast). Jinak v menu hry: Možnosti → Jazyk / Titulky." })
                cestina.startsWith("Komunitní") -> append("Fanouškovský překlad je pro PC – na Xbox ho nainstalovat nejde. ")
                    .append("Stáhni ho (tlačítko Otevřít stránku → Stáhnout ZIP) a pošli ho Claudovi – převede ho do tabulky překladů jako u RDR2.")
                else -> append("Oficiální čeština ve hře není – titulky překládá aplikace.")
            }
            if (zdroj.isNotEmpty()) append("\n\nZdroj: ").append(zdroj)
        }
        log("[AI: čeština pro hru – $r ${zdroj.take(80)}]")
        runCatching { prefs(appContext).edit()
            .putString(KLIC_CESTINA + hra.lowercase(), cestina.ifEmpty { NEMA })
            .putString(KLIC_CESTINA_PODROBNE + hra.lowercase(), podrobnosti).apply() }
    }

    /** [Fuki] Zjistit, jestli hra má češtinu (jen tohle, přísně – raději „ne“ než vymyšlené „ano“). */
    fun jenCestina(hra: String, hotovo: (String) -> Unit) {
        runCatching { profilVlakno.execute {
            val dotaz = "Use Google Search. Question: can the Xbox video game \"$hra\" be played with CZECH subtitles or interface text " +
                "(official, from the publisher)? Check the official list of supported languages (Xbox Store, Steam, publisher site, " +
                "Czech reviews often state 'Čeština: ano/ne'). Answer 'official' ONLY if a source explicitly lists Czech. " +
                "If there is no official Czech, ALSO search the Czech fan-translation sites lokalizace.net, prekladyher.eu and cestiny.cz " +
                "(e.g. query: \"$hra\" čeština lokalizace) – if a fan translation page for this game exists, answer 'community' " +
                "and put the exact page URL into SOURCE. If nothing is found or you are not sure, answer 'none'. Reply with exactly these lines:\n" +
                "CZECH: official | community <site of a Czech fan translation, e.g. prekladyher.eu / lokalizace.net / cestiny.cz> | none\n" +
                "SOURCE: <URL that proves it, or -> \n" +
                "HOW: <only if official: 1–2 short sentences IN CZECH how to switch the game to Czech on Xbox, otherwise ->"
            val telo = JSONObject()
                .put("contents", JSONArray().put(JSONObject().put("role", "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", dotaz)))))
                .put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))
            val odpoved = runCatching { volej(telo, cteniMs = 30_000) }.getOrNull().orEmpty()
            if (odpoved.isNotBlank()) zjistiCestinu(odpoved, hra)
            ui.post { hotovo(if (odpoved.isBlank()) "" else cestina.ifEmpty { NEMA }) }
        } }
    }

    /** [Fuki] Odhad hlasu mluvčího ze zvuku („žena“ / „muž“), null = nevíme. Nastavuje služba před voláním. */
    @Volatile var hlasMluvciho: String? = null

    fun preloz(cislo: Long, repliky: List<String>, cil: String, hotovo: (String) -> Unit) {
        if (!zapnuto || repliky.isEmpty() || Tabulka.jenZHry()) return
        if (System.currentTimeMillis() < pauzaDo) return
        if (cislo > nejnovejsi) nejnovejsi = cislo
        val kontext = synchronized(historie) { historie.toList().map { it.en to it.cs } }
        val profilTed = profil
        runCatching { prekladVlakno.execute {
            if (zavreno || cislo < nejnovejsi || Tabulka.jenZHry()) return@execute // mezitím přišla novější replika nebo zákaz AI
            val zacatek = System.currentTimeMillis()
            val vysledek = runCatching { prelozAi(repliky, cil, kontext, profilTed) }
                .onFailure { e -> log("[AI chyba: ${e.javaClass.simpleName} ${e.message?.take(120)}]") }
                .getOrNull()
            if (Tabulka.jenZHry()) return@execute // zapnuto během čekání: nic neukazovat ani nepočítat jako chybu
            if (vysledek == null) {
                chybZaSebou++
                // opakované chyby (špatný klíč, limit) → chvíli nezkoušet, ať se zbytečně nečeká
                if (chybZaSebou >= 3) { pauzaDo = System.currentTimeMillis() + 60_000L; chybZaSebou = 0; log("[AI: 3 chyby za sebou – minutu nezkouším]") }
                return@execute
            }
            chybZaSebou = 0
            val ms = System.currentTimeMillis() - zacatek
            ui.post {
                if (zavreno || Tabulka.jenZHry()) return@post
                log("  → AI ($ms ms, $model): " + vysledek.replace("\n", " / "))
                hotovo(vysledek)
            }
        } }
        // sbírat repliky pro poznání hry
        synchronized(nasbirane) { repliky.forEach { if (nasbirane.size < 60) nasbirane += it } }
        zkusProfil(cil)
    }

    /** Zapamatuje si, co se nakonec ukázalo (kontext pro další repliky). Stejné číslo = oprava. */
    fun zapamatuj(cislo: Long, repliky: List<String>, cesky: String) {
        val en = repliky.joinToString(" / ")
        synchronized(historie) {
            val posledni = historie.lastOrNull()
            if (posledni != null && posledni.cislo == cislo) { posledni.cs = cesky; return }
            if (posledni != null && posledni.en == en) { posledni.cs = cesky; return }
            historie.addLast(Radek(cislo, en, cesky))
            while (historie.size > 6) historie.removeFirst()
        }
    }

    // ---------------------------------------------------------------------------------------

    private fun prelozAi(repliky: List<String>, cil: String, kontext: List<Pair<String, String>>, profilTed: String): String? {
        val jazyk = JAZYKY[cil] ?: "Czech"
        val sb = StringBuilder()
        sb.append("You translate English video game subtitles into $jazyk for a live TV overlay.\n")
        sb.append("Rules:\n")
        sb.append("- Return JSON {\"t\": [...]} with exactly ${repliky.size} item(s), same order as the input lines.\n")
        sb.append("- A line may start with a speaker prefix \"Name: \". Keep the prefix exactly as is (never translate names) and translate only the rest.\n")
        sb.append("- Use the correct grammatical gender of the speaker and of the person addressed (use the game profile and previous lines). If unknown, prefer the gender of the main character from the profile.\n")
        hlasMluvciho?.let { h ->
            val en = if (h == "žena") "FEMALE" else "MALE"
            sb.append("- VOICE HINT (from audio pitch analysis, usually right): the lines below without a speaker prefix are spoken by a $en voice. ")
            sb.append("Use $en grammatical gender for the speaker's first-person forms (e.g. \"byl/byla jsem\"), unless the profile clearly says otherwise for a named speaker.\n")
        }
        sb.append("- Keep the established form of address (informal/formal) consistent with previous lines.\n")
        sb.append("- Proper nouns and game terms: follow the glossary in the profile; otherwise keep names untranslated.\n")
        sb.append("- Natural, short, spoken $jazyk. Fix obvious OCR errors silently. No explanations.\n")
        if (profilTed.isNotBlank()) sb.append("\nGame profile:\n").append(profilTed.take(2500)).append("\n")
        // [Fuki] jak jména a názvy překládá komunitní/oficiální čeština hry
        val nazvy = repliky.flatMap { Tabulka.nazvy(it) }.distinctBy { it.first }.take(8)
        if (nazvy.isNotEmpty()) {
            sb.append("\nHow the game's $jazyk localization renders these names/terms (may be in vocative or another case – adapt the case):\n")
            nazvy.forEach { (en, cs) -> sb.append("- ").append(en).append(" → ").append(cs.trimEnd('.', '!', '?', ',')).append("\n") }
        }
        if (kontext.isNotEmpty()) {
            sb.append("\nPrevious lines (English → $jazyk):\n")
            kontext.forEach { (en, cs) -> sb.append("- ").append(en).append(" → ").append(cs.replace("\n", " / ")).append("\n") }
        }
        sb.append("\nLines to translate:\n")
        repliky.forEachIndexed { i, r -> sb.append(i + 1).append(". ").append(r).append("\n") }

        val telo = JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", sb.toString())))))
            .put("generationConfig", JSONObject().put("responseMimeType", "application/json"))
        val text = volej(telo, cteniMs = 6000) ?: return null
        val vysledky = rozeberOdpoved(text) ?: return null
        if (vysledky.size != repliky.size) return null
        if (vysledky.any { it.isEmpty() }) return null
        // jméno mluvčího vrátit přesně podle originálu (kdyby ho AI přece jen změnila)
        return vysledky.mapIndexed { i, cs ->
            val jm = JMENO.find(repliky[i])?.groupValues?.get(1)
            if (jm != null && !cs.startsWith("$jm:")) "$jm: " + cs.substringAfter(':', cs).trim() else cs
        }.joinToString("\n")
    }

    /**
     * [Fuki] Odpověď AI → seznam překladů. Když AI pošle rozbitý JSON (překlad bez uvozovek,
     * „*Bond: Moneypenny se zmínila…*“), vytáhnout řádky mezi [ a ] ručně – překlad se neztratí.
     */
    private fun rozeberOdpoved(text: String): List<String>? {
        val cisty = text.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        runCatching {
            val pole = JSONObject(cisty).optJSONArray("t") ?: return@runCatching null
            return (0 until pole.length()).map { pole.optString(it).trim() }
        }
        val vnitrek = cisty.substringAfter('[', "").substringBeforeLast(']', "")
        if (vnitrek.isBlank()) return null
        val radky = vnitrek.split('\n').map { r ->
            r.trim().trimEnd(',').trim().removeSurrounding("\"").trim('*', ' ').replace("\\\"", "\"")
        }.filter { it.isNotEmpty() }
        if (radky.isNotEmpty()) log("[AI: rozbitý JSON – překlad vytažen ručně]")
        return radky.ifEmpty { null }
    }

    /** [Fuki] Hráč změnil hru → zapomenout profil, novou hru poznat znovu (z Xboxu nebo z titulků). */
    fun zapomenHru() {
        nazevHry = ""
        profil = ""
        pokusuOProfil = 0
        cestina = ""
        synchronized(nasbirane) { nasbirane.clear() }
        synchronized(historie) { historie.clear() }
        log("[AI: změna hry – profil zapomenut]")
    }

    /**
     * [Fuki] Hru poznal Xbox → profil (postavy, rod, pojmy) hned podle názvu, bez čekání na repliky.
     */
    fun znamaHra(nazev: String, cil: String) {
        if (zavreno || Tabulka.jenZHry() || nazev.isBlank() || nazev.equals(nazevHry, ignoreCase = true) || profilBezi) return
        nazevHry = nazev
        profil = ""
        profilBezi = true
        runCatching { profilVlakno.execute {
            try {
                val jazyk = JAZYKY[cil] ?: "Czech"
                val dotaz = buildString {
                    append("Someone is playing the console video game \"$nazev\" right now.\n")
                    append("Use Google Search and write a compact profile (max 250 words) ")
                    append("that will help translate its subtitles into $jazyk. Use exactly this format:\n")
                    append("GAME: $nazev\n")
                    append("SETTING AND TONE: ...\n")
                    append("CHARACTERS: Name – gender (male/female/creature), role, how they talk; ...\n")
                    append("TERMS: English term – recommended $jazyk translation (or 'keep'); ...\n")
                    append("ADDRESS: which characters use informal/formal address with each other\n")
                }
                val telo = JSONObject()
                    .put("contents", JSONArray().put(JSONObject().put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", dotaz)))))
                    .put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))
                val odpoved = volej(telo, cteniMs = 45_000)?.trim().orEmpty()
                if (odpoved.isNotEmpty()) {
                    profil = odpoved
                    log("[AI: profil hry $nazev připraven (podle Xboxu)]")
                    runCatching { File(appContext.filesDir, "profil_hry.txt").writeText(odpoved) }
                } else if (Tabulka.jenZHry()) nazevHry = "" // neptalo se kvůli zákazu → po jeho vypnutí to zkusit znovu
            } catch (e: Exception) {
                log("[AI profil chyba: ${e.javaClass.simpleName} ${e.message?.take(120)}]")
            } finally {
                profilBezi = false
            }
        } }
    }

    /** Po 8 replikách se zeptat na hru (s vyhledáváním Google). Když ji nepozná, zkusí to znovu později. */
    private fun zkusProfil(cil: String) {
        if (profil.isNotEmpty() || profilBezi || pokusuOProfil >= 3) return
        if (Tabulka.jenZHry()) return
        val repliky = synchronized(nasbirane) { nasbirane.toList() }
        if (repliky.size < 8 + pokusuOProfil * 15) return
        profilBezi = true
        pokusuOProfil++
        runCatching { profilVlakno.execute {
            try {
                val jazyk = JAZYKY[cil] ?: "Czech"
                val dotaz = buildString {
                    append("These subtitle lines were read (OCR, may contain errors) from a console video game someone is playing right now:\n")
                    repliky.takeLast(40).forEach { append("- ").append(it).append("\n") }
                    append("\nUse Google Search to identify the game. Then write a compact profile (max 250 words) ")
                    append("that will help translate its subtitles into $jazyk. Use exactly this format:\n")
                    append("GAME: <exact title, or UNKNOWN>\n")
                    append("SETTING AND TONE: ...\n")
                    append("CHARACTERS: Name – gender (male/female/creature), role, how they talk; ...\n")
                    append("TERMS: English term – recommended $jazyk translation (or 'keep'); ...\n")
                    append("ADDRESS: which characters use informal/formal address with each other\n")
                }
                val telo = JSONObject()
                    .put("contents", JSONArray().put(JSONObject().put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", dotaz)))))
                    .put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))
                val odpoved = volej(telo, cteniMs = 45_000)?.trim().orEmpty()
                val nazev = Regex("(?im)^\\**GAME\\**:\\s*(.+)$").find(odpoved)?.groupValues?.get(1)?.trim()?.trim('*')?.trim().orEmpty()
                if (odpoved.isEmpty() && Tabulka.jenZHry()) pokusuOProfil-- // neptalo se kvůli zákazu, pokus se nepočítá
                else if (odpoved.isEmpty() || nazev.isEmpty() || nazev.uppercase().startsWith("UNKNOWN")) {
                    log("[AI: hru zatím nepoznávám (pokus $pokusuOProfil)]")
                } else {
                    profil = odpoved
                    nazevHry = nazev
                    log("[AI: hra = $nazev – profil připraven]")
                    // [Fuki] tabulka hotových překladů jen pro tuhle hru
                    // i když se češtiny ještě načítají: název si zapamatují a vyberou se podle něj hned po načtení
                    val t = Tabulka.nastavHru(nazev)
                    if (Tabulka.pocet > 0) log(if (t != null) "[tabulka pro tuto hru: $t]" else "[pro tuto hru tabulka není – používám všechny]")
                    runCatching { File(appContext.filesDir, "profil_hry.txt").writeText(odpoved) }
                }
            } catch (e: Exception) {
                log("[AI profil chyba: ${e.javaClass.simpleName} ${e.message?.take(120)}]")
            } finally {
                profilBezi = false
            }
        } }
    }

    /** Zavolá Gemini, vrátí text odpovědi (nebo null). */
    private fun volej(telo: JSONObject, cteniMs: Int): String? {
        // Jediné místo, odkud něco odchází do AI. „Jen čeština hry – bez Googlu a AI“ mohlo začít platit až při čekání ve frontě.
        if (Tabulka.jenZHry()) return null
        val spojeni = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
            .openConnection() as HttpURLConnection
        try {
            spojeni.connectTimeout = 2500
            spojeni.readTimeout = cteniMs
            spojeni.requestMethod = "POST"
            spojeni.doOutput = true
            spojeni.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            spojeni.setRequestProperty("x-goog-api-key", klic)
            spojeni.outputStream.use { it.write(telo.toString().toByteArray(Charsets.UTF_8)) }
            val kod = spojeni.responseCode
            if (kod != 200) {
                val chyba = runCatching { spojeni.errorStream?.bufferedReader()?.use { it.readText() } }.getOrNull().orEmpty()
                log("[AI HTTP $kod: ${chyba.replace("\n", " ").take(200)}]")
                return null
            }
            val json = JSONObject(spojeni.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
            val casti = json.optJSONArray("candidates")?.optJSONObject(0)
                ?.optJSONObject("content")?.optJSONArray("parts") ?: return null
            val sb = StringBuilder()
            for (i in 0 until casti.length()) {
                val c = casti.optJSONObject(i) ?: continue
                if (c.optBoolean("thought", false)) continue
                sb.append(c.optString("text", ""))
            }
            return sb.toString().ifBlank { null }
        } finally {
            runCatching { spojeni.disconnect() }
        }
    }

    private fun log(t: String) { ui.post { if (!zavreno) zapis(t) } }

    fun zavri() {
        zavreno = true
        prekladVlakno.shutdownNow()
        profilVlakno.shutdownNow()
    }

    companion object {
        const val PREF_KLIC = "aiKlic"
        /** [Fuki] Hra oficiální ani komunitní češtinu nemá. */
        const val NEMA = "Česky hra není – překládá aplikace."
        /** [Fuki] Uložená zpráva o češtině hry (null = ještě nezjištěno). */
        fun cestinaUlozena(c: Context, hra: String): String? = prefs(c).getString(KLIC_CESTINA + hra.lowercase(), null)
        /** [Fuki] Odkaz ze zdroje (stránka s češtinou), nebo null. */
        fun cestinaOdkaz(c: Context, hra: String): String? =
            Regex("https?://\\S+").find(cestinaPodrobne(c, hra))?.value?.trimEnd('.', ',', ')')
        fun cestinaPodrobne(c: Context, hra: String): String = prefs(c).getString(KLIC_CESTINA_PODROBNE + hra.lowercase(), null) ?: ""
        /** [Fuki] „Není to pravda“ / „Zjistit znovu“ z telefonu. */
        fun cestinaNastav(c: Context, hra: String, zprava: String?) {
            val e = prefs(c).edit()
            if (zprava == null) e.remove(KLIC_CESTINA + hra.lowercase()).remove(KLIC_CESTINA_PODROBNE + hra.lowercase())
            else e.putString(KLIC_CESTINA + hra.lowercase(), zprava).putString(KLIC_CESTINA_PODROBNE + hra.lowercase(), "Opraveno ručně: hra oficiální češtinu nemá – titulky překládá aplikace.")
            e.apply()
        }
        private const val KLIC_CESTINA = "cestina2:"
        private const val KLIC_CESTINA_PODROBNE = "cestinaJak2:"
        const val PREF_ZAP = "aiZap"
        private fun prefs(c: Context) = c.getSharedPreferences("gamelingo", Context.MODE_PRIVATE)
        fun klic(c: Context): String =
            prefs(c).getString(PREF_KLIC, null)?.trim().takeUnless { it.isNullOrEmpty() } ?: BuildConfig.GEMINI_KEY.trim()
        fun povoleno(c: Context): Boolean = prefs(c).getBoolean(PREF_ZAP, true)
        /** [Fuki] Úsporně: AI jen na delší věty (od 6 slov), krátké repliky přeloží Google. */
        const val PREF_USPORNE = "aiUsporne"
        /** [Fuki] Kvalitně = počkat na AI (titulek se nemění); Rychle = Google hned, AI ho případně upřesní. */
        const val PREF_KVALITNE = "aiKvalitne"
        fun kvalitne(c: Context): Boolean = prefs(c).getBoolean(PREF_KVALITNE, true)
        fun usporne(c: Context): Boolean = prefs(c).getBoolean(PREF_USPORNE, false)

        private val JMENO = VyberTitulku.JMENO_A_VETA
        private val JAZYKY = mapOf(
            "cs" to "Czech", "sk" to "Slovak", "de" to "German", "pl" to "Polish",
            "fr" to "French", "es" to "Spanish", "it" to "Italian"
        )
    }
}
