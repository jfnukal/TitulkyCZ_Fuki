package cz.titulky.tv

/**
 * [Fuki] Co se na přeložené stránce opravdu povedlo: počítá odstavce podle toho, kdo je přeložil, a skládá z toho větu
 * nahoře. Dokud se překládá, neříká, že je přeloženo. [zeHry] a [chybi] = kolik odstavců v češtině hry je a není.
 */
internal class VysledekStranky(private val zeHry: Int, private val chybi: Int, private val maCestinu: Boolean) {
    enum class Odkud(val stitek: String) {
        ONLINE("Přeloženo online"), TELEFON("Přeložil telefon, bez internetu"), OBOJI("Zčásti přeloženo online, zčásti telefonem bez internetu")
    }
    private val pocty = HashMap<Odkud, Int>()
    private var nejde = 0

    /** Jeden odstavec je hotový. Null = nepovedl se. */
    fun pridej(odkud: Odkud?) { if (odkud == null) nejde++ else pocty[odkud] = (pocty[odkud] ?: 0) + 1 }

    val hotovo get() = pocty.values.sum() + nejde >= chybi

    fun stav(): String {
        if (chybi == 0) return "Všechno je z češtiny hry. $ORIGINAL"
        if (!hotovo) return if (zeHry > 0) "Z češtiny hry: $zeHry. Zbytek překládám…" else "Překládám…"
        if (!maCestinu && pocty[Odkud.ONLINE] == chybi) return "Přeloženo online, češtinu téhle hry nemám. $ORIGINAL"
        val casti = listOf("Z češtiny hry" to zeHry, "Přeloženo online" to (pocty[Odkud.ONLINE] ?: 0), "Přeložil telefon bez internetu" to (pocty[Odkud.TELEFON] ?: 0),
            "Zčásti online, zčásti telefon" to (pocty[Odkud.OBOJI] ?: 0), "Nepřeloženo" to nejde).filter { it.second > 0 }.map { "${it.first}: ${it.second}." }
        return (casti + listOfNotNull(if (maCestinu) null else "Češtinu téhle hry nemám.", if (zeHry + chybi > nejde) ORIGINAL else null)).joinToString(" ")
    }

    companion object {
        private const val ORIGINAL = "Klepnutím na odstavec ukážeš originál."

        /** Dlouhý odstavec se překládá po kusech a každý mohl přeložit někdo jiný. „tv“ = překladač v telefonu. */
        fun odkud(zdroje: List<String>): Odkud = when (zdroje.count { it == "tv" }) { 0 -> Odkud.ONLINE; zdroje.size -> Odkud.TELEFON; else -> Odkud.OBOJI }
    }
}
