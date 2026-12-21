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
}
