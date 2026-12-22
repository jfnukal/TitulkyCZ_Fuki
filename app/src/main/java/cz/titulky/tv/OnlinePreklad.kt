package cz.titulky.tv

/**
 * [Fuki] Pořadí online překladačů: když první nejde, zkusí se další a nefunkční dostane chvíli pauzu.
 * Zákaz („Jen čeština hry – bez Googlu a AI“) se ověřuje těsně před každým odesláním, ne jen při zařazení do fronty:
 * text může čekat za jinými a mezi opakovanými pokusy uběhne i několik sekund.
 */
internal class OnlinePreklad(private val sluzby: List<Sluzba>, private val zakaz: () -> Boolean, private val hodiny: () -> Long = System::currentTimeMillis) {
    /** [preloz] odešle text a vrátí překlad; null, prázdno nebo výjimka = nepovedlo se. [priChybe] po vyčerpání pokusů. */
    class Sluzba(val nazev: String, val pokusu: Int, val pauzaMs: Long, val priChybe: () -> Unit = {}, val preloz: (String) -> String?) {
        @Volatile internal var pauzaDo = 0L
    }

    /** [text] = null: nikde se nepovedl. [zakazano] = zákaz platí teď, výsledek se nesmí použít ani zkoušet jinde. */
    class Vysledek(val text: String?, val odkud: String, val zakazano: Boolean)

    fun preloz(text: String): Vysledek {
        for (s in sluzby) {
            if (hodiny() < s.pauzaDo) continue
            repeat(s.pokusu) {
                if (zakaz()) return ZAKAZANO
                val v = runCatching { s.preloz(text) }.getOrNull()
                if (zakaz()) return ZAKAZANO
                if (!v.isNullOrBlank()) return Vysledek(v, s.nazev, false)
            }
            s.pauzaDo = hodiny() + s.pauzaMs
            s.priChybe()
        }
        return if (zakaz()) ZAKAZANO else Vysledek(null, "", false)
    }

    private companion object { val ZAKAZANO = Vysledek(null, "", true) }
}
