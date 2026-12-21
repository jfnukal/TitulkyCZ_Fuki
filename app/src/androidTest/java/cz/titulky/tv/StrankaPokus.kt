package cz.titulky.tv

import android.content.Intent
import android.graphics.*
import android.text.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import org.junit.runner.RunWith
import java.io.*

@RunWith(AndroidJUnit4::class)
class StrankaPokus {
    private val ins = InstrumentationRegistry.getInstrumentation(); private val c = ins.targetContext
    private fun text(cv: Canvas, t: String, x: Float, y: Float, w: Int, vel: Float, barva: Int, pismo: Typeface = Typeface.SERIF, stred: Boolean = false) {
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = vel; color = barva; typeface = pismo }
        val l = StaticLayout.Builder.obtain(t, 0, t.length, p, w).setLineSpacing(0f, 1.15f).setAlignment(if (stred) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL).build()
        cv.save(); cv.translate(x, y); l.draw(cv); cv.restore()
    }
    private val L1 = "The journey took us far beyond the northern hills, where none of the villagers dared to go. We carried bread for nine days and water for four.\n\nOn the third night the fires went out by themselves. Nobody spoke of it in the morning, but I saw how the older men kept looking back."
    private val P1 = "When we came back, the gate was shut and nobody answered our calls until the next morning. The captain wrote only one line about it in his log.\n\nI am leaving this book under the chapel floor. Whoever finds it should know that the lake is not empty."
    private fun obraz(n: String): Bitmap {
        val b = Bitmap.createBitmap(1280, 720, Bitmap.Config.ARGB_8888); val cv = Canvas(b)
        when (n) {
            "kniha", "kniha-drobna" -> { val v = if (n == "kniha") 22f else 17f
                cv.drawColor(Color.rgb(40, 30, 24)); cv.drawRect(120f, 50f, 1160f, 680f, Paint().apply { color = Color.rgb(222, 205, 170) })
                text(cv, "The Chronicle of the North", 120f, 70f, 1040, v * 1.6f, Color.rgb(50, 30, 20), stred = true)
                text(cv, L1, 170f, 140f, 430, v, Color.rgb(50, 35, 25)); text(cv, P1, 680f, 140f, 430, v, Color.rgb(50, 35, 25)) }
            "denik" -> { cv.drawColor(Color.rgb(24, 28, 34)); val s = Typeface.SANS_SERIF; val w = Color.rgb(230, 230, 225)
                text(cv, "JOURNAL", 80f, 40f, 400, 34f, w, s)
                listOf("Lost Letters", "Meet Moneypenny", "Old Debts", "The Lake", "A Quiet Night").forEachIndexed { i, t -> text(cv, t, 80f, 130f + i * 54, 330, 24f, w, s) }
                text(cv, "Lost Letters", 480f, 130f, 700, 30f, w, s)
                text(cv, "Your father hid three letters in the old mill. Search the cellar, the loft and the room behind the wheel. Do not let the miller see you.", 480f, 190f, 700, 22f, w, s)
                text(cv, "Find the first letter\nFind the second letter\nReturn to Anna", 520f, 340f, 600, 22f, w, s) }
            else -> { cv.drawColor(Color.rgb(20, 24, 30)); val s = Typeface.SANS_SERIF
                listOf("Continue" to "", "Load Game" to "", "Subtitles" to "On", "Difficulty" to "Normal", "Camera" to "Inverted", "Back" to "").forEachIndexed { i, (a, h) ->
                    text(cv, a, 200f, 150f + i * 60, 400, 28f, Color.WHITE, s); text(cv, h, 800f, 150f + i * 60, 300, 28f, Color.LTGRAY, s) } }
        }
        val o = ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.JPEG, 45, o)
        return BitmapFactory.decodeByteArray(o.toByteArray(), 0, o.size())
    }
    private fun podej(b: Bitmap) {
        val px = IntArray(b.width * b.height); b.getPixels(px, 0, b.width, 0, 0, b.width, b.height)
        val jas = ByteArray(px.size) { val p = px[it]; ((Color.red(p) * 66 + Color.green(p) * 129 + Color.blue(p) * 25 shr 8) + 16).toByte() }
        for (i in 0 until 100) { RemotePlayService.chciStranku.getAndSet(null)?.let { it(RemotePlayService.Companion.Snimek(jas, b.width, b.height)); return }; Thread.sleep(50) }
        error("nikdo si neřekl o snímek")
    }
    private fun foto(n: String) { val d = File(c.filesDir, "snimky").apply { mkdirs() }; FileOutputStream(File(d, "$n.png")).use { ins.uiAutomation.takeScreenshot().compress(Bitmap.CompressFormat.PNG, 100, it) } }

    @Test fun stranky() {
        val f = File(c.cacheDir, "pokus.tsv"); f.writeText("#hra: Pokus\n" + listOf(
            "The Chronicle of the North" to "Kronika severu", L1.replace("\n\n", " ") to "Cesta nás zavedla daleko za severní kopce, kam se nikdo z vesničanů neodvážil. Nesli jsme chleba na devět dní a vodu na čtyři. Třetí noci ohně samy zhasly. Ráno o tom nikdo nemluvil, ale viděl jsem, jak se starší muži ohlížejí.",
            "Continue" to "Pokračovat", "Load Game" to "Nahrát hru", "Subtitles" to "Titulky", "Back" to "Zpět", "Meet Moneypenny" to "Setkej se s Moneypenny", "Lost Letters" to "Ztracené dopisy").joinToString("\n") { "${it.first}\t${it.second}" })
        Tabulka.nactiSoubor(f); RemotePlayService.bezi = true
        val ven = StringBuilder()
        for (n in listOf("kniha", "kniha-drobna", "denik", "menu")) for (hra in listOf(true, false)) {
            if (!hra && n == "kniha-drobna") continue
            Tabulka.volba = if (hra) "pokus.tsv" else Tabulka.VYPNUTO
            Tabulka.jenTabulka = hra && n == "menu"
            val b = obraz(n)
            FileOutputStream(File(File(c.filesDir, "snimky").apply { mkdirs() }, "hra-$n.png")).use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val a = ins.startActivitySync(Intent(c, StrankaActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            podej(b); Thread.sleep(9000); foto("$n-${if (hra) "cestina" else "online"}")
            val hotovo = java.util.concurrent.CountDownLatch(1)
            val cti = Ctecka(); cti.prectiStranku(Bitmap.createScaledBitmap(b, 2560, 1440, true), { k -> ven.append("== $n\n"); Stranka.odstavce(k) { Ctecka.jeNesmysl(it) }.forEach { ven.append("${if (it.nejiste) "? " else "- "}${it.text}\n") }; hotovo.countDown() }, { hotovo.countDown() })
            hotovo.await(20, java.util.concurrent.TimeUnit.SECONDS)
            ins.runOnMainSync { a.finish() }; ins.waitForIdleSync()
        }
        ven.append(File(c.filesDir, "titulky.log").takeIf { it.exists() }?.readText())
        File(c.filesDir, "snimky/cteni.txt").writeText(ven.toString())
    }
}
