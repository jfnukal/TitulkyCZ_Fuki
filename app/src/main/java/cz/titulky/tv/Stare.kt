package cz.titulky.tv

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.WindowManager

/**
 * [Fuki] Aby tatáž aplikace běžela i na Androidu 6 a 7 (projektor Xiaomi má Android 6.0.1).
 * Na Androidu 8 a novějším dělá všechno přesně jako dřív.
 */
object Stare {
    /**
     * Typ okna, které se kreslí přes jiné aplikace.
     * Android 6 a 7.0: okno typu „toast“. Nepotřebuje povolení „zobrazení přes jiné aplikace“, na které televize
     * a projektory s tak starým Androidem často ani nemají obrazovku v nastavení. Od 7.1 už to Android nedovolí.
     */
    val OKNO_PRES: Int
        get() = when {
            Build.VERSION.SDK_INT >= 26 -> WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            Build.VERSION.SDK_INT <= 24 -> @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_TOAST
            else -> @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_SYSTEM_ALERT
        }

    /** Smí aplikace kreslit přes jiné? Na Androidu 6 a 7.0 vždycky (viz [OKNO_PRES]), jinak rozhoduje povolení. */
    fun smiPres(c: Context): Boolean = Build.VERSION.SDK_INT <= 24 || android.provider.Settings.canDrawOverlays(c)

    /** Spuštění služby, která pak sama přejde do popředí. Starý Android na to nemá zvláštní volání. */
    fun sluzba(c: Context, i: Intent) {
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i) else c.startService(i)
    }

    /** Oznámení pro službu v popředí. Kanály oznámení jsou až od Androidu 8. */
    fun oznameni(c: Context, kanal: String, jmeno: String): Notification.Builder =
        if (Build.VERSION.SDK_INT >= 26) {
            c.getSystemService(NotificationManager::class.java)
                .createNotificationChannel(NotificationChannel(kanal, jmeno, NotificationManager.IMPORTANCE_LOW))
            Notification.Builder(c, kanal)
        } else @Suppress("DEPRECATION") Notification.Builder(c)
}
