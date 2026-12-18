# WardenHeart – Fabric mód pre Minecraft 26.2

## Pravidlá
- **Verzie a commity (Lonzi 2026-11-12, nahrádza staré „necommituj bez commitni“):** po každej dávke zmien (keď testy prešli) hneď
  **commit** a zvýš poslednú číslicu verzie v `gradle.properties` (1.5.0 → 1.5.1 → 1.5.2 …, v správe commitu `v1.5.1: …`).
  Veľmi drobná zmena (1 vec) = commit bez zvýšenia verzie; zvyšuj, keď sú v dávke aspoň 2–3 zmeny (Lonzi).
  Novú hlavnú verziu (1.6.0 …) iba keď to Lonzi výslovne povie – vtedy aj `gradlew build` a balík `build/distributions/WardenHeart-v1.6/`
  (jar + fabric-api + INSTALL.txt). Pri patch verziách balík nerob (stačí `runClient` na test). Push iba keď Lonzi povie.
- Dizajn a poradie funkcií: `DESIGN.md` (zdroj pravdy). Pri návrhoch kriticky, s číslami z vanilly – nie „glazing“, nie zbytočný hater.
- Mód je pre dvoch hráčov na LAN, balans nemusí byť „férový“ pre verejnosť.

## Nápady a grafika
- `NAPADY.md` = Lonziho nápady na pokračovanie (esencie, Herobrine/Notch, domčeky v Realme…) – NEROBENÉ, rozoberáme. Je v oboch vetvách.
- Priečinok `grafika/` (iba lokálne, v `.git/info/exclude`, dočasný – po dohrajkaní s grafikou zmazať): zväčšené náhľady našich textúr `<názov>_old.png`,
  návrhy `<názov>_new_a/_b.png`, `_vanilla_26.4/` = vzory z hry. Skutočné textúry ostávajú v `src/main/resources/assets/wardenheart/textures/`.
- Vajíčko Colossa (2026-12-12, Lonzi vybral A – „krásne“): `tools/texgen/gen_colossus_egg.py a <out.png>`, štýl 26.4 vanilla vajíčok. Overené v hotbare (`VisualShowcaseTest`, screenshot `warden_5_hotbar_items`).
- 2026-12-13 v móde (Lonzi vybral): Double Claw B (`tools/texgen/gen_double_claw.py`, volá ho aj `gen_v12_art.py`), luk a šablóna blikajú
  (`tools/texgen/gen_sculk_shimmer.py`, nehybné originály v `tools/texgen/still/`; luk bez blikajúcej bodky na rukoväti – Lonzimu tam vadila;
  pri šablóne nebliká šípka: 3. argument `14d0b2,20f5d2`), vedro s wispom má wispa aj v riadku pod očami (to je vnútro vedra, nie okraj).
  Overené v hotbare (`VisualShowcaseTest`, screenshot `warden_5_hotbar_items`).
- 2026-12-13 druhé kolo (Lonzi vybral), kód `tools/texgen/gen_v17_art.py` → `apply_chosen(tex)` (volá ho aj koniec `gen_v12_art.main()`):
  warden brnenie ako ikony = netheritový tvar s tieňom v warden farbách + blikanie (oblečené brnenie animáciu nepodporuje),
  Warden Horn B (tvar kozieho rohu, tmavý sculk, kostený náustok), plán farm = mrkva, plán build = domček, Builder Wand s fialovou hviezdičkou,
  Pearl = stará perla len jemne dotieňovaná (nové gule sa Lonzimu nepáčili), vedro s wispom má tykadlá.
  Ancient Flint ostáva pôvodný (Lonzi). Cloud Boots (12-14) = modré s bielymi krídielkami (návrh B) + zlatý prúžok okolo členka; oblečené na hráčovi pozri sekciu 12-15.
  `grafika/item`: `<názov>_new` = čo je v móde (GIF = blikajúce), `_old` iba pri nezmenených veciach; nahradené a zamietnuté sa mažú.
- 12-14: Builder Wand ikona je animovaná (8 snímok, hviezdička sa trblieta, odletujú z nej iskry – `builder_wand_frames`;
  FINÁLNE (12-14): Lonzi si palicu nakreslil sám (8 snímok) – `tools/texgen/still/builder_wand_lonzi.gif` (jeho originál, 32×32 so šedým
  pozadím) → `still/builder_wand_lonzi.png` (16×16, šedá 139,139,139 = priehľadná), `apply_chosen` ju kopíruje bez zmeny; moje verzie nechcel),
  Pearl = stará perla s okrúhlym tieňom ako ender perla (Lonzi „super“), roh má ústie tmavo sculk zelené (čierne bolo príliš),
  Cloud Boots zlatý prúžok 2 pixely na čižmu v riadku 6. 26.4.1 = hotfix (RC1: iba nahrávanie svetov > 5 GB na Realms).
  vajíčko Colossa bliká (bodky + srdce „bije“, `gen_colossus_egg.py a out.png` píše pás + .mcmeta), Warden Horn má tmavé ústie
  (svetlé sa Lonzimu nepáčilo), vedro s wispom má pod svietiacim koncom tykadla tmavší pixel.
- Builder Wand iskrí ako prskavka, keď je v ruke: server posiela častice ostatným hráčom (`BuilderWandItem.inventoryTick`),
  držiteľ si ich kreslí sám (`client/WandSparkles`) – v prvej osobe 1,3 bloku pred kamerou pri nakreslenej hviezdičke
  (pri ruke boli tesne pred kamerou obrovské). Screenshot `warden_5b_hotbar_wand_sparkles` (VisualShowcaseTest).
- Spoločné zmeny pre 26.2 aj 26.4: commit na `main`, potom `git checkout 26.4 && git cherry-pick <commit>`.
- Commity BEZ „Co-Authored-By: Claude“ a bez odkazu na session (Lonzi 12-15 vypol).

## 12-15: Podzemné domčeky v Realme + Cloud Boots na nohách
- **Domčeky** (`wardenheart:sculk_dwelling`, Lonziho nápad z NAPADY.md + moje doplnky): `tools/worldgen/gen_dwellings.py` (volá ho aj koniec
  `gen_sculk_realm.py`). Izba 5×5×2 zakopaná (podlaha 6 pod povrchom), vchody 30 % padacie dvierka + rebrík (`hatch`), 30 % schody v jarku
  so smrekovými dverami, 30 % železné dvere + tlačidlá z oboch strán (mobi neotvoria), 10 % piestové dvere (2 sticky piesty v stene, páka pri
  dverách: ZAPNUTÁ = zatvorené, kvázi-konektivita prepne aj spodný piest). 10 rozložení na typ (seed), obraz iba v rozložení 0 (= 10 %).
  Vnútri: crafting table (60 % sviečky), truhla, 70 % pec s niečím vnútri, 50 % posteľ, 1–3 pracovné bloky, 40 % sud, 35 % pult s denníkom
  (5 krátkych hintov po anglicky), pavučiny, soul fakľa, sculk v podlahe. Loot `chests/sculk_dwelling`: zhnité mäso vždy, 60 % jedovatý zemiak,
  40 % pavučiny, 1–3 drobnosti, 1–2× jedlo, 50 % fakle, 35 % XP fľaštičky, 8 % vedro vody (Lonzi 12-15: „aj useful stuff“), **2 % Echo Pearl**. Spacing 12/4 (veže 20/8). Processor: múry sa nestavajú do vzduchu (na svahu trčali).
  `start_height` = 1 − GROUND (hra posúva štart o 1 nadol; s −GROUND bola podlaha 7 pod povrchom).
  Nad plošinkou pred dverami (z −1) NESMIE byť strop: pri vstupe na 1. schod je hlava hráča na y 3,3 a blok na y 3 ho zastavil –
  vchod so schodmi bol neprechodný (Lonzi 12-15). Test `walkOut` naozaj prejde von (survival, drží W); so stropom padne.
- Test + svet pre Lonziho: `gradlew runClientGameTest -Ptests=dwellings` (`DwellingShowcaseTest`, iba keď sa vyžiada): v Realme na x 300
  4 rady (typy) × 3 rozloženia + kópia bez stropov (x 360) na fotky, overí loot, obrazy, otvorenie dverí, prirodzený domček (locate, hĺbka 5–7),
  a skopíruje svet do `run/saves/WardenHeart - domceky` (otvoriť cez `gradlew runClient`). Pozor: `String.format` so slovenským locale píše
  desatinnú čiarku → príkazy cez `fmt` (Locale.ROOT). Náhľady: `grafika/struktury/domcek_<typ>_new.png` (hore zhora, dole zvnútra).
- **Cloud Boots na nohách** modré + zlatý pás (riadok 27) – `gen_v17_art.cloud_worn` zo `still/cloud_worn_gray.png`. Krídielka pri pätách
  (`client/entity/CloudWingsLayer`, textúra `entity/cloud_wings.png` z `gen_v17_art.cloud_wings`) mávajú ako plutvy wispa (rovnaký sínus).
  Iba na hráčoch/mannequinoch (AvatarRenderer), nie na armor stande. Fotky: `VisualShowcaseTest` `warden_4b_*` (zozadu) a `4c/4d` (mannequin).
  Každá noha má vlastný ModelPart (`right`/`left`): submitnuté časti sa kreslia až neskôr, jedna spoločná bola 2× v poslednej póze (obe krídla na jednej nohe).
- **Shrine** (`SherdShrines`, Lonzi 12-15): efekt 30 min (pri shrine sa obnovuje, po odchode dobehne). Častice: guľky + 25 % štvorcípe iskry
  (`particle/shrine_sparkle.png`, `gen_v12_art.shrine_sparkle_texture`) krúžia okolo potu a špirálou sa zužujú nahor; server posiela os potu
  a v „rýchlosti“ uhol / stúpanie / polomer (`ShrineOrbParticle`). Staré „vyzerali ako z 1.7.10“. Náhľad `grafika/castice/shrine_vir_*`.
- **Mapa k ancient city** (vanilla 26.2 ju nemá): `item/AncientCityMap` (vlastná značka `map/decorations/ancient_city.png`,
  `tools/texgen/gen_ancient_city_map.py`), loot `items/ancient_city_map`, kartograf úroveň 4 (20 emeraldov + kompas), vault trial chambers
  5 % / ominous 10 % (Fabric `LootTableEvents.MODIFY`). Test `-Ptests=ancientCityMap` (normálny svet, iba na vyžiadanie) + počty v `towerLoot`.
  V 26.4 je to vanilla `buried_ancient_city_map` (pozri CLAUDE.md vetvy 26.4).
- **GitHub**: verejný repozitár `LonziSlovakia/wardenMod` (12-15, Lonzi chcel verejný), licencia MIT (Lonzi vybral). Vetvy `main` a `26.4`.
  16 starých commitov má Lonziho gmail ako autora – Lonzimu to nevadí. Push po otestovaní.
- **Psy** (12-15, Lonzi „vylepšiť grafiku“): `tools/texgen/gen_hounds.py <sculk a|b> <frost a|b>` (volajú ho aj gen_v12/gen_v15), v móde A:
  Sculk Hound = kostené rebrá na bokoch so svetlom medzi nimi, svietiaca žila po chrbte, konce uší a chvosta; Frost Hound = cencúle od chrbta,
  modrosivé brucho a labky, ľadové konce uší a chvosta. Pozor: telo a hriva vlka sú v modeli otočené – chrbát je bočná hrana plochy boku (`spine_x`).
  Fotky `-Ptests=hounds` (`HoundShowcaseTest`), porovnanie `grafika/entity/hounds_porovnanie_zboku.png` (pôvodné / A / B), Lonzi ešte nepotvrdil.
- 12-15 druhé kolo: Colossus – škvrny blikajú od takmer tmavej (paleta v `SculkColossusRenderer.PALETTE` strieda svetlé a tmavé,
  Lonzi: rozsah jasu 2–12 namiesto 6–12); bez cieľa sa prechádza do 12 blokov od miesta, kde sa objavil (`home` v NBT „Home“,
  `wander()`, test `colossusStroll`). Shrine: iba hviezdičky (Lonzimu sa guľky nepáčili), väčšie, stúpajú a zmenšujú sa ako plamienky.
  Frost Hound = variant `c` (A + pásik na boku z B). Deep Ice tyrkysový a Frozen Cache ako zamrznutý ľad (námraza pri okraji,
  bublinky, v strede priehľadnejší, pri topení praskliny rastú ako pri kopaní) – `tools/texgen/gen_frozen_ice.py`, náhľad
  `grafika/block/`. Ľad a Colossus paleta zatiaľ overené iba náhľadom (hra nešla spustiť – pád AMD OpenGL drivera `atio6axx.dll` pri štarte).
- **Battle Tower + Sculk Tyrant** (12-15): `tools/worldgen/gen_battle_tower.py` (spúšťa ho aj gen_sculk_realm) – štvorcová veža 11×11,
  5 poschodí po 6 blokov, na každom vanilla trial spawner (zombie, skeleton, pavúk, stray, breeze), schody striedavo na východnej a
  západnej stene (treba prejsť cez miestnosť), truhla s `trial_chambers/supply` + 2 pots, hore aréna 15×15 s 2 vaultmi (kľúče zo
  spawnerov) a bossom z entity v NBT šablóny. Spacing 49 (≈ 1 na 6 malých veží), exclusion zone 4 chunky od `sculk_tower`.
  Boss `entity/SculkTyrant.java` (300 hp, brnenie 10): spí (kľačí, päste na zemi), zobudí ho survival hráč do 9 blokov alebo úder;
  päsť zblízka 9, slam oboma päsťami 14 (18 tickov nápraha), každých 8 s (pod 50 % 5,5 s) `SoulFireball` – modré častice, zásah 7 +
  výbuch 4 bez Explosion (žiadne bloky). Boss bar iba keď je hore, do 48 blokov. Loot `entities/sculk_tyrant` (totem vždy, echo, diamanty,
  30 % netherite ingot, 25 % enchanted golden apple). Model `SculkTyrantModel` + skin `tools/texgen/gen_tyrant.py`.
  Test `-Ptests=battleTower` (šablóna, boj, loot, generovanie v Realme), náhľady `grafika/veza/`. Lonzi to ešte nevidel v hre.
