package cz.titulky.tv

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StabilitaTextuTest {
    private fun po(prvni: String, radku: Int = 1) = StabilitaTextu().apply { assertTrue(prijmi(prvni, "obraz1", radku)) }

    /** Od Codexu: „Oh no!“ a po něm nový titulek „No!“. */
    @Test fun znamaVetaNaNovemObrazuNeceka() {
        assertTrue(po("Oh no!").prijmi("No!", "obraz2", 1, znamy = true))
        assertFalse("neznámá dál čeká", po("Oh no!").prijmi("No!", "obraz2", 1))
        assertFalse("stejný obraz", po("Oh no!").prijmi("No!", "obraz1", 1, znamy = true))
        assertFalse("bez otisku se to nedá poznat", po("Oh no!").prijmi("No!", null, 1, znamy = true))
    }

    /** Čtečka vynechala horní řádek a ten zbylý je v češtině hry taky. */
    @Test fun vynechanyRadekPotvrdiDruheCteni() {
        val s = po("Bond: Right. M: No!", 2)
        assertFalse(s.prijmi("M: No!", "obraz2", 1, znamy = true)); assertTrue(s.prijmi("M: No!", "obraz3", 1, znamy = true))
    }
}
