package cz.titulky.tv

/** [Fuki] Karta „Hraje se“ zjišťuje, jestli má hra češtinu: pro každou hru jeden dotaz naráz, po neúspěchu znovu až za [odstupMs]. */
internal class DotazNaCestinu(private val odstupMs: Long = 5 * 60_000L) {
    private val bezi = HashSet<String>()
    private val dalsi = HashMap<String, Long>()

    /** True = teď se zeptat (a pak zavolat [hotovo]). */
    fun zacni(hra: String, ted: Long): Boolean = ted >= (dalsi[hra] ?: 0L) && bezi.add(hra)
    fun hotovo(hra: String, ted: Long, povedloSe: Boolean) {
        bezi -= hra
        if (povedloSe) dalsi -= hra else dalsi[hra] = ted + odstupMs
    }
    fun bezi(hra: String) = hra in bezi
    /** Klepnutí na „Zjistit znovu“, nebo se vypnul zákaz: na odstup nečekat. */
    fun hned(hra: String) { dalsi -= hra }
}
