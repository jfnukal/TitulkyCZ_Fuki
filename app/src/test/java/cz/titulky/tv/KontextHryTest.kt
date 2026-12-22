package cz.titulky.tv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KontextHryTest {
    private val k = KontextHry()
    private fun prazdny(s: KontextHry.Snimek) = s.profil.isEmpty() && s.radky.isEmpty()

    /** Od Codexu: hra A, zákaz AI, Xbox ohlásí B, zákaz pryč. První překlad B nesmí dostat profil ani repliky z A. */
    @Test fun novaHraNedostaneKontextPredchozi() {
        k.novaHra("Hra A")
        assertTrue(k.dokonci(k.zacniPodleNazvu()!!, "Hra A", "postavy A", false))
        val zaA = k.generace
        k.zapamatuj(zaA, 1, "Hello.", "Ahoj.")
        assertEquals("postavy A", k.snimek().profil); assertEquals(1, k.snimek().radky.size)
        assertFalse("táž hra nic nemaže", k.novaHra("hra a")); assertEquals("postavy A", k.snimek().profil)

        assertTrue(k.novaHra("Hra B"))
        assertTrue("už první překlad B", prazdny(k.snimek()))
        k.zapamatuj(zaA, 2, "Bye.", "Nazdar.") // překlad z A, který doběhl až po přepnutí
        k.nasbirej(zaA, List(20) { "replika $it" })
        assertTrue(prazdny(k.snimek()))
        assertEquals("ptá se na B, bez replik z A", listOf<Any>("Hra B", 0), k.zacniPodleNazvu()!!.let { listOf(it.hra, it.repliky.size) })
    }

    /** Od Codexu: hra poznaná z titulků dorazí, až když Xbox ohlásil jinou. */
    @Test fun opozdenaOdpovedNeprepiseHru() {
        k.nasbirej(k.generace, List(8) { "replika $it" })
        val oA = k.zacniPodleReplik()!!
        k.novaHra("Hra B")
        assertFalse(k.plati(oA))
        val oB = k.zacniPodleNazvu(); assertNotNull("nečeká na dotaz z minulé hry", oB)
        assertFalse(k.dokonci(oA, "Hra A", "postavy A", false))
        assertEquals("Hra B", k.hra); assertEquals("", k.profil)
        assertNull("dotaz na B pořád běží", k.zacniPodleNazvu())
        assertTrue(k.dokonci(oB!!, "Hra B", "postavy B", false)); assertEquals("postavy B", k.profil)
        // A → B → A: starý dotaz na A patří k minulému hraní, nový se může lišit
        k.novaHra("Hra A"); assertFalse(k.dokonci(oB, "Hra B", "x", false)); assertEquals("Hra A", k.hra)
    }

    /** Zákaz zapnutý během dotazu: odpověď se nepoužije, hra se nezmění a pokus se nepočítá. */
    @Test fun zakazBehemDotazu() {
        k.nasbirej(k.generace, List(8) { "replika $it" })
        repeat(5) { assertFalse(k.dokonci(k.zacniPodleReplik()!!, "Hra A", "postavy A", true)) }
        assertEquals("", k.hra); assertEquals("", k.profil)
        assertTrue(k.dokonci(k.zacniPodleReplik()!!, "Hra A", "postavy A", false)); assertEquals("Hra A", k.hra)
    }

    @Test fun nejvysTriPokusy() {
        k.novaHra("Hra A")
        repeat(3) { val d = k.zacniPodleNazvu()!!; assertNull("jeden naráz", k.zacniPodleNazvu()); assertFalse(k.dokonci(d, d.hra, "", false)) }
        assertNull(k.zacniPodleNazvu())
        k.novaHra("Hra B"); assertNotNull(k.zacniPodleNazvu())
        k.zapomen(); assertNull("hru nikdo nehlásí", k.zacniPodleNazvu())
        k.nasbirej(k.generace, List(8) { "r" })
        k.dokonci(k.zacniPodleReplik()!!, "", "", false)
        assertNull("po neúspěchu až po dalších 15 replikách", k.zacniPodleReplik())
        k.nasbirej(k.generace, List(15) { "r" }); assertNotNull(k.zacniPodleReplik())
    }

    @Test fun poslednichSestReplikAOprava() {
        for (n in 1L..8L) k.zapamatuj(k.generace, n, "en$n", "cs$n")
        k.zapamatuj(k.generace, 8, "en8", "líp")
        assertEquals(6, k.snimek().radky.size); assertEquals("en8" to "líp", k.snimek().radky.last())
    }

    /** Od Codexu: po dotazu bez výsledku karta „Hraje se“ zůstala na „Zjišťuji…“. */
    @Test fun dotazNaCestinuPoNeuspechu() {
        val d = DotazNaCestinu(1000)
        assertTrue(d.zacni("A", 0)); assertTrue(d.bezi("A")); assertFalse("jeden naráz", d.zacni("A", 5000))
        assertTrue("jiná hra nečeká", d.zacni("B", 0))
        d.hotovo("A", 5000, false)
        assertFalse("už nezjišťuje", d.bezi("A")); assertFalse("odstup", d.zacni("A", 5999)); assertTrue(d.zacni("A", 6000))
        d.hotovo("A", 6000, false); d.hned("A"); assertTrue("Zjistit znovu", d.zacni("A", 6001))
        d.hotovo("A", 6002, true); assertTrue(d.zacni("A", 6003))
    }
}