- Frozen Cache: vkladanie vecí ostáva iba v creative (Lonzi 12-15 ok). Ľad + cache náhľad v hre: `-Ptests=ice`.
- Sculk trim: 5 návrhov v `grafika/trim/` (NAPADY.md), čaká na výber.
- Mason kope všetko (aj hlinu) krompáčom z truhlice a rovnako rýchlo: 2 bloky na švih, pauza `MINE_DELAY_TICKS`, tvrdosť bloku nerozhoduje.
- Lonzi 12-15: udržiavať 26.2 aj 26.4 – všetko, čo ide, aj do 26.2 (veci s 26.4 blokmi iba v 26.4).

## Ako spustiť a testovať (pre Lonziho aj pre agenta v novej konverzácii)
Projekt je na Windowse, Gradle sa spúšťa z WSL cez `cmd.exe` s JDK 26 (cesta k JDK je nutná, systémová Java je iná):
```
cd /mnt/c/Users/lonzi/Downloads/Projects/wardenMod
cmd.exe /c 'set "JAVA_HOME=C:\Users\lonzi\.jdks\openjdk-26.0.2.1" && gradlew.bat <úloha> --no-daemon --console=plain'
```
- `build` = jar do `build/libs/`, potom ho skopíruj do `build/distributions/WardenHeart-v<verzia>/` (balík pre Lonziho).
- `runClient` = hra na ručné skúšanie (svety v `run/saves`). Spúšťaj na pozadí, Lonzi ju zavrie sám.
- `runClientGameTest` = automatické testy v skutočnej hre (`src/gametest`), výstup do súboru, napr. `> build/gametest.log 2>&1`.
  Kontroly píšu `[wardenheart-test] OK: …`, chyba = `AssertionError` (prvá zastaví beh). Screenshoty v `build/run/clientGameTest/screenshots`.
  **Púšťaj iba testy toho, čo sa menilo:** `-Ptests=wisp,colossus` (názvy sekcií = metódy v `V12FeaturesTest.runTest`,
  alebo celé triedy `V12FeaturesTest`, `SculkRealmTest`, `VisualShowcaseTest`; `rosite` pustí aj `SculkRealmTest`, lebo kontrola žily je tam).
  Celý beh ~6 min, jedna sekcia ~40 s. Celý beh iba pred vydaním verzie.
- `runServer` = dedikovaný server (rýchla kontrola worldgenu/`/locate`): pripraví sa `run/eula.txt` + `run/server.properties`, príkazy cez stdin, potom tie súbory a `world_servertest` zmaž.
- JDK 26 kompiluje na Java 25 (`release = 25`). Mód potrebuje Fabric Loader ≥ 0.19.3 a Fabric API 0.158.0+26.2.
- Balík pre kamarátov = jar + `fabric-api-0.158.0+26.2.jar` (z gradle cache) + `INSTALL.txt`. V IntelliJ je run konfigurácia **Minecraft Client**.
- Ak padne okno v `atio6axx.dll` (AMD ovládač): zapojiť nabíjačku, prípadne reštart PC. Nie je to chyba módu.

## Pri každej zmene funkcie (bez pripomínania) – postup
1. **Kód + test**: kontrola do `V12FeaturesTest` (nová sekcia `vXYZ` alebo existujúca), spusti **iba dotknuté sekcie** (`-Ptests=…`).
   Celý beh (~7 min) iba pred finálnou verziou / balíkom. Vizuálne zmeny over screenshotom z testu alebo náhľadom textúry.
2. **Kniha** (`item/GuideBook.java`), zvýš `BOOK_VERSION` (inak sa hráčom neobnoví):
   - kapitoly 1–3 = **iba náznaky**, nič neprezrádzať (kde hľadať, nie ako to funguje) – Lonzi 2026-11-13;
   - kapitola 4 = recepty (obrázky receptov: `tools/texgen/gen_book_recipes.py`, poradie = glyphy U+E000…);
   - kapitola 5 = všetko podrobne, začína stranou **SPOILERS**;
   - **tajné** veci (Double Claw a bonus 2 Claw, Rosite + rosite náramok, Disc 5) iba v pro knihe (`proPages`, `/wardenprobook`),
     v normálnej najviac hint; strana max 14 riadkov – over sekciou `bookPages`.
3. **Lang** `assets/wardenheart/lang/en_us.json` (nový blok: `block.` aj `item.` kľúč). Itemy **bez popisných tooltipov** (ako vanilla),
   jediná výnimka je riadok so šperkom náramku.
4. **Generované súbory** (štruktúry, worldgen, textúry) meň v `tools/worldgen/*.py`, `tools/texgen/*.py`, nie ručne – a pozor, čo prepisujú
   (pozri „Tipy pre agenta“).
5. **CHECKLIST.md**: na koniec pridaj sekciu `## vX.Y.Z` s bodmi, čo má Lonzi skúsiť v hre.
6. **CLAUDE.md**: nová sekcia `## vX.Y.Z (dátum)` navrch bloku verzií (čo, prečo, Lonziho rozhodnutia a zamietnutia) a aktualizuj
   „AKTUÁLNY STAV“ (verzia, commit). Neplatné veci zmaž.
7. **Verzia + commit** (pravidlo hore): `gradle.properties` `version=` +1 v poslednej číslici, ak sú v dávke aspoň 2–3 zmeny; commit
   `vX.Y.Z: …` (e-mail v repe je nastavený). Pri finálnej / hlavnej verzii alebo keď Lonzi povie „build“: `gradlew build`, jar do
   `build/distributions/WardenHeart-vX.Y/` (starý jar zmaž), v `INSTALL.txt` názov jaru.
8. **Na konci**: spusti **jedno** okno hry (`runClient` na pozadí) a povedz, čo je overené testom a čo nie.

## AKTUÁLNY STAV (2026-11-13) – začni tu
- Verzia **1.6.0** (2026-11-27, Lonzi „nastav to na 1.6“) = hlavná verzia, balík `build/distributions/WardenHeart-v1.6/`. Predtým 1.5.8 (balík `WardenHeart-v1.5/`).
- Git: **pracuje sa na `main`** (2026-11-26 Lonzi: v1.2 fast-forward mergnutá do main, obsahuje všetko po v1.5.12). Staré vetvy `v1.1`, `v1.2` ostali, sú v main. **Nepushnuté**:
  remote `origin` = github.com/LonziSlovakia/wardenMod (verejný od 12-15).
- Ručne v hre Lonzi veľa vecí ešte neotestoval – zoznam v `CHECKLIST.md` (podľa verzií). Keď niečo otestuje, odškrtni / zmaž.
- Otvorené nápady: `NAPADY.md`.
- Podrobnosti každej verzie: sekcie „Verzia v1.3“ … „v1.5.8“ nižšie (najnovšie hore v bloku v1.5.x).
- **v1.6.5** (bez balíka): Echo Sentinel ako echo golem. **v1.6.4**: creative usporiadaný + všetky náramky, svetlo 15. **v1.6.3**: Lantern charm plynulo (fade + stopa). **v1.6.2**: výkon – Masoni rozhodení v čase, prilba posiela menej. **v1.6.1**: Lantern charm, bar Cloud Boots 0,45 s. **v1.6.0** (balík): Cloud Boots úplná imunita na pád, bar po 0,3 s. Pred ňou bez balíka: v1.5.16 = vyšší skok zo zeme cez mixin, bar po 1 s; v1.5.15 = oba skoky Cloud Boots väčšie; v1.5.14 = pád po cloud skoku nezraní, bar hneď po skoku zo zeme; v1.5.13 = dvojitý skok prepísaný. Predtým: v1.5.9 = obsah knihy + Mason „jeden plán naraz“; v1.5.10 = bar Cloud Boots, obrázky anvil/brewing/pec, náramok pravým klikom;
  v1.5.11 = obrázky šperkov, súmerné plusy, bar až po 1,25 s; v1.5.12 = bar ako konský, dvojitý skok aj v creative. Sekcie nižšie.

## Tipy pre agenta (z doterajšej práce)
- **Zdrojáky Minecraftu 26.2** (overiť API pred písaním mixinu): `.gradle/loom-cache/minecraftMaven/net/minecraft/minecraft-common-*/26.2/*-sources.jar`
  a `minecraft-clientOnly-*…-sources.jar`, napr. `unzip -p <jar> net/minecraft/world/entity/LivingEntity.java | grep -n …`.
  Fabric API zdrojáky: `~/.gradle/caches/modules-2/files-2.1/net.fabricmc.fabric-api/<modul>/…-sources.jar` (cez `/mnt/c/Users/lonzi/.gradle`).
- **Generátory prepisujú súbory**: `gen_sculk_realm.py main()` prepíše celú dimenziu a loot veží – na zmenu jednej veci volaj len jej funkciu
  (napr. `write_remains()`, alebo `write_nbt(...)` pre rosite). `gen_v15_art.py` po `gen_colossus.py` spusti znova (rozdelenie žiary).
  `items/tide_ring.json` je ručný (select podľa šperku) – generátor ho už neprepisuje.
- **Testovací svet** je plochý (y −60 povrch, končí na −64, more −63) a bez štruktúr (okrem `SculkRealmTest`). Hráča v teste nedávaj do
  vzduchu v survivale (pád ho zabije a vyprázdni sloty) – na fotky `gamemode spectator`. Creative hráč nie je cieľ Colossa.
- Pred „hotovo“ vizuálne veci over screenshotom z testu (`context.takeScreenshot`) a náhľadom textúr (zväčšený PNG v scratchpade).
- Na konci dávky Lonzi chce **jedno** okno hry (`runClient` na pozadí) – skontroluj, či už nebeží iné (nie dve naraz).

