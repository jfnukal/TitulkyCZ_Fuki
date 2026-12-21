package cz.titulky.tv

/**
 * [Fuki] Pořadí titulků z telefonu. Každý přijde víckrát a Wi-Fi je umí přeházet: opožděná kopie desítky po jedenáctce
 * vrátila na projektor starou větu. Nižší číslo se proto zahodí.
 * Telefon ale po novém spuštění počítá zase od jedné. Pozná se to podle ticha: běžící telefon svoje číslo opakuje
 * každou vteřinu, takže když se poslední číslo [TICHO_MS] neozvalo, začala nová řada.
 */
internal class PoradiZprav {
    private var posledni = -1L
    private var slyseno = 0L

    /** Má se zpráva ukázat? Stejná a opožděná ne. [ted] = libovolné hodiny, které neskáčou. */
    @Synchronized fun nova(cislo: Long, ted: Long): Boolean {
        if (cislo < posledni && ted - slyseno < TICHO_MS) return false
        val zmena = cislo != posledni
        posledni = cislo
        slyseno = ted
        return zmena
    }

    private companion object { const val TICHO_MS = 1_800L }
}
