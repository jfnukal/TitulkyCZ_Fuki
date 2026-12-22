package cz.titulky.tv

import android.content.Context
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import java.util.zip.GZIPInputStream

/**
 * [Fuki] Tabulky hotových překladů „anglicky → česky“ (např. z komunitní češtiny ke hře).
 *
 * Soubory *.tsv nebo *.tsv.gz (řádek: anglický text TAB český text) se dávají do složky
 *   Android/data/<balíček>/files/tabulky/
 * (např. přes adb push). Hlavička souboru může říct, ke které hře patří:
 *   #hra: Red Dead Redemption 2
 *   #alias: RDR2, RDR 2
 * Když AI pozná hru, používá se jen tabulka té hry (méně falešných shod u krátkých vět).
 *
 * Přečtený titulek se v tabulce najde i s drobnou chybou čtení a i když hra dlouhou
 * repliku rozdělí do dvou titulků (najde se začátek / konec věty) → ukáže se lidský překlad.
 */
object Tabulka {

    private class Index(val soubor: String) {
        var hra: String = soubor.substringBefore('.')
        val aliasy = ArrayList<String>()
        /** Normalizovaný anglický text → český překlad. */
        val presne = HashMap<String, String>()
        /** Pro hledání s chybou / části věty: začátek / konec normalizovaného textu → kandidáti. */
        val podleZacatku = HashMap<String, MutableList<String>>()
        val podleKonce = HashMap<String, MutableList<String>>()
        /** [Fuki] Krátké věty (7 až 11 znaků) podle prvních a posledních tří znaků, pro hledání s jednou chybou čtení. */
        val kratkeZacatek = HashMap<String, MutableList<String>>()
        val kratkeKonec = HashMap<String, MutableList<String>>()
        val trojice = Trojice()
        /** [Fuki] Dopisy, deník a knihy nad [MAX_VETA] znaků. Jen pro přeloženou stránku, titulky v nich nehledají. */
        val dlouhe = HashMap<String, String>()
        val dlouheTrojice = Trojice()
    }

    private val indexy = CopyOnWriteArrayList<Index>()
    /** Které tabulky se používají: null = všechny (hra zatím není známá). */
    @Volatile private var aktivni: List<Index>? = null

    @Volatile var nacteno = false
        private set
    @Volatile var pocet = 0
        private set
    @Volatile private var nacitaSe = false

    /** Kolik znaků začátku/konce se bere pro hledání s chybou. */
    private const val KUS = 8
    /** Od téhle délky se hledá i s víc chybami čtení. */
    private const val MIN_PRO_PODOBNE = 12
    /** [Fuki] Krátké věty („Sounds good.“): nejvýš jedna chyba a jen když jim v tabulce není nic dalšího podobné. */
    private const val MIN_PRO_KRATKE = 7
    private const val KUS_KRATKY = 3
    /** Část věty (rozdělená replika) musí být aspoň takhle dlouhá, ať je jednoznačná. */
    private const val MIN_PRO_CAST = 20
    /** [Fuki] Nejdelší věta pro titulky a nejdelší záznam pro přeloženou stránku (písmena a číslice). */
    private const val MAX_VETA = 300
    private const val MAX_STRANKA = 8_000

    /** [Fuki] Věta, ze které hra právě ukazuje kousky: další kousek se hledá nejdřív v ní. */
    private class Rozdelana(val ix: Index, val en: String, val cs: String, val kdy: Long)
    @Volatile private var rozdelana: Rozdelana? = null
    private const val ROZDELANA_MS = 20_000L
    /** Kousek uvnitř rozdělané věty smí být kratší než samostatně hledaný začátek nebo konec. */
    private const val MIN_KOUSEK = 8

    fun norm(t: String): String {
        val sb = StringBuilder(t.length)
        for (c in t) if (c.isLetterOrDigit()) sb.append(c.lowercaseChar())
        return sb.toString()
    }

    private fun pouzivane(): List<Index> = when (volba) {
        AUTO -> aktivni ?: indexy
        VYPNUTO -> emptyList()
        // ručně vybraná; kdyby mezitím zmizela, chová se to jako „podle hry“
        else -> indexy.filter { it.soubor == volba }.ifEmpty { aktivni ?: indexy }
    }

    // ---------------------------------------------------------------- [Fuki] víc češtin a jejich výběr