## Stav (2026-11-06, staršie)
- Projekt: `C:\Users\lonzi\Downloads\Projects\wardenMod` (bol omylom v koši, obnovený). Textúry vedľa v `Downloads\Projects\wardenheart_textures`.
- Builder's Wand MÁ recept (staff + torchflower, pitcher plant, torchflower seeds, rabbit foot – všetko zo snifferov). Lodestone siete nerobíme, Lonzi skôr použije mód Waystones (má Fabric build pre 26.2, potrebuje knižnicu Balm; spolu s naším módom netestované).
  Testovací build v1.2 je v `Downloads\WardenHeart-v1.2\`.
- `runClientGameTest` na batérii padá v `atio6axx.dll` (AMD OpenGL ovládač z 2022) pri `glfwCreateWindow`, pred kódom módu.
  Riešenie: zapojiť nabíjačku (overené 2026-11-06). Vulkan v options ani `SHIM_MCCOMPAT` nepomohli.
- Commit e-mail v repozitári nastavený na `72870876+LonziSlovakia@users.noreply.github.com` (predtým tam bol osobný gmail).
- Run konfigurácie v `.idea/runConfigurations` boli prepísané na novú cestu (Loom ich sám neprepíše, keď existujú).

## História 2026-11-11 (v1.2 zadania – hotové)
Hotové a otestované v hre (`V12FeaturesTest`, 63 kontrol):
- Svätyne: dosah je **kocka**, nie guľa; čiara dosahu je štvorec.
- Recepty: `staff` (diamanty + emerald + stick), `builder_wand` (staff + torchflower, pitcher plant, torchflower seeds, rabbit foot), mason má v strede creaking heart.
- Mason, nové poradie tierov: 0 nič (tuff čiapka) → 1 Golden Carrot zvieratá (zlato) → 2 Copper Axe stromy (meď) → 3 Diamond Hoe farma (diamant)
  → 4 Sulfur stavanie (sulfur) → 5 Netherite Pickaxe kopanie (netherite). Kopanie: box z plánu, od prvého rohu, zhora, 2 bloky naraz, iba čo zvládne krumpáč z chestky.
  Plán má módy cez G (animals/trees/farm/build/mine, index = tier − 1), ikona plánu naklonená s mini ikonou módu. Oblasť z plánu nahrádza „okolo chestky“ (max 48 blokov strana).
  Dosahy bez plánu: zvieratá a plodiny 20, stromy 32, túlanie 10. Vrecúško na chrbte rastie s nákladom (synced `DATA_LOAD`).
- Easter egg Disc 5 (`block/DiscFiveSecret.java` + `JukeboxBlockEntityMixin`): kým je Disc 5 v jukeboxe, slot sa plní modrým pásikom, po 2 MC dňoch vypadne ender perla + blaze powder.
- **Sculk Digester** (`block/SculkDigesterBlock.java`): zožerie itemy hodené do otvoru, za každých 10 dá 1 XP. Recept 8× sculk + copper nugget hore v strede.
- **Echo Sentinel** (`entity/EchoSentinel.java`): hráč položí sculk sensor na sculk catalyst (`BlockItemMixin`). 60 HP, nehybný, dosah kocka 30, raz za 3 s uberie hostile mobovi 10 % max života, bossov ignoruje.
- **Sculk Hound** (`entity/SculkHound.java`, dedí z Wolf): echo shard pri ochočenom vlkovi ho premení. Beží pred hráčom, útočí na hostile (nie creeper), prvé uhryznutie stun 3 s (cooldown 10 s),
  echo shard lieči, Warden Heart = jedno oživenie. Bez tierov (Lonzi).

- **Colossus je boss Realmu** (napísané a skompilované 2026-11-11, test v hre ešte nebežal): `entity/SculkColossus.java` – 1250 HP, akcie ROAR/SLAM/PULL/BEAM
  (synced `DATA_ACTION`, animácie v generovanom modeli z `gen_colossus.py`), trasenie obrazovky = `ClientboundHurtAnimationPacket`. `PocketDimensionBoss`/`BossFightEvents` pracujú s `Mob`, nie Warden.

- Colossus má **1024 HP** (strop hry) a každý zásah sa škáluje tak, aby vydržal ako pri 1250 (`hurtServer`). V teste použil všetky 4 akcie a šiel po hráčovi.
- 3× viac divých wispov (`WISP_SPAWN_RARITY` 3→1, skupiny 2–3).
- Loot veže: 3 % Warden Heart, 10 % 1–3 kôpky 1–6 sculku, 20 % 1–2 pavučiny (v `gen_sculk_realm.py`).
- **Rosite** (TAJNÉ ako Double Claw: nie je v creative tabe, kniha iba naznačuje „something pink“): `rosite_ore` v sculku 2–5 blokov pod povrchom Realmu, nikdy pri vzduchu,
  1 pokus na 24 chunkov (`ROSITE_CHUNKS`), v tagu `c:ores` → wisp naň ukáže. `item/RositeInfusion.java` + `mixin/AnvilRositeMixin`: Rosite + zbraň/nástroj/spear/luk na kovadline
  (5 levelov, raz na item) = +10 damage a polovičný attack speed. Luk nemá atribút damage, jeho šípy dajú +10 ako druhý zásah; rýchlosť naťahovania ostáva.
- Kniha (BOOK_VERSION 8): nové strany k masonovi, plánu, houndovi, sentinelovi, digesteru, bossovi; recepty staff/wand/digester; easter egg strana o Disc 5 medzi dvoma
  stranami zoznamu svätýň; ružový hint za stranou o vežiach. Ozdobné strany kapitol sú teraz glyphy U+E040… (recepty rástli do U+E010).
- **Wishing Witch** (`wish/` balík: `WishWitch`, `WishMenu`, `WishPool`, `WishTextPayload`; klient `screen/WishScreen`, `entity/WishWitchRenderer`): 20 % swamp hutov ju má namiesto
  čarodejnice (`mixin/SwampHutPieceMixin`). Každý hráč má jednu výmenu za celú hru: chce náhodný survival item (uložený na hráčovi, nemení sa) a dá 1 kus toho, čo hráč napíše.
  Zakázané priania: Nether Star, Warden Skull, Warden Heart + veci len z creative (`WishPool.NOT_IN_SURVIVAL`). Je nezraniteľná. NAPÍSANÉ, klient + test ešte neskompilované/nespustené.

- Model bossa je zámerne nepravidelný (Lonzi: „nie úplne kockatý, ako Warden/Creaking“): v `gen_colossus.py` je blok nezrkadlených častí (hrb s platňami, výrastky,
  úponky ako ploché výrezy materiálu `tendril`, zuby, hrebeň), zlomený pravý roh, tmavší okraj každej steny a žiariace praskliny. Časti sa radia samy (rodič pred dieťaťom).
- Pritiahnutie bossa: `PULL_SPEED` 1.8 = namerané ~4,6 bloku. Rosite ore: offset -2..-1 (hra sama pridá 0–2 nadol), inak padalo pod sculk a nevzniklo.

- Celý `runClientGameTest` prešiel 2026-11-11 (78 kontrol vo `V12FeaturesTest` + staršie testy), jar s tým všetkým je v `Downloads\WardenHeart-v1.2\`.
  Okno Wishing Witch je o 18 px vyššie než truhlica (`WishMenu.INVENTORY_Y`), našepkávač názvov sa kreslí vpravo vedľa okna.

ZOSTÁVA:
1. „Oprav názov siphonu“ – nejasné, čo je zle (titulok Siphoning Table vyzerá OK), spýtať sa Lonziho.
2. Cloud boots: zatiaľ nerobiť, len si pamätať (endgame item, dvojitý skok; kde sa získajú, nie je rozhodnuté: za Netherom alebo 5 % vo veži).
3. Commitnuté 2026-11-12 ako v1.5.0 (branch `v1.2`, všetko od v1.1).

## Verzia v1.3 (2026-11-12 večer; `version=1.3.0`, testy v V12FeaturesTest)
- **Wishing Witch**: `HUT_CHANCE` 0.5. Po splnení priania je čarodejnica „spent“ (synced `SPENT`, uložené „Spent“):
  kameň na klobúku zhasne (textúra `wish_witch_spent.png`, kým nie je spent svieti `wish_witch_glow.png` cez GlowLayer),
  dym + zvuk FIRE_EXTINGUISH, a **ďalšie prianie už nedá nikomu** (moje rozhodnutie: zhasnutý kameň = vyčerpaná). Hráč má stále aj vlastný limit 1 prianie.
- **Okno čarodejnice**: rámček požadovaného itemu je modrý (textúra), zelený keď je v platbe správny item, červený pri nesprávnom
  (kreslí `WishScreen.drawRequestRim`). Po splnení priania textové pole stratí fokus (bez kurzora).
  Priať si NEDÁ: brnenie (head/chest/leg/foot_armor), meče, sekery, krompáče, lopaty, motyky, kopije – okrem `chainmail_*` a `golden_*` –
  a Warden Bow (obyčajný luk áno). `WishPool.isGrantable`; ako PLATBU ich čarodejnica pýtať môže (`randomRequest` používa `isWishable`).
- **Colossus**: napriahnutie najprv 1.3×, potom (v1.3) o 30 % kratšie: SLAM hit 12/26, PULL vlna 20/36, BEAM výstrel 55/71 tickov; ROAR bez zmeny,
  pri štarte akcie si zamkne smer (`lockedYaw`) aj cieľ lúča (`beamAim` = oči hráča v momente štartu) a počas SLAM/PULL/BEAM sa neotáča → dá sa ujsť.
  `BEAM_DAMAGE` 16.5 (bolo 22, „shriek“ = lúč). Animácie v `gen_colossus.py` posunuté podľa nových čísel.
- **Rosite** = štruktúra `wardenheart:rosite_vein` (jigsaw, VŽDY 1 blok – Lonzi; 3 šablóny deep/middle/high = 3/2/1 pod vrchným blokom,
  `OCEAN_FLOOR_WG`, start_height -4, random_spread 7/2 ≈ 1 na 49 chunkov = polovica pôvodných 5/2). Starý feature `rosite_ore` zmazaný. `/locate structure wardenheart:rosite_vein` (v Realme).
- **Wisp**: v Realme hľadá do 16 (inde 8), divé fungujú, keď je hráč do 60 blokov. **Amethyst Shard** = navždy „Amethyst Wisp“
  (fialové konce tykadiel, `sculk_wisp_amethyst.png`), jeho ping = PRESNE normálny ping (vibrácia, chichot, zasiahnutá ruda
  sa trasie s „ding“ – Lonzi chcel, aby ho nestratil; od v1.4 je FIALOVÁ, nie tyrkysová) + iskričky END_ROD, a od zasiahnutej rudy „mexická vlna“: šíri sa
  IBA po rudách, ktoré sa dotýkajú (aj hranou/rohom), nikdy cez kameň (Lonzi to tak chcel, prvá verzia svietila všetky rudy v dosahu),
  rudy po jednej (poradie BFS od zasiahnutej), každá o 4 ticky neskôr s vlastným cinknutím → ding prvej + cinknutia ostatných = počet rúd v žile, max 64 rúd. Obrys rýchlo nabehne a 26 tickov bledne do tmavofialovej, potom zhasne (`WispOreGlow.applyFade`).
  Divých wispov o 1/5 menej (`WISP_SPAWN_CHANCE` 0.8).
- **/wardenprobook**: `GuideBook.isAdmin` – OWNER úroveň A v integrovanom svete iba hostiteľ (LAN hostia s cheatmi ho nevidia), na serveri op 4.
  Pozor: Lonzi v svojom svete s cheatmi JE hostiteľ → príkaz vidí, to je správne.
- **Mason drevorubač**: aj bambus (≥6) a cukrová trstina (≥3) – `MasonTrees.findStalk`, zreže celé vrátane spodku a zasadí späť
  (bambus ako `bamboo_sapling` z itemu Bamboo, trstina sama seba).
- **Builder's Wand rotate**: blok, ktorý by po otočení nevydržal (fakľa na stene…), sa dropne ako item; rebrík preskočí strany bez opory.
- **Obchody dedinčanov** (dáta, `VillagerTradesMixin` pridá po vanilla sade aj `wardenheart:<profesia>/level_<n>`, ak existuje):
  cartographer L1 Mason's Plan (4 emeraldy + 2 papier, vždy), cleric L4 netherite scrap za 7 emerald blokov (15 %),
  mason L5 Tuff Mason za 3 emerald bloky (5 %), leatherworker L5 sponge za 24 emeraldov (50 %). Šanca = `merchant_predicate` random_chance.
- Kniha BOOK_VERSION 9 (wisp ametyst hint, lumberjack bambus); pro kniha: locate rosite, čarodejnica spent, obchody.

- **STAV OVERENIA v1.3 (2026-11-12 ~03:30)**: `build` OK, balík `build/distributions/WardenHeart-v1.3/` (jar 1.3.0 + Fabric API + INSTALL.txt).
  Dedikovaný server (v1.2 dávka) štartoval bez chýb, locate rosite OK. `runClientGameTest` NEPREBEHOL ani raz od ~02:00:
  AMD ovládač (atio6axx.dll) padá v `glfwCreateWindow` – aj na nabíjačke, aj s `--args=--graphicsBackend=opengl|vulkan`,
  aj so `SHIM_MCCOMPAT`. `runClient` medzitým 2× naštartoval (02:51, 03:14), o 03:28 už padol tiež → stav systému/ovládača, nie mod.
  Lonzi testoval ručne v1.2 dávku (čarodejnica „nádherne funguje“). Nové testy medzitým prešli (2026-11-12, po reštarte PC ovládač nepadal).

- **Sculk Hound**: 50 HP (vlk 40), rýchlosť 0.4 (vlk 0.3), damage 6 (vlk 4) – Lonzi 2026-11-12.

### Test v1.3 (2026-11-12 dopoludnia): celý `runClientGameTest` PREŠIEL 2× po sebe (95 kontrol OK), jar v `build/distributions/WardenHeart-v1.3/` aktualizovaný
Opravy, ktoré test našiel:
- `TuffMasonRenderer`: statické `new ItemStack(...)` v poli ikoniek zhodilo reload rendererov („Components not bound yet“) → svet sa nevykreslil (padlo by to aj v hre).
  Teraz pole `Item[]` a ItemStacky lenivo pri prvom vykreslení. **Pravidlo: v klientskych triedach nikdy statický ItemStack, ktorý sa načíta pri štarte.**
- Rosite (štruktúra sa volá `rosite_vein`, ale je to VŽDY 1 blok – Lonzi; trochu hlbšie než 3 pod povrchom mu nevadí): hra jigsaw štart sama posunie o 1 nadol (ground level delta) → `start_height` −4 → **−3**; šablóna 2×3×2 → **1×3×1** (výška sa meria v strednom stĺpci šablóny).
  Hĺbka sa ráta od terénu zo šumu; boulder/pond, ktorý sa pridá neskôr, môže pridať blok navrch – to je OK. Test je v `V12FeaturesTest.rositeVein`, volaný zo `SculkRealmTest`
  (V12 svet má vypnuté generovanie štruktúr).
- Colossus: smer sa zamkne hneď v `startAction`, `lockedYaw` je `wrapDegrees` (−180..180), move control dostane cieľ = vlastná pozícia
  (inak ho posledný krok chôdze v ten istý tick otočil o ~11°) a look control počas zamknutia mieri do zamknutého smeru (`holdLockedFacing`).
- Colossus pri CHÔDZI krúžil (Lonzi videl točenie o >270°; namerané 1598° otočenia na 10 blokov k stojacemu hráčovi): vanilla pathfinding
  pre 4 bloky širokého moba dáva waypointy bokom a nová cesta každých 10 t začínala bodom za ním. Teraz `walkTo`: keď je medzi ním a hráčom
  voľno (lúč od nôh), ide rovno cez move control, pathfinding iba okolo stien. Telo sa pri chôdzi otáča max `BODY_TURN_SPEED` 8°/tick
  (vlastný `MoveControl.rotlerp`), hlava 30° → hlava ide prvá. Test: sekcia `colossusWalk` (otočenie < 120°).
- Pro kniha: strany Rosite a Commands sa nezmestili (max 14 riadkov) → rozdelené (veta o krompáči ide na stranu s kovadlinou, `/summon ice_wisp` + `/give` na vlastnú stranu).
- Testy: wisp sa pred ametystom odviaže (klik na vlastné zviera na vôdzke ho vo vanille iba odviaže); bambus: výhonok môže medzi kontrolami vyrásť → berie sa aj mladý bambus.

### v1.3 – pridané v druhej dávke (2026-11-12 noc; OVERENÉ testom 2026-11-12, pozri vyššie)
- **Ametystový wisp**: každá ruda žily cinkne zvlášť (4 ticky od seba) → počet cinknutí = počet rúd.
- **Colossus CHARGE** (5) + **DAZED** (6): zriedka (cooldown 700 t, 1/3 šanca keď je hráč 9–30 blokov), 14 t napriahnutie s otvárajúcimi
  sa ústami, beh 0.9 b/tick na miesto, kde hráč stál na začiatku (zamknutý smer), zrazí čo je v ceste (14 dmg + odhodenie),
  potom 20 t omráčený (kritické iskry nad hlavou). Animácie `charge`/`dazed` v gen_colossus.py.
- **Echo Sentinel**: otvorenie aj zatvorenie očí = GRINDSTONE_USE (nízko), útok = BEACON_AMBIENT hum.
- **Siphoning Table**: vlastný zvuk `wardenheart:block.siphoning_table.siphon` (ModSounds + sounds.json z vanilla .ogg, vrstvený so sculk bloom + ametyst).
- **Mason**: ikonka nad hlavou podľa práce (`DATA_ACTIVITY`, `TuffMasonRenderer.ACTIVITY_ICONS`): krompáč/tehly/pšenica/sekera/sadenica/truhla/
  kostná múčka/zlatá mrkva; bariéra 8 s keď hlási, že niečo chýba (správy s `.no_` alebo `_broke`).
- **Echo Pearl** (ender pearl + echo shard): v Realme → Overworld 300–900 blokov od miesta vstupu (PortalReturnTracker) alebo spawnu, suchá pevná zem,
  minie sa, cooldown 60 s. Mimo Realmu nič.
- **Spore Honey** (honey bottle + spore blossom) → brewing: Thick Potion + Spore Honey = Potion of Satiation 4 min, + redstone 20 min.
  Efekt `wardenheart:satiated`: `FoodExhaustionMixin` ruší `Player.causeFoodExhaustion` (liečenie z plného jedla stojí jedlo ďalej),
  `HudFoodMixin` kreslí zlatý obrys každej paličky (`textures/gui/food_golden_outline.png`).
- **Ice Wisp** (`entity/IceWisp.java`): v 20 % igloo (IglooPieceMixin, stred miestnosti 3,1,3, kocka seedovaná pozíciou), zamrznutý v ľade, nezraniteľný,
  pevný. 3 fázy × 50 s topenia, keď horia ≥3 campfire do 4 blokov; obal sa zmenšuje/presvetľuje (IceWispRenderer.IceShell, textúry ice_wisp_shell_1..3).
  Po roztopení letí k hráčovi, zasmeje sa (witch celebrate), zmizne a nechá **Frozen Echo Shard** (pec → Echo Shard).
- **Cloud Boots** = Frozen Echo Shard + Gold Ingot + Feather + Leather Boots: dvojitý skok (CloudJump + CloudJumpClient, druhé stlačenie skoku vo vzduchu,
  raz do dopadu), materiál CLOUD (ako zlato, 2 armor), tag `piglin_safe_armor`.
- Textúry v1.3: `tools/texgen/gen_v13_art.py` (prefarbené vanilla textúry). Kniha BOOK_VERSION 10.

## Verzia v1.4 (2026-11-12 popoludní; `version=1.4.0`, balík `build/distributions/WardenHeart-v1.4/`, testy: sekcia `v14`)
Overené testom (sekcie v14, colossus, colossusWalk, v13, wisp, sentinel, bookPages, SculkRealmTest). V hre ručne NEOVERENÉ.
- **Colossus úder (SLAM)**: dosah 7 → 9,5 (od stredu; je 4 široký), zásah v kruhu 9,5 okolo bodu 4 bloky pred ním, ruky hore za 5 t,
  dopad v 7. ticku (bolo 12), akcia 20 t (bolo 26). Pri hráčovi blízko môže udrieť už 15 t po predošlej akcii (`SLAM_EARLY_TICKS`),
  ale nikdy dva skoršie údery po sebe (`lastAction`) – inak hráča odhodeného na 13 blokov len dookola mlátil a nikdy nerevol/nestrieľal.
- **Colossus chôdza**: rovno k hráčovi (`walkTo`), telo max 8°/tick – pozri „Test v1.3“ vyššie.
- **Ametystový wisp**: druhý ametyst už nezoberie (`mobInteract`), prvá ruda fialová (`WispOreGlow.schedule(..., amethyst)`),
  vlna 6 t na rudu (bolo 4), celá najviac 100 t = 5 s (veľká žila ide rýchlejšie, každá ruda cinkne raz; BFS má visited, zacykliť sa nedá),
  rosite vo vlne/pingu = zvláštny zvuk (note block chime 2.0 + amethyst resonate 0.6 + level-up potichu).
- **Ice Wisp**: v PIVNICI igloo (`IglooPieceMixin`, šablóna `igloo/bottom`, miesto 3,1,5 pred celami), `IGLOO_CHANCE` 0.4 pivníc
  (pivnicu má polovica igloo → ~20 % igloo ako predtým). Test: 4 z 20 igloo, y −38 (igloo stoja na kamennom bloku, plochý svet končí na −64).
- **Cloud Boots**: druhý skok `JUMP_POWER` 1.02 = ~6 blokov (3× z 0.55 = 2 bloky), po ňom žiadny pád až do dopadu (`CloudJump.AIRBORNE`). Netestované automaticky.
- **Spore Honey** sa dá vypiť: 3 s Nausea, +2 jedlo (1 stehienko), Instant Health = +2 srdcia, fľaša ostane. Stále aj prísada do brewingu.
- **Potion of Satiation** (Satiation = správne anglicky: nasýtenie; saturation je vanilla mechanika): pri začiatku efektu plný hunger bar (`SatiatedEffect.onEffectAdded`).
- **Echo Sentinel**: na tvári pár tmavších sculk bodiek (ručne rozmiestnené v `gen_v12_art.py`, nie v páse očí).
- **Kniha** (BOOK_VERSION 11): nadpisy Warden Leggings/Boots/Tools; v zoznamoch ch.1/ch.2 už nie je omylom tučné „Void Shard“/„Bookshelf“;
  recepty Echo Pearl, Spore Honey, Cloud Boots (glyphy U+E011–E013), strana brewing + pec; nové strany Potion of Satiation, Ice Wisp, Wishing Witch
  (Lonzi: v knihe všetko okrem tajných – Rosite, Disc 5, Double Claw – tie iba hint / pro kniha).

## Verzia v1.5 (2026-11-12 večer; `version=1.5.0`, balík `build/distributions/WardenHeart-v1.5/`, testy: sekcia `v15`)
Celý `runClientGameTest` prešiel (109 kontrol) po pridaní slotov; potom ešte v15 2× po prerobení Frozen Cache. V hre ručne NEOVERENÉ.
- **Accessory sloty** (`accessory/` balík + `PlayerAccessoryMixin`, `InventoryMenuMixin`, `TotemSlotMixin`, `RingSwimMixin`, klient
  `InventoryScreenMixin`, `CreativeInventoryMixin`): v inventári na x 77, y 8 (totem) a y 26 (prsteň), nad off-handom, menu sloty 46/47.
  Ukladá sa s hráčom (`WardenHeartAccessories`), pri smrti vypadne (keepInventory = ostane), `COPY_FROM` prenesie. Shift-klik ich tam aj vráti.
  V creative inventári sú skryté (inak by boli cez hotbar). Totem zo slotu zachráni ako v ruke (ruka má prednosť).
- **Pearl Clam** (`PearlClamBlock`): dno oceánov okrem warm (coral), ≥ 8 pod hladinou, `rarity_filter` 3; s perlou svieti 6 a je pootvorená;
  pravý klik dá **Pearl**, zatvorí sa, nová perla ~1 MC deň (random tick 1/18); ruka ju nerozbije (iba krompáč), lastúra sama iba so Silk Touch.
- **Tide Ring** = kovadlina: Dried Kelp Block (vľavo) + Pearl (vpravo), 3 levely (`AnvilTideRingMixin`; zo stohu kelp blokov ide iba 1).
  **Šperk** (`RingCharm`, komponent `wardenheart:ring_charm`, recepty `tide_ring_charm_*`): ring + String + copper nugget (kopanie +15 %) /
  iron nugget (+2 armor) / gold nugget (piglini = zlato cez `PiglinGoldRingMixin`, Luck +1) / diamond (+2 srdcia); jeden naraz, nový nahradí starý.
  Ring V ring slote: šprint ×1.5 na súši (`ADD_MULTIPLIED_TOTAL` 0.5 iba pri šprinte),
  plávanie ×1.5 (`RingSwimMixin` násobí ťah v `travelInWater`, odpor vody ostáva), `oxygen_bonus` +1 = vzduch 2× dlhšie. Chôdza bez zmeny.
- **Echo Sentinel**: dosah 25 (bolo 30). n Sentinelov do 25 blokov: každý útočí n^0.25-krát zriedkavejšie a slabšie → skupina = √n
  Sentinelov (synced `DATA_CROWD`), unavené oči = tlmené textúry `*_tired.png`.
- **Colossus brázda** pri CHARGE (`plowFurrow`): iba tag `wardenheart:colossus_crushes` (sculk, sculk_vein) – žila sa rozdrví, sculk pod nohami
  → cobbled deepslate, ale nie keď na ňom niečo stojí (shriekery výziev stoja na sculku). Portál/výzvy nie sú v tagu = nedotkne sa ich.
- **Frost Hound** (`FrostHound`): krotený vlk + položený Frozen Echo Shard (`SculkHound.convertNearbyWolves` pre oba druhy). 45 HP, 5 dmg,
  0.35; uhryznutie Slowness II 3 s + námraza (ticksFrozen 120 < 140 = bez damage); útočí na monštrá (nie creepery); snehová guľa lieči 4.
  Cesta NEzamŕza (Lonzi).
- **Frozen Cache + Deep Ice** (`FrozenCacheBlock/BlockEntity`, `worldgen/FrozenCacheFeature`, `ModWorldgen`): frozen_ocean, deep_frozen_ocean,
  ice_spikes, frozen_peaks, `rarity_filter` 5. Najvyšší ľadový stĺpec chunku, 3–8 dole miesto obalené ľadom, okolo Deep Ice (len kde už je ľad),
  kľukatá žila Deep Ice hore + škvrna na povrchu (Lonzi: má naviesť hráča). **Topí sa** (Lonzi): teplo do 3 blokov (ohnisko, fakľa,
  lampáš, oheň, láva, magma, zapálená pec; hráč s fakľou/lampášom v ruke) 3/2/1 bod/s podľa vzdialenosti, max 6/s, 90 bodov = roztopená
  (fakľa tesne ~30 s); bez tepla na slnku 1 bod/10 s (~15 min). Štádiá MELT 0–3 (textúry `frozen_cache_melt1..3`), item vychádza zo strany
  tepla (`FrozenCacheRenderer` podľa vanilla BrushableBlockRenderer), na konci vypadne a blok = vzduch (nie voda). Loot sa hodí pri začiatku
  topenia (mapa ukáže najbližší vrak). Bez Silk Touch sa vykopať nedá; so Silk Touch ide aj s itemom (`minecraft:container`). Creative: pravý
  klik itemom = ten item vnútri. Loot (`loot_table/frozen_cache.json`, súčet 100): mapa k vraku 25, smaragdy 18, diamanty 10, lapis 10, ľad/sneh 15,
  železné/medené vybavenie so slabým enchantom 8 (`frozen_cache/gear`), kožené brnenie so slabým enchantom, 50 % náhodne farbené 4, goat horn 5,
  Frozen Echo Shard 3, Warden Heart 2. (Lonzi pôvodne 105 % → upravené.)
- **Nápovedy** (`client/WardenHints`; Lonzi: „keď bude priveľa, poviem daj preč“): tooltipy Tide Ring (+ šperk), Pearl, Pearl Clam, Deep Ice,
  Frozen Cache (+ čo je vnútri po silk touch); pod zameriavačom text pri lastúre s perlou („<kláves> - take the Pearl“) a pri Frozen Cache.
- Topenie Frozen Cache je vidno na **prasklinách** v textúrach `frozen_cache_melt1..3` (Lonzi: nie ukazovateľ nad hotbarom).
- Kniha BOOK_VERSION 13 (+ pro kniha: loot Frozen Cache, vzorec Sentinelov, brázda). Grafika v1.5: `tools/texgen/gen_v15_art.py`.

- **Ručné testovanie**: v1.3 (2. dávka), v1.4 a v1.5 Lonzi v hre ešte NETESTOVAL – zoznam v `CHECKLIST.md`. Po teste zoznam zmaž/aktualizuj.

## Po v1.6.5 (2026-11-28, verzia nezvýšená – 1 zmena)
- **Shift + ťahanie myšou** (Lonzi): Shift + ľavé tlačidlo a prejsť myšou po veciach v truhlici/inventári = každá sa presunie ako pri Shift+kliku
  (`client/mixin/ShiftDragMixin`, iba keď hráč nič nedrží; prvý slot presunie už vanilla klik). Test `shiftDrag` – testovacie rozhranie
  neprenáša Shift do kliknutí, preto test posiela udalosti priamo obrazovke (kurzor nad slotom).
- **Vetva `mc-26.4`** (port na 26.4-pre-2, verzia 1.7.0) – podrobnosti v `CLAUDE.md` tej vetvy: `git checkout mc-26.4`.
  Ľadové jaskyne a Frostbite existujú iba v 26.4, preto tie novinky sú iba tam.

## v1.6.5 (2026-11-28) – Echo Sentinel ako echo golem, balík nerobený
- Lonzi poslal obrázok echo golema (z Minecraft románov): kamenné tyrkysovo-sivé telo so špirálami, nohy, ruky, hranatá hlava s tvárou
  (oči, bledý nos), okraj na temene a navrchu svietiaca „soul“ kocka. Model `EchoSentinelModel` (64×64): hlava + okraj + kocka + nos sa
  otáčajú spolu za cieľom, telo nie; pri útoku ruky -0,5 rad. Hitbox a správanie nezmenené.
- Textúry generuje `python3 tools/texgen/gen_echo_golem.py` (UV musia sedieť s modelom). Stavy cez GlowLayer ako predtým:
  spí = zatvorené oči, sleduje = svietiace otvorené oči, útočí = oči + rozžiarená kocka; „tired“ verzie na 45 %.
  `gen_v12_art.py` Sentinela už nepíše (prepísal by nový vzhľad).
- Test `sentinel`: screenshoty v165_golem_asleep / watching / striking (striking čaká, kým stav uvidí aj klient).

## Kompatibilita s inými módmi (2026-11-27)
- `gradlew runClientGameTest -Ptests=... -PextraMods=build/compat-mods` → jary z toho priečinka sa načítajú tiež (`fabric.addMods` v build.gradle).
  `JAVA_TOOL_OPTIONS` sa do hry nedostane – nepoužívať.
- Otestované spolu (sekcie v159, lanternCharm, v151, bookPages = 31 OK, bez chýb mixinov): JEI 30.48.0.244, Sodium 0.9.4-beta.1 (beta!),
  Lithium 0.25.3, Mod Menu 20.0.3, e4mc 6.2.3 – všetko pre 26.2 z Modrinth (SHA-512 overené). Sodium sám zapne workaround pre AMD.
- Hráčsky balík pre Lonziho a sestru: `C:\Users\lonzi\Downloads\christmasMcMods\` (mods/ + NAVOD.txt po slovensky), náš mod 1.6.4.
- JEI ukáže aj tajné itemy a rosite recept – Lonzimu to nevadí. Recept náramku na kovadline JEI neukáže (nie je JSON) – dal by sa cez JEI plugin (nerobené).
- Rizikové módy (netestované): AppleSkin (jedlo v HUD), módy na XP bar, Trinkets/Accessories a triediace inventáre, módy na kovadlinu.
- Java Realms módy nepodporujú → LAN alebo e4mc (Lonzi si ho chcel stiahnuť – je v balíku).

## v1.6.4 (2026-11-27) – creative a silnejšie svetlo, balík nerobený
- **Creative** (`ModItems.initialize`): každý item za vanilla príbuzným cez `insertAfter` (chýbajúca kotva = koniec záložky). Nástroje za
  netheritovou motykou, Echo Shears za nožnicami, Igniter za kresadlom, Echo Pearl za ender perlou, Horn za kozími rohmi, wisp vo vedre za
  pulcom, Claw/Staff/Wand/Plan/Mason/Wisp za štetcom; boj: meč/kopija/luk za netheritovými/lukom, brnenie za netheritovými čižmami, Cloud Boots
  za koženými, **všetky náramky** (bez šperku + 7 so šperkom, `bracelets()`) za Totem of Undying; Siphoning Table za brúskou, Digester za
  kompostérom, Warden Skull za hlavou piglina (predtým v Ingredients); Deep Ice + Frozen Cache za modrým ľadom, Pearl Clam za morskou uhorkou;
  Spore Honey za medom (Food & Drinks); Heart/Void Shard/Flint/Frozen Echo Shard za echo shardom, Pearl za nautilom, šablóna za netheritovou;
  Colossus vajce abecedne za lososom. Tajné (Double Claw, Rosite, ruda, rosite náramok) a Lantern Gem v creative nie sú.
- **Lantern charm silnejší** (Lonzi): pri hráčovi 15 (maximum hry, predtým 14), miesto pohľadu s Claw ostáva 14 ako fakľa. `STEPS` {0,3,6,9,12,14,15}.
- Test `lanternCharm` kontroluje aj creative (8 náramkov za totemom, bez rositu, Echo Shears za nožnicami, Warden meč za netheritovým).

## v1.6.3 (2026-11-27) – plynulé svetlo Lantern charm, balík nerobený
- Lonzi: „nech to nebliká drasticky, ease-in/ease-out, pri presune nech zanecháva trail, a optimalizovať“. `LanternLight` prepísaný:
  nasadenie/zloženie = fade 10 tickov (0,5 s) po smoothstep krivke; opustené miesto (hlava aj pohľad s Claw) dohasína 20 tickov (1 s),
  tiež smoothstep → stopa za hráčom, pred ním žiadna tmavá diera. Úrovne iba `STEPS` {0,2,5,8,11,14} (menej prepočtov svetla),
  blok sa mení iba pri zmene úrovne, prekryté miesta = najsilnejšie. Po zložení náramku svetlo dohasne na mieste, kde bolo.
- Úplne plynulé (po snímkach) to s blokmi nejde – svetlo má 16 úrovní a každá zmena = prepočet + prekreslenie kúska sveta.
  Skutočne plynulé by chcelo klientske dynamické svetlo (ako mód LambDynamicLights) – veľký zásah do vykresľovania, nerobené.
- Výkon (`-Ptests=perf`, 15 s behu): server 0,92 ms priemer s aj bez šperku, FPS rovnaké; 485 zmien svetla (~32/s, starý spôsob ~170).
  `LanternLight.changes` = počítadlo pre test. Test `lanternCharm`: rozžiarenie (5 po 5 tickoch), stopa (8 po 10 tickoch, potom preč).

## v1.6.2 (2026-11-27) – výkon, balík nerobený
- **Výkonový test** `PerformanceTest` (iba na požiadanie: `gradlew runClientGameTest -Ptests=perf`, ~4 min, nikdy v celom behu – `TestFilter.asked`).
  Meria čas serverového ticku (priemer a najhorší z 3×100 tickov, hra má 50 ms) pri: nič, 8 Masonov, beh s Lantern charm, 20 Wispov,
  10 Sentinelov + 20 zombíkov, 40 Frozen Caches, Warden Helmet, príchod do Netheru a Sculk Realmu. Výstup `[wardenheart-perf]` v logu.
- Výsledky (2026-11-27): všetko ~1 ms priemer. **Problém bol iba Mason**: jedno hľadanie stromov 4,4 ms, ale Masoni načítaní naraz hľadali
  v tom istom ticku → 8 Masonov = najhorší tick 47–58 ms (seknutie). Oprava: náhodný začiatok `choreDelay`/`treeChoreRound` v konštruktore
  → 29 ms. Ďalej by pomohlo rozložiť jedno hľadanie stromov na viac tickov (zatiaľ netreba).
- **Príchod do dimenzie** zamrzne aj vo vanille: Nether prvý raz 2,6 s / nové miesto 0,36 s, Sculk Realm 1,1 s / 0,19 s → Realm je lacnejší, nie chyba.
- **Warden Helmet**: efekty sa pridávali každý tick (= správa klientovi 2× za tick). Teraz iba keď ostáva ≤ 210 tickov (`REFRESH_BELOW`),
  stále nad 200, kde nočné videnie bliká. Čas ticku sa nezmenil, šetrí sieť (LAN).
- Neotestované: FPS klienta (vykresľovanie), iba server.

## Po v1.6.1 (2026-11-27, verzia nezvýšená – iba 1 zmena)
- **Frozen Cache roztopí aj horiaci hráč** (`FrozenCacheBlockEntity.heatAround`: `player.isOnFire()` ako hráč s fakľou). V creative hráč nehorí.
  Oheň vedľa (`BlockTags.FIRE`) roztápal už predtým a len kým horí – zhasnutý oheň nie je blok, roztopenie ostane, nezamŕza.
  Lonzi: zvyšný `light` blok po páde hry mu nevadí. Kniha BOOK_VERSION 26 (strana Frozen Cache rozdelená). Test `burningMelt`.

## v1.6.1 (2026-11-27) – balík nerobený (balík v1.6 má ešte 1.6.0)
- Bar Cloud Boots: **9 tickov (0,45 s)** (Lonzi: 0,3 → 0,4 → 0,45).
- **Lantern charm** (Lonzi): recept = náramok v strede, string hore/dole/vľavo/vpravo, v rohoch lantern, copper lantern (ktorýkoľvek z 8 variantov),
  soul lantern, charcoal „akokoľvek usporiadané“ → je to **shapeless** (prijme aj iné rozloženie tých 9 vecí). Ingrediencie v JSON sú v poradí
  mriežky, aby obrázok v knihe ukázal Lonziho rozloženie (`tide_ring_charm_lantern.json`).
  Kamienok = nový žltý „gem“ (Lonzi: taký ešte nemáme) – skrytý item `lantern_gem` (žiadny recept, nie je v creative) iba na vykreslenie na ruke;
  textúra = vanilla diamant prefarbený na žltú, `python3 tools/texgen/gen_lantern_charm.py` (aj ikona náramku, modely, prípad v `items/tide_ring.json`).
- **Svetlo** (`accessory/LanternLight`, od v1.6.3 s fade a stopou – viď v1.6.3): neviditeľný vanilla blok `light` (pri hlave 15 od v1.6.4, pohľad s Claw 14 ako fakľa) vo vzduchu pri hlave
  (ak je hlava v bloku, pri nohách), každé 2 ticky sa presúva. S Claw / Double Claw v ruke alebo off-hande aj na stene/zemi tam, kam sa hráč
  pozerá (`pick` na dosah hráča, pozícia pred zasiahnutou stenou) – „akoby tam bola položená fakľa“. Kladie sa iba do vzduchu, maže iba
  vlastné (cudzie `light` bloky nechá), bez susedných updatov (observery nereagujú). Zmizne po zložení náramku, odhlásení, zastavení servera.
  Riziko: pri páde hry môže ostať neviditeľný `light` blok (dá sa zničiť s itemom Light v ruke).
- Kniha BOOK_VERSION 25: ch.4 obrázok receptu (U+E019, výsledok = náramok so žltým kamienkom), ch.5 strana Lantern charm, ch.2 „Lanterns, Charcoal“.
- Test `lanternCharm`: recept v Lonziho rozložení aj s prehodenými rohmi, svetlo 14 pri hlave, 14 na stene s Claw v off-hande, po zložení 0 blokov.
  Pozor v testoch: `fill` až po `tp` + `waitForChunksRender` (inak sa v nenačítanom chunku nepostaví).

## v1.6.0 (2026-11-27) – hlavná verzia, balík `build/distributions/WardenHeart-v1.6/`
- **Cloud Boots: úplná imunita na pád** (Lonzi), ako Warden Boots: `CloudJump` `ALLOW_DAMAGE` odmietne FALL, keď má hráč obuté Cloud Boots.
  Zmazané: `AIRBORNE`, `forgiveFalls`, atribút `SAFE_FALL_DISTANCE` aj `CloudJump.tick` – už netreba.
- Skoky ostali (Lonzi: „skok je asi fajn“): zo zeme +0.28 (`LivingEntityMixin.getJumpPower`), vzdušný 1.2.
- **Bar**: svetlý po **8 tickoch (0,4 s)** vo vzduchu (Lonzi; po vydaní 1.6.0 zmenené z 0,3 s – nie je v balíku), tmavý hneď po použití.
- Kniha BOOK_VERSION 24 (ch.5 a pro: pád nikdy nezraní).
- Testy pred vydaním: iba zmenené sekcie (`v159`, `bookPages`) – Lonzi: „netestuj to, čo sme nemenili“. Celý beh som spustil raz:
  66 OK, potom padol `discFive` (NullPointer: jukebox v nenačítanom chunku, lebo nový `masonPlans` končí na x 1950).
  Oprava: `discFive` sa teleportuje k jukeboxu sám – **zatiaľ nespustená**. Sekcie za `discFive` v tomto behu nebežali.

## v1.5.16 (2026-11-26) – balík nerobený
- Lonzi po v1.5.15: „prvý skok stále klasický“ (v jeho creative svete `New World (25)`), hoci test dával 3,12 bloku. Príčinu som nenašiel.
  Bonus skoku zo zeme je teraz priamo v `LivingEntityMixin` na `getJumpPower(F)` (+0.28 × multiplier, iba hráč s Cloud Boots),
  atribút `jump_strength` sa už nepoužíva. `SAFE_FALL_DISTANCE` +4 ostal (`CloudJump.tick`).
- **Bar**: pochopil som zle – Lonzi chce **oneskorenie ~1 s aj po skoku**. Svetlý až po 20 tickoch vo vzduchu (bez výnimky pre skok zo zeme),
  tmavý hneď po použití. `jumpedOff` z v1.5.14 zmazaný.
- Test `v159`: aj obyčajný skok v creative (3,12 bloku), screenshot hneď po skoku = XP bar.
- Ak by mu to stále nešlo: v jeho svete overiť príkazom `/attribute @s minecraft:jump_strength get` a pozrieť, či skáče z medu/soul sand (block jump factor).

## v1.5.15 (2026-11-26) – balík nerobený
- **Cloud Boots, oba skoky väčšie** (Lonzi): zo zeme (v1.5.16 už mixin, nie atribút) +0.28 (0.42 → 0.70 = 3,1 bloku, vanilla 1,25), vzdušný `JUMP_POWER` 1.02 → 1.2
  (6,1 → 8,2 bloku); spolu ~11 blokov. `SAFE_FALL_DISTANCE` +4 (3 → 7), aby veľký skok zo zeme nezranil. Modifikátory zapína `CloudJump.tick`
  (volá `Accessories.tick`, obe strany, `Accessories.toggle` je teraz public). Výšky: simulácia v -= 0.08, ×0.98 za tick – test ich potvrdil.
- Kniha (BOOK_VERSION 23): ch.5 aj pro kniha s novými výškami.

## v1.5.14 (2026-11-26) – balík nerobený
- Lonzi po v1.5.13: vzdušný skok ide, ale bar nesvieti a pád zraňuje.
- **Pád**: nulovanie pádu raz za tick nestačilo (v ticku dopadu sa nazbiera viac blokov). `CloudJump`: `ALLOW_DAMAGE` odmietne FALL,
  kým je hráč v `AIRBORNE` (od cloud skoku po koniec ticku dopadu) – rovnaký hák ako imunita Warden Boots. Mimo cloud skoku pád zraňuje normálne.
- **Bar**: po skoku zo zeme (`jumpedOff` = pri odlepení držal skok) svieti hneď svetlomodro; pri obyčajnom páde až po 1,25 s; po použití tmavý.
- Test `v159`: screenshot baru po skoku zo zeme, dopad bez Resistance = 20 HP.

## v1.5.13 (2026-11-26) – balík nerobený
- **Dvojitý skok Cloud Boots prepísaný** (Lonzi: „nikdy mi nefungoval“, hoci testy prechádzali): starý `ClientTickEvents.END_CLIENT_TICK`
  + `keyJump.isDown()` zmazané. Teraz `client/mixin/LocalPlayerCloudJumpMixin` číta skok okolo `input.tick()` v `LocalPlayer.aiStep`
  presne ako vanilla (držaný teraz, nie minulý tick = nové stlačenie) a volá `CloudJumpClient.onInput`. Skok, ktorý je cloud skokom,
  vynuluje creative časovač dvojťuku (`PlayerJumpAccessor`) → nezapne lietanie; tretie rýchle stlačenie lietanie zapne (otestované).
  Serverová časť (`item/CloudJump`: odpustenie pádu, obláčik, zvuk) ostala.
- Test `v159`: survival 7,38 bloku, creative 7,30 bloku bez lietania, trojťuk v creative = lieta.
- Ak by Lonzimu stále nešlo: v hre zistiť, či má obuté naše Cloud Boots a či vidí svetlomodrý bar pri dlhom páde (= skok pripravený).

## v1.5.12 (2026-11-26) – balík nerobený
- **Bar Cloud Boots ako konský jump bar** (Lonzi), jednofarebný: textúry `gui/sprites/hud/cloud_jump_bar_ready|used.png` generuje
  `python3 tools/texgen/gen_cloud_bar.py` z vanilla `jump_bar_progress` (svetlomodrá) a `jump_bar_background` (tmavá) – meň skript, nie PNG.
- **Dvojitý skok v creative**: Lonzi testuje v creative a tam druhé stlačenie zaplo lietanie (preto „nejde“ a bar nikdy nebol svetlomodrý –
  bežný skok je vo vzduchu ~0,6 s, menej než oneskorenie baru 1,25 s). `LocalPlayerCloudJumpMixin` + `PlayerJumpAccessor`: kým je skok
  pripravený, vynuluje vanilla `jumpTriggerTime` (v1.5.13 nahradené, viď vyššie).
- Test `v159`: aj skok zo zeme v creative (6,55 bloku, nelieta).

## v1.5.11 (2026-11-26) – balík nerobený
- Kapitola 4: šperky náramku ako obrázky (2 strany po 3 riadkoch [náramok][string][šperk] → náramok so šperkom, `type: rows`, U+E017–E018). BOOK_VERSION 22.
- Plus medzi slotmi (kovadlina, brewing): 10 px, ramená po 4 px – predtým 9 px a o pol pixla mimo stredu (Lonzi: „nie sú rovnomerné“).
- Bar Cloud Boots až po **25 tickoch (1,25 s)** vo vzduchu, alebo hneď po použití skoku (Lonzi: aby neblikal pri behaní a skákaní o blok).
- Lonzi hlásil „double jump zo zeme nejde, z útesu ide“: test (`v159`, skok zo zeme → pustiť → skok) dá 6,55 bloku = funguje.
  Príčina: jeho svet je **creative** – dve rýchle stlačenia skoku tam vanilla zapne lietanie. V survivale to ide. Nič nemenené (opýtané, či to riešiť).

## v1.5.10 (2026-11-26) – balík nerobený
- **Cloud Boots bar** (`CloudJumpClient`, Lonzi): vo vzduchu s Cloud Boots je namiesto XP baru (a čísla levelu) bar skoku – svetlomodrý = skok
  pripravený, tmavý = použitý; po dopade späť XP bar. `HudElementRegistry.replaceElement(INFO_BAR / EXPERIENCE_LEVEL)`, rámik = vanilla
  `hud/experience_bar_background`. Samotný dvojitý skok bol už predtým (v1.4).
- **Kapitola 4**: aj kovadlina (Tide Bracelet), brewing (Satiation, 2 riadky: + Spore Honey, + Redstone) a pec (Echo Shard s plameňom z pece)
  ako obrázky (U+E014–E016). Nie sú v JSON receptoch → v `gen_book_recipes.py` sú v `RECIPES` ako slovník (`type` anvil/brewing),
  pec ide z `echo_shard_from_frozen.json`. Fľaše = `potion#RRGGBB` (Thick 385DC6, Satiation F2B230). Ring charms ostali textom (veľa variantov). BOOK_VERSION 21.
