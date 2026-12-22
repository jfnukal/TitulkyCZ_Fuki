package cz.titulky.tv

import kotlin.math.abs

/**
 * [Fuki] Přeložená stránka na vyžádání: kniha, deník, dopis, nápověda nebo menu přečtené z jednoho snímku hry.
 * Tady je jen rozložení textu a hledání v češtině hry, bez Androidu, ať to jde zkoušet.
 */
internal object Stranka {
    /** [radky] = jednotlivé řádky odstavce tak, jak jsou ve hře. [nejiste] = některý se přečetl špatně. */
    data class Odstavec(val radky: List<String>, val nejiste: Boolean = false) {
        val text: String = TextVRamecku.spoj(radky)
    }

    /** Kus stránky k ukázání. [cesky] = null: v češtině hry není. */
    data class Dil(val puvodni: String, val cesky: String?, val nejiste: Boolean)

    /** Čtečka občas slije levou a pravou stranu knihy do jednoho řádku: podle mezer mezi slovy se zase rozdělí. */
    fun rozdelRadek(slova: List<OcrKus>): List<OcrKus> {
        if (slova.isEmpty()) return emptyList()
        val s = slova.sortedBy { it.left }
        val vyska = median(s.map { it.bottom - it.top })
        val ven = ArrayList<MutableList<OcrKus>>()
        for (k in s) {
            val p = ven.lastOrNull()
            if (p != null && k.left - p.last().right <= vyska * MEZERA_SLOV) p += k else ven += mutableListOf(k)
        }
        return ven.map(::spojKusy)
    }

    /** Přečtené řádky (s polohou) → odstavce v pořadí čtení: nadpis, levý sloupec, pravý sloupec. */
    fun odstavce(kusy: List<OcrKus>, spatne: (String) -> Boolean = { false }): List<Odstavec> {
        val ven = ArrayList<Odstavec>()
        rozdel(kusy.filter { it.text.count(Char::isLetter) >= 2 }, ven, spatne, 0)
        return ven
    }

    private fun rozdel(kusy: List<OcrKus>, ven: MutableList<Odstavec>, spatne: (String) -> Boolean, hloubka: Int) {
        if (kusy.isEmpty()) return
        val s = kusy.sortedBy { it.top }
        if (hloubka < 3) for (nahore in 0..3) for (dole in 0..2) {
            if (s.size - nahore - dole < 2 * RADKU_SLOUPCE) continue
            val stred = s.subList(nahore, s.size - dole)
            val x = mezera(stred) ?: continue
            // Nadpis nad celou stránkou (a číslo stránky pod ní) sahá přes oba sloupce, proto se nejdřív odloží. Co přes
            // mezeru nesahá, patří do svého sloupce: jinak by se odložením řádků „našly“ sloupce i v menu s hodnotami.
            if (nahore > 0 && x !in s[nahore - 1].left..s[nahore - 1].right) continue
            if (dole > 0 && x !in s[s.size - dole].left..s[s.size - dole].right) continue
            slozSloupec(s.subList(0, nahore), ven, spatne)
            rozdel(stred.filter { (it.left + it.right) / 2 < x }, ven, spatne, hloubka + 1)
            rozdel(stred.filter { (it.left + it.right) / 2 >= x }, ven, spatne, hloubka + 1)
            slozSloupec(s.subList(s.size - dole, s.size), ven, spatne)
            return
        }
        slozSloupec(s, ven, spatne)
    }

    /** Svislý pruh, přes který nesahá žádný řádek a který odděluje dva sloupce textu. Null = jeden sloupec. */
    private fun mezera(kusy: List<OcrKus>): Int? {
        val vyska = median(kusy.map { it.bottom - it.top })
        val s = kusy.sortedBy { it.left }
        var konec = s.first().right
        var nej: Int? = null; var nejSirka = 0
        for (k in s.drop(1)) {
            val sirka = k.left - konec
            if (sirka > nejSirka && sirka >= vyska * 1.2f) {
                val x = (k.left + konec) / 2
                if (jsouSloupce(kusy.filter { it.right <= x }, kusy.filter { it.left >= x }, vyska)) { nej = x; nejSirka = sirka }
            }
            konec = maxOf(konec, k.right)
        }
        return nej
    }

    private fun jsouSloupce(a: List<OcrKus>, b: List<OcrKus>, vyska: Int): Boolean {
        if (a.size < RADKU_SLOUPCE || b.size < RADKU_SLOUPCE) return false
        // vedle sebe, ne pod sebou
        val spolu = minOf(a.maxOf { it.bottom }, b.maxOf { it.bottom }) - maxOf(a.minOf { it.top }, b.minOf { it.top })
        if (spolu < vyska * 3) return false
        // „Hlasitost   Vysoká“: krátké hodnoty ve stejných řádcích patří k položkám vlevo, nejsou to sloupce
        val kratke = b.map { it.text.length }.average() < KRATKE
        return !(kratke && b.count { p -> a.any { p.stred in it.top..it.bottom } } >= b.size * 0.7f)
    }

