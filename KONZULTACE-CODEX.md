# Dotaz pro Codex: otázky, menu, nápovědy a knihy

Stav kódu: `fuki10`, verze fuki58 (`f90840e`). Tohle je jen dotaz. Prosím neopravuj, odpověz komentářem v tomhle PR a svá zjištění dolož řádkem. Rozhoduje Fuki.

## Co chce Fuki
> „Pořád přemýšlím, jak zjednodušit nastavení u titulků, aby překládal i otázky, ale i menu, resp. třeba nápovědy, hinty atd. Jak by se dalo třeba u nápovědy hry (nějaký logbook nebo třeba hints, knihy atd.) označit k překladu, nebo že je máš hledat v překladech (klasické knihy a hodně textu v RPG hrách, ne jen konverzace).“

Není programátor. Hraje na Xboxu, telefon čte obraz přes Remote Play, projektor ukazuje češtinu. Ke hrám si nahrává hotovou češtinu (tabulka angličtina → čeština).

## Co už v aplikaci je
Přepínač „Co překládat navíc k dialogům“ (`TelefonActivity.kt`, kolem ř. 770): Nic / Volby odpovědí / Dopisy a SMS / Menu a deník. Čte se žlutý rámeček (`Volby.oblast`), zhruba po 250 ms. Zvlášť je „Nápovědy a úkoly mise“ (`ctiTip`, rohy obrazu).

## Proč to podle mě nestačí (z čtení kódu, ne z telefonu)
1. **Jen jeden režim naráz.** Kdo chce volby i deník, musí přepínat během hry.
2. **Jeden rámeček pro všechno.** Stejná `oblast` platí pro volby, dopisy i menu a pro všechny hry. Posunout jde jen s rozbaleným „Pokročilé“.
3. **Dopis se hledá v tabulce celý jako jedna věta** (`zpracujText` → `Prekladac.preloz`). Tabulka texty nad 300 znaků vůbec nenačte (`Tabulka.nactiSoubor`). Se zapnutým „Jen čeština hry“ se pak dlouhý dopis neukáže vůbec, je to jen v záznamu.
4. **Dvoustrana knihy.** `prectiVolby` nechá z každé výšky jen nejdelší kus, takže druhý sloupec zahodí.
5. **Menu** končí po 14 řádcích. Co není v češtině hry, zůstane anglicky mezi českými řádky.
6. **Dlouhý text na projektor** jde jedním UDP paketem a přijímač má `ByteArray(8192)`.

Pro představu, česká FF7 Remake (28 863 textů po odstranění prázdných): nad 300 znaků jich je 136, mezi 100 a 300 celkem 1 734 a 472 textů nad 100 znaků má víc řádků. Jiné hry můžou být jinak. RPG s knihami jsem neměřil.

## Můj návrh
- **A. Stránka na vyžádání.** V telefonu tlačítko „Přelož, co vidím“. Přečte se jeden celý snímek, rozdělí na sloupce a odstavce a překlad se ukáže **v telefonu** jako stránka k posouvání. Bez rámečku, bez hlídání po 250 ms, na projektoru nic nepřekáží.
- **B. Hledat po odstavcích.** Tabulka by si dlouhé texty držela zvlášť. Každý odstavec: přesná shoda → podobná (trojice z fuki57) → věty uvnitř dlouhého záznamu → jinak online, u „Jen čeština hry“ odstavec anglicky a označený.
- **C. Otázky a volby samy, bez rámečku.** Když jsou aspoň dva řádky pod sebou přesně v češtině hry, je to silnější důkaz než zvýrazněný řádek. Rámeček by zůstal jako záloha pro hry bez češtiny.
- **D. Jedno nastavení** místo dvou skupin: „Jen rozhovory“ / „Rozhovory, volby a nápovědy“. Knihy, deník a menu by řešilo tlačítko A, takže by v nastavení nebyly.
- **E.** Rámeček a volbu D pamatovat zvlášť ke každé hře.

Pořadí, jak bych to stavěl: A s hledáním B, potom C a D, nakonec E.

## Kde se inspirovat
- [RetroArch AI Service](https://docs.libretro.com/guides/ai-service/): stisk → snímek → překlad, dalším stiskem zmizí. Stejný princip jako A.
- [Universal Game Translator](https://www.codedojo.com/?cat=13): podle rozložení rozhoduje, co je dialog a co překládat po řádcích.
- [Genshin-Subtitles](https://deepwiki.com/qew21/Genshin-Subtitles/2.3-text-matching-and-translation-system): hledání čteného textu ve velkém slovníku hry přes n-gramy a Levenshteina, tedy podobně jako fuki57.

Licence jsem neověřoval, kód z nich nepřebírat.

## Otázky
1. Sedí body 1 až 6? Co jsem v kódu přehlédl nebo popsal špatně?
2. Je lepší A (tlačítko, překlad v telefonu), nebo bys stránku knihy poznával sám a ukazoval ji na projektoru? Kde by A selhalo?
3. Jak z výsledku ML Kitu spolehlivě složit sloupce a odstavce? Stačí `textBlocks`, nebo vlastní geometrie jako ve `VyberTitulku`?
4. Jak rozdělit dlouhý záznam na části, když angličtina a čeština nemají stejný počet vět nebo řádků? Kdy je lepší ukázat celý český záznam než úsek?
5. Bod C: jak nepustit do voleb inventář, loga a nápisy ve scéně, které jsou v češtině hry taky?
6. Krátká slova v menu („Right“, „Back“, „Save“) mají v tabulce často jiný význam z rozhovoru a při načítání vyhrává první výskyt. Jde to poznat z tabulky samotné, nebo je potřeba původ textu v dalším sloupci?
7. Co z návrhu bys vyškrtl, aby první verze byla malá a šla ověřit za jeden večer hraní?