- **Náramok pravým klikom** (`item/TideBraceletItem`): nasadí sa do slotu ako brnenie, doterajší náramok ide do ruky; rovnaký = nič.
- Test `v159`: výmena náramku, screenshoty baru (pripravený / použitý / po dopade). Skok v teste = `holdKey` 2 ticky (`pressKey` klient nezachytí).

## v1.5.9 (2026-11-26) – zmeny po 1.5.8, balík nerobený
- Kniha (BOOK_VERSION 20): strana 3 = obsah, 5 kapitol + „Last page“ ako odkazy, pod každým číslo strany (sekcia „Kniha (GuideBook)“).
- **Mason – jeden plán naraz** (Lonzi: „keď mu dám stavať, nech stavia, dostavia a čaká rozkazy; ak rieši stromy, nech rieši stromy“):
  plán s boxom = iba tá jedna práca v tom boxe a nahradí predchádzajúci plán (`planMode`, `clearJobs`, `doesJob`).
  Dostavaný/vykopaný box → čaká (nič iné nerobí). Plán iba s chestkou (bez boxu) → späť všetky naučené práce okolo chestky.
  Rozpracovaný strom pri zmene plánu dokončí (aby neostal polovičný), krompáč z banskej práce vráti do chestky.
- Mason s plánom „farm“ sám zasieva semienka z chestky na prázdnu farmland v boxe (`planSowing`; semienko = BlockItem s CropBlock).
  Bez plánu nezasieva (Lonzi: „ak je to v pláne“).
