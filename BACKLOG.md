# Backlog TitulkyCZ_Fuki

- **Slovenština** jako jazyk překladu (texty `sk` v Texty.kt už existují; zapnout v `MainActivity.AKTIVNI_JAZYKY`).
- Další jazyky (de, pl, fr, es, it) – zatím jen „Připravujeme“.
- **PlayStation (PS5)** – deaktivováno vypínačem `PS5_ZAPNUTO` v RemotePlay.kt (false). Kód (`ukazPripojeni`, `ukazPsn`, Chiaki) zůstává; zapnutí = true + vrátit dlaždici do UI.

## Nápad: překládat i knihy, deník, nápovědy a menu (Fuki 21. 12. 2026)
Jen zapsáno, nic se podle toho zatím nedělá. Fuki: zjednodušit nastavení, aby se překládaly i otázky, nabídky a nápovědy, a u RPG her s hodně textem (knihy, deník, hinty) umět označit, co přeložit nebo co hledat v češtině hry.
- **Místo dalších přepínačů jeden výběr „Co překládat“**: Jen rozhovory / Rozhovory a nápovědy / Všechno.
- **„Přelož, co vidím“**: tlačítko v telefonu. Jednou se přečte celý obraz, překlad se ukáže v telefonu jako stránka k listování a hra se titulky nezakryje. Hodí se na knihy a deník, kde text stojí a nespěchá.
- **Čeština hry nejdřív**: dlouhý text rozdělit na odstavce a hledat v tabulce. Tabulka dnes zahazuje texty přes 300 písmen (deník, popisy), pro tohle by je musela držet zvlášť.
- **Poznat sám**: hodně řádků, které se nehýbou, = stránka knihy, ne titulek. Nabídnout překlad, neukazovat ho sám.
- **Zapamatovat místo**: oblast označená v telefonu (deník, okno s nápovědou) se uloží k té hře.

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

## Komunitní čeština – převodníky pro herní enginy
- Hotovo ve fuki50: obecné formáty (.po, .xliff, .csv, .json, .tsv). Dál: převodníky pro zabalená data (IOI Glacier .rpkg – 007/Hitman, RAGE – RDR2…), stahování ZIPu přímo v aplikaci.
