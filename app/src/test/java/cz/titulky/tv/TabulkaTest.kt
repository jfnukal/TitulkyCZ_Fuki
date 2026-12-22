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
        /** Dopis nad 300 písmen: titulky ho v tabulce nemají, přeložená stránka ano. */
        private const val DOPIS = "My dear son, by the time you read this letter I will be far beyond the mountains. The old mill belongs to you now, " +
            "and so does everything that lies hidden under its floor. Do not trust the miller, do not trust the priest, and above all do not trust " +
            "the man who brings you this letter. Burn it when you have finished reading and never speak of it to anyone, not even to your sister. " +
            "I have made many mistakes in my life, but leaving you this house is not one of them."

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
                "No!\tNe!",
                "Get down.\tK zemi.",
                "Resume\tPokračovat",
                "Keep moving now.\tNezastavujte.",
                "Stay together.\tDržte se u sebe.",
                "THEIA has mapped the scenario in great detail, allowing us to recreate or reconfigure the mission parameters as we see fit.\tTHEIA zmapovala scénář do nejmenších detailů, což nám umožňuje znovu vytvořit nebo přenastavit parametry mise, jak uznáme za vhodné.",
                "$DOPIS\tDopis od otce.",
                "$DOPIS But then he crossed out every single word of it and burned the page in the fire.\tDopis s dovětkem.",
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

    /** Chyba na začátku i na konci: prvních ani posledních osm písmen nesedí přesně a věta se do fuki56 nenašla. */
    @Test fun chybaNaObouKoncich() {
        assertEquals("Neviděl jste někde Q?", Tabulka.najdi("Haye you seen Q aroumd?"))
        assertEquals("Musíme odsud zmizet. Pojďte za mnou a držte se blízko.", Tabulka.najdi("Ve need to get out of here. Follow me and stay clo5e."))
        // Příklady od Codexu (#4): u 13 písmen se začátek a konec překrývají, takže stačila chyba uprostřed,
        // a věta zkrácená z 12 na 11 písmen se hledala v jiném seznamu.
        assertEquals("Nezastavujte.", Tabulka.najdi("Keep movlng now."))
        assertEquals("Držte se u sebe.", Tabulka.najdi("Stay togethe."))
        // Nejednoznačné zůstává nenalezené, i když se teď najde víc kandidátů.
        assertNull(Tabulka.najdi("Ve should leave before they come bIock."))
        assertNull(Tabulka.najdi("Completely different sentence here"))
    }

    /** Věta přesně z češtiny vybrané hry je titulek, i když je krátká nebo zní jako rozkaz. */
    @Test fun znamaVetaJeTitulek() {
        try {
            assertFalse("hra není vybraná", Tabulka.znamaVeta("No!"))
            Tabulka.volba = soubor
            for (v in listOf("No!", "Get down.", "Get down!", "Bond: No!", "Sounds good.\"")) assertTrue(v, Tabulka.znamaVeta(v))
            assertFalse("tlačítko nabídky", Tabulka.znamaVeta("Resume"))
            assertFalse("bez znaménka to může být úkol", Tabulka.znamaVeta("Get down"))
            assertFalse("čtení s chybou není přesné", Tabulka.znamaVeta("Get dovn."))
            assertFalse(Tabulka.znamaVeta("Go to the garage.")); assertFalse(Tabulka.znamaVeta("")); assertFalse(Tabulka.znamaVeta("!"))
            Tabulka.volba = Tabulka.VYPNUTO
            assertFalse("čeština je vypnutá", Tabulka.znamaVeta("No!"))
        } finally { Tabulka.volba = Tabulka.AUTO }
    }

    @Test fun skoroStejnaVetaJeJina() {
        try {
            assertFalse("hra není vybraná", Tabulka.jinaVeta("Thanks, mate.", "Thanks, Kate."))
            Tabulka.volba = soubor
            assertTrue(Tabulka.jinaVeta("Thanks, mate.", "Thanks, Kate."))
            assertTrue(Tabulka.jinaVeta("Bond: Thanks, mate.", "Bond: Thanks, Kate."))
            assertTrue("druhá z dvou replik", Tabulka.jinaVeta("Right.\nThanks, mate.", "Right.\nThanks, Kate."))
            // Táž věta čtená znovu, lépe nebo hůř.
            assertFalse(Tabulka.jinaVeta("Sounds good.", "Sounds good")); assertFalse(Tabulka.jinaVeta("Sounds goad.", "Sounds good."))
            assertFalse(Tabulka.jinaVeta("Sounds good.", "Sounds goad.")); assertFalse(Tabulka.jinaVeta("", "Right."))
        } finally { Tabulka.volba = Tabulka.AUTO }
    }

    @Test fun dlouhyDopisJenProStranku() {
        assertNull("titulky dlouhé záznamy nehledají", Tabulka.najdi(DOPIS))
        assertEquals("Dopis od otce.", Tabulka.najdiNaStrance(DOPIS))
        // Čtení z obrazu: pár zkomolených slov.
        val spatne = DOPIS.replace("mountains", "mountalns").replace("belongs", "be1ongs").replace("priest", "pr1est").replace("Burn it", "Bum it").replace("floor", "f1oor")
        assertEquals("Dopis od otce.", Tabulka.najdiNaStrance(spatne))
        assertEquals("Dopis s dovětkem.", Tabulka.najdiNaStrance("$DOPIS But then he crossed out every single word of it and burned the page in the fire."))
        assertNull("půlka dopisu", Tabulka.najdiNaStrance(DOPIS.take(DOPIS.length / 2)))
        assertNull(Tabulka.najdiNaStrance("A completely different text about ships, storms and the price of salted fish. ".repeat(6)))
        // Krátké texty jako u titulků.
        assertEquals("Pokračovat", Tabulka.najdiNaStrance("Resume")); assertEquals("To zní správně.", Tabulka.najdiNaStrance("Sounds abot Tight"))
    }

    /** Mluví dva naráz a jedna replika v češtině hry není. */
    /** „Jen čeština hry“ zakazuje online i u nepoznané hry. Přednost má jen výslovné „Nepoužívat – překládá AI a Google“. */
    @Test fun jenCestinaHryPlatiVzdycky() {
        try {
            assertFalse(Tabulka.jenZHry())
            Tabulka.jenTabulka = true
            assertFalse("hra není poznaná", Tabulka.maTabulkuHry()); assertTrue(Tabulka.jenZHry())
            Tabulka.volba = soubor; assertTrue(Tabulka.jenZHry())
        } finally { Tabulka.volba = Tabulka.AUTO; Tabulka.jenTabulka = false }
    }

    /** Od Codexu: „Nepoužívat – překládá AI a Google“ a „bez Googlu a AI“ šly mít naráz a zaškrtnutý zákaz neplatil. */
    @Test fun protichudneVolbySeVylucuji() {
        try {
            Tabulka.zvolCestinu(Tabulka.VYPNUTO); Tabulka.zvolJenCestinu(true)
            assertTrue(Tabulka.jenZHry()); assertEquals(Tabulka.AUTO, Tabulka.volba)
            Tabulka.zvolCestinu(Tabulka.VYPNUTO)
            assertFalse(Tabulka.jenTabulka); assertFalse(Tabulka.jenZHry()); assertEquals(Tabulka.VYPNUTO, Tabulka.volba)
            // Ručně vybraná čeština se zákazem jde dohromady a jeho vypnutí ji nezmění.
            Tabulka.zvolCestinu(soubor); Tabulka.zvolJenCestinu(true); assertEquals(soubor, Tabulka.volba)
            Tabulka.zvolJenCestinu(false); assertEquals(soubor, Tabulka.volba)
            // Uložené z fuki58: obojí naráz. Platí zákaz, který je vidět zaškrtnutý.
            Tabulka.obnovVolby(Tabulka.VYPNUTO, true); assertTrue(Tabulka.jenZHry()); assertEquals(Tabulka.AUTO, Tabulka.volba)
            Tabulka.obnovVolby(Tabulka.VYPNUTO, false); assertFalse(Tabulka.jenZHry()); assertEquals(Tabulka.VYPNUTO, Tabulka.volba)
        } finally { Tabulka.zvolCestinu(Tabulka.AUTO); Tabulka.zvolJenCestinu(false) }
    }

    @Test fun jednopismennaJmena() {
        try {
            Tabulka.volba = soubor
            for (v in listOf("M: No!", "Q: No!")) assertTrue(v, Tabulka.znamaVeta(v))
            assertFalse("tlačítko ovladače", Tabulka.znamaVeta("A: No!"))
        } finally { Tabulka.volba = Tabulka.AUTO }
    }

    @Test fun jenNalezeneRepliky() {
        assertEquals(listOf(0), Tabulka.nalezene(listOf("Bond: Sounds good.", "M: This line is not there at all.")))
        assertEquals(listOf(0, 1), Tabulka.nalezene(listOf("Sounds good.", "Bond: Right.")))
        assertEquals(emptyList<Int>(), Tabulka.nalezene(listOf("Nothing like that in the table.")))
    }

    /** Index z tisíců vět: se dvěma chybami na krajích se najde skoro vždycky a nikdy jiná věta. */
    @Test fun trojiceVeVelkeTabulce() {
        val nahoda = java.util.Random(7)
        val slova = "we you they need want should leave wait open close door train car house money night morning never always under before after help find lost great small quiet follow stay hold break watch listen".split(" ")
        val vety = LinkedHashSet<String>()
        while (vety.size < 5000) vety += (1..5 + nahoda.nextInt(5)).joinToString("") { slova[nahoda.nextInt(slova.size)] }
        val index = Trojice(); vety.forEach(index::pridej)
        val zkouska = vety.shuffled(nahoda).take(500)
        val nasel = zkouska.count { v ->
            val zkomolena = StringBuilder(v).apply { setCharAt(2, 'q'); setCharAt(length - 3, 'q') }.toString()
            v in index.nejblizsi(zkomolena, 4)
        }
        assertTrue("$nasel z 500", nasel >= 495)
        assertEquals(emptyList<String>(), Trojice().nejblizsi("cokoli", 3))
        assertEquals(emptyList<String>(), index.nejblizsi("ab", 3))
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
