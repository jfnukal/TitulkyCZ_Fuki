package cz.titulky.tv

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CteckaTest {
    private fun tip(t: String, veHre: Boolean) = Ctecka.jeTip(t, t.split(" ").size) { veHre }

    @Test fun kratkyUkolZCestinyHry() {
        for (t in listOf("Meet Moneypenny", "Enter M's office")) { assertTrue(t, tip(t, true)); assertFalse(t, tip(t, false)) }
        assertTrue("běžné slovo stačilo i dřív", tip("Go to the garage", false))
        assertFalse("nápis, ne úkol", tip("James Bond", true))
        assertFalse("zkomolené čtení", tip("Meet Mnypnn", true))
    }

    @Test fun dopisSPreklepySeNezahodi() {
        val dopis = "the old mill belongs to you now and so does everything that lies hidden under its floor ".repeat(4)
        val spatne = dopis + "tvgr vQur lhvehite"
        assertTrue("titulek", Ctecka.jeNesmysl(spatne)); assertFalse("dopis", Ctecka.jeNesmyslDlouhy(spatne))
        assertTrue(Ctecka.jeNesmyslDlouhy("tvgr vQur lhvehite the old")); assertFalse(Ctecka.jeNesmyslDlouhy(""))
    }
}
