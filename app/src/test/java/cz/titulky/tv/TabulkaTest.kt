package cz.titulky.tv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File

/** [Fuki] Hledání v tabulce hotových překladů, hlavně s chybami čtení z obrazu. */
class TabulkaTest {
    companion object {
        private lateinit var soubor: String

        @BeforeClass @JvmStatic fun nacti() {
            val f = File.createTempFile("zkouska", ".tsv")
            soubor = f.name
            f.writeText(listOf(
                "#hra: Zkouška",
                "Have you seen Q around?\tNeviděl jste někde Q?",
                "I think he's in Wearables.\tMyslím, že je v oddělení nositelné techniky.",
                "Sounds about right.\tTo zní správně.",
                "We should leave before they come back.\tMěli bychom odejít, než se vrátí.",
                "We should leave before they come black.\tJiný překlad skoro stejné věty.",
                "Sounds good.\tTo zní dobře.",
                "Thanks, mate.\tDíky, kamaráde.",
                "Thanks, Kate.\tDíky, Kate.",
                "Right.\tJasně.",
                "THEIA has mapped the scenario in great detail, allowing us to recreate or reconfigure the mission parameters as we see fit.\tTHEIA zmapovala scénář do nejmenších detailů, což nám umožňuje znovu vytvořit nebo přenastavit parametry mise, jak uznáme za vhodné.",
                "We need to get out of here. Follow me and stay close.\tMusíme odsud zmizet. Pojďte za mnou a držte se blízko.",
            ).joinToString("\n"))
            Tabulka.nactiSoubor(f)
            f.delete()
        }
    }

    @Test fun presneAJednaChybaJakoDriv() {
        assertEquals("Neviděl jste někde Q?", Tabulka.najdi("Have you seen Q around?"))
        // Ze záznamu 21. 12.: chybí Q, „Haye“ místo „Have“, slepená slova.
        assertEquals("Neviděl jste někde Q?", Tabulka.najdi("Have you seen around?"))
        assertEquals("Neviděl jste někde Q?", Tabulka.najdi("Haye you seen Q around?"))
        assertEquals("Myslím, že je v oddělení nositelné techniky.", Tabulka.najdi("Ithinkhes in Wearables."))
    }

    @Test fun vicChybJenKdyzJeNalezJednoznacny() {
        // Ze záznamu 21. 12.: dvě chyby v patnácti znacích. Dřív se nenašlo a Google přeložil „Zní to jako těsný“.
        assertEquals("To zní správně.", Tabulka.najdi("Sounds abot Tight"))
        // Dvě skoro stejné věty s různým překladem: když je jedna blíž, najde se ta. Když jsou stejně daleko, raději nic.
        assertEquals("Měli bychom odejít, než se vrátí.", Tabulka.najdi("We should leave before they come bock."))
        assertNull(Tabulka.najdi("We should leave before they come bIock."))
        // Úplně jiná věta se stejným začátkem se nenajde.
        assertNull(Tabulka.najdi("Sounds absolutely terrible to me"))
    }

    @Test fun kratkeVety() {
        assertEquals("To zní dobře.", Tabulka.najdi("Sounds goad."))
        // „Thanks, mate.“ a „Thanks, Kate.“ se liší jedním písmenem: zkomolené čtení mezi nimi nerozhodne.
        assertNull(Tabulka.najdi("Thanks, nate."))
        assertEquals("Díky, Kate.", Tabulka.najdi("Thanks, Kate."))
        // Úplně krátké jen přesně: „Rlght“ může být right, light, night…
        assertEquals("Jasně.", Tabulka.najdi("Right."))
        assertNull(Tabulka.najdi("Rlght."))
    }

    /** Ze záznamu 21. 12.: jedna dlouhá věta ve třech titulcích šla celá do Googlu. */
    @Test fun vetaPoKouscich() {
        assertEquals("THEIA zmapovala scénář do nejmenších detailů,", Tabulka.preloz("THEIA has mapped the scenario in great detail,"))
        // totéž přečtené s chybou („ingreat detail“ je po normalizaci stejné, „ih great“ ne)
        assertEquals("THEIA zmapovala scénář do nejmenších detailů,", Tabulka.preloz("THEIA has mapped the scenario ih great detail"))
        // prostředek věty se najde jen díky tomu, že z ní už kousek byl
        assertEquals("což nám umožňuje znovu vytvořit", Tabulka.preloz("allowing us to recreate"))
        assertEquals("nebo přenastavit parametry mise, jak uznáme za vhodné.", Tabulka.preloz("or reconfigure the mission parameters as we see fit."))
        // opakované čtení téhož kousku dá totéž
        assertEquals("což nám umožňuje znovu vytvořit", Tabulka.preloz("allowing us to recreate"))
        // co ve větě není, se v ní nenajde
        assertNull(Tabulka.preloz("allowing us to escape"))
    }

