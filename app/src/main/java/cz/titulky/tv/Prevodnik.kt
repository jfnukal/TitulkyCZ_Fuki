package cz.titulky.tv

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipInputStream

/**
 * [Fuki] Převod stažené komunitní češtiny (ZIP nebo jeden soubor) na tabulku překladů „anglicky → česky“.
 *
 * Umí formáty, ve kterých je vedle sebe angličtina i čeština:
 *  - naše tabulka (.tsv / .tsv.gz),
 *  - gettext (.po: msgid / msgstr),
 *  - XLIFF (.xliff / .xlf: source / target),
 *  - CSV / TSV se sloupci angličtiny a češtiny (hlavička en / english / source + cs / cz / czech / target),
 *  - JSON (dvojice en + cs, nebo { "anglická věta": "česká věta" }).
 * Zabalené herní soubory (.rpkg, .pak, .bin…) neumí – ty mají v sobě jen češtinu a každý engine jinak;
 * na ně je potřeba převodník na míru (jako u RDR2).
 *
 * Tabulka zůstává jen v telefonu (pro osobní použití, nešířit dál).
 */
object Prevodnik {

    class Vysledek(val vet: Int, val soubor: String?, val formaty: List<String>, val nezname: List<String>)

    private const val MAX_SOUBOR = 60L * 1024 * 1024

    fun preved(vstup: InputStream, jmeno: String, hra: String, slozka: File): Vysledek {
        val dvojice = LinkedHashMap<String, String>()
        val formaty = LinkedHashSet<String>()
        val nezname = LinkedHashSet<String>()

        fun zpracuj(nazev: String, data: () -> ByteArray?) {
            val n = nazev.lowercase()
            val pripona = when {
                n.endsWith(".tsv.gz") -> "tsv.gz"
                else -> n.substringAfterLast('.', "")
            }
            val pred = dvojice.size
            when (pripona) {
                "tsv.gz" -> data()?.let { tsv(String(GZIPInputStream(ByteArrayInputStream(it)).readBytes(), Charsets.UTF_8), dvojice) }
                "po" -> data()?.let { po(text(it), dvojice) }
                "xliff", "xlf" -> data()?.let { xliff(text(it), dvojice) }
                "csv" -> data()?.let { tabulkaSHlavickou(text(it), ',', dvojice) }
                "tsv" -> data()?.let { val t = text(it); if (!tabulkaSHlavickou(t, '\t', dvojice)) tsv(t, dvojice) }
                "json" -> data()?.let { json(text(it), dvojice) }
                "zip" -> data()?.let { b -> zip(ByteArrayInputStream(b)) { n2, d2 -> zpracuj(n2, d2) } }
                "txt", "md", "url", "html", "htm", "pdf", "jpg", "png", "ini", "cfg", "exe", "dll", "bat", "cmd", "" -> return
                else -> { nezname += ".$pripona"; return }
            }
            if (dvojice.size > pred) formaty += pripona else if (pripona != "zip") nezname += ".$pripona"
        }

        if (jmeno.lowercase().endsWith(".zip")) zip(vstup) { nazev, data -> zpracuj(nazev, data) }
        else { val b = vstup.readBytes(); zpracuj(jmeno) { b } }

        if (dvojice.isEmpty()) return Vysledek(0, null, formaty.toList(), nezname.toList())
        slozka.mkdirs()
        val slug = hra.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifEmpty { "hra" }
        val cil = File(slozka, "komunita_$slug.tsv.gz")
        GZIPOutputStream(cil.outputStream().buffered()).bufferedWriter(Charsets.UTF_8).use { w ->
            w.write("#hra: $hra\n")
            for ((en, cs) in dvojice) w.write("$en\t$cs\n")
        }
        return Vysledek(dvojice.size, cil.name, formaty.toList(), nezname.toList())
    }

