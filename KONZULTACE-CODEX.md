# Konzultace pro Codex: vynechané věty a rychlost titulků

Fuki chce radu od Codexu (nebo kohokoli dalšího): **co se dá udělat pro to, aby titulky nevynechávaly věty a byly rychlejší.** Zatím jen konzultace, nic se podle ní neprogramuje, dokud Fuki neřekne.

Stav kódu: `fuki10` na 80adc39 (verze 0.20.1-fuki56). Čísla řádků platí pro tenhle commit.

## Co Fuki vidí
- Hra 007 (Xbox Series X), telefon čte obraz přes Xbox Remote Play (1280×720, 5 Mb/s) a posílá titulky do projektoru. V telefonu je nahraná čeština hry (tabulka anglicky → česky).
- 21. 12. večer s fuki55/56: **„docela to vynechává věty“**. Přesné nastavení v tu chvíli nevím (jestli byl zapnutý přepínač Jen čeština hry). Záznam z téhle verze nemám.
- Dřívější záznamy (fuki52, tatáž hra) ukázaly tři příčiny špatných překladů: chyby čtení z obrazu („Sounds abot Tight“), věta, kterou hra ukazuje po kouscích, a problikávající rychlý náhled. Na ty míří fuki55 (volnější hledání v tabulce, `najdiCast`, oprava po lepším čtení).

## Jak to teče (telefon)
1. **Snímek**: `RemotePlayService`, nejdřív za `INTERVAL_MS_TELEFON` = 100 ms od minulého (ř. 642). Čtečka je **jedna** (`ctecky = listOf(Ctecka())`, ř. 41), další čtení nezačne, dokud minulé neskončí.
2. **Otisk** spodní části obrazu (`otisk`, ř. 1314): stejný snímek se nečte znovu.
3. **Čtení** (ML Kit, `Ctecka.kt`): výřez spodních 30 % (`SPODNI_CAST`), zvětšení 1,4×. Doba čtení se zapisuje jako `čtení N ms`.
4. **Jazyková brána** (`Ctecka.kt` ř. 238–248): co ML Kit neurčí jako angličtinu, se zahodí; krátká věta projde, když je v tabulce.
5. **Je to nový titulek?** (`RemotePlayService` ř. 850–945):
   - `podobne(text, prectenoPosledne)` (ř. 1559) → pořád tentýž, nepřekládá se;
   - `!vypadaJakoVeta` nebo `jeStaticky` → přeskočeno;
   - zkomolená slova → až 2× „zkusím ostřejší snímek“ (ř. 906);
   - začíná malým písmenem → až 4× „začátek se teprve vynořuje“ (ř. 917);
   - po prvním přečtení se za ~0,6 s čte znovu a liší-li se, překládá se opravená verze.
6. **Překlad** (`prelozAUkaz`, ř. 1117): spojení rozdělené věty, pak `Tabulka.preloz` = `najdi` (přesně, pak s chybami: 1 na 10 znaků vždy, až 1 na 6 při jednoznačném nálezu) → `najdiCast` (začátek, konec nebo kousek rozdělané věty). Když v tabulce není: se zapnutým **Jen čeština hry** se neukáže nic (ř. 1195), jinak paměť → Google → Microsoft → MyMemory → ML Kit.
7. **Ukázání** (`ukazJestli`, ř. 1175): překlad starší repliky se zahodí, jakmile se začala překládat novější (`cislo < posledniPrekladany`).
8. **Do projektoru**: UDP `PCT1` na port 41989, opakování po vteřině (`Propojeni.kt`).

## Kde se věta může ztratit (moje čtení kódu, bez měření)
1. **Krátký titulek mezi dvěma čteními.** Jedna čtečka; když čtení trvá 300–600 ms a k tomu se čeká na „ostřejší snímek“ nebo „vynořování“, titulek kratší než vteřina zmizí dřív, než se přeloží.
2. **Nová věta podobná předchozí** (`podobne`: do 1 chyby na 10 písmen + 1). „Yes.“ → „Yes!“ nebo dvě krátké repliky za sebou se berou jako tentýž titulek.
3. **`vypadaJakoVeta`**: jedno- a dvouslovné repliky bez tečky na konci (čtení tečku často ztratí) se přeskočí.
4. **Jazyková brána**: krátká věta, kterou ML Kit určí jako jiný jazyk a která kvůli chybě čtení není ani v tabulce.
5. **Jen čeština hry**: všechno, co se v tabulce nenajde. Tedy chyba čtení nad toleranci, věta rozdělená jinak, než umí `najdiCast`, a věty, které v češtině hry prostě nejsou.
6. **Rychlý dialog**: překlad starší repliky se zahodí, když už je na řadě novější (bod 7 výše). U tabulky je překlad okamžitý, takže to hrozí hlavně u Googlu.
7. **Síť**: ztracený UDP paket se zopakuje až po vteřině.

Které z toho je u Fukiho hlavní, **nevím**. Bez záznamu je to seznam možností, ne diagnóza.

## Na co se ptám
1. **Měření dřív než úpravy.** Navrhuju do záznamu přidat souhrn (třeba po minutách): přečtených snímků, nových titulků, kolik skončilo kterou cestou (tabulka přesně / s chybami / část / nenalezeno / přeskočeno „nevypadá jako věta“ / „podobné“ / jazyk / zahozeno novějším), medián doby čtení a doby od prvního přečtení po ukázání. Dává to smysl? Co bys měřil jinak?
2. **Hra s tabulkou jako zvláštní případ.** Když je známá čeština hry, není čtení volný text, ale výběr z konečného seznamu vět. Napadá mě:
   - hledat **podle začátku**: jakmile přečtený začátek (třeba 15 znaků) určuje větu v tabulce jednoznačně, ukázat celý český řádek hned, bez čekání na dočtení a na druhé čtení;
   - využít **pořadí**: řádky v lokalizaci jdou za sebou, po nalezené větě N jsou N+1…N+k mnohem pravděpodobnější. Dát jim přednost a volnější toleranci. (Tabulka dnes pořadí ani ID vět nedrží, musel by se změnit formát.)
   - u vět z tabulky vypnout čekání na „ostřejší snímek“ a „vynořování“.
   Vidíš v tom past? Jak bys udělal index, aby hledání podle začátku s chybami čtení bylo rychlé na telefonu (desítky tisíc vět)?
3. **Čtení samotné.** Stojí za zkoušku druhá čtečka souběžně, menší výřez (jen pruh, kde titulky opravdu jsou, `zapamatujDialog` ho zná), nebo číst každý druhý snímek menší a celý jen při změně otisku? Co je u ML Kitu na telefonu nejdražší?
4. **Pravidla `podobne` a `vypadaJakoVeta`**: jsou psaná pro hry bez tabulky (aby se nepřekládal šum). U hry s tabulkou by mohla rozhodovat tabulka: co v ní je, je titulek. Souhlasíš, nebo to rozbije něco, co nevidím?
5. Cokoli dalšího, co ti při čtení `RemotePlayService.kt` ř. 600–1300, `Ctecka.kt` a `Tabulka.kt` přijde jako zjevná ztráta vět nebo času.

## Co dodám
Jakmile Fuki pošle záznam z fuki56 (v telefonu podržet logo), doplním sem čísla: kolik vět a kterou cestou vypadlo.

## Omezení
- Tabulky s češtinou her do repozitáře nepatří (jen osobní použití).
- Na zařízení nemám přístup, zkouší Fuki. Co navrhneme, musí jít ověřit jednotkovou zkouškou nebo ze záznamu.
