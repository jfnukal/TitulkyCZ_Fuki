package cz.titulky.tv

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * [Fuki] „Přeložit stránku“: jeden snímek celé hry se přečte a čeština se ukáže tady v telefonu jako stránka
 * k posouvání. Titulky mezitím běží dál, na projektor odsud nic nejde.
 */
class StrankaActivity : Activity() {
    companion object {
        /** Výsledek: člověk si chce vybrat češtinu hry (seznam má TelefonActivity). */
        const val VYBRAT_CESTINU = RESULT_FIRST_USER
        private const val CEKANI_MS = 4_000L
        /** U odstavce jen tam, kde se míchá s češtinou hry. Jinak to stojí jednou nahoře. */
        private const val ONLINE = "Přeloženo online"
        private val CASTI = listOf("Celá", "Vlevo", "Vpravo")
    }

    private val ui = Handler(Looper.getMainLooper())
    private val prace = java.util.concurrent.Executors.newSingleThreadExecutor()
    private val linaCtecka = lazy { Ctecka() }
    private val ctecka by linaCtecka
    private val linyPrekladac = lazy { Prekladac(this, Nastaveni(this).jazykNeboCs) }
    private val prekladac by linyPrekladac

    /** Číslo posledního stisku. Co doběhne pozdě ke staršímu, se zahodí, ať nepřepíše novou stránku. */
    private var pokus = 0
    private var cast = 0
    private var obraz: Bitmap? = null
    /** Moje čekající žádost o snímek. Rušit se smí jen vlastní: okno otevřené hned po zavření tohohle už může mít svou. */
    private var zadost: ((Result<Snimek>) -> Unit)? = null

    private lateinit var stav: TextView
    private lateinit var obsah: LinearLayout
    private lateinit var posuv: ScrollView
    private lateinit var volby: List<TextView>