    private fun zip(vstup: InputStream, kazdy: (String, () -> ByteArray?) -> Unit) {
        ZipInputStream(vstup.buffered()).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                if (e.isDirectory) continue
                val nazev = e.name.substringAfterLast('/')
                kazdy(nazev) {
                    if (e.size > MAX_SOUBOR) null
                    else runCatching {
                        val out = java.io.ByteArrayOutputStream()
                        val buf = ByteArray(64 * 1024)
                        var celkem = 0L
                        while (true) {
                            val n = z.read(buf); if (n < 0) break
                            celkem += n; if (celkem > MAX_SOUBOR) return@runCatching null
                            out.write(buf, 0, n)
                        }
                        out.toByteArray()
                    }.getOrNull()
                }
            }
        }
    }

    private fun text(b: ByteArray): String {
        val s = String(b, Charsets.UTF_8)
        return if (s.startsWith("﻿")) s.drop(1) else s
    }

    /** Uložit dvojici, jen když to dává smysl (angličtina s písmeny, čeština jiná než angličtina). */
    private fun pridej(en0: String, cs0: String, d: MutableMap<String, String>) {
        val en = en0.replace(Regex("\\s+"), " ").replace(Regex("<[^>]{1,40}>"), "").trim()
        val cs = cs0.replace(Regex("\\s+"), " ").replace(Regex("<[^>]{1,40}>"), "").trim()
        if (en.length < 2 || cs.isEmpty() || en == cs) return
        if (en.none { it.isLetter() } || en.contains('\t') || cs.contains('\t')) return
        if (en !in d) d[en] = cs
    }

    private fun tsv(t: String, d: MutableMap<String, String>) {
        t.lineSequence().forEach { r ->
            if (r.startsWith("#")) return@forEach
            val i = r.indexOf('\t'); if (i > 0) pridej(r.substring(0, i), r.substring(i + 1).substringBefore('\t'), d)
        }
    }

    private fun po(t: String, d: MutableMap<String, String>) {
        var id: StringBuilder? = null; var str: StringBuilder? = null; var kam = 0
        fun hotovo() { if (id != null && str != null) pridej(id.toString(), str.toString(), d); id = null; str = null; kam = 0 }
        fun retezec(r: String) = r.trim().removePrefix("\"").removeSuffix("\"").replace("\\n", " ").replace("\\\"", "\"")
        for (r in t.lineSequence()) {
            val x = r.trim()
            when {
                x.startsWith("msgid ") -> { hotovo(); id = StringBuilder(retezec(x.removePrefix("msgid "))); kam = 1 }
                x.startsWith("msgstr ") -> { str = StringBuilder(retezec(x.removePrefix("msgstr "))); kam = 2 }
                x.startsWith("\"") -> if (kam == 1) id?.append(retezec(x)) else if (kam == 2) str?.append(retezec(x))
                x.isEmpty() -> hotovo()
            }
        }
        hotovo()
    }

    private fun xliff(t: String, d: MutableMap<String, String>) {
        val unit = Regex("<source[^>]*>(.*?)</source>.*?<target[^>]*>(.*?)</target>", setOf(RegexOption.DOT_MATCHES_ALL))
        unit.findAll(t).forEach { m -> pridej(xml(m.groupValues[1]), xml(m.groupValues[2]), d) }
    }

    private fun xml(s: String) = s.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
        .replace("&apos;", "'").replace("&amp;", "&")

    private val EN_SLOUPEC = setOf("en", "en-us", "en_us", "en-gb", "english", "source", "original", "angličtina", "anglicky")
    private val CS_SLOUPEC = setOf("cs", "cz", "cs-cz", "cs_cz", "czech", "target", "translation", "čeština", "cesky", "česky", "cestina")

    /** CSV/TSV s hlavičkou – najde sloupec angličtiny a češtiny. Vrací false, když hlavička nesedí. */
    private fun tabulkaSHlavickou(t: String, odd: Char, d: MutableMap<String, String>): Boolean {
        val radky = csv(t, odd)
        val hlava = radky.firstOrNull()?.map { it.trim().lowercase() } ?: return false
        val en = hlava.indexOfFirst { it in EN_SLOUPEC }
        val cs = hlava.indexOfFirst { it in CS_SLOUPEC }
        if (en < 0 || cs < 0 || en == cs) return false
        radky.drop(1).forEach { r -> if (r.size > maxOf(en, cs)) pridej(r[en], r[cs], d) }
        return true
    }

    private fun csv(t: String, odd: Char): List<List<String>> {
        val vysledek = ArrayList<List<String>>()
        var radek = ArrayList<String>(); val pole = StringBuilder(); var uvoz = false; var i = 0
        while (i < t.length) {
            val c = t[i]
            if (uvoz) {
                if (c == '"') { if (i + 1 < t.length && t[i + 1] == '"') { pole.append('"'); i++ } else uvoz = false }
                else pole.append(c)
            } else when (c) {
                '"' -> uvoz = true
                odd -> { radek.add(pole.toString()); pole.setLength(0) }
                '\n' -> { radek.add(pole.toString()); pole.setLength(0); vysledek.add(radek); radek = ArrayList() }
                '\r' -> {}
                else -> pole.append(c)
            }
            i++
        }
        if (pole.isNotEmpty() || radek.isNotEmpty()) { radek.add(pole.toString()); vysledek.add(radek) }
        return vysledek
    }

    private fun json(t: String, d: MutableMap<String, String>) {
        val koren = runCatching { if (t.trimStart().startsWith("[")) JSONArray(t) else JSONObject(t) }.getOrNull() ?: return
        fun projdi(x: Any?) {
            when (x) {
                is JSONObject -> {
                    val klice = x.keys().asSequence().toList()
                    val en = klice.firstOrNull { it.lowercase() in EN_SLOUPEC }
                    val cs = klice.firstOrNull { it.lowercase() in CS_SLOUPEC }
                    if (en != null && cs != null && x.opt(en) is String && x.opt(cs) is String) {
                        pridej(x.getString(en), x.getString(cs), d); return
                    }
                    for (k in klice) {
                        val v = x.opt(k)
                        // { "anglická věta": "česká věta" } – klíč je věta (mezera), ne ID
                        if (v is String && k.contains(' ') && k.any { it.isLetter() }) pridej(k, v, d) else projdi(v)
                    }
                }
                is JSONArray -> for (i in 0 until x.length()) projdi(x.opt(i))
            }
        }
        projdi(koren)
    }
}
