package cz.titulky.tv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class OnlinePrekladTest {
    @Volatile private var zakaz = false
    private var ted = 1_000L
    private val odeslano = java.util.Collections.synchronizedList(ArrayList<String>())
    private fun sluzba(nazev: String, pokusu: Int = 1, odpoved: (String) -> String?) =
        OnlinePreklad.Sluzba(nazev, pokusu, 30_000L) { t -> odeslano += "$nazev:$t"; odpoved(t) }
    private fun preklad(vararg s: OnlinePreklad.Sluzba) = OnlinePreklad(s.toList(), { zakaz }, { ted })

    /** Od Codexu: čtvrtý text čekal za třemi obsazenými vlákny a odešel až po zapnutí zákazu. */
    @Test fun zakazPlatiIProTextVeFronte() {
        val uvolni = CountDownLatch(1); val zacalo = CountDownLatch(3)
        val p = preklad(sluzba("google") { if (it.startsWith("brzdi")) { zacalo.countDown(); uvolni.await(5, TimeUnit.SECONDS) }; "cs" })
        val sit = Executors.newFixedThreadPool(3)
        try {
            val brzdy = (1..3).map { n -> sit.submit<OnlinePreklad.Vysledek> { p.preloz("brzdi$n") } }
            assertTrue(zacalo.await(5, TimeUnit.SECONDS))
            val ceka = (1..4).map { n -> sit.submit<OnlinePreklad.Vysledek> { p.preloz("ceka$n") } }
            zakaz = true; uvolni.countDown()
            for (f in brzdy + ceka) { val v = f.get(5, TimeUnit.SECONDS); assertTrue("volající se dozví, že se nepřeloží", v.zakazano); assertNull(v.text) }
            assertEquals("po zákazu nic neodešlo", listOf("google:brzdi1", "google:brzdi2", "google:brzdi3"), odeslano.sorted())
        } finally { sit.shutdownNow() }
    }

    /** Zákaz zapnutý při prvním pokusu: žádný druhý pokus, žádná další služba a žádná pauza za chybu. */
    @Test fun zakazMeziPokusy() {
        val p = preklad(sluzba("google", 2) { zakaz = true; null }, sluzba("microsoft") { "cs" })
        assertTrue(p.preloz("a").zakazano); assertEquals(listOf("google:a"), odeslano)
        zakaz = false; odeslano.clear()
        p.preloz("b"); assertEquals("Google pauzu nedostal", "google:b", odeslano.first())
    }

    @Test fun poradiSluzebAPauza() {
        var chyb = 0
        val google = OnlinePreklad.Sluzba("google", 2, 30_000L, { chyb++ }) { odeslano += "google"; error("nejde") }
        val p = preklad(google, sluzba("microsoft") { "česky" })
        val v = p.preloz("a"); assertEquals("česky", v.text); assertEquals("microsoft", v.odkud)
        assertEquals(listOf("google", "google", "microsoft:a"), odeslano); assertEquals(1, chyb)
        odeslano.clear(); p.preloz("b"); assertEquals("má pauzu", listOf("microsoft:b"), odeslano)
        ted += 30_000; odeslano.clear(); p.preloz("c"); assertEquals("google", odeslano.first())
        val nic = preklad(sluzba("x") { " " }).preloz("d"); assertNull(nic.text); assertEquals(false, nic.zakazano)
    }
}
