package cz.titulky.tv

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Víc češtin a změna hry. Tabulka je společná pro celý běh, proto po sobě každá zkouška uklidí. */
class TabulkaHraTest {
    @get:Rule val slozky = TemporaryFolder()

    private fun nacti(vararg soubory: Pair<String, String>, slozka: File = slozky.newFolder()) {
        for ((n, t) in soubory) File(slozka, n).writeText(t)
        val hotovo = CountDownLatch(1)
        Tabulka.znovuNacti(slozka, hotovo = { hotovo.countDown() })
        assertTrue(hotovo.await(10, TimeUnit.SECONDS))
    }

    @After fun uklid() { Tabulka.volba = Tabulka.AUTO; Tabulka.vsechny(); nacti() }

    /** Od Codexu: Xbox ohlásil hru dřív, než se čeština načetla, a už se nevybrala. */
    @Test fun hraOhlasenaPredNactenim() {
        nacti()
        assertNull(Tabulka.nastavHru("Pokus První"))
        nacti("a.tsv" to "#hra: Pokus První\nRight.\tJasně.\n", "b.tsv" to "#hra: Druhá věc\nRight.\tVpravo.\n")
        assertTrue(Tabulka.maTabulkuHry()); assertEquals("Jasně.", Tabulka.preloz("Right."))
    }

    /** Od Codexu: kousek věty z předchozí hry se po přepnutí ještě překládal z ní. */
    @Test fun rozdelanaVetaZustaneVeSveHre() {
        val veta = "THEIA has mapped the scenario in great detail, allowing us to recreate or reconfigure the mission parameters as we see fit."
        nacti("a.tsv" to "#hra: Pokus První\n$veta\tTHEIA scénář podrobně zmapovala, což nám umožňuje znovu vytvořit nebo změnit parametry mise podle potřeby.\n",
            "b.tsv" to "#hra: Druhá věc\nRight.\tVpravo.\n")
        for (zmena in listOf<() -> Unit>({ Tabulka.nastavHru("Druhá věc") }, { Tabulka.volba = "b.tsv" }, { Tabulka.volba = Tabulka.VYPNUTO })) {
            Tabulka.volba = Tabulka.AUTO; Tabulka.nastavHru("Pokus První")
            assertTrue(Tabulka.preloz("THEIA has mapped the scenario in great detail,") != null)
            assertTrue("v téže hře navazuje", Tabulka.preloz("allowing us to recreate") != null)
            zmena()
            assertNull(Tabulka.preloz("allowing us to recreate"))
        }
    }

    /** Od Codexu: 300 a 301 znaků leží v různých indexech a delší dostal překlad kratšího. */
    @Test fun presnaShodaPredPodobnou() {
        val a = "abcdefghij klmnopqrst uvwxyz ".repeat(20).filter { it != ' ' }.take(300)
        assertEquals(300, Tabulka.norm(a).length)
        nacti("a.tsv" to "$a\tKratší.\n${a}k\tDelší.\n")
        assertEquals("Kratší.", Tabulka.najdiNaStrance(a)); assertEquals("Delší.", Tabulka.najdiNaStrance(a + "k"))
        // Čtení s chybou stejně daleko od obou: raději nic než špatný z nich.
        assertNull(Tabulka.najdiNaStrance(a.replaceRange(100, 101, "7") ))
    }
}