    /** Nejvýš tolik češtin her může být nahraných najednou. */
    const val NEJVYS = 5
    /** [volba]: češtinu vybírá aplikace podle hry, kterou hlásí Xbox nebo pozná AI. */
    const val AUTO = ""
    /** [volba]: žádná čeština se nepoužívá, překládá AI a Google. */
    const val VYPNUTO = "-"

    /** Co si člověk vybral: [AUTO], [VYPNUTO], nebo název souboru jedné češtiny. */
    @Volatile var volba: String = AUTO
        internal set
    /** Zaškrtnuté „Jen čeština hry – bez Googlu a AI“. Kdo se podle toho rozhoduje, ptá se [jenZHry]. */
    @Volatile var jenTabulka = false
        internal set
    /**
     * Ukazovat jen to, co je v češtině hry: Google, AI ani překladač v zařízení se nevolají. Platí i u nepoznané hry a hry
     * bez češtiny. S „Nepoužívat – překládá AI a Google“ se to vylučuje, viz [zvolCestinu] a [zvolJenCestinu].
     */
    fun jenZHry(): Boolean = jenTabulka

    /** Roste s každou změnou, po které může mít stejný text jiný překlad (hra, čeština, „Jen čeština hry“). */
    @Volatile var verze = 0
        private set
    /** Zavolá se po změně [verze], na libovolném vlákně: kdo drží hotové překlady, má je zahodit. */
    @Volatile var priZmene: (() -> Unit)? = null
    private var posledniStav: Pair<List<Index>, Boolean>? = null

    @Synchronized private fun zmena(vzdy: Boolean = false) {
        val stav = pouzivane() to jenZHry()
        if (!vzdy && stav == posledniStav) return
        posledniStav = stav
        verze++
        priZmene?.invoke()
    }

    /** Výběr češtiny. „Nepoužívat – překládá AI a Google“ zruší zákaz „bez Googlu a AI“, obojí naráz nedává smysl. */
    internal fun zvolCestinu(v: String) {
        if (v != volba) rozdelana = null
        volba = v
        if (v == VYPNUTO) jenTabulka = false
        zmena()
    }

    /** „Jen čeština hry – bez Googlu a AI“. Zapnutí zruší „Nepoužívat“: čeština se zase vybírá podle hry. */
    internal fun zvolJenCestinu(ano: Boolean) {
        jenTabulka = ano
        if (ano && volba == VYPNUTO) { volba = AUTO; rozdelana = null }
        zmena()
    }

    /** Uložené volby. Starší verze uměly uložit obě protichůdné naráz: platí zákaz, ten je v aplikaci vidět zaškrtnutý. */
    internal fun obnovVolby(ulozena: String, jen: Boolean) { zvolCestinu(ulozena); zvolJenCestinu(jen) }
    /** Vlastní názvy češtin (soubor → název). */
    @Volatile private var jmena: Map<String, String> = emptyMap()
    /** Naposledy poznaná hra: po (znovu)načtení tabulek se podle ní vybere znovu. */
    @Volatile private var posledniHra: String? = null

    /** Jedna nahraná čeština, pro seznam v aplikaci. [pouzita] = právě se z ní překládá. */
    class Info(val soubor: String, val jmeno: String, val vet: Int, val pouzita: Boolean)

    private fun pamet(c: Context) = c.getSharedPreferences("tabulky", Context.MODE_PRIVATE)
    private fun slozka(c: Context) = c.getExternalFilesDir("tabulky") ?: File(c.filesDir, "tabulky")

    /** Načte uložený výběr a názvy. Volat při startu, před [nacti]. */
    fun nactiVolby(c: Context) {
        val p = pamet(c)
        obnovVolby(p.getString("volba", AUTO) ?: AUTO, p.getBoolean("jenTabulka", false))
        jmena = p.all.filter { it.key.startsWith("jmeno.") && it.value is String }.map { it.key.removePrefix("jmeno.") to it.value as String }.toMap()
    }

    private fun ulozVolby(c: Context) { pamet(c).edit().putString("volba", volba).putBoolean("jenTabulka", jenTabulka).apply() }

    fun nastavVolbu(c: Context, v: String) { zvolCestinu(v); ulozVolby(c) }

    fun nastavJenTabulku(c: Context, ano: Boolean) { zvolJenCestinu(ano); ulozVolby(c) }

