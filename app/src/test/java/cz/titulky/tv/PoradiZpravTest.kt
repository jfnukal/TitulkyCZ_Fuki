package cz.titulky.tv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PoradiZpravTest {
    /** Příklad od Codexu: desítka, jedenáctka a opožděná kopie desítky. */
    @Test fun opozdenaKopieSeNeukaze() {
        val p = PoradiZprav()
        assertTrue(p.nova(10, 0)); assertFalse("druhá kopie", p.nova(10, 60)); assertTrue(p.nova(11, 90))
        assertFalse("opožděná desítka", p.nova(10, 120)); assertFalse(p.nova(9, 1_000))
        assertFalse("jedenáctka se opakuje", p.nova(11, 1_090)); assertTrue(p.nova(12, 1_200))
    }

    /** Telefon se spustil znovu a počítá od jedné: po chvíli ticha se jeho titulky zase ukazují. */
    @Test fun noveSpusteniTelefonu() {
        val p = PoradiZprav()
        assertTrue(p.nova(500, 0)); assertFalse(p.nova(500, 1_000))
        assertFalse("hned ještě ne", p.nova(1, 1_500)); assertFalse(p.nova(1, 2_500))
        assertTrue("pětistovka se neozvala", p.nova(1, 3_000)); assertTrue(p.nova(2, 3_100)); assertFalse(p.nova(1, 3_200))
    }

    /** Opožděné kopie samy nesmějí prodlužovat čekání na novou řadu. */
    @Test fun opozdeneKopieNeprodluzujiTicho() {
        val p = PoradiZprav(); p.nova(500, 0)
        assertEquals(listOf(false, false, false, true), listOf(500L, 1_000L, 1_500L, 1_900L).map { p.nova(3, it) })
    }
}
