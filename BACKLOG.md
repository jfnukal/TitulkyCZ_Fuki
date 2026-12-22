# Backlog TitulkyCZ_Fuki

- **Slovenština** jako jazyk překladu (texty `sk` v Texty.kt už existují; zapnout v `MainActivity.AKTIVNI_JAZYKY`).
- Další jazyky (de, pl, fr, es, it) – zatím jen „Připravujeme“.
- **PlayStation (PS5)** – deaktivováno vypínačem `PS5_ZAPNUTO` v RemotePlay.kt (false). Kód (`ukazPripojeni`, `ukazPsn`, Chiaki) zůstává; zapnutí = true + vrátit dlaždici do UI.

## Otázky, menu, nápovědy a knihy (Fuki 21. 12. 2026)
Tlačítko „Přeložit stránku“ je ve fuki59. Porada s Codexem je v PR #7. Odloženo, dokud se tlačítko nevyzkouší ve hře:
- **Volby odpovědí bez rámečku.** Dvě věty z češtiny hry nestačí, inventář vypadá stejně. Potřeba i signál výběru (tlačítka ovladače, přesun zvýraznění).
- **Jedno nastavení** „Jen rozhovory / Rozhovory, volby a nápovědy“ místo dvou skupin.
- **Rámeček a volby zvlášť ke každé hře.**
- **Úryvek uprostřed dlouhého záznamu.** Kniha, která se ve hře posouvá, je na obrazovce jen kouskem. Dnes se najde jen celý záznam nebo celé odstavce.
- **Kontext u krátkých slov** („Right“ = Vpravo i Správně): třetí sloupec v tabulce, převodník ho zatím zahazuje.

## Drobnosti z kontroly fuki59 (Codex 22. 12. 2026, PR #8)
Nastanou jen při změně češtiny nebo režimu uprostřed repliky ve stejné hře:
- **Další replika může převzít začátek předchozí věty.** `SpojeniVety.znovu()` vrátí první kus věty, i když se místo druhého kusu přečte už jiný titulek („We need to where is he?“). Vracet ho jen tehdy, když nové čtení odpovídá původnímu druhému kusu nebo jeho opravě.
- **Hlas může vynechat novou shodnou repliku.** Příznak `hlasZnovu` přežije zmizení titulku. Zrušit ho, když titulek zmizí nebo vyprší čekání na nové čtení.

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
