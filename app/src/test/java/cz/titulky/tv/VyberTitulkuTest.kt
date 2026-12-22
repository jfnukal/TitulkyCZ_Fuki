package cz.titulky.tv

import org.junit.Assert.assertEquals
import org.junit.Test

class VyberTitulkuTest {
    private fun radky(vararg t: String, znama: (String) -> Boolean) =
        VyberTitulku.radky(t.mapIndexed { i, x -> OcrKus(x, 450, i * 60, 550, i * 60 + 30) }, 1000, znama) { it }.map { it.text }

    @Test fun kratkaVetaProjdeJenKdyzJeZnama() {
        assertEquals(emptyList<String>(), radky("No!") { false })
        assertEquals(listOf("No!"), radky("No!") { it == "No!" })
        // Smetí ze čtení se kvůli tomu nepustí a delší řádky se neptají.
        assertEquals(listOf("Sounds good."), radky("Ii", "Sounds good.") { it == "No!" })
    }

    /** Od Codexu: „Bond: Right.“ a „M: No!“ se slily do jedné repliky. */
    @Test fun jednopismennyMluvci() {
        fun repliky(vararg k: OcrKus) = VyberTitulku.repliky(VyberTitulku.radky(k.toList(), 1000) { it }).map { it.text }
        assertEquals(listOf("Bond: Right.", "M: No!"), repliky(OcrKus("Bond: Right.", 420, 0, 580, 30), OcrKus("M: No!", 450, 60, 550, 90)))
        // Jméno přečtené jako samostatný kousek vedle repliky.
        assertEquals(listOf("Q: Of course."), repliky(OcrKus("Q:", 430, 0, 455, 30), OcrKus("Of course.", 465, 0, 580, 30)))
        assertEquals("tlačítko není mluvčí", listOf("Bond: Right. A: Select"), repliky(OcrKus("Bond: Right.", 420, 0, 580, 30), OcrKus("A: Select", 450, 60, 550, 90)))
        assertEquals(listOf("M", "No!"), VyberTitulku.JMENO_A_VETA.find("M: No!")!!.groupValues.drop(1))
    }
}