    fun prejmenuj(c: Context, soubor: String, jmeno: String) {
        val j = jmeno.trim().take(40)
        jmena = if (j.isEmpty()) jmena - soubor else jmena + (soubor to j)
        pamet(c).edit().apply { if (j.isEmpty()) remove("jmeno.$soubor") else putString("jmeno.$soubor", j) }.apply()
        // nový název může hře konečně odpovídat
        posledniHra?.let { aktivni = shoda(it).ifEmpty { null } }
        zmena()
    }

    /** Smaže češtinu z zařízení. Když byla vybraná ručně, výběr se vrátí na „podle hry“. */
    fun smaz(c: Context, soubor: String, hotovo: () -> Unit = {}) {
        runCatching { File(slozka(c), soubor).delete() }
        prejmenuj(c, soubor, "")
        if (volba == soubor) nastavVolbu(c, AUTO)
        znovuNacti(slozka(c), hotovo = hotovo)
    }

    /** Název češtiny: vlastní, jinak z hlavičky souboru, jinak název souboru. */
    fun jmeno(soubor: String): String = jmena[soubor]?.takeIf { it.isNotBlank() } ?: indexy.firstOrNull { it.soubor == soubor }?.hra ?: soubor

    fun seznam(): List<Info> {
        val ted = when (volba) { AUTO -> aktivni.orEmpty(); VYPNUTO -> emptyList(); else -> indexy.filter { it.soubor == volba } }
        return indexy.map { Info(it.soubor, jmeno(it.soubor), it.presne.size, it in ted) }
    }

    /** Už je nahráno [NEJVYS] češtin a tahle by byla další (ne náhrada stejnojmenné). */
    fun plno(slozka: File?, soubor: String): Boolean {
        val je = slozka?.listFiles { f -> f.name.endsWith(".tsv") || f.name.endsWith(".tsv.gz") }?.map { it.name }.orEmpty()
        return je.size >= NEJVYS && soubor !in je
    }

    /** Věta pro kartu „Hraje se“: ze které češtiny se překládá. Null = z žádné. */
    fun popis(hra: String): String? {
        val zbytek = if (jenTabulka) "Co v ní chybí, se nepřekládá." else "Co v ní chybí, přeloží Google."
        return when {
            volba == VYPNUTO -> null
            volba != AUTO && indexy.any { it.soubor == volba } -> "Čeština „${jmeno(volba)}“ (vybraná ručně) – AI se nepoužívá. $zbytek"
            else -> shoda(hra).firstOrNull()?.let { "Čeština „${jmeno(it.soubor)}“ – AI se nepoužívá, šetří kredit. $zbytek" }
                ?: if (jenTabulka) "K téhle hře nemám češtinu a máš zapnuté „Jen čeština hry“, takže se nic nepřekládá online. Vypneš to v Úpravy → Čeština her." else null
        }
    }

    /** Češtiny, které patří ke hře s tímhle názvem (podle hlavičky souboru, aliasů i vlastního názvu). */
    private fun shoda(nazev: String): List<Index> {
        val n = norm(nazev)
        if (n.length < 3) return emptyList()
        return indexy.filter { ix ->
            (listOf(ix.hra) + ix.aliasy + listOfNotNull(jmena[ix.soubor])).map { norm(it) }.any { a -> a.length >= 3 && (n.contains(a) || a.contains(n)) }
        }
    }


    /** [Fuki] Zahodit načtené a načíst znovu (po nahrání nové tabulky z telefonu). */
    fun znovuNacti(slozka: File?, zapis: (String) -> Unit = {}, hotovo: () -> Unit = {}) {
        if (nacitaSe) return
        indexy.clear(); aktivni = null; pocet = 0; nacteno = false; rozdelana = null
        zmena(vzdy = true)
        nacti(slozka, zapis, hotovo)
    }

