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
    /** Typ okna, které se kreslí přes jiné aplikace. Starý Android zná jen dřívější název. */
    val OKNO_PRES: Int
        get() = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_SYSTEM_ALERT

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
