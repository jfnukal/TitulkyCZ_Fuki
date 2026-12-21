package cz.titulky.tv

import android.app.Application
import android.os.Build
import java.security.KeyStore
import java.security.cert.CertificateException
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

/**
 * [Fuki] Android 6 a 7 neznají novější kořenové certifikáty. Stahování aktualizace z GitHubu na nich končilo chybou
 * „Trust anchor for certification path not found“. Aplikace si proto ty kořeny nese s sebou (res/raw/koreny.pem,
 * stejný soubor jako ve Fuki Kinu) a přidá je k těm, které zná systém. Kontrola certifikátu se nevypíná, důvěra se
 * jen rozšíří o známé veřejné kořeny (Let's Encrypt, Sectigo, DigiCert, Google).
 */
object Koreny {
    private val CERTIFIKAT = Regex("-----BEGIN CERTIFICATE-----.*?-----END CERTIFICATE-----", RegexOption.DOT_MATCHES_ALL)

    /** Správce, který věří jen kořenům z [pem]. */
    internal fun vlastni(pem: String): X509TrustManager = spravce(KeyStore.getInstance(KeyStore.getDefaultType()).apply {
        load(null, null)
        val f = CertificateFactory.getInstance("X.509")
        CERTIFIKAT.findAll(pem).forEachIndexed { i, m -> setCertificateEntry("koren$i", f.generateCertificate(m.value.byteInputStream())) }
    })

    private fun spravce(u: KeyStore?): X509TrustManager =
        TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).run {
            init(u)
            trustManagers.filterIsInstance<X509TrustManager>().first()
        }

    /** Spojení, která věří systému a k tomu kořenům z [pem]. */
    internal fun tovarna(pem: String): SSLSocketFactory = SSLContext.getInstance("TLS").run {
        init(null, arrayOf(Spojeny(spravce(null), vlastni(pem))), null)
        socketFactory
    }

    /** Od téhle chvíle zná přidané kořeny každé zabezpečené spojení aplikace. Na Androidu 8 a novějším se nic nemění. */
    fun pridej(a: Application) {
        if (Build.VERSION.SDK_INT >= 26) return
        runCatching {
            val pem = a.resources.openRawResource(R.raw.koreny).bufferedReader().use { it.readText() }
            HttpsURLConnection.setDefaultSSLSocketFactory(tovarna(pem))
        }.onFailure { android.util.Log.w("TitulkyCZ", "Kořenové certifikáty se nepřidaly: ${it.javaClass.simpleName}") }
    }

    private class Spojeny(val a: X509TrustManager, val b: X509TrustManager) : X509TrustManager {
        override fun checkClientTrusted(c: Array<X509Certificate>, t: String) = throw CertificateException("Nepoužívá se")
        override fun checkServerTrusted(c: Array<X509Certificate>, t: String) =
            try { a.checkServerTrusted(c, t) } catch (e: CertificateException) { b.checkServerTrusted(c, t) }
        override fun getAcceptedIssuers(): Array<X509Certificate> = a.acceptedIssuers + b.acceptedIssuers
    }
}

/** [Fuki] Jediný úkol: přidat kořenové certifikáty dřív, než se aplikace poprvé připojí. */
class Aplikace : Application() {
    override fun onCreate() { super.onCreate(); Koreny.pridej(this) }
}
