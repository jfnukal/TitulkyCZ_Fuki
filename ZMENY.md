# PlayCaption – co je v které verzi

Číslo verze se ukazuje v aplikaci vpravo nahoře (např. BETA 0.10) a v Záznamu (logu).
Od verze 0.10 se vyvíjí jen jedna aplikace (dřívější NextGen, větev `master`) – umí „Jen televize“ i „S telefonem“.
Při každé nové verzi se zvýší číslo v `app/build.gradle.kts` (versionCode + versionName) a sem se dopíše, co je nového.

## 0.20.1-fuki60
- **Přeložená stránka říká pravdu o výsledku.** Nepřeložený odstavec se už nepočítá mezi přeložené online a dokud se překládá, stojí nahoře „Zbytek překládám…“. Když dlouhý odstavec přeložil zčásti internet a zčásti telefon, je to tak napsané.

## 0.20.1-fuki59
- **Přeložit stránku.** Nové tlačítko v telefonu pro knihu, dopis, deník, nápovědu nebo menu. Přečte se celá obrazovka hry a čeština se ukáže v telefonu jako stránka k posouvání. Na projektoru se nic nemění a titulky běží dál. U dvoustrany jde vybrat Celá / Vlevo / Vpravo. Klepnutím na odstavec se ukáže originál.
- **Dlouhé texty v češtině hry.** Záznamy nad 300 písmen se dřív z nahrané češtiny vůbec nenačetly. Přeložená stránka v nich teď hledá, i s chybami čtení. Co v češtině není, přeloží se online a označí. S „Jen čeština hry“ zůstane anglicky a nic se neposílá.
- **Krátké úkoly v rohu** („Meet Moneypenny“) se ukážou, když je zná čeština hry. Dřív je zahodil filtr, protože v nich není žádné běžné anglické slovo.
- **Dopis v rámečku** se nezahodí kvůli třem špatně přečteným slovům. Když se dopis nepodaří přeložit, nezůstane na projektoru viset ten předchozí.

- **„Jen čeština hry“ platí vždycky.** Když aplikace hru nepoznala nebo k ní čeština nebyla, posílala titulky do Googlu a AI i se zapnutou volbou. Teď ne, ani text, který už čekal ve frontě, a karta Hraje se řekne proč. S volbou „Nepoužívat – překládá AI a Google“ se vylučují: zapnutí jedné vypne druhou.
- **Čeština se vybere i tehdy, když Xbox ohlásí hru dřív, než se načte.** Vybere se znovu i po přejmenování češtiny.
- **M a Q z Bonda** jsou mluvčí jako ostatní. Dřív se jejich replika přilepila k předchozí.
- **Po změně hry začíná AI s čistým stolem.** Postavy, pojmy a poslední věty z předchozí hry zapomene, i když je zrovna vypnutá. Opožděná odpověď na starou hru už nepřepne češtinu. Titulek z předchozí hry hned zmizí, neukáže se ani nepřečte nahlas opožděně a první věta nové hry se k němu nepřilepí.
- **Karta „Hraje se“ nezůstane viset na „Zjišťuji…“**, když se AI na češtinu hry nedoptá. Zkusí to znovu za pár minut.
- **Rozdělaná věta nepřeskočí do jiné hry**, krátká známá věta („Oh no!“ a hned „No!“) nečeká na druhé čtení a zmizelá nabídka nebo dopis se na projektor nevrátí. Po změně hry nebo češtiny se nabídky, menu, dopisy a tipy přeloží znovu.

## 0.20.1-fuki58
- **Co přesně sedí s češtinou hry, se ukáže.** Krátké „No!“ a „Go!“ se dřív zahodily jako prázdné čtení a „Get down.“ jako úkol mise. Taková věta už ani nečeká na ostřejší snímek.
- **Dvě skoro stejné věty za sebou** („Thanks, mate.“ a hned „Thanks, Kate.“) se poznají jako dvě, když jsou obě v češtině hry.
- **Projektor nevrací starou větu**, když se zpráva z telefonu opozdí. Telefon už navíc neposílá druhou kopii titulku, který mezitím nahradil jiný.

## 0.20.1-fuki57
- **Méně vynechaných vět u hry s nahranou češtinou.** Věta s chybou čtení na začátku i na konci se dřív nenašla, i když jinak souhlasila. Teď se hledá podle trojic písmen kdekoli ve větě. Kdy se nález uzná, se nemění: nejednoznačná věta se dál raději neukáže.
- **Jen čeština hry, když mluví dva naráz.** Když se najde jen jedna replika, ukáže se aspoň ta. Dřív zmizely obě.

## 0.20.1-fuki56
- **Aktualizace na Androidu 6 a 7 (projektor).** Stahování nové verze končilo chybou „Trust anchor for certification path not found“: starý Android nezná novější kořenové certifikáty, kterými se prokazuje GitHub. Aplikace si je teď nese s sebou a přidá je k systémovým. Kontrola certifikátu zůstává zapnutá. Na Androidu 8 a novějším se nic nemění.
- Pozor: verze fuki53 až fuki55 se na Androidu 6 samy neaktualizují (chyba je v nich). Verzi fuki56 je tam potřeba jednou nainstalovat ručně, další už půjdou samy.