    private fun dp(x: Int) = Metro.dp(this, x.toFloat())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        cast = savedInstanceState?.getInt("cast") ?: 0
        postav()
        sejmi()
    }

    override fun onSaveInstanceState(outState: Bundle) { super.onSaveInstanceState(outState); outState.putInt("cast", cast) }

    override fun onDestroy() {
        pokus++
        zrusZadost()
        prace.shutdown()
        if (linaCtecka.isInitialized()) runCatching { ctecka.zavri() }
        if (linyPrekladac.isInitialized()) runCatching { prekladac.zavri() }
        super.onDestroy()
    }

    /** Vrátí true, když ještě čekala (snímek nepřišel). */
    private fun zrusZadost(): Boolean = zadost.let { zadost = null; it != null && RemotePlayService.stranka.zrus(it) }

    private fun tlacitko(popis: String, akce: () -> Unit) = Metro.text(this, popis, 14f, Color.WHITE, 600).apply {
        gravity = Gravity.CENTER
        background = Metro.pozadi(Metro.MODRA, Metro.MODRA_VYBER)
        setPadding(dp(14), dp(12), dp(14), dp(12))
        isFocusable = true
        setOnClickListener { akce() }
    }

    private fun postav() {
        volby = CASTI.mapIndexed { i, n -> tlacitko(n) { if (cast != i) { cast = i; obnovVolby(); obraz?.let { precti(it, ++pokus) } } } }
        val radek = Metro.radek(this).apply {
            for ((i, v) in volby.withIndex()) addView(v, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { if (i > 0) leftMargin = dp(4) })
        }
        stav = Metro.text(this, "", 13f, Metro.TEXT_NA_MODRE).apply { setPadding(0, dp(10), 0, dp(6)); setLineSpacing(0f, 1.2f) }
        obsah = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(4), 0, dp(24)) }
        posuv = ScrollView(this).apply { addView(obsah) }
        val sirka = ViewGroup.LayoutParams.MATCH_PARENT; val vyska = ViewGroup.LayoutParams.WRAP_CONTENT
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Metro.POZADI)
            setPadding(dp(16), dp(12), dp(16), 0)
            addView(Metro.radek(this@StrankaActivity).apply {
                addView(tlacitko("Zpět") { finish() })
                addView(tlacitko("Sejmout znovu") { sejmi() }, LinearLayout.LayoutParams(0, vyska, 1f).apply { leftMargin = dp(4) })
            }, LinearLayout.LayoutParams(sirka, vyska))
            addView(radek, LinearLayout.LayoutParams(sirka, vyska).apply { topMargin = dp(4) })
            addView(stav, LinearLayout.LayoutParams(sirka, vyska))
            addView(posuv, LinearLayout.LayoutParams(sirka, 0, 1f))
        })
        obnovVolby()
    }

    private fun obnovVolby() {
        for ((i, v) in volby.withIndex()) {
            v.background = if (i == cast) Metro.pozadi(Metro.MODRA_VYBER, Metro.MODRA_VYBER) else Metro.pozadi(Metro.SEDA_DLAZDICE, Metro.SEDA_VYBER)
            v.setTextColor(if (i == cast) Color.WHITE else Metro.TEXT)
        }
    }

    // ---------------------------------------------------------------- snímek a čtení

    private fun sejmi() {
        val cislo = ++pokus
        // Starou stránku zapomenout: přepnutí Vlevo/Vpravo při čekání by ji přečetlo znovu a nový snímek by se zahodil.
        obraz = null
        obsah.removeAllViews()
        if (!RemotePlayService.bezi) { stav.text = "Telefon teď nemá obraz ze hry. Počkej, až se připojí, a dej Sejmout znovu."; return }
        stav.text = "Čtu obrazovku hry…"
        val z = { v: Result<Snimek> ->
            naPozadi(cislo) {
                val s = v.getOrThrow()
                val px = IntArray(s.jas.size) { val j = s.jas[it].toInt() and 0xFF; (0xFF shl 24) or (j shl 16) or (j shl 8) or j }
                val b = Bitmap.createBitmap(px, s.sirka, s.vyska, Bitmap.Config.ARGB_8888)
                ui.post { if (cislo == pokus) { obraz = b; precti(b, cislo) } }
            }
        }
        zadost = z
        RemotePlayService.stranka.objednej(z)
        ui.postDelayed({
            if (cislo == pokus && zrusZadost())
                stav.text = "Ze hry nepřišel obraz. Zkontroluj spojení s konzolí a dej Sejmout znovu."
        }, CEKANI_MS)
    }

    /** Práce mimo hlavní vlákno. Cokoli selže, řekne se na stránce: okno nesmí zůstat na „Čtu obrazovku hry…“ ani spadnout. */
    private fun naPozadi(cislo: Int, prace: () -> Unit) {
        runCatching { this.prace.execute { runCatching(prace).onFailure { e ->
            zapis("[CHYBA stránka: ${e.javaClass.simpleName} ${e.message}]")
            ui.post { if (cislo == pokus) stav.text = "Obraz ze hry se nepodařilo zpracovat. Dej Sejmout znovu." }
        } } }
    }

    private fun precti(b: Bitmap, cislo: Int) {
        obsah.removeAllViews()
        stav.text = "Čtu obrazovku hry…"
        val zacatek = System.currentTimeMillis()
        val pul = b.width / 2
        val vyrez = when (cast) { 1 -> Bitmap.createBitmap(b, 0, 0, pul, b.height); 2 -> Bitmap.createBitmap(b, pul, 0, b.width - pul, b.height); else -> b }
        naPozadi(cislo) {
            // 2× zvětšit: knihy a deník mívají drobné písmo
            val velky = runCatching { Bitmap.createScaledBitmap(vyrez, vyrez.width * 2, vyrez.height * 2, true) }.getOrDefault(vyrez)
            ctecka.prectiStranku(velky, { kusy ->
                if (cislo != pokus || prace.isShutdown) return@prectiStranku
                val cteni = System.currentTimeMillis() - zacatek
                naPozadi(cislo) {
                    val odstavce = Stranka.odstavce(kusy) { Ctecka.jeNesmysl(it) }
                    val zeHry = Tabulka.maTabulkuHry()
                    val dily = if (zeHry) Stranka.prelozZeHry(odstavce, Tabulka::najdiNaStrance) else odstavce.map { Stranka.Dil(it.text, null, it.nejiste) }
                    ui.post { if (cislo == pokus) ukaz(dily, zeHry, cislo, cteni, System.currentTimeMillis() - zacatek) }
                }
            }, { e -> if (cislo == pokus) stav.text = "Obrazovku se nepodařilo přečíst ($e). Dej Sejmout znovu." })
        }
    }

    // ---------------------------------------------------------------- stránka

    private fun ukaz(dily: List<Stranka.Dil>, zeHry: Boolean, cislo: Int, cteni: Long, celkem: Long) {
        val jenHra = Tabulka.jenZHry()
        val chybi = dily.count { it.cesky == null }
        zapis("[stránka ${CASTI[cast]}: čtení $cteni ms, celkem $celkem ms, dílů ${dily.size}, z češtiny hry ${dily.size - chybi}, " +
            "${if (jenHra) "nenalezeno" else "online"} $chybi, nejistých ${dily.count { it.nejiste }}]")
        obsah.removeAllViews()
        posuv.scrollTo(0, 0)
        if (dily.isEmpty()) stav.text = "Na obrazovce jsem nenašel žádný text."
        else if (jenHra && !zeHry) {
            stav.text = "Máš zapnuté „Jen čeština hry“, ale nevím, kterou češtinu použít. Nic neposílám online."
            obsah.addView(tlacitko("Vybrat češtinu hry") { setResult(VYBRAT_CESTINU); finish() })
        } else stav.text = popisStavu(dily.size - chybi, chybi, jenHra, zeHry)

        var zbyva = 0; var nejde = 0
        for (d in dily) {
            val v = Odstavec(d)
            obsah.addView(v, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) })
            if (d.cesky != null) { v.preklad(d.cesky, null); continue }
            if (jenHra) { v.preklad(null, null); continue }
            v.preklad(null, "Překládám…")
            zbyva++
            prelozOnline(d.puvodni) { cs, odkud ->
                if (cislo != pokus) return@prelozOnline
                if (cs == null) { nejde++; v.preklad(null, "Nepodařilo se přeložit") } else v.preklad(cs, odkud.takeUnless { it == ONLINE && !zeHry })
                if (--zbyva == 0 && nejde > 0) stav.text = popisStavu(dily.size - chybi, chybi, false, zeHry) + " Nepřeloženo: $nejde."
            }
        }
        obraz?.let { b ->
            obsah.addView(Metro.text(this, "Snímek, ze kterého se četlo", 12f, Metro.OBRYS).apply { setPadding(0, dp(28), 0, dp(6)) })
            obsah.addView(ImageView(this).apply { setImageBitmap(b); adjustViewBounds = true; scaleType = ImageView.ScaleType.FIT_CENTER })
        }
    }

    private fun popisStavu(zeHry: Int, ostatni: Int, jenHra: Boolean, maCestinu: Boolean) = when {
        jenHra && ostatni == 0 -> "Všechno je z češtiny hry."
        jenHra -> "Z češtiny hry: $zeHry. V ní chybí: $ostatni, to zůstalo anglicky."
        !maCestinu -> "Přeloženo online, češtinu téhle hry nemám. Klepnutím na odstavec ukážeš originál."
        ostatni == 0 -> "Všechno je z češtiny hry. Klepnutím na odstavec ukážeš originál."
        else -> "Z češtiny hry: $zeHry. Přeloženo online: $ostatni. Klepnutím na odstavec ukážeš originál."
    }

    /** Dlouhý odstavec po kusech. [hotovo] dostane null, když se nepovedl kterýkoli z nich. */
    private fun prelozOnline(text: String, hotovo: (String?, String) -> Unit) {
        val kousky = Stranka.kousky(text)
        val casti = arrayOfNulls<String>(kousky.size)
        var zbyva = kousky.size; var chyba = false; var vTelefonu = false
        fun dalsi() { if (--zbyva == 0) hotovo(if (chyba) null else casti.joinToString(" "), if (vTelefonu) "Přeložil telefon, bez internetu" else ONLINE) }
        for ((i, k) in kousky.withIndex()) prekladac.prelozMimoTabulku(k,
            { cs -> if (prekladac.zdroj == "tv") vTelefonu = true; casti[i] = cs; if (cs.isBlank()) chyba = true; dalsi() },
            { chyba = true; dalsi() })
    }

    /** Jeden kus stránky: čeština, klepnutím originál. Krátká slova z menu mají originál vidět pořád („Vpravo“ × „Správně“). */
    private inner class Odstavec(private val d: Stranka.Dil) : LinearLayout(this@StrankaActivity) {
        private val hlavni = Metro.text(context, d.puvodni, 18f, Metro.TEXT).apply { setLineSpacing(0f, 1.3f) }
        private val original = Metro.text(context, d.puvodni, 14f, Metro.OBRYS).apply { setLineSpacing(0f, 1.25f); setPadding(0, dp(4), 0, 0); visibility = View.GONE }
        private val znacka = Metro.text(context, "", 12f, Metro.ZLUTA).apply { setPadding(0, dp(4), 0, 0) }
        private var maPreklad = false

        init {
            orientation = VERTICAL
            addView(hlavni); addView(original); addView(znacka)
            setOnClickListener { if (maPreklad) original.visibility = if (original.visibility == View.VISIBLE) View.GONE else View.VISIBLE }
        }

        fun preklad(cs: String?, poznamka: String?) {
            maPreklad = cs != null
            hlavni.text = cs ?: d.puvodni
            hlavni.setTextColor(if (cs != null) Metro.TEXT else Metro.OBRYS)
            if (cs != null && d.puvodni.split(' ').size <= 2) original.visibility = View.VISIBLE
            val z = listOfNotNull(poznamka, if (d.nejiste) "Písmo se četlo špatně, text může být zkomolený" else null)
            znacka.text = z.joinToString(". ")
            znacka.visibility = if (z.isEmpty()) View.GONE else View.VISIBLE
        }
    }

    private fun zapis(radek: String) = runCatching {
        val cas = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date())
        java.io.File(filesDir, "titulky.log").appendText("$cas $radek\n")
    }
}