- Mason stavia iba skutočné bloky: nie semienka, sadenice, kvety, fakle, koľajnice (nič bez kolízie, nič `VegetationBlock`), nič s block entity.
- Farba opaska v titulku chestky: Lonzi hlásil, že sa po ofarbení neobnoví. Test (`masonPlans`, farbivo cez `interactOn`) ukázal, že sa obnoví
  (Red → Blue) – príčina u Lonziho zatiaľ nejasná (dvojitá chestka? dva masony?), opýtané.
- Test `masonPlans` (V12FeaturesTest): titulok chestky, mine→build plán, builder nechá semienka/sadenice, po stavbe čaká, farm plán zasieva.

## v1.5.8 (2026-11-13) – FINÁLNA verzia 1.5, balík `build/distributions/WardenHeart-v1.5/` (jar 1.5.8 + fabric-api + INSTALL.txt). Ďalšia je 1.6.
Celý `runClientGameTest` prešiel (124 kontrol).
- Rieka: guľa Deep Ice 3–4 bloky pod ľadom rieky (nie až pri dne), skrýša v strede, zo všetkých strán zavretá; nad ňou škvrna v ľade.
- Deep Ice sa rozpadá „do stratena“ (`fadeKeeps`): plné do 1,6 bloku, potom stále redšie jednotlivé bloky do 3,4.
- Nový druh ICEBERG/stena: polovica skrýš v ľadovcoch je v **bočnej stene** (ako ruda v útese) – rovná tmavá škvrna na stene, dovnútra
  pologuľa so skrýšou (`FrozenCacheFeature.wall`).
