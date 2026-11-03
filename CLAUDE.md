# WardenHeart – Fabric mód pre Minecraft 26.2

## Pravidlá
- **Nikdy necommituj bez výslovného „commitni“.** Zmeny nechaj v working tree, Lonzi ich pozerá v IntelliJ (Local Changes).
- Dizajn a poradie funkcií: `DESIGN.md` (zdroj pravdy). Pri návrhoch kriticky, s číslami z vanilly – nie „glazing“, nie zbytočný hater.
- Mód je pre dvoch hráčov na LAN, balans nemusí byť „férový“ pre verejnosť.

## Stav (2026-11-02)
- Projekt bol omylom v koši; obnovený do `C:\Users\lonzi\Downloads\Projects\wardenMod` (pôvodne `Downloads\wardenheart-template-26.2`).
  Vyexportované textúry sú vedľa v `Downloads\Projects\wardenheart_textures`.
- Posledný commit `b7f3fb6` (ancient portal swirl, boss drop tweaks) + necommitnuté zmeny (INSTALL.txt, warden_heart, loot table…).
- Run konfigurácie v `.idea/runConfigurations` boli prepísané na novú cestu (Loom ich sám neprepíše, keď existujú).
- Testovacie svety v `run/saves` zmazané (Lonzi: netreba).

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
- `gradlew.bat runClientGameTest` – spustí hru, postaví scénu (`src/gametest/.../VisualShowcaseTest.java`), overí `/enchant` stropy
  a lebku = helmu (pri chybe test spadne) a uloží 7 screenshotov (scéna + Siphoning UI)
  do `build/run/clientGameTest/screenshots`. Nastavené v `build.gradle` (`fabricApi.configureTests`), test mod nie je v jar-e.

## Build a spustenie
- JDK: `C:\Users\lonzi\.jdks\openjdk-26.0.2.1` (projekt kompiluje na Java 25, `release = 25`).
- Build: `gradlew.bat build` → `build/libs/wardenheart_26.2_fabric-1.0.0.jar` (+ `INSTALL.txt` pre kamaráta).
- Hra z IntelliJ: run konfigurácia **Minecraft Client** (alebo `gradlew.bat runClient`). Testovacie svety sú v `run/saves`.
- Mód potrebuje Fabric Loader ≥ 0.19.3 a Fabric API 0.158.0+26.2.
