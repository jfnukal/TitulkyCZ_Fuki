package cz.titulky.tv

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * [Fuki] Rozpoznání, jestli právě mluví žena nebo muž – podle výšky hlasu ve zvuku z Xboxu.
 *
 * Zvuk se nepřehrává (reproduktor je ztlumený), jen se z něj počítá základní frekvence hlasu
 * (autokorelace, okno 40 ms, 16 kHz). Mužský hlas je typicky 85–155 Hz, ženský 165–255 Hz.
 * Hudba a efekty to mohou zmást – výsledek je jen nápověda pro AI („pravděpodobně mluví žena“).
 */
object HlasMluvciho : org.webrtc.AudioTrackSink {
    const val PREF_ZAP = "rodPodleHlasu"
    fun zapnuto(c: android.content.Context) =
        c.getSharedPreferences("gamelingo", android.content.Context.MODE_PRIVATE).getBoolean(PREF_ZAP, true)

    private const val FS = 16000
    private const val OKNO = 640 // 40 ms
    private val buf = FloatArray(OKNO)
    private var plneni = 0
    private var zbytek = 0f
    private var podvzorkovat = 3

    /** (čas, frekvence Hz) znělých oken za poslední ~4 s */
    private val historie = ArrayDeque<Pair<Long, Float>>()
    @Volatile var posledniData = 0L
        private set

    override fun onData(audioData: ByteBuffer, bitsPerSample: Int, sampleRate: Int,
                        numberOfChannels: Int, numberOfFrames: Int, absoluteCaptureTimestampMs: Long) {
        if (bitsPerSample != 16 || numberOfChannels < 1) return
        posledniData = System.currentTimeMillis()
        podvzorkovat = (sampleRate / FS).coerceAtLeast(1)
        val b = audioData.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        var f = 0
        while (f < numberOfFrames) {
            // průměr kanálů → mono, zároveň podvzorkovat na ~16 kHz
            var s = 0f
            for (k in 0 until numberOfChannels) {
                val i = (f * numberOfChannels + k) * 2
                if (i + 1 >= b.limit()) return
                s += b.getShort(i).toFloat()
            }
            zbytek += s / numberOfChannels
            if ((f + 1) % podvzorkovat == 0) {
                buf[plneni++] = zbytek / podvzorkovat / 32768f
                zbytek = 0f
                if (plneni == OKNO) { analyzuj(); plneni = 0 }
            }
            f++
        }
    }

    private fun analyzuj() {
        // energie – ticho přeskočit
        var e = 0f
        for (v in buf) e += v * v
        if (e / OKNO < 1e-4f) return
        // normovaná autokorelace v rozsahu 75–320 Hz
        val fs = 48000f / podvzorkovat
        val minLag = (fs / 320f).toInt()
        val maxLag = (fs / 75f).toInt().coerceAtMost(OKNO - 1)
        var nejLag = 0; var nej = 0f
        for (lag in minLag..maxLag) {
            var r = 0f; var e1 = 0f; var e2 = 0f
            var i = 0
            val n = OKNO - lag
            while (i < n) { val a = buf[i]; val c = buf[i + lag]; r += a * c; e1 += a * a; e2 += c * c; i += 2 }
            val k = r / kotlin.math.sqrt(e1 * e2 + 1e-9f)
            if (k > nej) { nej = k; nejLag = lag }
        }
        // jen zřetelně periodický zvuk (hlas), ne šum nebo hudební směs
        if (nej < 0.55f || nejLag == 0) return
        val hz = fs / nejLag
        val ted = System.currentTimeMillis()
        synchronized(historie) {
            historie.addLast(ted to hz)
            while (historie.isNotEmpty() && ted - historie.first().first > 4000) historie.removeFirst()
        }
    }

    /**
     * Odhad za posledních [msZpet] ms: "žena", "muž" nebo null (nejisté / málo hlasu).
     * Medián frekvence znělých oken; potřebuje aspoň 8 oken (~0,3 s řeči).
     */
    fun odhad(msZpet: Long = 2500): Pair<String, Int>? {
        val ted = System.currentTimeMillis()
        val f = synchronized(historie) { historie.filter { ted - it.first <= msZpet }.map { it.second } }.sorted()
        if (f.size < 8) return null
        val med = f[f.size / 2]
        return when {
            med >= 175f -> "žena" to med.toInt()
            med <= 150f -> "muž" to med.toInt()
            else -> null
        }
    }

    fun vymaz() { synchronized(historie) { historie.clear() }; plneni = 0 }
}