## 0.20.1-fuki55
- **Až pět češtin v telefonu.** Úpravy → Čeština her: seznam nahraných češtin, každou jde pojmenovat a smazat. Aplikace si vybere sama podle hry, kterou hlásí Xbox, nebo jednu označíš ručně, nebo češtinu vypneš a necháš to na AI.
- **Jen čeština hry.** Přepínač tamtéž: ukazuje se jen to, co je v češtině hry. Google, AI ani překladač v telefonu se nevolají. Věta přečtená špatně se ukáže, až se přečte líp.
- Když se hra pozná dřív, než se češtiny načtou (nebo se načítají znovu), vybere se čeština hned po načtení.
- **Nahraná čeština se najde i přes chyby čtení.** Z obrazu 720p se písmena pletou často („Sounds abot Tight“ místo „Sounds about right“). Taková věta se dřív v tabulce nenašla a Google přeložil zkomoleninu („Zní to jako těsný“). Teď projde víc chyb, pokud je nález jednoznačný. Krátké věty (7 až 11 znaků) snesou jednu chybu, ještě kratší se hledají jen přesně.
- **Lepší čtení opraví překlad.** Když se titulek napodruhé přečte líp a v tabulce je, strojový překlad se vymění za ten z tabulky.
- **Věta po kouscích.** Hra dlouhou větu ukazuje ve dvou až třech titulcích. Dřív se v tabulce našel jen kousek, který byl celou větou; ostatní přeložil Google bez souvislostí. Teď se najde začátek, prostředek i konec a ukáže se odpovídající část českého překladu.
- **Bez probliknutí nesmyslu.** U hry s nahranou češtinou se neukazuje rychlý náhled z telefonu („Tohle je Gonnd luk vaší mysli“). Co je v tabulce, přijde hned, zbytek počká necelou vteřinu na Google.
- Krátká věta, kterou rozpoznávač jazyka netrefil („Figures.“), se přeloží, když je v tabulce.
- První zkoušky v projektu: `TabulkaTest`, běží v Kontrole.

## 0.20.1-fuki54
- Jedna verze pro televizi i pro projektor s Androidem 6. Na televizi s Androidem 8 a novějším se nic nemění.
- Na projektoru Xiaomi (Android 6.0.1) vyzkoušel Fuki 21. 12. zkušební verzi fuki53: přihlášení k Xboxu, titulky přes hru, bez zpoždění.
- Sestavení na GitHubu má akce připnuté na přesné verze. Zkušební verzi jde vydat ručním spuštěním Vydání z vedlejší větve.

## 0.20.1-fuki53 (zkušební, jen pro projektor s Androidem 6; televizím se nenabízí)
- Aplikace jde nainstalovat i na Android 6 a 7 (projektor Xiaomi má 6.0.1). Na Androidu 8 a novějším se nic nemění.
- Na Androidu 6 a 7.0 kreslí titulky bez povolení „zobrazení přes jiné aplikace“ (starý projektor na něj nemusí mít obrazovku v nastavení).
- Co starý Android neumí, řeší `Stare.kt`. Kontrola po každém nahrání vypíše volání, která by na Androidu 6 spadla (teď žádné).
- **Na projektoru nevyzkoušeno:** přihlášení k Xboxu, příjem obrazu, čtení textu, překlad bez služeb Google, výkon.

## 0.20.1-fuki52
- Hra s nahranou komunitní češtinou (tabulkou): AI se vůbec nepoužívá (ani profil hry) – šetří kredit. Co v tabulce chybí, přeloží Google. V kartě Hraje se: „Čeština nahraná – AI se nepoužívá“.

## 0.20.1-fuki51
- Tabulka: když je na obrazovce jen kus dlouhé repliky, ukáže se jen odpovídající část českého překladu (po větách) – ne celé 3 řádky dopředu.

## 0.20.1-fuki50
- **Komunitní čeština → tabulka:** klepni na kartu Hraje se → „Otevřít stránku“ (stáhni ZIP) → „Nahrát staženou“. Telefon sám převede formáty s angličtinou i češtinou (.po, .xliff, .csv/.tsv s hlavičkou, .json, naše .tsv). Zabalená herní data (.rpkg, .pak…) neumí – řekne „pošli Claudovi“.
- Tabulka z češtiny zůstává jen v telefonu (osobní použití).

## 0.20.1-fuki49
- TV, okno O aplikaci: tlačítka se už neslévají („Aktualizace“, „Průvodce“, „Změnil jsem hru“ s mezerami).

## 0.20.1-fuki48
- Hledání komunitní češtiny přímo na lokalizace.net, prekladyher.eu a cestiny.cz (s odkazem na stránku). V okně „Hraje se“ tlačítko **Otevřít stránku**.

## 0.20.1-fuki47
- Čeština hry se zjišťuje přísně: „oficiální“ jen se zdrojem (odkazem), jinak „není“ (u 007 First Light AI chybně tvrdila, že češtinu má).
- Klepnutí na kartu **Hraje se** → okno: jak češtinu zapnout, zdroj, tlačítka „Není to pravda“ a „Zjistit znovu“.

## 0.20.1-fuki46
- Srozumitelnější hláška v telefonu: „Telefon čte a překládá, televize ukazuje“ (místo „Titulky běží v televizi“).

