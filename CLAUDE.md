# WardenHeart – Fabric mód pre Minecraft 26.2

## Pravidlá
- **Nikdy necommituj bez výslovného „commitni“.** Zmeny nechaj v working tree, Lonzi ich pozerá v IntelliJ (Local Changes).
- Dizajn a poradie funkcií: `DESIGN.md` (zdroj pravdy). Pri návrhoch kriticky, s číslami z vanilly – nie „glazing“, nie zbytočný hater.
- Mód je pre dvoch hráčov na LAN, balans nemusí byť „férový“ pre verejnosť.

## Stav (2026-11-03)
- Projekt: `C:\Users\lonzi\Downloads\Projects\wardenMod` (bol omylom v koši, obnovený). Textúry vedľa v `Downloads\Projects\wardenheart_textures`.
- Git: `main` = v1.0 (commit `821fde8`, hotová verzia pre kamarátov, jar v `Downloads\WardenHeart-v1.0\` aj s Fabric API).
  Branch **`v1.1`** = Sculk Realm (necommitnuté, Lonzi pozerá v IntelliJ). Verzia v `gradle.properties` = 1.1.0.
  Testovací build v1.1 je v `Downloads\WardenHeart-v1.1\` (jar + Fabric API + INSTALL.txt), overený `runClientGameTest`, nehraný ručne.
- Otvorené / návrhy pre ďalšie verzie (Lonzi zatiaľ nerozhodol): viac variantov veže (zrútená, nízka), ambientné zvuky
  deep dark, zriedkavý warden_upgrade template vo veži, mapa k veži, easter eggy (pozri koniec odpovede z 2026-11-03).
- Commit e-mail v repozitári nastavený na `72870876+LonziSlovakia@users.noreply.github.com` (predtým tam bol osobný gmail).
- Run konfigurácie v `.idea/runConfigurations` boli prepísané na novú cestu (Loom ich sám neprepíše, keď existujú).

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
  tmavomodrá bola potom jasne modrá obloha. Moby sa prirodzene **nespawnujú** (Lonzi: „žiadne“, iba pri bossfighte).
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

## Claw – SKRYTÝ bonus (nikde nepísať: kniha, lang, tooltip – Lonzi to chce ako tajomstvo)
- Claw v oboch rukách = 6× dosah (survival 27 blokov / 18 na entity), jeden Claw = 3×. `item/ClawReach.java` (tick).
- Ten istý tick opravuje vanilla chybu: dva Claws majú rovnaké ID modifikátora, takže pustenie jedného zrušilo bonus aj druhému.

## Cesta domov z Realmu
- Lodestone + soul lantern na zadnom pravom rohu platformy portálu (2,64,-6). Kompas na lodestone → ukazuje k portálu (vanilla).
  Do už vytvorených svetov sa doplní pri ďalšom príchode. V knihe strana „Lost in the dark?“ (BOOK_VERSION 3).

## Kniha (GuideBook)
- `BOOK_VERSION` (attachment `guide_book_version`): pri zmene obsahu zvýš číslo → hráči so staršou knihou dostanú novú pri ďalšom vstupe.
- Recepty v kapitole 4 sú **obrázky**: každý je glyph vlastného fontu `assets/wardenheart/font/recipes.json` (U+E000…),
  generuje `python3 tools/texgen/gen_book_recipes.py` priamo z recept JSON + textúr. Poradie `RECIPES` v skripte = konštanty v `GuideBook`.
  Glyph musí mať bielu farbu (text knihy je čierny a obrázok by sfarbil načierno).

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

## Build a spustenie
- JDK: `C:\Users\lonzi\.jdks\openjdk-26.0.2.1` (projekt kompiluje na Java 25, `release = 25`).
- Build: `gradlew.bat build` → `build/libs/wardenheart_26.2_fabric-<verzia>.jar` (+ `INSTALL.txt` pre kamaráta).
  Z WSL: `cmd.exe /c 'set "JAVA_HOME=C:\Users\lonzi\.jdks\openjdk-26.0.2.1" && gradlew.bat build --no-daemon --console=plain'`.
  Balík pre kamarátov: `Downloads\WardenHeart-v<verzia>\` = jar + `fabric-api-0.158.0+26.2.jar` (z gradle cache) + INSTALL.txt.
- Hra z IntelliJ: run konfigurácia **Minecraft Client** (alebo `gradlew.bat runClient`). Testovacie svety sú v `run/saves`.
- Mód potrebuje Fabric Loader ≥ 0.19.3 a Fabric API 0.158.0+26.2.