- Výskyt mierne vyšší: ľadovce/hory 1 na 7 chunkov, rieky 1 na 20, zem/jaskyne 1 na 28.
- Frozen Cache loot (Lonzi, finál): + zlatý ingot 4 %, železný ingot 4 %, uhlie 5 %; diamanty 10 → 5, mapa 25 → 21, packed ice a snehové gule 6 → 4.
- Test: fotenie steny je v spectatorovi (pád z výšky zabil hráča a vyprázdnil sloty – vyzeralo to ako chyba Claw slotu).

## v1.5.7 (2026-11-13)
- Enchanted Golden Apple recept: gold blocky v rohoch, glow berries na hranách, golden apple v strede (`GBG/BAB/GBG`).
- Colossus bez mena nad hlavou (Lonzi: stačí boss bar) – `PocketDimensionBoss` už nedáva custom name, boss bar má text priamo.
- Shriek iba pri 40 % (90 % bolo len na test).
- Rieky: `rarity_filter` 32 (bolo 6; Lonzi: 1–2 na rieku). Skrýša je v **kupole Deep Ice** visiacej od ľadu rieky k dnu (ako geóda),
  skrýša obalená v nej, nad ňou tmavá škvrna v ľade. Hory/zem bez zmeny.

## v1.5.6 (2026-11-13)
- **Frozen Cache aj inde** (`FrozenCacheFeature.Kind`): ICEBERG (frozen ocean, ice spikes, frozen peaks; `rarity_filter` 8, bolo 5),
  RIVER (frozen_river, 6: na dne pod ľadom, prezradí ju iba Deep Ice v ľade rieky nad ňou), GROUND (snowy plains/taiga/slopes, grove,
  ice spikes, frozen/jagged peaks, snowy beach; 40: polovica zahrabaná 3–5 pod zemou so žilou a škvrnou, polovica v stene jaskyne).
  Deep Ice nahrádza iba „miesto samé“ (ľad, resp. kameň/hlina/sneh/štrk – `isBuriable`), nikdy vzduch ani vodu.
- Deep Ice odtieň medzi v1.5.4 a v1.5.5 (odtieň 32 % k modrej, sýtosť ×1.5, jas −0.10).
- **Colossus shriek**: (v1.5.7 už iba 40 %) spustí sa sám
  (`tryShriek`) hneď, keď je voľný – nečaká na výber akcie ani na cieľ (creative hráč nie je cieľ, preto predtým nikdy nezareval).
- Veže: 5 % **Enchanted Golden Apple** (pool v `chests/sculk_tower.json` + v `gen_sculk_realm.tower_loot`).
  Recept: gold blocky okolo jablka, glow berries hore v strede (`recipe/enchanted_golden_apple.json`).
- **Smaragdový náramok** (string + emerald): tretí accessory slot (menu 48, x 77 / y 44, creative 142 / 47) iba pre Claw / Double Claw,
  viditeľný a aktívny len kým je náramok nasadený (`AccessorySlot.isActive`); zložíš ho → claw vypadne pred teba. Claw v slote sa ráta
  ako v ruke (`ClawReach`, aj tajný bonus za dva).
- **Rosite náramok** (string + rosite, TAJNÉ – iba pro kniha): +10 damage iba päsťou (prázdna hlavná ruka).
- Ikony smaragd/rosite rovnako ako ostatné (skutočný item), prázdny Claw slot = silueta Claw.

## v1.5.5 (2026-11-13)
- „Wardenom znížiť shriek o tretinu a HP o 20 %“ = **vanilla Warden** (Lonzi upresnil): `VanillaWardenMixin` 500 → 400 HP, `SonicBoomMixin`
  sonic boom od vanilla Wardena ×2/3 (10 → 6.67; Colossov lúč je tiež sonic boom, ale útočník je Colossus → bez zmeny).
  Colossus vrátený: 1250 HP, lúč 16.5.
- Colossus: 3× XP (`PocketDimensionBoss.XP_REWARD` 1875); bodky menia farbu 2× rýchlejšie (15 tickov na farbu, celé kolo 6 s).
- Shriek pri 40 % sa v creative nespustí – Colossus si creative hráča nevyberá za cieľ (nevyberá akcie). Testuj v survivale.
- Frozen Cache po roztopení dá 3–7 XP. Deep Ice ešte o kúsok modrejší (odtieň 40 % k modrej, sýtosť ×1.6).
- **Kniha (BOOK_VERSION 17)**: kapitola 3 iba nápovedy (igloo, svetlo na dne mora, špičky ľadovcov, realm v Ancient City, vlci a shardy),
  kapitola 5 začína stranou **SPOILERS**. Lonzi: v knihe najprv len hinty, podrobnosti až za varovaním.

## v1.5.4 (2026-11-13)
- Ikony nabitých náramkov nefungovali: `gen_v15_art.py` cez `write_item_json("tide_ring")` prepisoval `items/tide_ring.json` (select podľa
  šperku) na obyčajný model. Opravené – generátor ho už neprepisuje, select je ručný súbor (5 šperkov).
- Šperk = **skutočný item**, s ktorým bol náramok spojený (Lonzi): na ikone zmenšená vanilla textúra nugetu/diamantu/scrapu s obrysom,
  na ruke ten item ako malý 3D model (`BraceletLayer.submitOn`, `ItemModelResolver`, mierka 0.2) na vonkajšej strane ruky.
- Obruč o 2 px vyššie na predlaktí (y 7), pri dlani pôsobila „ako boxer“.
- Nový šperk **Netherite Scrap** + String + náramok = +2 attack damage (`RingCharm.NETHERITE`, recept `tide_ring_charm_netherite`).