## 0.20.1-fuki45
- Titulek na světlém pozadí (podlaha, zeď), který se přečetl jen napůl a pak „zmizel“, se zkusí přečíst ještě jednou celou oblastí s vytaženým písmem (007: „She's waiting for you. Go right in.“).
- Krátké úkoly v rohu („Enter M's office“, „Meet Moneypenny“) se překládají – stačí 2 slova, když je to rozkaz.
- Kus věty bez interpunkce („A crewwoman in training accidentally stumbling upon“) už není brán jako nápověda.
- Rozbitá odpověď AI (překlad bez uvozovek) se nezahodí – překlad se vytáhne ručně.

## 0.20.1-fuki44
- **Hraje se** nahoře v nastavení telefonu (záložka Televize): velký název hry, řádek o češtině a tlačítko „Změnil jsem hru“.
- Češtinu hry zjistí telefon i tehdy, když titulky čte televize (jednou za hru, výsledek si pamatuje).

## 0.20.1-fuki43
- **Má hra češtinu?** AI při sestavení profilu hry vyhledá na webu, jestli hra má oficiální češtinu nebo komunitní překlad. Oficiální → hláška na TV „zapni češtinu v nastavení hry“; komunitní → v telefonu (Úpravy) kde ji najít a že jde převést do tabulky.

## 0.20.1-fuki42
- **Rod mluvčího podle hlasu (pokus):** zvuk z Xboxu se přijímá ztlumeně a z výšky hlasu (autokorelace, 75–320 Hz) se odhadne žena / muž za posledních 2,5 s. AI dostane nápovědu, v jakém rodě má mluvčí mluvit. Telefon → Úpravy (u AI) přepínač Rozpoznávat / Vypnuto; výsledek v Pokročilé → Rychlost („hlas: žena 212 Hz“) a v diagnostice.

## 0.20.1-fuki41
- **Kvalitně / Rychle** (telefon → Úpravy, u AI): výchozí Kvalitně – titulek počká na AI až 1,8 s a pak se už nemění (konec přeskakování Google → AI). Rychle = dosavadní chování.

## 0.20.1-fuki40
- Telefon → Úpravy: **barva písma titulků** (Bílá / Žlutá / Azurová, vidět i v náhledu).
- Telefon → Úpravy → Nápovědy a úkoly: **pozadí nápověd, tipů a voleb** (Žádné / Slabé / Tmavé / Plné) a **barva jejich písma** (Žlutá / Bílá / Azurová). Tip přes anglický rámeček má vždy aspoň 70 % pozadí, aby originál neprosvítal.

## 0.20.1-fuki39
- Informační tabulky a tipy se čtou v obou horních rozích (vlevo i vpravo), častěji (telefon 0,4 s, TV 1,2 s); celý víceřádkový blok se přeloží najednou a česky se položí přes originál.
- Delší nápověda se už neuřízne po 2 řádcích (až 4 řádky).

## 0.20.1-fuki38
- Replika se už nepřekládá dvakrát (bílý titulek + žlutá „nápověda“ přes originál): nápověda, která je kusem nedávné repliky, se zahodí; nápověda podle výšky jen u krátkých textů bez čárky a apostrofu. Tím přestane i skákání titulků mezi dvěma překlady.
- Úkoly a nápovědy vždy na tmavém pozadí (aspoň 75 %), čitelné i na světlém obraze.
- Telefon → Úpravy → Nápovědy a úkoly: kde je ukazovat – Na místě originálu / Nahoře / Vlevo.

## 0.20.1-fuki37
- Tabulky se už nikdy nevypnou kvůli tomu, že AI nebo Xbox pojmenuje hru jinak (dřív pak „Mount your horse“ šlo přes Google místo tabulky).

## 0.20.1-fuki36
- Hra z Xboxu: když Xbox hlásí hru, pro kterou není tabulka (např. jinou hru z jiného zařízení), tabulky se už nevypnou – použijí se všechny. Při výběru hry má přednost konzole Xbox, hra na celé obrazovce a hra, pro kterou je nahraná tabulka.
- Úkol mise těsně pod titulkem („Follow Javier“ v RDR2) se pozná jako úkol a přeloží se.

## 0.20.1-fuki35
- **Tipy a tutoriály v rohu obrazu** (RDR2: tmavý rámeček vlevo nahoře): čtou se zvlášť, celý tip se přeloží (tabulka hry ho zná) a česky se ukáže přes anglický rámeček. Zmizí s originálem. Čte je i český hlas.
- **Nápovědy a úkoly** („Hold ✕ near items…“) se překládají už od začátku (dřív byly vypnuté a nešlo je zapnout). V režimu Telefon se nově ukazují i na televizi na stejném místě jako ve hře.
- Telefon → Úpravy: přepínač Nápovědy a úkoly mise. TV: dlaždice Dialogy → **Překládat** (Dialogy + nápovědy / Jen dialogy / Jen nápovědy).

## 0.20.1-fuki34
- Krátké repliky („Hey“, „But“) se už nezahazují jako prázdné čtení (dřív se texty do 3 znaků ignorovaly).
- Samotné jméno bez textu („Arthur:“) se neukazuje.
- O něco rychlejší zobrazení, když běží AI: Google se drží jen 0,25 s místo 0,5 s.

## 0.20.1-fuki33
Podle rozpracovaných návrhů PlayCaption (PR 28 a 37):
- Světlé scény (telefon): když se bílé písmo na světlém pozadí nepřečte, zkusí se pás se zvýrazněnými řádky.
- Úkoly mise ve stylu GTA („Go to the garage.“) se poznají jako úkol, nemíchají se do rozhovoru a ukážou se žlutě. Titulek se posune nad úkol, aby se nepřekrývaly.
- Telefon → Úpravy: vodicí čáry středu v náhledu; titulek i rámečky se do 2,5 % od středu přichytí (čára zežloutne).
- Pozadí titulků jen pod řádky textu (ne obdélník přes celou šířku), když český titulek nezakrývá anglický (vlastní poloha z telefonu nebo „česky nad anglickými“). Při zakrývání anglických zůstává plný box.

## 0.20.1-fuki32
- Režim Text (dopisy, SMS): stabilizace z PlayCaption 0.22 – víceřádkový text nebliká a neztrácí řádky.
- Uložené texty pod kontrolou: v diagnostice tlačítko **Vymazat uložené texty** (paměť překladů, profil hry, záznamy; volitelně i tabulky) s přehledem velikostí. V telefonu → Pokročilé volba **Pamatovat si překlady / Nic neukládat**.

## 0.20.1-fuki31
Převzato z PlayCaption 0.21–0.22 (Adam Růžička, Rudolf Nohal – díky!):
- Čtečka titulků z 0.22 (VyberTitulku): lepší výběr řádků a seskupení replik; sloučeno s našimi úpravami jmen.
- Víceřádkové titulky se neztrácejí: zkrácený, mizející nebo rozepsaný titulek musí potvrdit druhé čtení (StabilitaTextu, OtiskOcr).
- Rozdělená věta se nespojí sama se sebou (opakované čtení téhož titulku).
- Přesnější stav na dlaždici Hrát: připojuji → čekám na obraz → obraz běží / obraz nechodí.
- Diagnostika přes celou obrazovku: na TV najeď na logo a dej OK, šipky listují, Zpět zavře. V telefonu podržet logo, navíc tlačítko Sdílet.

## 0.20.1-fuki30
- TV: tlačítka Restart a Vypnout už nemají uříznutý text.

## 0.20.1-fuki29
- **Průvodce nastavením** (první spuštění, kdykoli znovu z O aplikaci): Kdo čte titulky (Jen televize / Telefon, s doporučením podle výkonu TV) → Připojit Xbox → Spárovat telefon (jen v režimu Telefon) → Kdo bude hrát (Dospělý / Dítě / Vlastní) → Hotovo. V telefonu kratší: Xbox → Kdo bude hrát → Hotovo.
- Předvolba Dítě: větší písmo, titulky zůstanou déle, český hlas zapnutý. Dospělý: běžné písmo, bez hlasu.
- TV: dlaždice „Přes hru“ přejmenována na „Zakrýt EN“ s popisem (česky přes anglické / nad anglickými).
- TV: Zpět z čekání na telefon už nepřepíná režim na „Televize“.

## 0.20.1-fuki28
- PlayStation úplně deaktivován jedním vypínačem (`PS5_ZAPNUTO = false` v RemotePlay.kt): aplikace PS5 nehledá, nepřipojuje ani nenabízí, i když v zařízení zůstalo staré spárování. Vždy se hraje přes Xbox. České hlášky už PS5 nezmiňují.

## 0.20.1-fuki27
- Telefon se zhasnutým displejem počítá dál, když posílá titulky do televize (dřív se po minutě od zhasnutí ukončil). Drží si k tomu procesor i Wi-Fi vzhůru.

## 0.20.1-fuki26
- Hlas už nepřerušuje: rozečtená replika se vždy dočte. Co přijde mezitím, počká (jen ta nejnovější, starší čekající se zahodí) a přečte se o něco rychleji. Postupně vypisovaná věta se nečte znovu.

## 0.20.1-fuki25
- TV: dlaždice „Titulky čte“ opravdu přepíná. Dřív slabá TV (pod 2,5 GB RAM) vždy vynutila „Telefon“; teď má přednost ruční volba.
- TV: po přepnutí dlaždice (Titulky čte, Dialogy, Přes hru, Nahlas…) zůstane výběr na ní, neskáče na Hrát.
- TV čekající na telefon ukazuje svou adresu v síti.
- Telefon: když televizi nenajde, nabídne poslední známou adresu nebo ruční zadání (+ Hledat znovu).

## 0.20.1-fuki24
- Hlas začíná číst hned: nečeká na AI, čte první hotový překlad; Google se kvůli AI drží jen 0,5 s.
- Hlas méně useknutý: delší repliky čte o něco rychleji (×1,15 / ×1,3) a když je předchozí replika skoro dočtená (< 1,2 s), nová se zařadí za ni místo přerušení.
- „Nor“ je zase jméno postavy (oprava z fuki21 ho blokovala a pak se překládalo jako „Ani“).

## 0.20.1-fuki23
- Uspání při nečinnosti: po 30 min bez titulků/nápověd nebo po 10 min bez obrazu z konzole (Xbox vypnutý) se překlad sám uspí – odpojí se od konzole, pustí Wi-Fi, služba skončí. Na TV se předtím ukáže hláška. Znovu tlačítkem Hrát.
- Úklid místa: stažený instalační soubor aktualizace (desítky MB) se po aktualizaci smaže; všechny záznamy (logy) mají strop 300 kB.

## 0.20.1-fuki22
- Česky nahlas – hlasitost: Tiše / Středně / Naplno (vůči hlasitosti zařízení). Telefon → Úpravy (s ukázkou, platí i pro hlas z TV). TV: dlaždice Nahlas přepíná OK: vypnuto → tiše → středně → naplno → vypnuto.

## 0.20.1-fuki21
- Titulky neskáčou: když běží AI, neukazuje se rychlý náhled a Google se podrží do 0,9 s. Stihne-li AI, ukáže se rovnou její překlad. AI, která dorazí víc než 2 s po Googlu, už titulek nepřepíše (uloží se jen do kontextu).
- Jména postav: běžná anglická slova na začátku věty („Nor“, „Then“, „Maybe“…) se už nepovažují za jméno (dřív vzniklo „Nor: Jsou v pořádku…“).

## 0.20.1-fuki20
- TV: opravená hlavička – tlačítka Restart a Vypnout mají pevnou šířku a už nepřekrývají logo ani verzi; Restart má ikonu šipky dokola.
- Česky nahlas čte i nápovědy a návody ve hře (např. chytání ryb).

## 0.20.1-fuki19
- **Česky nahlas:** přeložené titulky čte český hlas (Android převod textu na řeč), jména postav vynechá, nová replika přeruší starou. Když běží AI, hlas chvilku počká na lepší překlad, ať se nečte dvakrát.
  - Telefon → Úpravy: Vypnuto / Mluví televize / Mluví telefon, rychlost Pomaleji / Normálně / Rychleji (s ukázkou).
  - TV: dlaždice „Nahlas“ (místo Jazyka – zatím je jen čeština). Když v TV chybí český hlas, nabídne instalaci.
- Nápověda pole pro AI klíč zná nový formát klíčů AQ.

## 0.20.1-fuki18
- Hra z Xboxu se zjišťuje při připojení a pak každých 5 minut (dotaz na Xbox účet je zdarma, AI se volá jen při změně hry).
- Tlačítko **Změnil jsem hru**: telefon → Úpravy (sekce Překlad), TV → O aplikaci. Zapomene profil staré hry a hned zjistí novou.
- AI úsporně: volba „Jen delší věty“ – krátké repliky přeloží Google zdarma, AI jen věty od 6 slov (telefon → Úpravy, TV → dlaždice AI).

## 0.20.1-fuki17
- Hru pozná Xbox: každou minutu se zjistí, co se na Xboxu hraje (stav účtu na Xbox Live). Podle toho se hned zapne správná tabulka překladů a AI si připraví profil hry (postavy, pojmy) bez čekání na titulky.
- Chytrá doba zobrazení: krátká replika zmizí rychle, dlouhá vydrží déle. V Úpravách volba Kratší / Normálně / Déle (děti).
- Ukazatel rychlosti v Pokročilých: čas čtení a překladu posledního titulku podle zdroje (tabulka, paměť, AI, google…) a průměry za 30 s.

## 0.20.1-fuki16
- Telefon – Úpravy → Pokročilé: posuvník „Pozadí (krytí)“ pro ruční nastavení průhlednosti pozadí za titulky (po 5 %).

## 0.20.1-fuki15
- Pryč staré obrazovky: úvodní načítání a uvítání (betu) nahradila animace Fuki. Výběr jazyka, připojení Xboxu, přihlášení k Microsoft účtu (QR) a čekání na telefon (TV) jsou nově v dlaždicích. Na TV se vše vejde na jednu obrazovku.
- Jazyk překladu: zatím jen čeština (slovenština a další jazyky v backlogu, ukazují se jako „Připravujeme“).
- Dialogy v barvách aplikace (tmavé, ostré rohy, žlutá tlačítka).
- Telefon – Úpravy zjednodušené: náhled herní scény s titulkem, poloha Dole / Uprostřed / Nahoře, velikost písma Malé / Střední / Velké, pozadí Žádné / Poloviční / Plné, co překládat navíc (Nic, Volby odpovědí, Dopisy a SMS, Menu a deník), AI a Tabulky. Rámečky, šířka a jemné posuvníky jsou v „Pokročilých“. Zámky zrušeny.

## 0.20.1-fuki14
- Telefon: displej se při hraní do TV už neztmaví hned. Ztlumí se až po 30 s bez dotyku a dotykem se hned zase rozsvítí, takže jde v klidu nastavovat.

## 0.20.1-fuki13
- Televize: vpravo nahoře tlačítka **Restart** a **Vypnout**. Zastaví překlad, spojení i služby na pozadí, takže aplikace nezůstane v paměti (TCL ji jinak drží). Restart ji spustí znovu načisto.

## 0.20.1-fuki12
- Televize: nová hlavní obrazovka v dlaždicích přesně na jednu obrazovku (bez posouvání): HRÁT (vybrané hned po spuštění), Konzole (Xbox), Telefon, Titulky čte (telefon/televize), Tabulky, a řada Jazyk, Dialogy, Přes hru, AI, Podpořit, O aplikaci. PlayStation skrytý i na TV. Vybraná dlaždice: světlejší, bílý rámeček, žlutá lišta.

## 0.20.1-fuki11 (fuki10 + styl všude)

## 0.20.1-fuki10
- Telefon: nová hlavní obrazovka v dlaždicích (návrh „TitulkyCZ Metro HUD“): Hrát, Konzole, Televize, Čeština, AI překlad, Dialogy, Menu, Tabulky překladů, Vzhled titulků, Verze; písmo Plus Jakarta Sans, ikony Material Symbols. PlayStation v telefonu skrytý.
- Automatická aktualizace: při spuštění kontrola GitHub Releases, nabídka „Aktualizovat“ → stažení a instalace. V „O aplikaci“ tlačítko Zkontrolovat aktualizace.
- AI klíč a nahrání tabulky jdou i z hlavní obrazovky.
- Všechny obrazovky (připojení Xboxu, jazyk, uvítání, TV hlavní obrazovka) v témže stylu: tmavě modré pozadí, ostré rohy, písmo Plus Jakarta Sans, akční tlačítka modře, vybraná položka světlejší se žlutou lištou, malá hlavička místo velkého loga, nenápadné číslo verze místo „BETA“.
- GitHub Actions „Kontrola“: po každém nahrání ověří, že se aplikace sestaví.

## 0.20.1-fuki9
- Podpisová značka Fuki: úvodní animace „Fuki“ při spuštění (jednou za spuštění, ~3,2 s, přeskočit klepnutím nebo OK/Zpět/Enter, při vypnutých animacích v systému se neukáže) a podpis „created by Fuki. | jarek.fuki@gmail.com“ v patičce (TV hlavní obrazovka, telefon – Úpravy).

## 0.20.1-fuki8 – TitulkyCZ_Fuki
- Nový název **TitulkyCZ_Fuki** a nové logo (ikona, banner pro TV, logo v aplikaci).
- O aplikaci: vychází z PlayCaption (Adam Růžička, odkaz na původní projekt), od 0.20.1 samostatně vyvíjí Fuki; QR „Podpora“ = kafe pro Adama.
- Uvítání: hlášení problémů na GitHub (Issues) místo FB skupiny PlayCaption.
- Připraveno pro GitHub: nové README, podepsané vydání přes GitHub Actions (tag v*), versionCode 100 + číslo verze.

## 0.20.1-fuki7
- Telefon – Úpravy: tlačítko „📚 Nahrát tabulku“ → výběr souboru (Stažené soubory, Disk…) → aplikace si tabulku zkopíruje a hned načte. Bez adb.
- Tabulky se načítají už při otevření aplikace, stav v Úpravách se po načtení sám obnoví.

## 0.20.1-fuki6
- Telefon – Úpravy: posuvník „Pozadí“ 0–100 % = jak moc černé pozadí je za titulky na televizi (100 % = jako dřív, 0 % = jen písmo s výrazným stínem). Mění se hned, na TV se při posouvání ukáže ukázkový titulek.

## 0.20.1-fuki5
- Telefon – žlutý rámeček má třetí režim „📋 Menu“: každý řádek v rámečku (menu, úkoly, deník, inventář) se přeloží zvlášť (tabulka → Google) a na televizi se ukáže český seznam vedle rámečku; nemusí být nic zvýrazněné, vydrží, dokud je menu vidět.
- Telefon – nastavení AI přímo v aplikaci (tlačítko „🤖 AI překlad“ v Úpravách): zadat klíč Gemini, zapnout/vypnout. Klíč z aplikace má přednost před local.properties.
- Telefon – v Úpravách stav tabulek hotových překladů (počet vět).

## 0.20.1-fuki4
- Tabulka: rozdělená replika (hra ukáže dlouhou větu ve dvou titulcích) se najde podle začátku/konce věty → hned celá česká věta (test na RDR2: ~85 % půlek správně, ~2 % jiná věta).
- Tabulka podle hry: hlavička souboru „#hra:“ / „#alias:“; když AI pozná hru, používá se jen její tabulka (jiná hra = tabulky vypnuté).
- AI dostane i jména a názvy tak, jak je překládá čeština hry („Miss Grimshaw → slečna Grimshawová“).
- Záznam: každých 30 s „[překlady za 30 s: tabulka 12× ⌀3 ms, ai 5× ⌀820 ms, google …]“.
- Úklid: z repozitáře odstraněny Adamovy testovací záznamy a předávací poznámka.

## 0.20.1-fuki3
- Tabulky hotových překladů (komunitní čeština): soubory *.tsv / *.tsv.gz ve složce Android/data/cz.titulky.tv.fuki/files/tabulky/.
  - Přečtený titulek se v tabulce najde i s drobnou chybou čtení → lidský překlad okamžitě a bez internetu (v záznamu „tabulka“).
  - Když je replika v tabulce, AI se nevolá. Co v tabulce není, překládá Google / AI jako dřív.
- tools/prevod_rdr2.py: převod oficiální angličtiny RDR2 (XML z Nexus mod 10249) + češtiny LokalizaceNET na tabulku.

## 0.20.1-fuki2
- AI překlad s kontextem hry (Google Gemini, vlastní klíč v local.properties: gemini.key=…).
  - Po 8 replikách AI (s vyhledáváním Google) pozná hru a sestaví profil: postavy a jejich rod, místa, termíny, tykání/vykání. Uloží se do files/profil_hry.txt.
  - Každá replika se přeloží s profilem a posledními 6 replikami → správný rod („udělala jsem“), jména, termíny.
  - Běží souběžně s Googlem: nejdřív se ukáže rychlý překlad, AI ho do ~1 s nahradí. Bez klíče se nic nemění.
  - V záznamu řádky „→ AI (… ms)“ a „[AI: hra = …]“.

## 0.20.1-fuki1 (vlastní verze Fuki, ID cz.titulky.tv.fuki)
- Jméno postavy bez dvojtečky („Enki Finally…“, „Nor I did this?“) se pozná a nepřekládá („Ani“ místo „Nor“ už ne); věta se nepřekládá znovu.
- Pomalý překlad starší repliky se už neukáže přes novější titulek.
- Paměť překladů se ukládá na disk (platí i po restartu), až 5000 vět.
- Víc replik naráz se překládá souběžně (3 vlákna).

## 0.20 (versionCode 31)
- PS5 na telefonu: obraz jde z dekodéru přímo do paměti (jako u Xboxu) – čtení titulků 20–40 ms místo ~80 ms. Televize beze změny.
- PS5 na telefonu: kodek H.265 (čistší obraz, ostřejší písmo) – automaticky, jen když ho telefon umí; jinak H.264.
- PS5: poškozený obraz po výpadku Wi-Fi se nečte (méně nesmyslů).
- Spojování rozdělených vět: jen když pokračování přijde hned; tři tečky zůstávají; useknutý titulek se po dočtení přeloží znovu; useknutý začátek („et“ místo „Let“) se přečte znovu.
- Titulky už nepřeblikávají (rychlý offline překlad jen když Google neodpoví do 0,15 s).
- Telefon: po „Připojit“ rámeček „Máš PlayCaption už přihlášenou v televizi?“ (Vyhledat televizi / Nemám televizi).
- Televize: nový návod „Titulky z telefonu“ pro obě cesty spárování telefonu.
- Telefon: Zpět aplikaci nezavře (spojení drží), displej nezhasne, když běží spojení; srozumitelné hlášení, když PS5 drží jiné zařízení.
- Záznam: přehled připojení a odpojení, delší výpis titulků.

## Stará beta (jen televize) – větev `beta-0.9` (už se nevyvíjí)

### 0.9.2 (versionCode 12)
- Lepší čtení: zkomolené slovo z rozmazaného snímku se nepřekládá hned, počká se na ostřejší snímek; úplný nesmysl se na televizi neukáže.
- Slabší televize: čtení titulků běží „v pozadí“ (spojení s PS5 má přednost), úsporný režim se zapne hned po prvním pomalém čtení nebo výpadku.
- Po výpadku obrazu delší pauza (8 s) před novým připojením – méně chyb „already in use“.
- Srozumitelné české zprávy při odpojení („připojím se znovu sám, nic nedělej“).

### 0.9.1 (versionCode 11)
- Televize, které nedávají obraz (Philips, Xiaomi): po 15 s se aplikace sama přepne na jiný způsob čtení obrazu (OpenGL).
- Bez povolení „Zobrazovat přes jiné aplikace“ už aplikace nespadne – ukáže návod.
- Pojistka proti opakovanému pádu po zapnutí televize.
- Poděkování projektu Chiaki / chiaki-ng v aplikaci.

### 0.9 (versionCode 10)
- První veřejná beta.

## Hlavní verze (televize + telefon) – větev `master`

### Beta 0.18 (versionCode 29)
- Oprava: televize už nespadne při předání PS5 telefonu („Translator has been closed“ – např. po přepnutí telefonu na foťák a zpět).
- Telefon se po 1 minutě odpojí od PS5 jen když je zamčený (zhasnutý displej). S otevřenou jinou aplikací (foťák – natáčení videa) překlad běží dál.
- Televize: v kartě „Připojit ke konzoli“ nové tlačítko „+ Přidat Android zařízení“ – okno s QR kódem ke stažení aplikace, 4místným kódem (platí 180 s, odpočet, „Nový kód“) a adresou televize. Po spárování okno samo zmizí.
- Dlaždice „Jen televize“: místo „Funguje každému“ teď „Slabší televize nemusí stíhat“.
- Slabá televize = do 2 GB paměti (dřív pod 1,8 GB) – ale jakmile televize při hraní 10× po sobě přečte titulek rychle, upozornění se už neukazuje. Upozornění má žlutočerné výstražné proužky, tlačítka „Zpět“ / „Pokračovat“.
- Upozornění „Televize má slabý výkon“ (jen na opravdu slabé televizi při volbě „Jen televize“) říká i to, že aplikace může přestat reagovat nebo se ukončit, a doporučuje Android telefon / tablet.
- „Menu a ovládací nápověda“ už nemá Ano/Ne (televize ani telefon) – menu, úkoly a dopisy si každý přeloží žlutým rámečkem v mobilní aplikaci.
- Když aplikace v režimu „Jen televize“ spadne, po dalším otevření se nepřipojí sama dokola: ukáže „⚠️ Aplikace minule spadla“ (výstražné proužky, Zpět / Pokračovat) a televizi si zapamatuje jako slabou.
- Uvítání je kratší a přátelštější („Ahoj a vítej v PlayCaption!“ – beta, zpětná vazba ve Facebook skupině) a při prvním spuštění se ukáže až po výběru jazyka, rovnou v tom jazyce. Nemizí samo – pokračuje se tlačítkem „OK, jdeme na to“.
- Televize: po kliknutí na „Připojit“ nejdřív čitelné upozornění, že s mobilní aplikací (Android telefon / tablet) se v televizi přihlašovat nemusí. Tlačítka „Zpět (budu používat mobilní aplikaci)“ → druhá tabulka „vyber dole dlaždici S telefonem“ (potvrdit OK), a „OK (přihlásit televizi)“.
- Telefon: tlačítko „📺 Vyhledat televizi“ – seznam nalezených televizí, klepnout na svoji a opsat kód. Nenajde-li televizi: „Zkusit znovu“ nebo „Zadat adresu televize“.
- Nespárovaný telefon, který v síti najde SPÁROVANOU televizi s PlayCaption, schová přihlašování („Připojit“) – stačí opsat kód z televize. Nespárovaná televize nevadí: telefon se spáruje s PS5 sám a televize jen ukazuje titulky.

### Beta 0.17 (versionCode 28)
- Režim s telefonem: jméno postavy má na televizi (i v telefonu) barvu jako ve hře – stejně jako v režimu Jen televize („Vivian:“ zeleně). Se starší verzí na druhém zařízení je jméno prostě bílé.

### Beta 0.16 (versionCode 27)
- Navazuje na 0.14 (zase jedna apka pro televize i telefony).
- Titulky jen v telefonu (📱 Telefon): telefon jde otočit na šířku → černá obrazovka jen s velkými titulky přes celou šířku a malou zelenou tečkou „Titulky aktivní“. Obrazovka s posuvníky (📺 Televize) zůstává jen na výšku.

### Beta 0.15 (versionCode 26) – jen pro test na Philipsu, odložená ve složce `NextUpdate_015`
- Dvě apky: TV (navíc „Zapnout přes Usnadnění“ pro televize se schovaným povolením) a Telefon (bez Usnadnění).

### Beta 0.14 (versionCode 25)
- Odebráno „Zapnout přes Usnadnění“ – telefony Xiaomi (HyperOS) kvůli němu verzi 0.13 odmítly nainstalovat („Aplikaci nelze nainstalovat“). Jinak stejné jako 0.13.

### Beta 0.13 (versionCode 24)
- Tlačítko „Povolit zobrazení přes jiné aplikace“ otevře nastavení vždy, když to jde (stránka povolení → seznam aplikací → nastavení PlayCaption); návod až když televize nastavení nemá.
- Zapnutí přes Usnadnění (pro televize se schovaným povolením) – v 0.14 zase odebráno.

### Beta 0.12 (versionCode 23)
- Už by nemělo být potřeba „Vynutit ukončení“: ukončování starého spojení běží zvlášť a nezablokuje hledání PS5; když PS5 v síti není vidět, aplikace se zkusí připojit přímo.
- PS5 se hledá i přímo na známé adrese – na sítích, kde hromadné hledání neprojde (oddělená 2,4/5 GHz Wi-Fi), už není potřeba pořád znovu párovat.
- Žlutý rámeček má nový režim „📄 Text“: přeloží celý text v rámečku najednou (dopis, SMS, popis úkolu) a ukáže ho na televizi jedním oknem.
- Volby odpovědí (žlutá tabulka) se ukážou jen, když hra opravdu ukazuje zvýrazněnou volbu – loga a nápisy (např. na načítací obrazovce) už na televizi nezůstanou viset.
- Při tažení rámečků v mini televizi se už nehýbe celá stránka.
- Visící staré spojení s PS5 (po výpadku Wi-Fi, zhasnutí telefonu…) se před novým připojením vždy ukončí – méně chyb „already in use“.

### Beta 0.11 (versionCode 22)
- Telefon může převzít spárování s PS5 od televize: na televizi „S telefonem“, v telefonu „📺 Převzít spárování z televize“ a opsat 4místný kód z televize. Bez přihlašování účtu a PINu z PS5.

### Beta 0.10 (versionCode 21) – dřívější NextGen
- Nově jedna aplikace pro všechny: „Jen televize“ i „S telefonem“.
- Vše z bety 0.9.2 (lepší čtení, slabší televize, české zprávy).
- Telefon dostává z PS5 ostřejší obraz (720p, víc dat) – přesnější čtení v akčních scénách.
- Přepínač v telefonu [📺 Televize | 📱 Telefon] – kde se ukazují titulky, jedním klepnutím.
- Modrý rámeček „Čtení titulků: RUČNĚ“ – čte se jen tam, kde jsou titulky; posuvníky šířky a výšky.
- Zámečky u zeleného, modrého i žlutého rámečku (zamčený rámeček nejde posunout, posuvníky se schovají).
- Šedá nápověda pod tlačítky; v režimu televize jen malý zelený řádek nahoře, nastavení jde posouvat.
- Nic nezamrzne na televizi: po uspání PS5 telefon smaže nápovědu i volby; pojistky 20 s / 45 s / 5 s.
- Otočení telefonu na bok už nepřeruší posílání do televize (aplikace jen na výšku).
- Slabá televize: aplikace doporučí režim s telefonem a upozorní, když člověk zvolí jen televizi.

### NextGen 0.1 (versionCode 20, jen testovací)
- Režim „S telefonem“, volby odpovědí (žlutý rámeček), úpravy polohy titulků z telefonu.