    /** Načte všechny tabulky ze složky (na pozadí, jen jednou). */
    fun nacti(slozka: File?, zapis: (String) -> Unit = {}, hotovo: () -> Unit = {}) {
        if (slozka == null || nacteno || nacitaSe) return
        nacitaSe = true
        Thread({
            try {
                runCatching { slozka.mkdirs() }
                val soubory = slozka.listFiles { f -> f.name.endsWith(".tsv") || f.name.endsWith(".tsv.gz") }
                    ?.sortedBy { it.name }.orEmpty()
                val zacatek = System.currentTimeMillis()
                for (f in soubory) runCatching { nactiSoubor(f) }
                    .onFailure { zapis("[tabulka ${f.name}: chyba ${it.message}]") }
                if (soubory.isNotEmpty())
                    zapis("[tabulky: " + indexy.joinToString { "${it.soubor} (${it.hra}, ${it.presne.size} vět)" } +
                        " – za ${System.currentTimeMillis() - zacatek} ms]")
                nacteno = true
                // [Fuki] hra se mohla poznat dřív, než se tabulky načetly (nebo se načítaly znovu)
                posledniHra?.let { aktivni = shoda(it).ifEmpty { null } }
            } finally {
                nacitaSe = false
                zmena(vzdy = true)
                runCatching { hotovo() }
            }
        }, "tabulka").apply { priority = Thread.MIN_PRIORITY }.start()
    }

    fun nactiSoubor(f: File) {
        val ix = Index(f.name)
        val vstup = if (f.name.endsWith(".gz")) GZIPInputStream(f.inputStream().buffered()) else f.inputStream()
        vstup.bufferedReader(Charsets.UTF_8).useLines { radky ->
            for (r in radky) {
                if (r.startsWith("#")) {
                    val h = r.drop(1).trim()
                    when {
                        h.startsWith("hra:", true) -> ix.hra = h.substringAfter(':').trim()
                        h.startsWith("alias:", true) -> h.substringAfter(':').split(',').map { it.trim() }
                            .filter { it.isNotEmpty() }.forEach { ix.aliasy += it }
                    }
                    continue
                }
                val i = r.indexOf('\t')
                if (i <= 0 || i == r.length - 1) continue
                val en = norm(r.substring(0, i))
                if (en.length < 2) continue
                // titulky jsou krátké – dlouhé texty (deník, knihy) mají vlastní index, ať hledání titulků nezdržují
                if (en.length > MAX_VETA) {
                    if (en.length <= MAX_STRANKA && en !in ix.dlouhe) { ix.dlouhe[en] = r.substring(i + 1).trim(); ix.dlouheTrojice.pridej(en) }
                    continue
                }
                if (ix.presne.containsKey(en)) continue // první výskyt vyhrává
                ix.presne[en] = r.substring(i + 1).trim()
                if (en.length >= MIN_PRO_PODOBNE) {
                    ix.podleZacatku.getOrPut(en.substring(0, KUS)) { ArrayList(2) } += en
                    ix.podleKonce.getOrPut(en.substring(en.length - KUS)) { ArrayList(2) } += en
                }
                else if (en.length >= MIN_PRO_KRATKE) {
                    ix.kratkeZacatek.getOrPut(en.substring(0, KUS_KRATKY)) { ArrayList(2) } += en
                    ix.kratkeKonec.getOrPut(en.substring(en.length - KUS_KRATKY)) { ArrayList(2) } += en
                }
                if (en.length >= MIN_PRO_KRATKE) ix.trojice.pridej(en)
            }
        }
        indexy += ix
        pocet = indexy.sumOf { it.presne.size }
    }

    /**
     * AI poznala hru → používat jen tabulku té hry. Vrátí název vybrané tabulky,
     * nebo null (pro tuhle hru tabulka není → tabulky se nepoužijí vůbec).
     */
    fun nastavHru(nazev: String): String? {
        // Jiná hra: rozdělaná věta patřila té minulé. Opakované hlášení stejné hry ani první rozpoznání ji neruší.
        val jina = posledniHra.let { it != null && norm(it) != norm(nazev) }
        if (jina) rozdelana = null
        posledniHra = nazev
        // i bez nahraných češtin: překlady nabídek z minulé hry už neplatí
        if (indexy.isEmpty()) { if (jina) zmena(vzdy = true); return null }
        val nalezene = shoda(nazev)
        // [Fuki] žádná shoda (AI nebo Xbox pozná hru jinak, než se jmenuje tabulka) → nechat všechny tabulky
        aktivni = nalezene.ifEmpty { null }
        zmena(vzdy = jina)
        return nalezene.firstOrNull()?.soubor
    }

    /**
     * [Fuki] Překládá se z češtiny hry → AI netřeba, šetří se kredit. Platí pro ručně vybranou češtinu
     * i pro tu, kterou aplikace vybrala podle hry. S volbou „nepoužívat“ nikdy.
     */
    fun maTabulkuHry(): Boolean = when (volba) {
        VYPNUTO -> false
        AUTO -> aktivni != null
        else -> indexy.any { it.soubor == volba } || aktivni != null
    }

