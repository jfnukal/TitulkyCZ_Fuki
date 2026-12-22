package cz.titulky.tv

import cz.titulky.tv.VysledekStranky.Odkud
import org.junit.Assert.*
import org.junit.Test

class VysledekStrankyTest {
    private val original = "Klepnutím na odstavec ukážeš originál."
    private fun stav(zeHry: Int, cestina: Boolean, vararg v: Odkud?) = VysledekStranky(zeHry, v.size, cestina).apply { v.forEach(::pridej) }.stav()

    @Test fun neuspechSeNepocitaJakoPreklad() {
        assertEquals("Z češtiny hry: 1. Nepřeloženo: 1. $original", stav(1, true, null))
        assertEquals("Z češtiny hry: 1. Přeloženo online: 2. Nepřeloženo: 1. $original", stav(1, true, Odkud.ONLINE, null, Odkud.ONLINE))
        assertEquals("nic přeloženého, není na co klepat", "Nepřeloženo: 2. Češtinu téhle hry nemám.", stav(0, false, null, null))
    }

    @Test fun dokudSePrekladaNicNeslibuje() {
        val v = VysledekStranky(1, 2, true)
        assertEquals("Z češtiny hry: 1. Zbytek překládám…", v.stav())
        v.pridej(Odkud.ONLINE); assertFalse(v.hotovo); assertFalse(v.stav().contains("online"))
        v.pridej(null); assertTrue(v.hotovo)
        assertEquals("Z češtiny hry: 1. Přeloženo online: 1. Nepřeloženo: 1. $original", v.stav())
        assertEquals("Překládám…", VysledekStranky(0, 3, false).stav())
    }

    @Test fun kdoPrelozilOdstavecPoKusech() {
        assertEquals(Odkud.ONLINE, VysledekStranky.odkud(listOf("Google", "paměť"))); assertEquals(Odkud.TELEFON, VysledekStranky.odkud(listOf("tv", "tv")))
        assertEquals("jeden kus z telefonu neznamená, že je bez internetu celý", Odkud.OBOJI, VysledekStranky.odkud(listOf("Google", "tv")))
        assertEquals("Přeložil telefon bez internetu: 1. Zčásti online, zčásti telefon: 1. Češtinu téhle hry nemám. $original", stav(0, false, Odkud.TELEFON, Odkud.OBOJI))
    }

    @Test fun beznePripady() {
        assertEquals("Všechno je z češtiny hry. $original", stav(3, true))
        assertEquals("Přeloženo online, češtinu téhle hry nemám. $original", stav(0, false, Odkud.ONLINE, Odkud.ONLINE))
        assertEquals("Přeloženo online: 1. $original", stav(0, true, Odkud.ONLINE))
    }
}
