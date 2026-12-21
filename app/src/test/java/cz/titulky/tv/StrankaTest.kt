package cz.titulky.tv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Rozložení stránky z polohy řádků. Znak je široký 10, řádek vysoký 20 a od dalšího 30 bodů. */
class StrankaTest {
    private fun r(text: String, left: Int, top: Int, h: Int = 20, znak: Int = 10) = OcrKus(text, left, top, left + text.length * znak, top + h)
    private fun sloupec(left: Int, top: Int, vararg t: String) = t.mapIndexed { i, x -> r(x, left, top + i * 30) }
    private fun texty(k: List<OcrKus>) = Stranka.odstavce(k).map { it.text }

    private val levy = arrayOf("The journey took us far beyond", "the northern hills where none", "of the villagers dared to go.")
    private val pravy = arrayOf("When we came back the gate was", "shut and nobody answered our", "calls until the next morning.")

    @Test fun dvoustranaKnihy() {
        val leva = "The journey took us far beyond the northern hills where none of the villagers dared to go."
        val prava = "When we came back the gate was shut and nobody answered our calls until the next morning."
        val kniha = sloupec(100, 200, *levy) + sloupec(500, 200, *pravy)
        assertEquals(listOf(leva, prava), texty(kniha))
        // Strany o půl řádku posunuté a každá jinak dlouhá.
        assertEquals(listOf(leva, prava), texty(sloupec(100, 200, *levy) + sloupec(500, 214, *pravy)))
        // Nadpis a číslo stránky přes obě strany.
        val sNadpisem = kniha + r("The Chronicle of the North", 280, 120, 36, 12) + r("Page twelve", 370, 420)
        assertEquals(listOf("The Chronicle of the North", leva, prava, "Page twelve"), texty(sNadpisem))
    }

    @Test fun slityRadekSeRozdeli() {
        val slova = listOf(r("far", 100, 0), r("beyond", 140, 0), r("When", 500, 0), r("we", 550, 0))
        assertEquals(listOf("far beyond", "When we"), Stranka.rozdelRadek(slova).map { it.text })
        assertEquals(emptyList<OcrKus>(), Stranka.rozdelRadek(emptyList()))
    }

    @Test fun odstavce() {
        val t = listOf(
            r("I found the old key under the stairs", 100, 100), r("and hid it again.", 100, 130),
            r("Tomorrow I will try the cellar door", 100, 160), r("before anyone wakes up in the house.", 100, 190),
            // mezera mezi odstavci
            r("If you read this letter then I have", 100, 260), r("failed.", 100, 290))
        assertEquals(listOf("I found the old key under the stairs and hid it again.",
            "Tomorrow I will try the cellar door before anyone wakes up in the house.",
            "If you read this letter then I have failed."), texty(t))
        // Odsazený první řádek a plný předchozí.
        assertEquals(listOf("The rain has not stopped for days now and the road is gone, all of it!", "Nobody will come for us before spring."),
            texty(listOf(r("The rain has not stopped for days no", 100, 100), r("w and the road is gone, all of it!", 100, 130),
                r("Nobody will come for us before", 140, 160), r("spring.", 100, 190))).map { it.replace("no w", "now") })
    }

    @Test fun textNaStred() {
        val stred = listOf("Here lies the last king of the valley", "who gave his crown to save", "the people he had once betrayed.")
        assertEquals(listOf(stred.joinToString(" ")), texty(stred.mapIndexed { i, x -> r(x, 500 - x.length * 5, 100 + i * 30) }))
    }

    @Test fun menuZustanePoPolozkach() {
        assertEquals(listOf("Continue", "Load Game", "Controller Settings", "Display", "Quit"),
            texty(sloupec(100, 100, "Continue", "Load Game", "Controller Settings", "Display", "Quit")))
        assertEquals(listOf("Yes", "No"), texty(sloupec(100, 100, "Yes", "No")))
        // Nastavení s hodnotami vpravo: po řádcích, ne nejdřív všechny popisky.
        val nast = sloupec(100, 100, "Subtitles", "Difficulty", "Vibration", "Camera") + sloupec(500, 100, "On", "Normal", "Off", "Inverted")
        assertEquals(listOf("Subtitles", "On", "Difficulty", "Normal", "Vibration", "Off", "Camera", "Inverted"), texty(nast))
    }

    /** Z emulátoru: položky bez hodnot nad a pod nastavením. „Camera“ skončila až za svou hodnotou. */
    @Test fun menuSHodnotamiJenNekde() {
        val m = sloupec(200, 150, "Continue", "Load Game", "Subtitles", "Difficulty", "Camera", "Back") +
            listOf(r("On", 800, 210), r("Normal", 800, 240), r("Inverted", 800, 270))
        assertEquals(listOf("Continue", "Load Game", "Subtitles", "On", "Difficulty", "Normal", "Camera", "Inverted", "Back"), texty(m))
    }

    /** Deník: vlevo krátké názvy úkolů, vpravo popis. Popis se nesmí prokládat názvy. */
    @Test fun seznamAPopisVedle() {
        assertEquals(listOf("Lost Letters", "The Miller", "Old Debts", levy.joinToString(" ")),
            texty(sloupec(100, 200, "Lost Letters", "The Miller", "Old Debts") + sloupec(500, 200, *levy)))
    }

    @Test fun spatneRadkySeOznaciAleZustanou() {
        val o = Stranka.odstavce(sloupec(100, 200, *levy)) { "northern" in it }
        assertEquals(1, o.size); assertTrue(o[0].nejiste); assertTrue("villagers" in o[0].text)
    }

    @Test fun hledaniVeHre() {
        val a = "First paragraph of the letter that is long enough to count."; val b = "Second paragraph of the same letter, also long enough here."
        val c = "Something else entirely that belongs to a different record."
        fun o(vararg t: String) = t.map { Stranka.Odstavec(listOf(it)) }
        val cesky = mapOf("$a $b" to "CELÝ DOPIS", c to "JINÝ", "Continue" to "Pokračovat", "Quit" to "Konec")
        fun hledej(x: List<Stranka.Odstavec>, najdi: (String) -> String? = cesky::get) = Stranka.prelozZeHry(x, najdi).map { it.cesky ?: "?${it.puvodni}" }
        assertEquals("záznam přes dva odstavce", listOf("CELÝ DOPIS", "JINÝ"), hledej(o(a, b, c)))
        assertEquals(listOf("Pokračovat", "?Unknown item", "Konec"), hledej(o("Continue", "Unknown item", "Quit")))
        assertEquals("slitá menu po řádcích", listOf("Pokračovat", "Konec"), hledej(listOf(Stranka.Odstavec(listOf("Continue", "Quit")))))
        // Hledání s chybou uzná i kus s odstavcem navíc. Ten nesmí zmizet.
        assertEquals("odstavec navíc", listOf("PRVNÍ", "?$c"), hledej(o(a, c)) { if (it.startsWith(a)) "PRVNÍ" else null })
        assertEquals("odstavec navíc před", listOf("?$c", "PRVNÍ"), hledej(o(c, a)) { if (it.endsWith(a)) "PRVNÍ" else null })
    }

    @Test fun kouskyProOnlinePreklad() {
        val veta = "This is a sentence of forty characters. "
        val k = Stranka.kousky(veta.repeat(10), 100)
        assertTrue(k.all { it.length <= 100 && it.endsWith(".") }); assertEquals(veta.repeat(10).trim(), k.joinToString(" "))
        assertEquals(listOf("short"), Stranka.kousky(" short "))
        assertEquals("x".repeat(250), Stranka.kousky("x".repeat(250), 100).joinToString(""))
    }
}
