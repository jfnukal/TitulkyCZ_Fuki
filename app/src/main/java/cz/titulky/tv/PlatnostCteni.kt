package cz.titulky.tv

import java.util.concurrent.atomic.AtomicLong

/**
 * [Fuki] Každý snímek poslaný ke čtení dostane číslo a nese si ho čtení, překlad, zobrazení i hlas. Změna hry nebo češtiny
 * zneplatní všechna dosud vydaná čísla najednou: co s nimi teprve dorazí, patří k předchozí hře a zahodí se.
 */
internal class PlatnostCteni {
    private val posledni = AtomicLong(0)
    @Volatile private var neplatneDo = 0L
    fun dalsi() = posledni.incrementAndGet()
    fun zneplatni() { neplatneDo = posledni.get() }
    fun plati(cislo: Long) = cislo > neplatneDo
}
