package cz.titulky.tv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SpojeniVetyTest {
    private val s = SpojeniVety()
    private fun spoj(t: String, ted: Long, oprava: Boolean = false) = s.spoj(listOf(t), ted, oprava).single()

    /** Od Codexu: „We need to“ ve hře A a „find the key.“ ve hře B šly do překladu jako jedna věta. */
    @Test fun nespojiPresHry() {
        spoj("We need to", 1000)
        assertTrue(s.muzePokracovat(1500))
        s.zapomen()
        assertFalse(s.muzePokracovat(1500))
        assertEquals("find the key.", spoj("find the key.", 2000))
        assertEquals("ani při opravě čtení", "find the keys.", spoj("find the keys.", 2300, oprava = true))
        // spojené v A, oprava dorazí až v B
        spoj("We need to", 3000); assertEquals("We need to find the kei.", spoj("find the kei.", 3500))
        s.zapomen(); assertEquals("find the key.", spoj("find the key.", 3700, oprava = true))
    }

    @Test fun veStejneHreSpojiDal() {
        spoj("We need to", 1000)
        assertEquals("We need to find the kei.", spoj("find the kei.", 2000))
        assertEquals("oprava se spojí stejně", "We need to find the key.", spoj("find the key.", 2300, oprava = true))
        spoj("Well, we're gonna be..", 10_000)
        assertEquals("Well, we're gonna be... gone.", spoj("gone.", 11_000))
    }

    @Test fun kdyNespojuje() {
        spoj("We need to", 1000); assertEquals("moc pozdě", "find the key.", spoj("find the key.", 4000))
        spoj("We need to", 5000); s.videno(8000); assertEquals("titulek dlouho visel", "We need to find the key.", spoj("find the key.", 9000))
        spoj("We need to", 20_000); s.preruseno(); assertEquals("find the key.", spoj("find the key.", 20_500))
        spoj("We are done.", 30_000); assertEquals("find the key.", spoj("find the key.", 30_500))
        spoj("We need to", 40_000); assertEquals("Find the key.", spoj("Find the key.", 40_500))
        spoj("Now all of you", 50_000); assertEquals("opakování", "all of you", spoj("all of you", 50_500))
        val dve = listOf("Yes.", "no."); spoj("We need to", 60_000); assertSame(dve, s.spoj(dve, 60_500, false))
    }

    /** Změna češtiny uprostřed věty: titulek na obrazovce se přečte znovu a druhá půlka nesmí přijít o první. */
    @Test fun znovuPrecteny() {
        spoj("We need to", 1000); assertEquals("We need to find the key.", spoj("find the key.", 2000))
        s.znovu(); s.videno(2500); assertEquals("We need to find the key.", spoj("find the key.", 2600))
        spoj("We are done.", 10_000); spoj("we need to", 10_500)
        s.znovu(); assertEquals("we need to", spoj("we need to", 10_800))
        assertEquals("dál se spojuje normálně", "we need to find the key.", spoj("find the key.", 11_500))
        // napoprvé se nespojil (přišel pozdě), nesmí se spojit ani při novém čtení
        spoj("We need to", 20_000); assertEquals("find the key.", spoj("find the key.", 24_000))
        s.znovu(); assertEquals("find the key.", spoj("find the key.", 24_300))
    }

    /** Od Codexu: snímek z A čekal ve frontě a číslo dostal až po přepnutí na B. Číslo se bere při převzetí. */
    @Test fun snimekVeFronte() {
        val p = PlatnostCteni(); val fronta = ArrayDeque<() -> Boolean>()
        fun prevezmi() { val c = p.dalsi(); fronta += { p.plati(c) } }
        prevezmi(); p.zneplatni(); prevezmi()
        assertFalse("snímek z A", fronta.removeFirst()()); assertTrue("snímek z B", fronta.removeFirst()())
    }

    /** Od Codexu: překlad z hry A doběhl až po přepnutí na B. */
    @Test fun zmenaHryZneplatniRozdelane() {
        val p = PlatnostCteni()
        val a1 = p.dalsi(); val a2 = p.dalsi()
        assertTrue(p.plati(a1) && p.plati(a2))
        p.zneplatni()
        assertFalse(p.plati(a1) || p.plati(a2))
        val b = p.dalsi(); assertTrue(p.plati(b)); assertFalse(p.plati(a2))
        p.zneplatni(); p.zneplatni(); assertFalse(p.plati(b)); assertTrue(p.plati(p.dalsi()))
    }
}