    /** [Fuki] Má hra s tímhle názvem nahranou tabulku? (pro kartu Hraje se v telefonu) */
    fun maTabulku(nazev: String): Boolean = shoda(nazev).isNotEmpty()

    /** [Fuki] Změna hry: zase používat všechny tabulky, dokud se nepozná nová hra. */
    fun vsechny() { aktivni = null; posledniHra = null; rozdelana = null; zmena(vzdy = true) }

    /** [Fuki] Názvy her načtených tabulek. */
    fun hry(): List<String> = indexy.map { it.hra }

    /** Překlad z tabulky: celá věta, nebo část rozdělené repliky. Jinak null. */
    fun preloz(anglicky: String): String? = najdi(anglicky) ?: najdiCast(anglicky)

    /** Najde překlad celého titulku (i s drobnou chybou čtení), nebo null. */
    fun najdi(anglicky: String): String? {
        val ixy = pouzivane()
        if (ixy.isEmpty()) return null
        val n = norm(anglicky)
        if (n.length < 2) return null
        for (ix in ixy) ix.presne[n]?.let { return it }
        if (n.length < MIN_PRO_KRATKE) return null
        // [Fuki] Čtení z obrazu 720p plete písmena často („Sounds abot Tight“ místo „Sounds about right“).
        // Dřív prošla jedna chyba na 10 znaků; věta se pak nenašla a Google přeložil zkomoleninu.
        // Teď: jedna chyba na 10 znaků platí jako dřív. Víc chyb (až jedna na 6 znaků), a u krátkých vět
        // jakákoli chyba, projde jen tehdy, když je nález jednoznačný – druhá nejbližší věta s jiným
        // překladem je aspoň o dvě chyby dál.
        val kratka = n.length < MIN_PRO_PODOBNE
        val jisto = if (kratka) 0 else maxOf(1, n.length / 10)
        val povoleno = if (kratka) 1 else maxOf(1, n.length / 6)
        val kus = if (kratka) KUS_KRATKY else KUS
        var nejlepsi: String? = null
        var nejmensi = Int.MAX_VALUE
        var druhy = Int.MAX_VALUE
        for (ix in ixy) {
            val kandidati = LinkedHashSet<String>()
            (if (kratka) ix.kratkeZacatek else ix.podleZacatku)[n.substring(0, kus)]?.let { kandidati += it.take(200) }
            (if (kratka) ix.kratkeKonec else ix.podleKonce)[n.substring(n.length - kus)]?.let { kandidati += it.take(200) }
            // [Fuki] Chyba na začátku i na konci věty: ani prvních, ani posledních osm písmen nesedí přesně a věta se
            // dřív nenašla, i když jinak souhlasila. Kandidáty proto dodá i shoda trojic písmen kdekoli ve větě.
            kandidati += ix.trojice.nejblizsi(n, povoleno + 2)
            for (k in kandidati) {
                if (kotlin.math.abs(k.length - n.length) > povoleno + 2) continue
                val v = vzdalenost(n, k, povoleno + 2)
                val cs = ix.presne[k]
                when {
                    v < nejmensi -> { if (cs != nejlepsi) druhy = nejmensi; nejmensi = v; nejlepsi = cs }
                    cs != nejlepsi && v < druhy -> druhy = v
                }
            }
        }
        // dvě různě přeložené věty stejně daleko → nejde rozhodnout, raději nic než špatně
        if (nejmensi > povoleno || druhy == nejmensi) return null
        return if (nejmensi <= jisto || druhy - nejmensi >= 2) nejlepsi else null
    }

