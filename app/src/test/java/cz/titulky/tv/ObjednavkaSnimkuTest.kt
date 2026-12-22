package cz.titulky.tv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ObjednavkaSnimkuTest {
    private val snimek = Snimek(ByteArray(4), 2, 2)

    /** Od Codexu: převod snímku selhal a stránka zůstala na „Čtu obrazovku hry…“. */
    @Test fun chybaDojdeTomuKdoCeka() {
        val o = ObjednavkaSnimku(); val prislo = ArrayList<Result<Snimek>>()
        o.objednej { prislo += it }
        assertEquals("nejde převést", o.vyrid { error("nejde převést") }?.message)
        assertEquals(1, prislo.size); assertTrue(prislo[0].isFailure)
        // Další pokus už projde.
        o.objednej { prislo += it }
        assertNull(o.vyrid { snimek }); assertEquals(snimek, prislo[1].getOrNull())
    }

    @Test fun jenJednouAJenKdyzNekdoCeka() {
        val o = ObjednavkaSnimku(); var n = 0; var prevodu = 0
        val sejmi = { prevodu++; snimek }
        o.vyrid(sejmi); assertEquals("nikdo nečeká, nic se nepřevádí", 0, prevodu)
        o.objednej { n++ }; o.vyrid(sejmi); o.vyrid(sejmi)
        assertEquals(1, n); assertEquals(1, prevodu)
    }

    /** Okno zavřené a hned otevřené: staré smí zrušit jen svou objednávku. */
    @Test fun zrusiSeJenVlastni() {
        val o = ObjednavkaSnimku(); var stare = 0; var nove = 0
        val a: (Result<Snimek>) -> Unit = { stare++ }; val b: (Result<Snimek>) -> Unit = { nove++ }
        o.objednej(a); o.objednej(b)
        assertFalse(o.zrus(a)); o.vyrid { snimek }
        assertEquals(0, stare); assertEquals(1, nove)
        o.objednej(b); assertTrue(o.zrus(b)); o.vyrid { snimek }; assertEquals(1, nove)
    }
}
