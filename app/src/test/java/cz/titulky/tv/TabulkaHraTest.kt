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

    @After fun uklid() { Tabulka.priZmene = null; Tabulka.zvolCestinu(Tabulka.AUTO); Tabulka.zvolJenCestinu(false); Tabulka.vsechny(); nacti() }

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
        val zmeny = listOf<() -> Unit>({ Tabulka.nastavHru("Druhá věc") }, { Tabulka.zvolCestinu("b.tsv") }, { Tabulka.zvolCestinu(Tabulka.VYPNUTO) },
            // U neznámé hry se prohledávají všechny češtiny, tedy i ta původní.
            { Tabulka.vsechny() }, { Tabulka.nastavHru("Unknown different game") })
        for (zmena in zmeny) {
            Tabulka.zvolCestinu(Tabulka.AUTO); Tabulka.nastavHru("Pokus První")
            assertTrue(Tabulka.preloz("THEIA has mapped the scenario in great detail,") != null)
            Tabulka.nastavHru("pokus první"); Tabulka.zvolCestinu(Tabulka.AUTO)
            assertTrue("v téže hře navazuje i po opakovaném hlášení", Tabulka.preloz("allowing us to recreate") != null)
            zmena()
            assertNull(Tabulka.preloz("allowing us to recreate"))
        }
    }

    /** Podle verze se pozná, že hotový nebo teprve dobíhající překlad nabídky už neplatí. */
    @Test fun verzeRosteJenPriZmene() {
        nacti("a.tsv" to "#hra: Pokus První\nRight.\tJasně.\n", "b.tsv" to "#hra: Druhá věc\nRight.\tVpravo.\n")
        var ohlaseno = 0
        fun zmenilo(co: String, ano: Boolean, akce: () -> Unit) {
            val v = Tabulka.verze; val o = ohlaseno
            akce()
            assertEquals(co, ano, Tabulka.verze != v); assertEquals("$co: ohlášení", ano, ohlaseno != o)
        }
        Tabulka.priZmene = { ohlaseno++ }
        try {
            zmenilo("poznaná hra", true) { Tabulka.nastavHru("Pokus První") }
            zmenilo("stejná hra znovu", false) { Tabulka.nastavHru("Pokus První") }
            zmenilo("jen čeština hry", true) { Tabulka.zvolJenCestinu(true) }
            zmenilo("totéž znovu", false) { Tabulka.zvolJenCestinu(true) }
            zmenilo("ruční výběr", true) { Tabulka.zvolCestinu("b.tsv") }
            zmenilo("zpět podle hry", true) { Tabulka.zvolCestinu(Tabulka.AUTO) }
            zmenilo("neznámá hra", true) { Tabulka.nastavHru("Něco jiného") }
            zmenilo("jiná neznámá hra", true) { Tabulka.nastavHru("Ještě něco jiného") }
            zmenilo("změnil jsem hru", true) { Tabulka.vsechny() }
            zmenilo("nově nahraná čeština", true) { nacti("c.tsv" to "Right.\tSprávně.\n") }
            // Od Codexu: bez jediné nahrané češtiny se změna hry neohlásila.
            nacti(); Tabulka.vsechny()
            zmenilo("první hra", false) { Tabulka.nastavHru("Hra A") }
            zmenilo("další hra bez češtin", true) { Tabulka.nastavHru("Hra B") }
            zmenilo("táž hra bez češtin", false) { Tabulka.nastavHru("Hra B") }
        } finally { Tabulka.priZmene = null }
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