    /**
     * [Fuki] Odstavec knihy, dopisu nebo menu pro přeloženou stránku: jako [najdi], navíc i dlouhé záznamy. Stav rozdělené
     * repliky ([najdiCast]) nemění, běžící titulky tedy neovlivní.
     */
    fun najdiNaStrance(anglicky: String): String? {
        val n = norm(anglicky)
        if (n.length < MAX_VETA * 0.8f) return najdi(anglicky)
        if (n.length > MAX_STRANKA) return null
        val ixy = pouzivane()
        // přesná shoda má vždycky přednost před podobnou, ať leží v kterémkoli indexu
        for (ix in ixy) (ix.presne[n] ?: ix.dlouhe[n])?.let { return it }
        val povoleno = n.length / 8
        var nejlepsi: String? = null; var nejmensi = Int.MAX_VALUE; var druhy = Int.MAX_VALUE
        // kolem hranice může chyba čtení přehodit text na druhou stranu → kandidáti se porovnávají z obou indexů naráz
        for (ix in ixy) for (k in ix.trojice.nejblizsi(n, povoleno).take(8) + ix.dlouheTrojice.nejblizsi(n, povoleno).take(8)) {
            val v = vzdalenost(n, k, povoleno); val cs = ix.presne[k] ?: ix.dlouhe[k]
            when {
                v < nejmensi -> { if (cs != nejlepsi) druhy = nejmensi; nejmensi = v; nejlepsi = cs }
                cs != nejlepsi && v < druhy -> druhy = v
            }
        }
        // dva různě přeložené záznamy skoro stejně blízko → raději nic
        return if (nejmensi <= povoleno && (druhy > povoleno || druhy - nejmensi >= maxOf(2, n.length / 50))) nejlepsi else null
    }

    private val JMENO = VyberTitulku.JMENO_CELE

    /** Přesný nález bez hledání s chybou: písmena a číslice sedí úplně. */
    private fun presne(replika: String): String? {
        val n = norm(JMENO.find(replika)?.groupValues?.get(1) ?: replika)
        return if (n.length < 2) null else pouzivane().firstNotNullOfOrNull { it.presne[n] }
    }

    /**
     * [Fuki] Věta, která přesně sedí s češtinou vybrané hry a končí jako věta. Ta je titulek, ať je jakkoli krátká
     * („No!“) nebo vypadá jako úkol mise („Get down.“). Bez koncového znaménka ne: v lokalizaci jsou i nabídky a tlačítka.
     */
    fun znamaVeta(text: String): Boolean = text.trimEnd().trimEnd('"', '\'', '”', '’').lastOrNull() in KONCE_VETY &&
        maTabulkuHry() && presne(text) != null

    /**
     * [Fuki] Je [nove] jiná věta než [stare], i když se liší jen písmenem („Thanks, mate.“ → „Thanks, Kate.“)?
     * Ano, jen když nová přesně sedí s češtinou hry a stará se překládá jinak. Zkomolené čtení téže věty tím neprojde.
     */
    fun jinaVeta(stare: String, nove: String): Boolean {
        if (!maTabulkuHry()) return false
        val a = stare.lines(); val b = nove.lines()
        return a.size == b.size && b.indices.any { i ->
            val novy = presne(b[i]) ?: return@any false
            val stary = najdi(JMENO.find(a[i])?.groupValues?.get(1) ?: a[i])
            stary != null && stary != novy
        }
    }
    private val KONCE_VETY = setOf('.', '!', '?', '…')

    /** [Fuki] Které z replik na obrazovce (bez jména mluvčího) v češtině hry jsou. Mluví-li dva naráz, nemusí to být obě. */
    fun nalezene(repliky: List<String>): List<Int> = repliky.indices.filter { i ->
        preloz(JMENO.find(repliky[i])?.groupValues?.get(1) ?: repliky[i]) != null
    }

