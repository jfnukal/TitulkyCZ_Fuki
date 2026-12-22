package cz.titulky.tv

import java.util.concurrent.atomic.AtomicReference

/** [Fuki] Celý obraz hry (jen jas, 0 až 255) pro přeloženou stránku. */
class Snimek(val jas: ByteArray, val sirka: Int, val vyska: Int)

/**
 * [Fuki] Kdo čeká na příští snímek z konzole. Odpověď dostane právě jednou, a to i když se snímek nepovede převést:
 * jinak by stránka zůstala navždy na „Čtu obrazovku hry…“.
 */
class ObjednavkaSnimku {
    private val ceka = AtomicReference<((Result<Snimek>) -> Unit)?>(null)

    fun objednej(prijemce: (Result<Snimek>) -> Unit) { ceka.set(prijemce) }

    /** Zruší jen vlastní objednávku. True = ještě čekala, snímek nepřišel. */
    fun zrus(prijemce: (Result<Snimek>) -> Unit): Boolean = ceka.compareAndSet(prijemce, null)

    /** Volá se u každého snímku na vlákně dekodéru; [sejmi] jen když někdo čeká. Vrátí chybu do záznamu. */
    fun vyrid(sejmi: () -> Snimek): Throwable? {
        val prijemce = ceka.getAndSet(null) ?: return null
        val vysledek = runCatching(sejmi)
        prijemce(vysledek)
        return vysledek.exceptionOrNull()
    }
}
