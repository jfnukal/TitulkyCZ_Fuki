# Backlog TitulkyCZ_Fuki

- **Slovenština** jako jazyk překladu (texty `sk` v Texty.kt už existují; zapnout v `MainActivity.AKTIVNI_JAZYKY`).
- Další jazyky (de, pl, fr, es, it) – zatím jen „Připravujeme“.
- **PlayStation (PS5)** – deaktivováno vypínačem `PS5_ZAPNUTO` v RemotePlay.kt (false). Kód (`ukazPripojeni`, `ukazPsn`, Chiaki) zůstává; zapnutí = true + vrátit dlaždici do UI.

## Nápady (15. 11. 2026)
- Česky nahlas: hotovo ve fuki19. Dál zvážit různé hlasy pro muže / ženy podle profilu hry.
- **Oprava překladu jedním dotykem** – podržet titulek v telefonu, napsat správně, uložit do osobní tabulky hry.
- **Historie titulků v telefonu** – posledních ~50 vět, klepnutím i anglický originál.
- **Dvojjazyčné titulky** – malým anglický originál nad českým (učení angličtiny).
- **Profily vzhledu podle hry** – poloha / velikost titulků zvlášť pro každou hru, přepínat podle hry z Xboxu.
- Doba zobrazení titulků nastavitelná i na TV (teď jen v telefonu).

## Z PlayCaption 0.21–0.22 zatím nepřevzato
- **Příběhový režim** (čtecí fronta + SkladaniVet – skládání nedokončených vět přes více titulků). Zvážit pro AI a hlas.
- **Přijímače pro LG (webOS) a Samsung (Tizen)** – titulky z telefonu na ne-Android TV.
- Opravy PS5 (zasekávání, dvojitý zvuk) – až se PS5 zapne.

## Komunitní čeština jako tabulka (příští verze, „přílepek“)
- Když se najde komunitní čeština (lokalizace.net, prekladyher.eu, cestiny.cz): nabídnout stažení ZIPu v telefonu.
- Známý formát → telefon ho sám převede do tabulky (jen pro sebe, nešířit); neznámý → hláška „pošli soubor Claudovi“.
- Případně jednotný JSON / TSV formát tabulky, do kterého se každá čeština převede.