    /**
     * Hra dlouhou repliku ukáže po kouscích („THEIA has mapped the scenario in great detail,“ →
     * „allowing us to recreate“ → „or reconfigure the mission parameters as we see fit.“).
     * Když je přečtený text začátkem nebo koncem jedné věty z tabulky, vrátí tu část českého překladu,
     * která mu odpovídá. Další kousky téže věty pak najde i uprostřed. [Fuki] Dřív se dělilo jen mezi celými
     * větami, takže jedna dlouhá věta po kouscích šla celá do Googlu.
     * Když by to mohlo být víc různých vět, vrátí null (raději nic než špatně).
     */
    fun najdiCast(anglicky: String): String? {
        val ixy = pouzivane()
        if (ixy.isEmpty()) return null
        val n = norm(anglicky)
        // 1) pokračování věty, ze které už kousek byl (jen z češtiny, která se pořád používá: po změně hry už ne)
        rozdelana?.takeIf { it.ix in ixy && System.currentTimeMillis() - it.kdy < ROZDELANA_MS }?.let { r -> vRozdelane(n, r)?.let { return it } }
        if (n.length < MIN_PRO_CAST) return null
        // 2) začátek nebo konec jedné věty z tabulky
        val povoleno = maxOf(1, n.length / 12)
        val nalezene = HashSet<String>()
        var veta: Rozdelana? = null
        for (ix in ixy) {
            ix.podleZacatku[n.substring(0, KUS)]?.let { seznam ->
                for (k in seznam.take(400)) {
                    if (k.length < n.length + KUS) continue
                    if (vzdalenost(n, k.substring(0, n.length), povoleno) <= povoleno)
                        ix.presne[k]?.let { cs -> cast(cs, 0.0, n.length.toDouble() / k.length)?.let { nalezene += it; veta = Rozdelana(ix, k, cs, 0) } }
                }
            }
            ix.podleKonce[n.substring(n.length - KUS)]?.let { seznam ->
                for (k in seznam.take(400)) {
                    if (k.length < n.length + KUS) continue
                    if (vzdalenost(n, k.substring(k.length - n.length), povoleno) <= povoleno)
                        ix.presne[k]?.let { cs -> cast(cs, 1.0 - n.length.toDouble() / k.length, 1.0)?.let { nalezene += it; veta = Rozdelana(ix, k, cs, 0) } }
                }
            }
            if (nalezene.size > 1) return null
        }
        val nalez = nalezene.singleOrNull() ?: return null
        veta?.let { rozdelana = Rozdelana(it.ix, it.en, it.cs, System.currentTimeMillis()) }
        return nalez
    }

    /** Kousek kdekoli uvnitř věty, ze které hra před chvílí ukázala jiný kousek. */
    private fun vRozdelane(n: String, r: Rozdelana): String? {
        if (n.length < MIN_KOUSEK || n.length > r.en.length - 3) return null
        val povoleno = maxOf(1, n.length / 8)
        var kde = -1
        var nejmensi = povoleno + 1
        for (s in 0..r.en.length - n.length) {
            val v = vzdalenost(n, r.en.substring(s, s + n.length), povoleno)
            if (v < nejmensi) { nejmensi = v; kde = s }
        }
        if (kde < 0) return null
        val cs = cast(r.cs, kde.toDouble() / r.en.length, (kde + n.length).toDouble() / r.en.length) ?: return null
        rozdelana = Rozdelana(r.ix, r.en, r.cs, System.currentTimeMillis())
        return cs
    }

    /**
     * [Fuki] Část českého překladu, která odpovídá úseku anglické věty ([od] a [doKam] jsou díly 0 až 1).
     * Řeže se nejraději za koncem věty, pak za čárkou, jinak mezi slovy co nejblíž. Stejný díl dá vždy stejný řez,
     * takže kousky jdoucí po sobě na sebe navazují a dohromady dají celý překlad.
     */
    internal fun cast(cs: String, od: Double, doKam: Double): String? {
        val t = cs.trim()
        fun rez(x: Double): Int {
            if (x <= 0.04) return 0
            if (x >= 0.96) return t.length
            var nej = -1
            var cena = Double.MAX_VALUE
            for (i in 1 until t.length) {
                if (t[i] != ' ') continue
                val sleva = when (t[i - 1]) { '.', '!', '?', '…' -> 0.18; ',', ';', ':', '–', '—' -> 0.10; else -> 0.0 }
                val c = kotlin.math.abs(i.toDouble() / t.length - x) - sleva
                if (c < cena) { cena = c; nej = i }
            }
            return if (nej >= 0) nej else if (x < 0.5) 0 else t.length
        }
        val a = rez(od)
        val b = rez(doKam)
        return if (b <= a) null else t.substring(a, b).trim().takeIf { it.isNotEmpty() }
    }

    /**
     * Jména a názvy z repliky, které má tabulka přeložené (pro AI: „Mrs. Grimshaw → paní Grimshawová“).
     * Bere 1–3 slova za sebou s velkým počátečním písmenem.
     */
    fun nazvy(text: String, max: Int = 6): List<Pair<String, String>> {
        val ixy = pouzivane()
        if (ixy.isEmpty()) return emptyList()
        val slova = text.split(Regex("[^\\p{L}\\p{N}.'-]+")).map { it.trim('.', '\'', '-') }.filter { it.isNotEmpty() }
        val vysledek = LinkedHashMap<String, String>()
        for (i in slova.indices) {
            for (delka in 3 downTo 1) {
                if (i + delka > slova.size) continue
                val kus = slova.subList(i, i + delka)
                if (kus.any { !it[0].isUpperCase() }) continue
                val fraze = kus.joinToString(" ")
                val n = norm(fraze)
                if (n.length < 4 || fraze in vysledek) continue
                val cs = ixy.firstNotNullOfOrNull { it.presne[n] } ?: continue
                if (norm(cs) == n || cs.length > 60) continue
                vysledek[fraze] = cs
                break
            }
            if (vysledek.size >= max) break
        }
        return vysledek.toList()
    }

