package cz.titulky.tv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Kořenové certifikáty, které si aplikace nese pro Android 6 a 7. */
class KorenyTest {
    private val pem = File("src/main/res/raw/koreny.pem").readText()

    @Test fun souborSeNacteCely() {
        val jmena = Koreny.vlastni(pem).acceptedIssuers.map { it.subjectX500Principal.name }
        assertEquals(jmena.toString(), 13, jmena.size)
        // Bez těchhle Android 6 nestáhne aktualizaci z GitHubu ani nic za Let's Encrypt.
        for (k in listOf("ISRG Root X1", "Sectigo Public Server Authentication Root E46", "USERTrust ECC Certification Authority", "DigiCert Global Root G2"))
            assertTrue("chybí $k", jmena.any { "CN=$k" in it })
        // Žádný nesmí být prošlý (jinak by ho Android odmítl a chyba by se vrátila).
        for (c in Koreny.vlastni(pem).acceptedIssuers) c.checkValidity()
    }

    @Test fun spojeniSeSestavi() = assertNotNull(Koreny.tovarna(pem))
}