    /** Jeden sloupec → odstavce. Seznam (menu, úkoly) nechá po položkách. */
    private fun slozSloupec(kusy: List<OcrKus>, ven: MutableList<Odstavec>, spatne: (String) -> Boolean) {
        if (kusy.isEmpty()) return
        class Radek(val kus: OcrKus, val sam: Boolean)
        val vRade = ArrayList<MutableList<OcrKus>>()
        for (k in kusy.sortedBy { it.stred }) {
            val p = vRade.lastOrNull()
            if (p != null && k.stred in p.minOf { it.top }..p.maxOf { it.bottom }) p += k else vRade += mutableListOf(k)
        }
        val radky = vRade.flatMap { r -> rozdelRadek(r).let { casti -> casti.map { Radek(it, casti.size > 1) } } }
        val vlevo = radky.minOf { it.kus.left }; val vpravo = radky.maxOf { it.kus.right }; val sirka = vpravo - vlevo
        val seznam = radky.size >= 3 && radky.count { it.kus.right - it.kus.left >= sirka * 0.7f } < radky.size / 2f
        val mezery = median(radky.zipWithNext { a, b -> maxOf(0, b.kus.top - a.kus.bottom) })

        fun pokracuje(a: Radek, b: Radek): Boolean {
            if (a.sam || b.sam) return false
            val p = a.kus; val d = b.kus
            val hp = p.bottom - p.top; val hd = d.bottom - d.top; val h = minOf(hp, hd).coerceAtLeast(1)
            if (maxOf(hp, hd) > h * 1.5f) return false // nadpis má větší písmo
            val mez = d.top - p.bottom
            if (mez > h * 2.5f || (mez > h && mez > mezery * 1.5f)) return false
            if (d.text.firstOrNull { it.isLetterOrDigit() }?.isLowerCase() == true && d.text.first().isLetter()) return true
            if (seznam || p.text.length < 20 || d.text.first() in "•–-*▪") return false
            // odsazený první řádek = nový odstavec (u textu na střed se s okrajem hýbe celý řádek, to odsazení není)
            if (d.left - p.left > h * 0.8f && abs((d.left + d.right) - (p.left + p.right)) > h * 1.6f) return false
            // první slovo dalšího řádku by se na tenhle ještě vešlo → odstavec tu skončil schválně
            val okrajL = p.left - vlevo; val okrajP = vpravo - p.right
            val volno = if (okrajL > h && abs(okrajL - okrajP) < h) okrajL + okrajP else okrajP
            val znak = (d.right - d.left).toFloat() / d.text.length.coerceAtLeast(1)
            return volno <= (d.text.substringBefore(' ').length + 1) * znak * 1.15f + h * 0.5f
        }

        var ted = ArrayList<String>()
        fun zavri() { if (ted.isNotEmpty()) ven += Odstavec(ted, ted.any(spatne)); ted = ArrayList() }
        for ((i, r) in radky.withIndex()) {
            if (i > 0 && !pokracuje(radky[i - 1], r)) zavri()
            ted += r.kus.text.trim()
        }
        zavri()
    }

    /**
     * Najde odstavce v češtině hry. Jeden záznam ve hře bývá i přes několik odstavců, proto se zkouší nejdřív celá
     * stránka, pak nejdelší souvislý kus a nakonec jednotlivé řádky (menu slité do odstavce). Čeština se nikdy nekrájí.
     */
    fun prelozZeHry(odstavce: List<Odstavec>, najdi: (String) -> String?): List<Dil> {
        fun spoj(od: Int, po: Int) = TextVRamecku.spoj(odstavce.subList(od, po + 1).flatMap { it.radky })
        fun nejiste(od: Int, po: Int) = (od..po).any { odstavce[it].nejiste }
        val ven = ArrayList<Dil>()
        var i = 0
        while (i < odstavce.size) {
            var hotovo = false
            for (po in minOf(odstavce.lastIndex, i + NEJVIC_SPOJIT) downTo i + 1) {
                if ((i..po).any { odstavce[it].text.length < DLOUHY_ODSTAVEC }) continue
                val celek = spoj(i, po)
                val cs = najdi(celek) ?: continue
                // Tentýž nález i bez posledního odstavce: ten do něj nepatří a tiše by zmizel. Najde se v kratším kusu.
                if (cs == najdi(spoj(i, po - 1)) || cs == najdi(spoj(i + 1, po))) continue
                ven += Dil(celek, cs, nejiste(i, po)); i = po + 1; hotovo = true
                break
            }
            if (hotovo) continue
            val o = odstavce[i++]
            val cs = najdi(o.text)
            val poRadcich = if (cs == null && o.radky.size > 1) o.radky.map { it to najdi(it) } else emptyList()
            if (poRadcich.isNotEmpty() && poRadcich.all { it.second != null }) poRadcich.forEach { (en, c) -> ven += Dil(en, c, o.nejiste) }
            else ven += Dil(o.text, cs, o.nejiste)
        }
        return ven
    }

    /** Dlouhý text pro online překlad po kusech, dělený za větou. */
    fun kousky(text: String, nejvic: Int = 900): List<String> {
        val ven = ArrayList<String>()
        var zbytek = text.trim()
        while (zbytek.length > nejvic) {
            val okno = zbytek.substring(0, nejvic)
            val veta = Regex("[.!?…][\"'”’]?\\s").findAll(okno).lastOrNull()?.range?.last
            val kde = veta?.takeIf { it > nejvic / 3 } ?: okno.lastIndexOf(' ').takeIf { it > 0 } ?: (nejvic - 1)
            ven += zbytek.substring(0, kde + 1).trim()
            zbytek = zbytek.substring(kde + 1).trim()
        }
        if (zbytek.isNotEmpty()) ven += zbytek
        return ven
    }

    private fun spojKusy(k: List<OcrKus>) = OcrKus(k.joinToString(" ") { it.text }, k.minOf { it.left }, k.minOf { it.top },
        k.maxOf { it.right }, k.maxOf { it.bottom }, k.first().blok)

    private fun median(c: List<Int>): Int = if (c.isEmpty()) 0 else c.sorted()[c.size / 2]

    private const val MEZERA_SLOV = 1.8f
    private const val RADKU_SLOUPCE = 3
    private const val KRATKE = 15
    private const val NEJVIC_SPOJIT = 7
    /** Spojují se jen skutečné odstavce, ne položky menu. */
    private const val DLOUHY_ODSTAVEC = 40
}