    @Test fun dveVetyVJednomZaznamu() {
        assertEquals("Musíme odsud zmizet.", Tabulka.preloz("We need to get out of here."))
        assertEquals("Pojďte za mnou a držte se blízko.", Tabulka.preloz("Follow me and stay close."))
    }

    @Test fun rezCeskehoPrekladu() {
        val cs = "První část věty, druhá část věty a konec."
        assertEquals(cs, Tabulka.cast(cs, 0.0, 1.0))
        assertEquals("První část věty,", Tabulka.cast(cs, 0.0, 0.4))
        assertEquals("druhá část věty a konec.", Tabulka.cast(cs, 0.4, 1.0))
        assertNull("prázdný úsek", Tabulka.cast(cs, 0.4, 0.4))
    }

    /** Výběr češtiny: podle hry, ručně, nebo žádná. */
    @Test fun vyberCestiny() {
        try {
            // hra zatím není poznaná: v češtině se hledá, ale za „češtinu hry“ se nepovažuje
            assertEquals("Jasně.", Tabulka.preloz("Right."))
            assertEquals(listOf("Zkouška"), Tabulka.seznam().map { it.jmeno })
            assertFalse(Tabulka.seznam().single().pouzita); assertFalse(Tabulka.maTabulkuHry())
            // hra poznána podle hlavičky souboru
            assertEquals(soubor, Tabulka.nastavHru("Zkouška – Deluxe Edition"))
            assertTrue(Tabulka.maTabulkuHry()); assertTrue(Tabulka.seznam().single().pouzita)
            assertTrue(Tabulka.popis("Zkouška")!!.contains("přeloží Google"))
            // jiná hra: žádná shoda, hledá se dál ve všech (jako dřív)
            assertNull(Tabulka.nastavHru("Úplně jiná hra"))
            assertFalse(Tabulka.maTabulkuHry()); assertEquals("Jasně.", Tabulka.preloz("Right.")); assertNull(Tabulka.popis("Úplně jiná hra"))
            // ručně vybraná platí i bez poznané hry
            Tabulka.volba = soubor
            assertTrue(Tabulka.maTabulkuHry()); assertTrue(Tabulka.seznam().single().pouzita)
            assertTrue(Tabulka.popis("")!!.contains("vybraná ručně"))
            Tabulka.jenTabulka = true
            assertTrue(Tabulka.popis("")!!.contains("se nepřekládá"))
            // vypnutá: nic se z ní nebere, překlad zůstane na AI a Googlu
            Tabulka.volba = Tabulka.VYPNUTO
            assertNull(Tabulka.preloz("Right.")); assertFalse(Tabulka.maTabulkuHry())
            assertNull(Tabulka.popis("Zkouška")); assertFalse(Tabulka.seznam().single().pouzita)
        } finally { Tabulka.volba = Tabulka.AUTO; Tabulka.jenTabulka = false; Tabulka.vsechny() }
    }

    /** Nejvýš pět češtin. Stejnojmenná se nahradí, šestá se nenahraje. */
    @Test fun nejvysPetCestin() {
        val d = File.createTempFile("tabulky", "").let { it.delete(); it.mkdirs(); it }
        try {
            for (n in 1..4) File(d, "hra$n.tsv").writeText("a\tb")
            File(d, "poznamky.txt").writeText("nepočítá se")
            assertFalse(Tabulka.plno(d, "hra5.tsv.gz"))
            File(d, "hra5.tsv.gz").writeText("")
            assertTrue(Tabulka.plno(d, "hra6.tsv")); assertFalse("náhrada stejnojmenné", Tabulka.plno(d, "hra3.tsv"))
            assertFalse(Tabulka.plno(null, "hra.tsv"))
        } finally { d.deleteRecursively() }
    }
}