    /** Levenshteinova vzdálenost s horní mezí (nad mez vrátí mez + 1). */
    private fun vzdalenost(a: String, b: String, mez: Int): Int {
        var pred = IntArray(b.length + 1) { it }
        var ted = IntArray(b.length + 1)
        for (i in 1..a.length) {
            ted[0] = i
            var minRadek = ted[0]
            for (j in 1..b.length) {
                val cena = if (a[i - 1] == b[j - 1]) 0 else 1
                ted[j] = minOf(pred[j] + 1, ted[j - 1] + 1, pred[j - 1] + cena)
                if (ted[j] < minRadek) minRadek = ted[j]
            }
            if (minRadek > mez) return mez + 1
            val x = pred; pred = ted; ted = x
        }
        return pred[b.length]
    }
}

/**
 * [Fuki] Věty podle trojic písmen: překlep zničí nejvýš tři trojice, ostatní pořád ukazují na správnou větu, ať je
 * chyba kdekoli. Čísla vět jsou v prostých polích (jedna trojice = jedno pole), ať index i desítek tisíc vět zabere
 * v telefonu jen pár MB. Písmena mimo a–z a číslice se do trojic nepočítají, angličtina je nepotřebuje.
 */
internal class Trojice {
    private val vety = ArrayList<String>()
    private val seznamy = arrayOfNulls<IntArray>(ZNAKU * ZNAKU * ZNAKU)
    private val pocty = IntArray(ZNAKU * ZNAKU * ZNAKU)

    fun pridej(veta: String) {
        val cislo = vety.size
        vety += veta
        for (t in trojice(veta)) {
            val n = pocty[t]
            var p = seznamy[t] ?: IntArray(4).also { seznamy[t] = it }
            if (n == p.size) { p = p.copyOf(n + n / 2 + 1); seznamy[t] = p }
            p[n] = cislo
            pocty[t] = n + 1
        }
    }

    /** Nejvýš [NEJVYS] vět, které mají s [hledana] nejvíc společných trojic a délkou se liší nejvýš o [oKolik]. */
    fun nejblizsi(hledana: String, oKolik: Int): List<String> {
        val hledane = trojice(hledana)
        if (hledane.isEmpty() || vety.isEmpty()) return emptyList()
        val shod = ShortArray(vety.size)
        for (t in hledane) { val p = seznamy[t] ?: continue; for (i in 0 until pocty[t]) shod[p[i]]++ }
        // Přihrádky podle počtu shod: seřadí se bez porovnávání desítek tisíc vět mezi sebou.
        val prihradky = arrayOfNulls<ArrayList<String>>(hledane.size + 1)
        for (i in shod.indices) {
            val s = shod[i].toInt()
            if (s == 0 || kotlin.math.abs(vety[i].length - hledana.length) > oKolik) continue
            (prihradky[s] ?: ArrayList<String>().also { prihradky[s] = it }).let { if (it.size < NEJVYS) it += vety[i] }
        }
        val ven = ArrayList<String>(NEJVYS)
        for (s in hledane.size downTo 1) for (v in prihradky[s] ?: continue) { ven += v; if (ven.size == NEJVYS) return ven }
        return ven
    }

    private fun trojice(t: String): IntArray {
        val ven = IntArray(maxOf(0, t.length - 2))
        var n = 0
        for (i in 0 until t.length - 2) {
            val a = znak(t[i]); val b = znak(t[i + 1]); val c = znak(t[i + 2])
            if (a >= 0 && b >= 0 && c >= 0) ven[n++] = (a * ZNAKU + b) * ZNAKU + c
        }
        return ven.copyOf(n).distinct().toIntArray()
    }

    private fun znak(z: Char): Int = when (z) { in 'a'..'z' -> z - 'a'; in '0'..'9' -> 26 + (z - '0'); else -> -1 }

    private companion object { const val ZNAKU = 36; const val NEJVYS = 60 }
}
