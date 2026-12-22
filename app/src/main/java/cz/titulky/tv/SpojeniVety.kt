package cz.titulky.tv

/**
 * [Fuki] Hra (např. RDR2) dělí dlouhou větu na dva titulky: „we need to“ → „get that fire lit quick.“ Druhý kousek začíná
 * malým písmenem → přeloží se dohromady s předchozím. Pamatuje si jen titulky jedné hry, viz [zapomen].
 */
internal class SpojeniVety {
    private var predchozi: String? = null
    private var predchoziKdy = 0L
    /** Kdy byl předchozí titulek naposledy vidět na obrazovce (pokračování věty přichází hned po něm). */
    @Volatile private var videnKdy = 0L
    /** Titulek před tím posledním (pro opravu dočteného titulku) a jestli se poslední spojoval. */
    private var predPred: String? = null
    private var spojeno = false

    /** Předchozí titulek pořád visí na obrazovce. */
    fun videno(ted: Long) { videnKdy = ted }
    /** Mezi dvěma titulky bylo něco jiného → další už není pokračování. */
    fun preruseno() { predchozi = null }
    fun muzePokracovat(ted: Long) = predchozi != null && ted - videnKdy < 2500
    /** Poslední titulek se přečte znovu od začátku: byl-li spojený s předchozím, ať se spojí zase, a nikdy ne sám se sebou. */
    fun znovu() { predchozi = if (spojeno) predPred else null }
    /** Jiná hra: její první replika nenavazuje na poslední z té předchozí, ani při opravě čtení. */
    fun zapomen() { predchozi = null; predPred = null; spojeno = false; predchoziKdy = 0L; videnKdy = 0L }

    /**
     * Vrátí repliky k přeložení: spojené s předchozím titulkem, nebo přímo [puvodni], když se nespojuje.
     * [oprava] = stejný titulek dočtený celý („…they get her“ → „…they get here...“) – spojit stejně jako napoprvé.
     */
    fun spoj(puvodni: List<String>, ted: Long, oprava: Boolean): List<String> {
        if (!oprava) predPred = predchozi
        val casOk = if (oprava) spojeno else ted - predchoziKdy < 15000 && ted - videnKdy < 2500
        // jen když pokračování přišlo hned (do 2,5 s od zmizení předchozího titulku) a nic jiného mezi
        // tím nebylo – jinak by se spojilo s něčím, co k tomu nepatří ("I loved Davey…" + "they may be okay")
        val spolu = if (casOk) spojene(predPred, puvodni.singleOrNull()) else null
        spojeno = spolu != null
        predchozi = puvodni.lastOrNull(); predchoziKdy = ted; videnKdy = ted
        return if (spolu != null) listOf(spolu) else puvodni
    }

    private fun spojene(pred: String?, nova: String?): String? {
        if (pred == null || nova == null) return null
        val predKonec = pred.trimEnd()
        // Taky "well we're gonna be..." → "gone." (předchozí končí třemi tečkami) – i v televizi.
        // čtečka občas přečte "..." jen jako ".." ("Oh yeah.." → "and Mr. Smith, get yourself indoors.")
        val predTecky = predKonec.endsWith("..") || predKonec.endsWith("…")
        val novaZacatek = nova.trimStart()
        val pokracuje = novaZacatek.firstOrNull()?.isLowerCase() == true || novaZacatek.startsWith("...") || novaZacatek.startsWith("…")
        if (!pokracuje || !predTecky && predKonec.lastOrNull() in listOf('.', '!', '?', '"', '…')) return null
        val zacatek = predKonec.trimEnd('.', '…', ' ')
        val konec = novaZacatek.trimStart('.', '…', ' ')
        // "Now all of you..." → "all of you..." je jen opakování, ne pokračování → nespojovat
        val opakovani = zacatek.lowercase().endsWith(konec.trimEnd('.', '…', ' ').lowercase()) || StabilitaTextu.opakovaneCteni(zacatek, konec)
        if (zacatek.isEmpty() || konec.isEmpty() || opakovani) return null
        // tři tečky nechat – Google pak ví, že jde o pauzu v řeči ("we've had... well, a bad couple of days")
        return if (predTecky) "$zacatek... $konec" else "$zacatek $konec"
    }
}