## v1.5.3 (2026-11-13) – Lonziho pripomienky po teste v1.5.2
- **Náramok na ruke**: kreslil sa, ale v **creative** server o zmene v slotoch 46/47 nevedel (vanilla prijíma creative sloty iba 1–45) →
  `CreativeAccessorySlotMixin` ich prijme (len čo do slotu patrí). Model: tenká obruč 1 px na zápästí (y 9), kamienok vyčnieva z vonkajšej
  strany, tvar podľa šperku (`BraceletLayer.GEMS`). Ikony: natočená obruč (3D dojem), vycentrovaná, tmavý obrys (nesplýva so slotom),
  kameň s tvarom: meď dlhý osemhran, železo štvorec, zlato vysoký ovál, diamant okrúhly. Nabitý náramok = EPIC (fialové meno).
  Kovadlina so shiftom vyrobí toľko, koľko dovolia stohy/levely/miesto (`AnvilTideRingMixin.quickMoveStack`).
- Stohy: Pearl 16, Frozen Echo Shard 16, Echo Pearl 16, **Warden Heart 1**. Tide Bracelet 1.
- **Cloud Boots** chodia po prašnom snehu ako kožené (`CloudBootsSnowMixin`, vanilla má kožené napevno) + tag `freeze_immune_wearables`.
- **Pearl Clam** 20× vzácnejšia: `rarity_filter` 240 (asi jedna na more).
- **Deep Ice** o kúsok modrejší (odtieň 25 % k modrej, sýtosť ×1.4).
- **Frozen Cache loot**: smaragdy 12, lapis 6, vybavenie 16, koža 6 (ostatné bez zmeny, súčet 100). Roztopený item padá **na miesto skrýše**
  (zo strany ohňa padal do ohniska a zhorel – nájdené testom).
- **Colossus**: rev striedavo Nausea 5 s + Hunger 10 s / Darkness 10 s; úder rukami iba damage; zásah behom Slowness 6 s;
  posily každých 50 s; HP 1000 (bolo 1250), lúč 11 (bolo 16,5) – Lonzi napísal „wardenom … silu shrieku o tretinu a hp o 20 %“, beriem to
  ako Colossa (jeho lúču hovoril shriek). Shriek: hlasnejší, vyšší rev (warden 1.25 + ravager + ender dragon) a stĺpec sonic boomu nad ním
  drží 5 s (`boomShowTicks`). Pri charge beží nad vlastnou jamou vo výške štartu (padal do nej a zasekával sa o okraje).
  **Žiara**: jadro (oči, srdce, praskliny = glow pixel s > 2 žiariacimi susedmi) stále; bodky v 8 skupinách, každá plynulo prechádza
  8 odtieňmi (`SculkColossusRenderer.PALETTE`, 30 tickov na farbu, každá skupina iný posun a rýchlosť) – nie naraz, nie blikanie.
- **Warden Skull** v paleta Warden brnenia (bola navy) – `gen_warden_skull.py`.
- **Colossus Remains**: parohy ako na živom Colossovi (z boku hlavy von, hore, pravý zlomený), truhlica iba v 40 % (processor_list).
- Sentinel hum (beacon) je preč od v1.5.1 – potvrdené.

## v1.5.2 (2026-11-12 noc)
- Oprava pádu v creative inventári (záložka inventára): v creative je slot zabalený a `getContainerSlot()` vracia index menu (46/47),
  nie 0/1 → `CreativeInventoryMixin` priraďuje totem/náramok podľa poradia. Test v `v151` otvorí creative inventár a skontroluje pozície.
- Pearl Clam ako miska (Lonzi): dno 1 px, okolo okraj o 1,5 px vyšší (bunky okraja osemuholníka, 18 elementov), veko s vyvýšeným stredom.

## Verzia v1.5.1 (2026-11-12 noc) – Lonziho pripomienky po teste v1.5
Testy: sekcia `v151` + upravené `v15` (brázda), `colossusRemains` v `SculkRealmTest`. V hre ručne NEOVERENÉ.
- **Pearl Clam**: iba ≥ 20 blokov pod hladinou (`surface_relative_threshold_filter` −20 → ďalej od brehu), `rarity_filter` 12 (bolo 3).
  Osemhranný tvar (kríž dvoch boxov + jeden medzi nimi = skosené rohy). Po vzatí perly perla zmizne hneď a veko klesá `LID` 4→0
  (po 5 tickov, scheduled tick, bublinky, na konci tichý shulker close). Uhol veka ľubovoľný (26.2 povoľuje akýkoľvek uhol rotácie).
- **Lesk** (`ENCHANTMENT_GLINT_OVERRIDE`): Pearl, Echo Pearl, Frozen Echo Shard, Resonant Igniter. Builder's Wand NIE (vyzeral by ako enchant).
- **Tooltipy preč** (Lonzi: vanilla itemy popisy nemajú) – ostal iba riadok so šperkom náramku (ako vanilla trim). Nápoveda pri pohľade
  iba na lastúru s perlou, vo výške hlášky pri koni (nad hotbarom); pri Frozen Cache nič („nech to hráčovi dôjde“).
- **Tide Bracelet** (zobrazovaný názov; item id ostáva `tide_ring`, aby sa nestratili existujúce): kovadlina oboma smermi (perla/kelp
  vľavo či vpravo, z ľavého stohu iba 1). Perleťová obruč (biela/sivá + jemne zelená), šperk = farebný kamienok. **Na ruke hráča**:
  `client/entity/BraceletLayer` (3. osoba, hlavná ruka, slim aj wide) + `AvatarRendererMixin` (1. osoba). Kto čo nosí: `accessory/BraceletSync`
  (S2C payload pri zmene a pri START_TRACKING) – aj vlastný hráč berie stav odtiaľ.
- **Creative**: sloty totem/náramok viditeľné v záložke inventára na x 142, y 11/29 (zrkadlovo k off-handu), s rámčekom.
- **Deep Ice**: jemný krok za Packed Ice (rovnaký odtieň, sýtosť ×1.18, kontrast ×1.3, −0.07 jas) – rad ice → packed → deep.
- **Frozen Cache**: priehľadný ľad ako škrupina Ice Wispa (alfa 190 → 125 so štádiami, praskliny), vo vnútri sa pomaly otáča item
  (`FrozenCacheRenderer`); item sa vylosuje hneď pri prvom ticku v načítanom svete (`Rolled`), nie až pri topení.
- **Sentinel**: bez `BEACON_AMBIENT` humu pri útoku (Lonzi: znel ako konštantný zvuk) – ostal zvuk útoku + otvorenie/zatvorenie očí.
- **Colossus**:
  - rev = Darkness 5 s; úder o zem (zemetrasenie) = Hunger 10 s + Nausea 4 s hráčom do 40 blokov; zásah pri charge = Slowness II 3 s.
  - **brázda** (`plowFurrow`): jama 1 blok hlboko vo výške začiatku behu (`chargeFloorY`, nekope ďalej dole), vykopané bloky ~1/3 hodí
    na kôpky po bokoch. Nekope: tag `wardenheart:colossus_cannot_dig` (obsidian, bedrock, reinforced deepslate, portály, lodestone, soul lantern…),
    tvrdosť ≥ 30 alebo nerozbitné, block entity, bloky výziev (`PocketDimensionBoss` remainingPhaseBlocks / hoe / shriekery) ani to, na čom stoja.
  - **SHRIEK** (akcia 7, raz za boj pri ≤ 40 % HP, uložené „Shrieked“): hlava a ruky hore, sonic boom stĺpec nahor, hráči do 48 blokov nemôžu
    použiť luk/kušu/trojzubec (`entity/ColossusShriek`, UseItemCallback + klient sync), kým Colossus nezomrie, hráč neodíde z dimenzie
    alebo neuplynie 10 min. Hlášky v chate.
  - **posily** každých 90 s boja okolo hráča (8–16 blokov): 22 % 2–3 Stray, 22 % 3–4 Spider, 14 % 1–2 Breeze, 16 % 1–2 Pillager,
    12 % Vex, 12 % Enderman, 2 % Ravager („scavenger“ = Ravager, môj výklad). Tag `wardenheart_colossus_add`; pri smrti Colossa zomrú iba tie.
  - **blikanie**: glow textúra rozdelená na steady/fast/slow (`gen_v15_art.split_colossus_glow`, po `gen_colossus.py` spusti znova).
- **Colossus Remains** (štruktúra Realmu, `gen_sculk_realm.write_remains`): kostra 23×13 z bone blokov (rebrá, chrbtica s end rodmi,
  lebka s quartz zubami a rohmi, ruky, panva), biely koberec, truhlica v lebke (`chests/colossus_remains`: echo shardy, kosti, XP,
  sculk, kniha, 5 % Warden Heart). Spacing 63 / separation 24 = ~10× vzácnejšie než veže.
- Kniha BOOK_VERSION 14 (náramok, shriek a posily, Remains).

### Nápady
- Otvorené aj zamietnuté nápady sú iba v `NAPADY.md` (12-15 upratané, aby sa neopakovali na dvoch miestach).

