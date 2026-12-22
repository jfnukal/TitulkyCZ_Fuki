package cz.titulky.tv

/**
 * [Fuki] Co AI ví o právě hrané hře: název, profil (postavy, pojmy), poslední repliky a repliky sbírané na její poznání.
 * Všechno patří jedné hře. Změna hry to zahodí naráz a zvýší [generace]; co začalo za předchozí hry (dotaz na profil,
 * překlad repliky), se podle ní pozná a po návratu už nic nezmění. Platí to i při vypnuté AI, jinak by po jejím zapnutí
 * dostala slovník z jiné hry.
 */
internal class KontextHry {
    class Dotaz internal constructor(val hra: String, val repliky: List<String>, internal val generace: Int)
    class Snimek(val generace: Int, val profil: String, val radky: List<Pair<String, String>>)
    private class Radek(val cislo: Long, val en: String, var cs: String)

    @get:Synchronized var generace = 0
        private set
    @get:Synchronized var hra = ""
        private set
    @get:Synchronized var profil = ""
        private set
    private val historie = ArrayDeque<Radek>()
    private val nasbirane = ArrayList<String>()
    private var pokusu = 0
    private var bezi: Dotaz? = null

    /** Hru ohlásil Xbox. Vrací true, když je jiná než dosud. */
    @Synchronized fun novaHra(nazev: String): Boolean {
        if (nazev.isBlank() || nazev.trim().equals(hra, ignoreCase = true)) return false
        zapomen(); hra = nazev.trim()
        return true
    }

    @Synchronized fun zapomen() {
        generace++; hra = ""; profil = ""; pokusu = 0; bezi = null
        historie.clear(); nasbirane.clear()
    }

    @Synchronized fun snimek() = Snimek(generace, profil, historie.map { it.en to it.cs })

    /** Co se nakonec ukázalo, jako souvislost pro další repliky. Stejné číslo = oprava. [proGeneraci]: hra, za které se překládalo. */
    @Synchronized fun zapamatuj(proGeneraci: Int, cislo: Long, en: String, cs: String) {
        if (proGeneraci != generace) return
        val p = historie.lastOrNull()
        if (p != null && (p.cislo == cislo || p.en == en)) { p.cs = cs; return }
        historie.addLast(Radek(cislo, en, cs))
        while (historie.size > 6) historie.removeFirst()
    }

    @Synchronized fun nasbirej(proGeneraci: Int, repliky: List<String>) {
        if (proGeneraci == generace) repliky.forEach { if (nasbirane.size < 60) nasbirane += it }
    }

    /** Smí se teď ptát na profil hry, kterou ohlásil Xbox? Null = už ho máme, dotaz běží, nebo se třikrát nepovedl. */
    @Synchronized fun zacniPodleNazvu(): Dotaz? = if (hra.isEmpty()) null else zacni()

    /** Hru nikdo nehlásí: po 8 replikách ji zkusit poznat z nich, po neúspěchu vždy až po dalších 15. */
    @Synchronized fun zacniPodleReplik(): Dotaz? = if (hra.isNotEmpty() || nasbirane.size < 8 + pokusu * 15) null else zacni()

    private fun zacni(): Dotaz? {
        if (profil.isNotEmpty() || bezi != null || pokusu >= 3) return null
        pokusu++
        return Dotaz(hra, nasbirane.takeLast(40), generace).also { bezi = it }
    }

    /** Hra se od začátku dotazu nezměnila, má smysl ho posílat. */
    @Synchronized fun plati(d: Dotaz) = d.generace == generace

    /**
     * Konec dotazu, i nepovedeného ([novyProfil] prázdný). Vrací true, jen když se odpověď použila: patří ke hře, která se
     * pořád hraje, a neplatí [zakaz]. Dotaz zastavený zákazem se nepočítá jako pokus.
     */
    @Synchronized fun dokonci(d: Dotaz, nazev: String, novyProfil: String, zakaz: Boolean): Boolean {
        if (d.generace != generace || bezi !== d) return false
        bezi = null
        if (zakaz) { pokusu--; return false }
        if (nazev.isBlank() || novyProfil.isBlank()) return false
        hra = nazev.trim(); profil = novyProfil
        return true
    }
}
