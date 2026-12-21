package cz.titulky.tv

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

    /** [Fuki] Věta, ze které hra právě ukazuje kousky: další kousek se hledá nejdřív v ní. */
    private class Rozdelana(val en: String, val cs: String, val kdy: Long)
    @Volatile private var rozdelana: Rozdelana? = null
    private const val ROZDELANA_MS = 20_000L
    /** Kousek uvnitř rozdělané věty smí být kratší než samostatně hledaný začátek nebo konec. */
    private const val MIN_KOUSEK = 8

    fun norm(t: String): String {
        val sb = StringBuilder(t.length)
        for (c in t) if (c.isLetterOrDigit()) sb.append(c.lowercaseChar())
        return sb.toString()
    }

    private fun pouzivane(): List<Index> = aktivni ?: indexy

    /** [Fuki] Zahodit načtené a načíst znovu (po nahrání nové tabulky z telefonu). */
    fun znovuNacti(slozka: File?, zapis: (String) -> Unit = {}, hotovo: () -> Unit = {}) {
        if (nacitaSe) return
        indexy.clear(); aktivni = null; pocet = 0; nacteno = false; rozdelana = null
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
            } finally {
                nacitaSe = false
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
                // titulky jsou krátké – dlouhé texty (deník, popisy) by jen zabíraly paměť
                if (en.length < 2 || en.length > 300) continue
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
        if (indexy.isEmpty()) return null
        val n = norm(nazev)
        val shoda = indexy.filter { ix ->
            (listOf(ix.hra) + ix.aliasy).map { norm(it) }.any { a -> a.length >= 3 && (n.contains(a) || a.contains(n)) }
        }
        // [Fuki] žádná shoda (AI nebo Xbox pozná hru jinak, než se jmenuje tabulka) → nechat všechny tabulky
        aktivni = shoda.ifEmpty { null }
        return shoda.firstOrNull()?.soubor
    }

    /** [Fuki] Pro hranou hru je nahraná tabulka (komunitní čeština) → AI netřeba, šetří se kredit. */
    fun maTabulkuHry(): Boolean = aktivni != null

    /** [Fuki] Má hra s tímhle názvem nahranou tabulku? (pro kartu Hraje se v telefonu) */
    fun maTabulku(nazev: String): Boolean {
        val n = norm(nazev)
        return indexy.any { ix -> (listOf(ix.hra) + ix.aliasy).map { norm(it) }.any { a -> a.length >= 3 && (n.contains(a) || a.contains(n)) } }
    }

    /** [Fuki] Změna hry: zase používat všechny tabulky, dokud se nepozná nová hra. */
    fun vsechny() { aktivni = null }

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
        // 1) pokračování věty, ze které už kousek byl
        rozdelana?.takeIf { System.currentTimeMillis() - it.kdy < ROZDELANA_MS }?.let { r -> vRozdelane(n, r)?.let { return it } }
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
                        ix.presne[k]?.let { cs -> cast(cs, 0.0, n.length.toDouble() / k.length)?.let { nalezene += it; veta = Rozdelana(k, cs, 0) } }
                }
            }
            ix.podleKonce[n.substring(n.length - KUS)]?.let { seznam ->
                for (k in seznam.take(400)) {
                    if (k.length < n.length + KUS) continue
                    if (vzdalenost(n, k.substring(k.length - n.length), povoleno) <= povoleno)
                        ix.presne[k]?.let { cs -> cast(cs, 1.0 - n.length.toDouble() / k.length, 1.0)?.let { nalezene += it; veta = Rozdelana(k, cs, 0) } }
                }
            }
            if (nalezene.size > 1) return null
        }
        val nalez = nalezene.singleOrNull() ?: return null
        veta?.let { rozdelana = Rozdelana(it.en, it.cs, System.currentTimeMillis()) }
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
        rozdelana = Rozdelana(r.en, r.cs, System.currentTimeMillis())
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