## Opravy 2026-11-12 (Lonziho pripomienky po teste) – napísané, test v hre bežal naposledy po nich
- Chýbajúce `item.wardenheart.*` v lang (siphoning_table, ancient_portal, rosite_ore, sculk_digester) → v creative tabe bol surový kľúč. Pri každom novom bloku treba aj `item.` kľúč!
- Wishing Witch: požiadavku má **každá čarodejnica svoju** (náhodný item uložený na nej, `WishWitch.getRequest`), nie na hráčovi. Okno: klik na našepkávaný názov ho vyplní, pred názvom ikonka.
- `/wardenprobook` (`GuideBook.proPages`): kniha tajomstiev, `requires(hasPermission GAMEMASTERS)` → pre ne-opov sa nenaponúka ani v autocomplete. `/wardenbook` ostáva pre všetkých.
- Rosite infuzia prepisuje **základné riadky** itemu (`base_attack_damage` +10, `base_attack_speed` ×0,5) → tooltip ukáže zelené súčty; názov itemu RARE (modrý), ak bol common/uncommon.
- Rosite Ore: `RositeOreBlock.getDestroyProgress` – iba netherite/Warden krumpáč; slabší = 0,0002/tick (~4 min) a loot table (`match_tool`) nič nedá. Mason-baník ho tiež len s takým krumpáčom.
- Colossus: rýchlosť 0,21, pauza 55 tickov po každej akcii, hlava sa otáča (LookControl 30°/tick + idle rozhliadanie v modeli).
- Echo Sentinel: textúra sensora bola z polovice priesvitná (preto „dutá“ hlava) → nepriehľadné; model = telo 14³ (tmavne k vrchu) + golier + hlava 13×12×13; hlava sa otáča za cieľom (`createBodyControl` bez otáčania tela, `getMaxHeadYRot` 130), `canBeCollidedWith` → nedá sa cez neho prejsť. Textúra 64×80.
- Divé wispy ukazujú rudy, keď je hráč do 24 blokov (`hasAudience`).
- Balík jaru: `Downloads\Projects\wardenMod\build\distributions\` (Lonzi tam založil priečinok).

## Sculk Realm – dimenzia v1.1 (nahradila plochý reinforced_deepslate „pocket“)
- **Všetky worldgen dáta generuje `python3 tools/worldgen/gen_sculk_realm.py`** – meň čísla v skripte, nie JSON
  (dimension, dimension_type, noise_settings, noise, biómy, featury, veža `.nbt`, structure/set/pool, loot tabuľka veže).
- ID `wardenheart:sculk_realm` (nové zámerne: staré svety nemajú šev plochých chunkov). Java pole ostalo `ModDimensions.POCKET`.
- Terén: noise router, zem na y=64 (`GROUND_Y` = `PocketDimensionSetup.FLOOR_SURFACE_Y`, musia sedieť). Okolo 0,0 (~66 blokov)
  presne rovno – maska z `minecraft:end_islands` (jediná vanilla funkcia „vzdialenosť od stredu“), plynulo do terénu do ~118.
  Tá istá maska je router `temperature` → biómy: `silent_clearing` (aréna, bez featur a jaskýň) / `sculk_wastes` (zvyšok).
  Gradient výšky musí ísť cez celú výšku sveta (krátky orezaný gradient robil z kopcov stĺpy až po y=256).
- Povrch: sculk (pár blokov), kopce nad y=70 tuff s pásmi calcitu, pod tým deepslate + vanilla rudy, jaskyne (iba wastes), bedrock dno.
- Featury (wastes): cobblestone/cobbled deepslate „jazierka“ (disk), balvany tuff/cobbled deepslate (block_blob), osamelé brezy
  (Lonzi: kontrast so sculkom; mach pod kmeňom), sculk senzory/shriekery/katalyzátory, sculk_vein.
- **Tma**: bez skylightu, ambient 0; obloha aj hmla **čisto čierne** – night vision (warden helma) zosvetlí farbu hmly, akákoľvek
  tmavomodrá bola potom jasne modrá obloha. Monštrá sa prirodzene **nespawnujú** (Lonzi: „žiadne“, iba pri bossfighte), jediné prirodzené sú divé Sculk Wispy.
- **Sculk Tower**: osemhranná veža 9×24×9 z deepslate bricks (štýl Ancient City), rebrík na severnej stene, hore 1 truhla
  (`loot_table/chests/sculk_tower`: echo shards 4–12, 2–4× diamanty/zlato/smaragdy, 10 % netherite ingot, 1–2 knihy na max úrovni –
  naše zvýšené stropy z `EnchantLevelCaps.java` majú dvojnásobnú váhu). Jigsaw, spacing 20 / separation 8 chunkov, degradácia ako Ancient City.
- Prvý vstup (`PocketDimensionSetup.ensureSetup`): ruiny + miešaná podlaha arény, **portálová safe zone** 6×6 (polished deepslate,
  rohy chiseled + soul lantern), rám, boss. Na safe zónu (+3 bloky okraj) sa nič z bossfightu nedáva. Prílet na (0,64,-2).
  Generuje ~150 chunkov naraz → pár sekúnd zamrznutie, raz za svet.

## Bossfight (v1.1 zmeny)
- Bloky fáz, stromy, záhony aj truhla so semienkami idú na **skutočný povrch** (`PocketDimensionSetup.surfaceY`, heightmap) – nikdy pod zem.
- Vlny mobov pri štarte fázy (Lonzi vybral stupňovanie): PICKAXE 2 zombie, AXE 2 skeletony, HOE 2 zombie + 2 skeletony + 1 pavúk.
  Spawnujú sa okolo hráča najbližšie k bossovi (nie pri bossovi – warden by ich zabil), priamo cez `EntityType.create` (spawn pravidlá by pri fakľach zlyhali).
- Po výhre `VictoryFireworks`: ~10 s náhodné rakety v kruhu 4–9 blokov okolo portálu.

## Claw – SKRYTÉ veci (nikde nepísať: kniha, tooltip, creative tab – Lonzi to chce ako tajomstvo)
- Claw aj Double Claw sa stackujú do 16 (ako perly). 1 Claw = 300 %, Claw v oboch rukách = 600 %, **Double Claw** = 450 % v jednej ruke (druhá ostáva voľná). Double + Claw = stále 450 %.
- Double Claw vznikne tajne: 2 Claws na zemi do 1,5 bloku od seba sa po chvíli spoja (`ClawReach.fuseClaws`; vanilla stackovanie má dosah len 0,5 a bolo by to náhodné). Nie je v creative tabe ani v knihe.
- `item/ClawReach.java` každý tick nastaví modifikátory; opravuje aj vanilla chybu rovnakého ID z oboch rúk.
- Textúra: `tools/texgen/gen_v12_art.py` (Claw + otočená tmavšia kópia za ním).

## v1.2 funkcie
- Art (textúry itemov, skiny mobov, item JSON): `python3 tools/texgen/gen_v12_art.py`. UV skinov musia sedieť s `TuffMasonModel`/`SculkWispModel`.
- **Svätyne** `item/SherdShrines.java`: decorated pot so 4 rovnakými sherdmi. Blok priamo pod potom určuje tier, každý pot zvlášť (Lonziho tabuľka):
  nič = I/12 blokov, iron/coal/copper = I/24, gold = II/12, diamond/emerald = II/24, netherite = plná sila/24. Plná sila: väčšina III, Absorption a Health Boost IV, Hero V.
  Efekty s jednou úrovňou (Night Vision, Water Breathing…) majú od ironu 24 blokov, inak by gold bol krok späť. Copper cez tag `minecraft:copper`, aby oxidácia neoslabila svätyňu.
  Častice: vlastné `shrine_orb` (`ModParticles`, klient `ShrineOrbParticle`), farba podľa efektu v tabuľke, stúpajú okolo a nad potom, vždy svietia, tier pridáva počet.
  Enchant častice Lonzi nechcel. Premiestnenie netreba riešiť: holá ruka alebo Silk Touch pot nerozbije (vanilla).
- **Builder's Wand** `item/BuilderWandItem.java`, módy cez G: fill / swap / rotate. Plocha 5×5 prepojených rovnakých blokov. Recept: `recipe/builder_wand.json`.
  Swap: nový blok v off-hande, staré sa vrátia; nesiahne na block entity, reinforced deepslate (je gated Warden Pickaxe) ani bloky bežiacej boss fázy.
- **Warden Horn** `WardenHornItem` + `WardenStun`: 16 blokov, 2,5 s, cooldown 20 s, iba `Enemy`, bosovia imúnni. Attachment `stunned` (sync, nie persistent, aby mob nezamrzol navždy):
  `LivingEntityMixin.isImmobile` vypne AI, klientsky `LivingEntityRendererMixin` použije vanilla trasenie mrazu.
- **Tuff Mason** `entity/TuffMason.java`: prepojený cez Mason's Plan (na chestku treba Shift + pravý klik, inak sa otvorí). Tiery:
  1 stavia box z chestky, 2 (Golden Carrot) kŕmi zvieratá z chestky (max 16 kusov druhu), 3 (Diamond Hoe) zbiera/sadí plodiny + bone meal z chestky,
  4 (Netherite Axe) rúbe stromy a sadí sapling **iba tam, kde strom stál** (najprv saplingy z jeho listov, potom z chestky).
  Strom spozná `entity/MasonTrees.java`: známy druh dreva na hline, 1–4 korene, aspoň 6 *prirodzených* listov (hráčom položené sú persistent a nerátajú sa),
  a nič postavené sa ho nedotýka (dosky, schody, fakle, block entity…). Listy: každý list patrí najbližšiemu kmeňu (BFS cez listy), remízu dostane sused.
  Dosahy od chestky (Lonziho obava „aby nevybehol na lúku“): plodiny a zvieratá 16, stromy 32, nečinný sa túla max 10 (`setHomeTo`). 50 sme zamietli: väčšinu práce má pri dome.
  Pokrývka hlavy podľa tieru (meď / zlato / diamant / netherite, synced). Dye = farebný opasok (vrstva `MasonBeltLayer`, tónovaná ako obojok vlka), nožnice ho zložia.
  Chestka v titulku ukáže „Chest (Mason, Red)“ šedo: attachment `mason_chest` na block entity, dopĺňa `mixin/ServerPlayerMixin` (WrapOperation na getDisplayName v openMenu).
  40 HP (2× hráč), lieči sa +0,5 srdca za 5 s. Shift + prázdna ruka = item (tier aj opasok ostávajú, chestka nie).
- **Sculk Wisp** `entity/SculkWisp.java`: lieta ako Allay (rovnaké atribúty a `travelFlying`), za majiteľom, svieti, každých 5 s vibrácia k najbližšej rude do **8 blokov**; keď dorazí, ruda zažiari a zatrasie sa (`entity/WispOreGlow.java`, block display s tagom, po sebe sa upratuje).
  Hľadá každých **30 s**. Zvuk: tichý Allay „smiech“ (pitch 0,7), keď vlna dorazí k rude, jemný XP ding. Pravý klik: krumpáč = pings off/on, prázdne vedro = chytí (jediný spôsob prenášania, `sculk_wisp_bucket`), Echo Shard = vypľuje dospelé dvojča (cooldown 30 s, aj novorodené dvojča ho má), lano = vanilla vodítko (nesleduje majiteľa).
  Divé wispy sa spawnujú v Realme (biome `sculk_wastes`, `creature`, iba na sculku, 1 z 3 pokusov – Lonzi chcel „bežne poletuje“; monštrá tam stále nie sú). Nesleduje cez portál.
- **Sculk Colossus** (`entity/SculkColossus.java`, vajíčko v Spawn Eggs): iba **náhľad modelu** nového bossa, stojí a pozerá sa. Do bossfightu zapojený nie je.
  Model aj textúry generuje `python3 tools/texgen/gen_colossus.py` (tvar v `PARTS`, UV sa pakujú samy, Java model sa prepíše) – meň skript, nie Java.
- Jemné efekty: svätyňa kreslí na zem tenkú prerušovanú čiaru dosahu vo farbe efektu (orb bez stúpania), orby blikajú a zmenšujú sa,
  wand iskrí pri fill/swap, bloky fázy bossa majú sculk „pop“, štart fázy = kruhy sculku, smrť bossa = sonic boom + duše.
- Recepty pridané: warden_horn, tuff_mason, mason_plan, sculk_wisp. `BOOK_VERSION` = 7.
- Kniha: kapitoly majú ozdobnú titulnú stranu (glyph 224×240 v rozlíšení 2×, nadpis zapečený vanilla ascii fontom, generuje `gen_book_recipes.py` – `PLATES`),
  nadpisy strán `**takto**` = tučné tyrkysové, názov knihy EPIC (fialový). `/wardenbook` dá novú kópiu (bez cheatov).
  Test kontroluje, že žiadna strana nepresahuje 14 riadkov – pri zmene textu ho spusti.
- `V12FeaturesTest` overuje všetko vyššie v hre (súčasť `runClientGameTest`).
  Pozor v testoch: po dlhom teleporte počkať (~40 tickov) pred `/setblock`/`/fill` – server ešte nemá načítané chunky a príkaz potichu zlyhá.

## Cesta domov z Realmu
- Lodestone + soul lantern na zadnom pravom rohu platformy portálu (2,64,-6). Kompas na lodestone → ukazuje k portálu (vanilla).
  Do už vytvorených svetov sa doplní pri ďalšom príchode. V knihe strana „Lost in the dark?“ (BOOK_VERSION 3).

## Kniha (GuideBook)
- `BOOK_VERSION` (attachment `guide_book_version`): pri zmene obsahu zvýš číslo → hráči so staršou knihou dostanú novú pri ďalšom vstupe.
- Recepty v kapitole 4 sú **obrázky**: každý je glyph vlastného fontu `assets/wardenheart/font/recipes.json` (U+E000…),
  generuje `python3 tools/texgen/gen_book_recipes.py` priamo z recept JSON + textúr. Poradie `RECIPES` v skripte = konštanty v `GuideBook`.
  Glyph musí mať bielu farbu (text knihy je čierny a obrázok by sfarbil načierno).
- **Obsah** (strana 3, Lonzi 2026-11-26): kapitoly + posledná strana ako klikateľné odkazy (`ClickEvent.ChangePage`, strany od 1) a pod nimi číslo strany.
  Čísla sa počítajú samé (`chapterPage` hľadá titulnú stranu kapitoly) → pri pridaní strán netreba nič prepočítavať.
  Test `bookPages` overí, že 5 odkazov vedie na titulné strany kapitol 1–5 a 6. na poslednú stranu. Nová kapitola = pridaj do `CHAPTER_PLATES`/`CHAPTER_NAMES`.

## Grafika (2026-11-02)
- Textúry a modely **Warden Skull** a **Siphoning Table** sa generujú skriptami – meň skript, nie PNG/JSON ručne:
  `python3 tools/texgen/gen_warden_skull.py`, `python3 tools/texgen/gen_siphoning_table.py` (čistý Python, nič netreba inštalovať;
  table číta vanilla textúry z `~/.gradle/caches/fabric-loom/26.2/minecraft-client.jar`). Náhľad: `tools/texgen/preview.py`.
- **Warden Skull** = vlastný `WardenSkullBlock` (FaceAttached ako grindstone: podlaha/stena), NIE vanilla `SkullBlock`
  (typy lebiek sú natvrdo enum + renderer → mixiny). 3D rohy sú kvádre v JSON modeli. Nasadenie na hlavu = `equippableUnswappable(HEAD)`,
  vykreslí sa cez item model s `display.head` (ako tekvica). Daň: iba 4 otočenia na zemi (vanilla lebky majú 16).
  Tvár je na severnej strane modelu → gui rotácia `[30,225,0]`. Návrh od Lonziho: lebka s rohmi v štýle warden (tmavomodrá/cyan/kosť).
- **Warden Skull = plnohodnotná warden helma** (Lonziho rozhodnutie): rovnaké staty, nezničiteľná, enchanty ako helma (`head_armor` tag,
  rovnaké zakázané enchanty), water breathing + night vision, ráta sa do full setu (`WardenArmorEffects.isWardenHelmet`).
  Všetko ako `humanoidArmor()` okrem `setAsset()` – inak by sa na hlave kreslila textúra brnenia namiesto 3D lebky.
- **Siphoning Table**: štýl vanilla workstationov (rám z deepslate, sculk panel s ikonou): vrch = sculk misa s animovaným vírom
  do odtoku (8 snímok), predok = medená rúrka kvapká do fľaštičky, boky = špongia, spodok = deepslate. Pridaná do `mineable/pickaxe`
  (predtým chýbala → pri `requiresCorrectToolForDrops` nepadala).

## Enchanty nad vanilla max
- Zvýšené stropy (Sharpness VIII, Efficiency VII, Protection VI…) sú v jednej tabuľke `item/EnchantLevelCaps.java`.
  Používa ju kovadlina (`AnvilMenuMixin`) aj príkaz `/enchant` (`EnchantCommandMixin`). Enchanting table ostáva na vanilla max zámerne.

## Siphoning Table UI
- Štandardné vanilla okno 176x166 (šírka = inventár). Pozadie generuje `tools/texgen/gen_siphoning_gui.py` zo stonecutter textúry
  (rám/inventár pixel po pixeli vanilla). Rozloženie podľa Lonziho náčrtu: item/kniha/špongia v stĺpci, výsledok vedľa špongie,
  dekoračná špongia (3D blok) nad výsledkom. Riadky enchantov vo farbách enchanting table, dlhé názvy sa posúvajú (ako vanilla tlačidlá).
  Súradnice musia sedieť v 3 súboroch: skript, `SiphoningTableMenu` (sloty), `SiphoningTableScreen`.

## Vizuálny test (screenshoty bez hrania)
- `SculkRealmTest` (v tom istom behu): histogram výšok terénu, zábery dimenzie/arény/veže, overí truhlu vo veži a jej loot,
  vlnu 5 mobov v HOE fáze, ohňostroj, strany knihy s receptami. Svet musí mať zapnuté štruktúry (`adjustSettings`), test ich má defaultne vypnuté.
- `gradlew.bat runClientGameTest` – spustí hru, postaví scénu (`src/gametest/.../VisualShowcaseTest.java`), overí `/enchant` stropy
  a lebku = helmu (pri chybe test spadne) a uloží 7 screenshotov (scéna + Siphoning UI)
  do `build/run/clientGameTest/screenshots`. Nastavené v `build.gradle` (`fabricApi.configureTests`), test mod nie je v jar-e.
