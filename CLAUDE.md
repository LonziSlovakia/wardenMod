# WardenHeart – Fabric mód pre Minecraft 26.4.1 (vetva `26.4`; `main` = 26.2 sa už neudržiava)

## Pravidlá
- **Verzie a commity (Lonzi 2026-11-12, nahrádza staré „necommituj bez commitni“):** po každej dávke zmien (keď testy prešli) hneď
  **commit** a zvýš poslednú číslicu verzie v `gradle.properties` (1.5.0 → 1.5.1 → 1.5.2 …, v správe commitu `v1.5.1: …`).
  Veľmi drobná zmena (1 vec) = commit bez zvýšenia verzie; zvyšuj, keď sú v dávke aspoň 2–3 zmeny (Lonzi).
  Novú hlavnú verziu (1.6.0 …) iba keď to Lonzi výslovne povie – vtedy aj `gradlew build` a balík `build/distributions/WardenHeart-v1.6/`
  (jar + fabric-api + INSTALL.txt). Pri patch verziách balík nerob (stačí `runClient` na test). Push iba keď Lonzi povie.
- Dizajn a poradie funkcií: `DESIGN.md` (zdroj pravdy). Pri návrhoch kriticky, s číslami z vanilly – nie „glazing“, nie zbytočný hater.
- Mód je pre dvoch hráčov na LAN, balans nemusí byť „férový“ pre verejnosť.

## Ako spustiť a testovať (pre Lonziho aj pre agenta v novej konverzácii)
- `NAPADY.md` = Lonziho nápady na pokračovanie – NEROBENÉ, rozoberáme. Je v oboch vetvách (spoločné zmeny: commit na `main` + `git cherry-pick` sem).
- Prekreslené textúry 2026-12 (vajíčko, luk, brnenie, roh, Builder Wand s iskrami…) sú prenesené aj sem cez cherry-pick – podrobne v `CLAUDE.md` na `main`. Overené na 26.4 (`VisualShowcaseTest`).
- 12-15 prenesené aj sem: podzemné domčeky v Realme (`gen_dwellings.py`, test `-Ptests=dwellings` → svet `run/saves/WardenHeart - domceky`),
  modré Cloud Boots na nohách s mávajúcimi krídielkami (`CloudWingsLayer`), shrine 30 min (12-20: 20 min) + nové častice, nové skiny psov
  (`gen_hounds.py`) – podrobne v `CLAUDE.md` na `main`, sekcia 12-15.
  Commity bez „Co-Authored-By: Claude“ (Lonzi 12-15).
- 12-15 neskôr (iba tu, v 26.4): creative inventár – totem/náramok sa presúvajú PRED `updateSlotWidgets()` v `showTab` (na TAIL ostali ikony
  nad hotbarom a klikalo sa tam). Mapa k ancient city = vanilla `buried_ancient_city_map` (26.4 ju má z truhlíc opustených táborov),
  náš obchod kartografa (úroveň 4) a 5 % / 10 % z vaultov cez prepísané `data/minecraft/loot_table/chests/trial_chambers/reward(_ominous).json`
  (kópia vanilla 26.4 + bazén). Na `main` (26.2) je vlastná mapa (`AncientCityMap`, vlastná značka) – sem sa nepreberá.
- **Pozor, loot syntax 26.4**: staré kľúče `conditions`/`functions`/`function` 26.4 TICHO ignoruje (nie chyba!) – napr. bazén s random_chance
  potom padá vždy. Všetky naše loot JSON sú prevedené (12-15 aj `data/minecraft/...`: warden, ancient city, trial chambers – predtým nefungovali),
  generátory píšu 26.4 syntax samy (`gen_sculk_realm.loot_26_4` podľa `gradle.properties`). Nový loot JSON píš rovno v 26.4 syntaxi.
  V prepise `chests/ancient_city.json` je aj vanilla `chiseled_soulshale` (váha 3, chýbal).
- 12-15 druhé kolo prenesené aj sem: Battle Tower + boss Sculk Tyrant (`gen_battle_tower.py`, `SculkTyrant`, `SoulFireball`,
  test `-Ptests=battleTower`), Colossus sa prechádza a má tmavšie škvrny, shrine iba hviezdičky, Frost Hound `c`, tyrkysový Deep Ice (12-20 zrušený)
  a nový Frozen Cache (`-Ptests=ice`) – podrobne v `CLAUDE.md` na `main`. Rozdiely iba tu: loot `entities/sculk_tyrant.json` v 26.4 syntaxi,
  `syncVelocity` namiesto `hurtMarked`, renderery cez `EntityRenderers.register(...)`. V modeloch `Math.clamp` (Mth.clamp v 26.4 nie je).
- **Verzie (Lonzi 12-20 druhé kolo): „ostaňme na 26.4 už“** – pracuje sa iba v tejto vetve, na `main` (26.2) nič neprenášať ani necherry-pickovať.
- **12-20 (Lonzi: „teraz budem hovoriť len o 26.4.1“) – robené IBA v tejto vetve:**
  - MC **26.4.1** (`gradle.properties`: `minecraft_version=26.4.1`, Fabric API `0.170.0+26.4.1`; `fabric.mod.json` ostáva `~26.4`).
  - **Deep Ice zrušený** → schránka okolo Frozen Cache je vždy **blue ice** (12-21 Lonzi: chiseled packed ice okolo bol omyl – chcel ho
    ako možný obsah cache: `loot_table/frozen_cache.json` 8,3 %, 4–12 kusov).
    Bez aliasu: v starých svetoch Deep Ice bloky zmiznú. Šance cache (na chunk, druhé kolo podľa Lonziho): ľadovce 1/10, ice spikes 1/20
    (polovica – je ich tam veľa), frozen peaks 2× = 1/5 (vlastný druh `PEAK`: zakopaná v hocijakom kameni pod pásom packed ice, lebo
    „obalená ľadom“ tam skoro nikdy nevyšla), zamrznutá rieka 1/25, zem a steny v snežných biómoch 1/30 (ice spikes 1/60, peaks 1/15), ice caves 13,4 %.
    Placed features `frozen_cache(_spikes|_peak|_river|_ground|_ground_spikes|_ground_peak).json`, biómy v `ModWorldgen`.
  - **Frozen Cache je nerozbitný** (`strength(-1, 3600000)`, `PushReaction.IMMOVEABLE`, ani Silk Touch; plošné ťaženie warden nástrojmi
    preskakuje bloky s tvrdosťou < 0 – `ToolModes.onBlockBroken`). Otvorí ho iba teplo.
  - **Mapa z Frozen Cache**: v 26.4 musí `exploration_map` dostať `minecraft:filled_map` (z prázdnej `map` vyšla prázdna mapa s názvom) +
    `filtered` modifier zahodí mapu, keď loď do ~50 chunkov nie je; `FrozenCacheBlockEntity.rollLoot` potom hádže znova (8×, inak 3 emeraldy).
  - **Pearl Chunk** (9 perál, `recipe/pearl_chunk.json`, textúra návrh b z `tools/texgen/gen_pearl_chunk.py`, náhľady `grafika/item/pearl_chunk_navrhy.png`).
    Náramok = kovadlina Dried Kelp Block + **Pearl Chunk** (už nie Pearl). Glyph knihy U+E01A.
  - **Svätyne**: efekt 20 min (bolo 30). Proti zneužitiu: `SherdShrines.GRANTS` si pamätá, ktorý pot dal aký level; keď pot teraz dá menej
    (blok pod ním zmizol), efekt sa hneď zníži a čas ostane. Iba v pamäti – po reštarte servera sa zabudne (otvorené, zatiaľ stačí).
  - **Warden brnenie na tele bliká** ako ikony: `EquipmentShimmerMixin` (klient) mení textúru `warden.png` na `warden_shimmer_<0..23>.png`
    (`tools/texgen/gen_warden_worn_shimmer.py`, druhé kolo: 24 snímok po 150 ms, kosínusový prechod – „pomalšie a plynulejšie“).
  - **Warden Skull**: oči pulzujú ako sculk (8 snímok, `gen_warden_skull.py`, mcmeta frametime 3 – 3. kolo medzi 5 a 2).
  - **Builder's Wand režim Single** je 1. režim a predvolený (MODE_SINGLE=0, poradie single/fill/swap/rotate): kladie blok z ľavej ruky;
    keď dôjde, doplní rovnaký blok z inventára, potom z bundle. Survival presúva, neduplikuje. Zvuk položenia posiela hráčovi paketom
    (`ClientboundSoundPacket`, inak ho server hráčovi vynechá). Prútik má **Knockback III** (atribút `ATTACK_KNOCKBACK` +3) – na odháňanie mobov.
  - **Battle Tower** (`tools/worldgen/gen_battle_tower.py`): 6/7/8 poschodí (70/25/5 %) × 0/1/2 posledné poschodia s oknami 3x3 (pri schodoch
    ostáva 2x1, najvyššie poschodie má 3x3 aj pri schodoch – 12-21 Lonzi; zospodu ich skrýva previs ochodze, test `1b/1c_top_*`) = 9 šablón `battle_tower/tower_<poschodia>_<veľké okná>`. Od 4. poschodia pribúdajú diery v podlahe (`HOLES`, nikdy vedľa seba),
    pod strechou krakorcový prechod ako na hradnej veži (`corbels`), strecha s cimburím ostáva. Šírka 17 (aréna o 1 blok väčšia na každú stranu).
    Truhlice podľa Lonziho zoznamov (1–2 bordel, 3–4 cennosti, 5–6 diamantové veci a knihy, 7 = god itemy + max knihy, 8 = mega god + bordel),
    3. kolo „aspoň 4-násobne“: 8. poschodie 4–6 mega god, srdce 80 %, totem 40 %, ingot 50 %; 7. 2–4 great god, mega 25 %; 5–6 great god 15/30 %.
    Max 1 spawn egg na truhlicu. Predposledné poschodie má 14 dier (`BROKEN_FLOOR`). Spacing 36 (12-21 +25 %; predtým 40, pôvodne 49).
    Mobi (12-21 silnejší, `ARMOR`/`ENCHANT`/`WEAPONS`): 5 chainmail/železo/zriedka diamant, 6 železo/diamant, 7 diamant/zriedka netherit,
    8 netherit/diamant; enchant 5: 30 % I, 6: 40 % I–II, 7: 55 % II–III, 8: 70 % III–IV; zbrane 5 kameň/železo/diamant meč, 8 netherite
    meč Sharpness IV, luk Power V; brnenie aj zbraň padnú s 6 % (`SLOT_DROP_CHANCE`, predtým 0). Strecha 4 vaulty + 1 ominous, Tyrant dropne Ominous Trial Key.
  - **Bežná Sculk Tower loot** (`gen_sculk_realm.py` `tower_loot`, 3. kolo 2×): echo 2–8, max knihy 2–4, bordel (zhnité mäso, kosti, diorit,
    andezit, xp fľašky, semená), sculk 60 %, pavučiny 60 %, Warden Heart 6 %, netherite ingot 4 %. Zapisuj iba `sculk_tower.json` samostatne
    (celý `main()` prepíše dimenziu do 26.2 formátu – pozri varovanie nižšie).
  - **Sculk Tyrant** (v2.0: vzhľad podľa „Sculk Tyrant – vzhľad v2.0“ nižšie, popisy tváre a vznášajúcich sa pästí tu sú staré; druhé kolo – vlastný dizajn inšpirovaný Monstrosity, nie kópia; 3. kolo: telo 26×17×16 na textúre (0,64), hlava 10 vysoká
    = vyššie čelo, vrchy plameňov prázdne – Lonzi nechcel biele „somarinky“; 12-21: ústa stúpajú v strede ako obrátené V (ako Warden); 12-21 neskôr podľa Lonziho obrázka zeleno-sivá hlava (`HEAD`), svetlý hrebeň Λ
    na čele až k obočiu (`CREST`), sivý ňufák pod očami, ústa = tmavý stupňovitý pás (v strede zárez v hlave, po bokoch 2 riadky sánky, stred sánky hrbček
    – Lonziho kresba), sánka sivá ako ňufák, bez zubov (Lonzi: „daj preč zuby“) (`gen_tyrant.head`, vlastné rng – zvyšok skinu sa nemení). Podklady na ručnú úpravu: `grafika/entity/tyrant/`
    (skin, glow, `sculk_tyrant_uv.png` mapa častí, `casti.txt` súradnice). Keď ho Lonzi upraví, skopírovať do assets a `gen_tyrant.py` už nespúšťať (prepísal by to),
    rohy prirastené k hlave a oba diely spojené, trup o 3 px vyššie (BODY_Y 9, FIST_Y 3), pod ním užší tmavý pás 14×7×12 so svietiacou líniou, nohy 8 vysoké od LEG_Y 16): väčšie telo (hruď s rebrami a jadrom, pás), ústa
    s čeľusťou (otvára pri reve/údere), stredné oko vyššie, mach v strede pästí, animovaný oheň na ramenách (jadro + 4 jazyky), škvrny
    svietia ako Colossovi (8 skupín, vlastná farba, `SculkTyrantRenderer`, textúry `sculk_tyrant_glow_speck<i>.png` z `gen_tyrant.py`).
    Mierka 1.55, hitbox 2.3×3.5, **600 HP** (drak 200, Warden 500, Colossus 1024). Zobudenie: kľačí → vstane → prvý rev. Útok **rev**
    (bližšie ako 12 blokov, cooldown 22 s): všetci hráči do 16 blokov stun 1,5 s (`WardenStun`) + nevoľnosť 10 s, škvrny zasvietia naplno.
    **Úder o zem**: hráč vo vzduchu odletí iba 1/3. Dýchanie: pästi naraz, telo proti nim. Spawn egg `sculk_tyrant_spawn_egg` (`gen_tyrant_egg.py`).
    Drop aj Sculk trim (50 %).
  - **Colossus chôdza**: rozkmit nôh už nezávisí lineárne od rýchlosti (pri prechádzke mal 4°, vyzeral ako figúrka), prechádzka rýchlejšia (0.7).
    Druhé kolo: pred krokom sa najprv pozrie na cieľ (25 tickov), postojačky sa obzerá – hlava až 60° od tela (75 bolo veľa), potom sa otočí telo.
  - **Domčeky v Realme** (`gen_dwellings.py`, druhé kolo): 2× vzácnejšie (spacing 17), trapdoor zarovno so zemou (`start_height = -GROUND-BASE`;
    šablóny majú podlahu izby na y `BASE`=4, pod ňou je miesto pre trezor), 20 rozložení na vchod, 1–4 náhodné pracovné bloky (aj kovadliny,
    knižnica, jukebox…), armor stand s 1–2 (zriedka 3) kusmi brnenia (65 %, pri hociktorej stene), obrazy v 50 % + druhý 25 % (rozloženie 0
    vždy – test) + obraz 1x2 v 60 % (aby obraz nad trezorom nebol podozrivý). Obraz: `Pos` musí byť VNÚTRI kotviaceho bloku (1x2 malo y+1.0 →
    hra ho zavesila o blok vyššie, do stropu, a po 100 tickoch odpadol – Lonziho zničený obraz nad trezorom; test čaká 11 s),
    piestové dvere majú páku aj vnútri (OFF; ktorákoľvek ON = zatvorené). Loot: poškodené nástroje (krompáče, nožnice, echo shears, claw)
    so slabým enchantom, zriedka poškodené brnenie (meď/zlato > železo/chainmail > diamant/netherit).
    **Trezor 5 %** (rozloženie 1): obraz 1x2 na východnej stene zakrýva dvere z dvoch tabuliek (obraz potrebuje „pevný“ blok za sebou – tabuľka
    je pevná, ale bez kolízie), za ním rebrík dole do miestnosti pod izbou: 6 truhlíc `chests/sculk_dwelling_vault` (4 v rade + 2 v rohoch;
    3. kolo „bomby“: diamanty, netherite scrap/ingoty, enchant gapple, totem, 60 % diamant/netherit vec s enchantom 30–39, 15 % kus Warden brnenia,
    1–2 knihy 30–39, elytra 5 %, dračie vajce 0,4 %/truhlica; 12-21: vec s enchantom má 30 % curse of vanishing, brnenie aj 30 % binding), armor stand
    v plnom brnení (12-21: stojany v izbách 20 %, v trezore 50 % jeden kus diamant/netherite, z toho 40 % s kliatbou), lebka na stene (1 % dračia hlava – processor
    `random_block_match` v `processor_list/sculk_dwelling.json`, cez `/place template` sa neuplatní), lampáše na zemi (trezor je 2 vysoký,
    na truhlici lampáš nevydrží), pozostatky majiteľa s poslednou stranou denníka. Spawn na test: `/place template
    wardenheart:sculk_dwelling/hatch_1 ~ ~-9 ~` (layout 1 každého vchodu má trezor). Ďalšie nápady na trezor sú v `NAPADY.md`.
  - **Tuff Mason – bojovník** (6. level, Rosite na baníka, skin `tuff_mason_t6.png`, `MasonFighter.java`): sleduje majiteľa ako vlk, útočí na to,
    čo útočí na majiteľa, čo majiteľ udrie, a na monštrá v okolí (nie creeper, enderman, zombified piglin, warden, bossovia). Sila: meč v ruke + 10
    (základ ATTACK_DAMAGE 11 + modifikátor meča), päsť 11 (= rosite náramok). Luk v ľavej ruke: strieľa na lietajúce/strieľajúce (blaze, ghast,
    drak, kostlivci, pavúky, vexy, phantomy, witch, breeze, shulker) a na to, kam nedosiahne. 80 HP, majiteľ mu neublíži.
    Rozkazy: prázdna ruka = sleduj / ostaň tu (+ zasvietia boxy); Plan na Masona = späť k práci pri truhlici. Meč/luk sa dávajú klikom,
    pri zdvihnutí Masona sa vrátia hráčovi. Test sekcia `masonFighter`. **Párovanie s cushionom (sadni si / posteľ) ZRUŠENÉ 12-27** (Lonzi) –
    staré uloženie `SIT` sa načíta ako `STAY`.
  - **Mason – jedna práca, spánok, hlad (v2.1.0, 12-27 Lonzi)** – pozri sekciu v2.1.0 nižšie. Nápovedy pri pohľade (`MasonHints`,
    `TuffMason.getHints`, bity `HINT_CHEST/FULL/HUNGRY/NO_JOB`) ukazujú jednu správu: truhlica → hlad → plná truhlica → bez práce.
  - **Mason výpravy** (`MasonExpedition.java`, 3. kolo, vrstva medzi drevorubačom a diamond hoe): kompas naučí (`MASON_EXPLORER`, ostáva
    po zdvihnutí); bez neho diamond hoe odmietne. 12-28 Lonzi: po naučení sú výpravy VYPNUTÉ (`homebody=true`), ďalší klik kompasom doma
    = prepínač zap/vyp, kompas sa pri prepínaní nemíňa. Starí Masoni si nechajú uložený stav.
    Odchádza pešo s kompasom v ruke, v chate „<Tuff Mason> I'm off on an expedition!“ (`sayToOwner`), 12-21 Lonzi: odíde hneď a zmizne
    v obláčiku po 20 s alebo 20 blokoch od truhlice, aj keď sa hráč pozerá (predtým 48 blokov mimo dohľadu 1–2 min – „príliš špecifické“);
    skrytý pri truhlici, 1,5–3,75 MC dňa (12-28 Lonzi: o 25 % kratšie, `TRIP_TICKS_PER_DAY`; loot ráta 2–5 „dní“ ako predtým) (`/time add` posúva hodiny – 120000 = presne 5 dní, čas dňa ostane rovnaký), vráti sa 20–28
    blokov od truhlice (3 zvony), pri truhlici fanfára + chat „I'm home!“, vyloží biome loot (15 kitov + lucky 15 %/deň) do truhlice. Znova ide, keď hráč vyberie ≥ 75 % a prešiel deň.
    Test `expedition` (hráč ide do spectator – tp ďaleko nechal Masonov chunk mimo simulácie).
  - **Sculk trim** (Lonzi vybral z matice: srdce a žilky × žiara zo srdca): šablóna `sculk_armor_trim_smithing_template` (Battle Tower 7–8,
    Tyrant 50 %, kópia = 7 diamantov + sculk), vzor `trim_pattern/sculk.json`. Vždy sculk farby (nie farba materiálu): `SculkTrimMixin` vráti
    pre tento vzor textúru bez palety a mení ju podľa času (16 snímok po 75 ms = úder srdca 1,2 s). Textúry `textures/trims/entity/
    humanoid(_leggings)/sculk_<i>.png` z `tools/texgen/gen_sculk_trim.py` (berie vzor a animáciu z `gen_sculk_trim_matrix.py`).
    Lonzi to vyskúša a povie, čo zmeniť.
  - **DOČASNÉ – návrhy Pearl Clam** (3. kolo: Lonzi nechal súčasnú, chcel iba drobné vylepšenia – d rebrá + lesklá perla, e + dúhové vnútro
    a guľatejšia perla, f + viac otvorené, zúbky, tmavý pánt): `tools/texgen/gen_pearl_clam_proposals.py`, súbory
    `assets/wardenheart/{items,models/item,textures/item}/proposal/`, test `pearlClamProposals`, náhľad `grafika/block/pearl_clam_navrhy_d_e_f.png`.
    V hre: `/give @s stick[item_model="wardenheart:proposal/pearl_clam_d"]`. Po výbere zmazať všetko okrem vybraného.
  - **Frozen Cache** 3. kolo: 21 % mapa ku štruktúre (12 máp: loď, dediny snowy/plains/taiga, igloo – vlastný tag `on_igloo_maps`,
    mansion, zriedka monument, pyramída, jungle temple, trial chambers, ancient city, poklad), ľadové jaskyne – pozri Frozen Cache v ľadových jaskyniach.
  - Mason upgrade na stavbára berie Sulfur (v 26.4 je to blok), Potent Sulfur aj pušný prach. Rosite a rosite ore sú v creative.
  - Knihy: BOOK_VERSION 32 (obrázky receptov U+E01B–E021 (+ amber_block): autodecrafter, amber perla/srdce, 3× amber klony – typ `plus_rows`); Warden probook má na konci „All the guides“ (svätyne, šardy, psy, Pearl Chunk + náramok, prútik, Battle Tower,
    Tyrant, Mason bojovník) – Lonzi: „všetky návody nech sú vo warden probook“. Nový návod pridávaj aj tam.
  - **Decrafting Table** (12-21, `block/Decrafting.java` + `DecraftingTableMenu` + `client/screen/DecraftingTableScreen`): obráti hocijaký
    shaped/shapeless recept (aj bloky). Výber receptu: pomenovaný ako item → najmenší výsledok (ingot → 9 nuggetov) → podľa mena. Nikdy:
    recept s výsledkom medzi surovinami (Amber klony, kópie šablón), surovina so zvyškom v mriežke (koláč – mlieko), špeciálne recepty,
    plná shulker box / bundle. Poškodené: round(počet × životnosť) z každej suroviny, enchanty sa strácajú. Tag (#planks) → prvý item (dub).
    Bez crafting receptu obráti aj smithing_transform (Lonzi 12-21): netherite vec → diamantová + ingot + šablóna, Warden vec → netherite
    + Warden Heart + šablóna (vec si nechá enchanty, meno, trim a podiel životnosti; ingot/srdce/šablóna iba pri ≥ 50 %).
    GUI: vstup vľavo, mriežka 3×3 = náhľad (vyblednutý), zobratie čohokoľvek = decraft, zvyšok mriežky sa stane skutočným. Textúra GUI
    z vanilla crafting_table (`tools/texgen/gen_decrafting.py`). Nedá sa craftiť: archeológia v trail ruins (`DecraftingLoot`, +1 položka
    do `archaeology/trail_ruins_rare`, 1/13 na vzácny štrk ≈ každá 5. ruina).
  - **Autodecrafter** = recept craftera s Decrafting Table v strede. 9 slotov (1. vstup, 8 výstup), každých 8 tickov jeden decraft, ak sa
    všetko zmestí; redstone ho zastaví; násypky vkladajú zhora/zboku, berú zospodu. GUI = vanilla 9x1 truhlica.
  - **Amber** (12-21): Amber + iron/gold/copper ingot, coal, diamond, emerald, lapis, redstone, quartz, amethyst shard, netherite scrap = 2
    (`recipe/amber_*.json`; netherite ingot NIE). 2 Amber + ender pearl / blaze rod / breeze rod = 2. 4 Amber do kríža: perla, ghast tear,
    prismarine shard/crystals = 2. 8 Amber dookola: nether star, Frozen Echo Shard = 2. Block of Amber (9 Amber, svieti 10, textúra = zlatý
    blok v jantárových farbách + med, `gen_decrafting.py`). Warden Heart (stack 1): 8 Amber okolo → vlastný typ receptu
    `wardenheart:crafting_amber_keep` (`AmberKeepRecipe` – výsledok 1 srdce, pôvodné ostane v mriežke). Loot: Battle Tower truhlice 60 %
    (1, od 5. poschodia 1–2), vaulty Battle Tower majú vlastné tabuľky `chests/battle_tower/vault(_ominous)` = sculk kópia vanilla reward
    (`vault_[ominous_]common/rare/unique` z `gen_battle_tower.py`, číta vanilla jar → spúšťať s `MC_JAR=…/26.4.1/minecraft-common.jar`:
    smaragdy → echo shardy, emerald block → 6–9 shardov, kuša → Warden Bow, + chiseled soulshale 4–8, + sniffer egg; Warden Heart 3 %) + Amber
    50 % 1–2 / ominous 2–4 (iba nové veže), Sculk Tower 20 % 1–2, domčeky 10 % 1–2 (aj trezor), vanilla abandoned camp (bežná truhlica
    v stane, `DecraftingLoot`) 80 % presne 1. Pušný prach 12-21 („kopec“, 3–14 na štruktúru): Sculk Tower truhlica 3–14, domček 2–7
    na truhlicu/sud (1–3 v domčeku), vanilla tábor a igloo 3–14 navyše (`DecraftingLoot`). Battle Tower poschodia 1–3 iba 25 % Amberu. Textúra: jantár s komárom. Loot tabuľky 26.4: pool má `"condition": {…}` (nie `conditions`).
    Test sekcia `decrafting`. Návrhy ďalších klonov čakajú na Lonziho (v `NAPADY.md`).
- Test Frozen Cache (sekcia `v156`) na 26.4 padá často a zakaždým inde: raz rieka (`bed=0`), raz zakopané cache (`0 of 4 tries`,
  12-15 3× po sebe). Na main prechádza. Generovanie cache sa 12-15 nemenilo (iba textúry) – OTVORENÉ: zistiť, prečo `place feature`
  na 26.4 občas nič nepostaví (môže to byť aj skutočná chyba vo svete, nielen v teste).
- Priečinok `grafika/` (iba lokálne, v `.git/info/exclude`, dočasný – po dohrajkaní s grafikou zmazať): zväčšené náhľady našich textúr `<názov>_old.png`,
  nové návrhy `<názov>_new.png`, `_vanilla_26.4/` = vzory z hry. Skutočné textúry ostávajú v `src/main/resources/assets/wardenheart/textures/`.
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

## AKTUÁLNY STAV (2026-12-22) – začni tu
- Verzia **2.0.0** (2026-12-22, Lonzi „uzavri verziu na wardenheart v2.0“) = hlavná verzia pre MC 26.4.1, balík
  `build/distributions/WardenHeart-v2.0/` + `WardenHeart-v2.0.zip` (kópia zipu aj v `C:\Users\lonzi\Downloads`). Git tag `v2.0`.
- Git: vetva **`26.4`** na GitHube `LonziSlovakia/wardenMod` (verejné), pushuje sa hneď po otestovaní. `main` = staré 26.2 (balík v1.6), neudržiava sa.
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
  Dosahy bez plánu: zvieratá a plodiny 20, túlanie 10. Stromy iba v lese označenom plánom (12-21 Lonzi: „rúbe aj bez plánu“; bez neho
    nič nerúbe, chýbajúci les ukáže iba pri pohľade naňho – `MasonHints`). Vrecúško na chrbte rastie s nákladom (synced `DATA_LOAD`).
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
- **Rosite** (kniha iba naznačuje „something pink“; 12-20 Lonzi: Rosite a ruda UŽ SÚ v creative, za Ancient Flint / Ancient Debris): `rosite_ore` v sculku 2–5 blokov pod povrchom Realmu, nikdy pri vzduchu,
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

## v2.1.2 (2026-12-28) – golem: Brick Chest pred prázdnou truhlicou, rady a stĺpce
- Poradie golema: truhlice s itemom → Brick Chest s miestom → prázdna drevená → späť (podrobne vo v2.1.1 nižšie).
- Ukladanie: neplné stacky → prázdny slot hneď ZA radom (doprava) alebo stĺpcom (dole) aspoň 2 plných stackov (dlhší rad vyhrá,
  diagonálne/vedľa nie; `GolemSorting.afterLine`) → prvý prázdny za posledným stackom → hocijaký voľný slot TEJ truhlice.
  Lonzi 12-28 súhlasil: zablokovaný rad ≠ do Brick Chest, item ostane pri svojom druhu; do Brick Chest až keď je truhlica plná.
- Test `v211` „Copper Golem lines“ (20 2 6). Kniha 37. Klient 2.1.1 so serverom 2.1.2 funguje (žiadne nové bloky/itemy), ale dávať rovnaký jar.

## v2.1.1 (2026-12-28) – Copper Golem triedi, boss po reštarte, server opravy
- **Copper Golem** (vanilla zmena, `golem/GolemSorting.java`, mixiny `CopperGolemMixin` + `TransportItemsMixin` na `TransportItemsBetweenContainers`):
  ukladá najprv na neplné stacky toho itemu, potom do prvého prázdneho slotu ZA posledným stackom (riadok železa ostane riadkom), inak prvý prázdny.
  Vanilla dávala do prvého prázdneho slotu (Lonzi to videl). Keď ho nikde neuloží (vanilla `enterCooldownAfterNoMatchingTargetFound`),
  nesie ho späť do copper chest (posledný prázdny slot od konca) a berie iný item: najmenej-krát držaný (`tries`), nie práve vrátený;
  keď už každý item v truhlici skúsil, 7 s pauza (ako vanilla). Stav iba v pamäti (po reloade začne odznova).
  Fázy `GolemSorting.SORTING → CLUTTER → FRESH → RETURNING`: najprv truhlice (aj Brick Chest), ktoré ten item už majú; potom Brick Chest
  s miestom; potom prázdna drevená truhlica (vanilla pravidlo); až potom späť do copper chest. Lonzi 12-28 vybral „variant 1“:
  vanilla brala prázdnu truhlicu hneď, takže pri Brick Chest v dosahu by sa k nej nič nedostalo. Novú drevenú truhlicu „naučí“ prvý kus vložený rukou.
- **Brick Chest** (12-28 Lonzi, „bordel chestka“): `BrickChestBlock`/`BrickChestBlockEntity` (dedí vanilla ChestBlock – dvojitá, 27/54,
  hoppery, komparátor), recept 8 Brick + Chest (ako copper chest), krompáč. Kreslí ju vanilla `ChestRenderer`, textúru mení klientsky
  `BrickChestRendererMixin` podľa `blockEntityType`. Textúry `textures/entity/chest/brick*.png` z `tools/texgen/gen_brick_chest.py`
  (vanilla truhlica: rám, zámok a vnútro ostanú, dosky = vanilla bricks, rám tmavá malta – Lonzi: „identické prvky zachovaj“).
- **Mason – nápoveda pri pohľade** (`MasonHints`) má vlastný riadok NAD action barom (HUD element, `HINT_Y` 83), už nejde cez action bar
  – Lonzi: správy po kliknutí (kompas, Plán) ju prepisovali a naopak. Zmizne hneď, ako sa pozrieš inam. Testové screenshoty HUD nemajú.
- **Výpravy** o 25 % kratšie (`TRIP_TICKS_PER_DAY` = 3/4 dňa; loot ráta 2–5 dní ako predtým). Zap/vyp iba kompasom.
- **Frozen Cache v rieke**: v2.1.0 filter „ľad zo 4 strán“ zrušil väčšinu miest (Lonzi: „skoro žiadnu neviem nájsť“) – teraz stred rieky
  iba prednosť, inak hocijaký ľad ako predtým. Šanca v placed_feature sa nemenila.
- **Boss**: handlery boja sa registrovali znova pri každom spawne (v `setUpBoss`) – zmazané, ostáva iba `BossFightEvents.register()`.
  Po reštarte servera: `ServerEntityEvents.ENTITY_LOAD` v Sculk Realm → `PocketDimensionBoss.resume` – boj začne odznova (plné HP, 1. fáza).
  Zvyšky fázových blokov z prerušeného boja môžu ostať.
- **Cesta domov z Realmu** (`PortalReturnTracker`): pri hráčovi ako perzistentný attachment `realm_origin` (prežije reštart, aj smrť);
  iné entity iba v pamäti.
- **Warden Bow Sonic Boom** (`WardenBowItem.isSonicTarget`): iba `Enemy`, hráči (PvP/tímy rieši vanilla) a moby, ktoré útočia na strelca.
  Psy, kone, dedinčania, Masoni nie.
- **Nový svet bez starého stavu**: `SERVER_STOPPED` v `WardenHeart` → reset boss, ohňostroje, wisp žiara, shriek lock, náramky, origin ostatných entít.
- Kradnutie Masona (cudzí hráč ho prevezme plánom) Lonzimu nevadí – žiadne kontroly vlastníka (12-28).
- **Modrý ľad** (12-28 Lonzi: „keď kopem okolo blue ice, voda hneď zamrzne“): VANILLA 26.4 – `LiquidBlock.shouldSpreadLiquid`: voda
  vedľa (horizontálne) blue ice sa hneď zmení na `BRITTLE_ICE` (praská pod nohami a topí sa). Overené dočasným testom (4/4 bloky hneď, bez
  blue ice 0). Nie je to bug modu, nič sme nemenili.
- Mason sadenie: zozbierané miesto dostane tú istú plodinu (zasadí z jej úrody), náhodne iba prázdna pôda – Lonzi to tak chcel (12-28).
- Testy: `v211` (pravidlá golema + živý golem + Brick Chest, dvojitá truhlica a hopper, Sonic Boom ciele, origin, boss resume, nápoveda
  Masona), `expedition` (najprv ostane doma, kompas zapne).
- Kniha 36 (aj Brick Chest).

## v2.1.0 (2026-12-27) – Mason prerobený, amber v chrámoch, skrýša pri rieke, viac trail ruins, kniha receptov
- **Jedna práca naraz** = režim Plánu, ktorým klikneš (Lonzi: „práca sa určí tým akým plánom naň kliknem“). Do 3 boxov tej istej práce
  (`MAX_AREAS`, 4. nahradí najstarší), box inej práce zmaže staré boxy a prepne prácu. Plán bez nového boxu (už odovzdaný) a s tou istou truhlicou
  = nič sa nezmení (ochrana pred dvojklikom, Lonzi). Revert netreba. Bez plánu sa iba prechádza okolo truhlice (nerobí všetky práce, nespí).
  Stavba/baňa: boxy po poradí (`areas.getFirst()`, hotový sa odoberie); ohrada/les/pole: náhodný box každé kolo (`workArea`).
- **Ohrada**: 1 zviera na blok (prekrývajúce/dotýkajúce sa boxy = jedna ohrada, blok sa ráta raz), rovnomerný pomer cez `shareOut`
  (12 oviec + 2 kravy pri 16 → 12 + 4, nič sa nezabíja); kŕmi druh najviac pod cieľom, jedlo náhodne z vhodných kôp (`takeAnyFromChest`).
- **Pole**: 12-28 Lonzi: každé miesto dostane NÁHODNÝ druh semien z truhlice (`randomKind`; predtým druh s najmenej rastlinami –
  zamietnuté, „príde mi to proste lepšie“). `seedBag`; nesúvisiace veci v truhlici ignoruje.
- **Plná truhlica**: nič nehádže na zem (Lonzi: „vyhadzuje to pri chestke“) – nechá si to, `fullWait` 10 s a skúsi znova, nápoveda „chest is full“.
- **Spánok**: má prácu, ale nič na robenie (alebo plná truhlica) → náhodné voľné miesto do 3 blokov od truhlice, pod ním nakreslený cushion
  (iba v `TuffMasonRenderer`, žiadna entita – nedá sa rozbiť, prejde sa cez neho), zatvorené oči; `WorkGoal` (priorita 1) hľadá prácu aj počas
  spánku a zobudí ho. Test `masonEndurance`: 5 kôl práca → spánok → zobudenie + stavba v strede (Lonzi: „masonovia po čase len stoja“).
- **Hlad**: 1 Cooked Porkchop každé 1–2 MC dni (náhodne), iba klikom (max 16, bez GUI, nie z truhlice). Bez mäsa stojí, oči zavreté, nad hlavou mäso.
- **Prázdna ruka**: boxy zasvietia (obrys spojených boxov, `showAreaOutline`, iba klikajúcemu, 5 s), nad hlavou ikona práce, správa práca/boxy/mäso.
- **Amber** aj v `chests/jungle_temple` (1–16), `desert_pyramid` (1–5, každá zo 4 truhlíc zvlášť), `pillager_outpost` (1–3), vždy 50 % (`DecraftingLoot`).
- **Frozen Cache pri rieke**: polguľa modrého ľadu visí z ľadu rieky, skrýša 2 pod ľadom (Lonzi obrázok: „nie je spojený s ľadom rieky“) – zhora sa
  kope po suchu. Screenshot `v20_river_cache_dome` (test `v156`, voda a ľad zmazané).
- **Trail ruins**: `data/minecraft/worldgen/structure_set/trail_ruins.json` spacing 34 → 20 (≈ 3× hustejšie), iba nové chunky.
- **`/wardenprobookrecipe`** (iba admin ako `/wardenprobook`): všetky recepty + kapitola „How things work“ (`GuideBook.BRIEFS`, 1–2 riadky na vec,
  Lonziho vzor „Frozen Shard / You can find it in Frozen Cache or from igloos containing ice wisps.“). Kniha `BOOK_VERSION` 35.
- Testy: celá sada prešla (108 OK po `sentinel` + 106 OK zvyšok, 12-28). Jar 2.1.0 v `C:\Users\lonzi\Downloads\christmasMods2\` + zip (NAVOD upravený).
  Test `sentinel`: zombie má fire_resistance (inak horí na slnku podľa času dňa), `digester` sa sám teleportuje.

## v2.0.1 (2026-12-27) – oprava pádu servera pri psoch v tímoch
- Lonzi: na domácom (docker) serveri v tímoch hodil Frozen Echo Shard na vlka a server spadol. Príčina: `ConversionParams.single(wolf, …)`
  berie `wolf.getTeam()` a skrotený vlk vracia tím MAJITEĽA, hoci v ňom sám nie je → vanilla konverzia ho skúša z tímu vyhodiť
  (`IllegalStateException: Player is either on another team or not on any team. Cannot remove from team '…'`). Týka sa Sculk aj Frost Hounda.
- Oprava `SculkHound.convert`: `new ConversionParams(ConversionType.SINGLE, true, false, <tím, v ktorom je vlk sám>)`; hound má tím majiteľa aj tak (getTeam skroteného).
- Test `hound` (posledný krok): hráč v tíme `houndtest`, vlk + Frozen Echo Shard → 1 Frost Hound v tíme, bez pádu. So starým kódom test spadol rovnakou chybou.
- Jar 2.0.1 vymenený v `C:\Users\lonzi\Downloads\christmasMods2\` + zip (balík `build/distributions/WardenHeart-v2.0/` ostal 2.0.0).

## v2.0.0 (2026-12-22) – hlavná verzia, balík `build/distributions/WardenHeart-v2.0/`
- Sculk Tyrant má finálny vzhľad (variant „X“, pozri „Sculk Tyrant – vzhľad v2.0“); skúšobné varianty II–X a ich vajíčka sú zmazané.
- Oprava: Frozen Cache s mapou v loote ostávala prázdna – v 26.4 vráti loot tabuľka mapu bez štruktúry ako prázdny item v zozname
  (predtým vypadla); `FrozenCacheBlockEntity.rollLoot` prázdne preskočí a hádže znova. Našiel to celý beh testov.
- Testy: kontrola „Silk Touch vykope Frozen Cache“ prepísaná na „nerozbitná aj so Silk Touch“ (Lonziho rozhodnutie 12-20).
  Celý beh: Sentinel (`sentinel`) občas zle načasuje 2. zásah pri dlhom behu a `v156` (rieka/zakopaná skrýša) závisí od náhody sveta –
  obe samostatne prešli. Všetky ostatné sekcie + `battleTower` prešli.

## Vetva `26.4` – port na Minecraft 26.4 (pre-2 2026-11-28, finálna 26.4 2026-12-09; vetva sa predtým volala `mc-26.4`)
- `main` ostáva na 26.2 (hrá sa z neho, balík v1.6). Vetva `26.4`: `minecraft_version=26.4` (finálna), Loader 0.20.1, Fabric API 0.169.3+26.4,
  jar `wardenheart_26.4_fabric-<verzia>.jar`, `fabric.mod.json` minecraft `~26.4`.
  Finálna 26.4 potrebuje Loom 1.19.7 a ten Gradle ≥ 9.8 → wrapper iba v tejto vetve na Gradle 9.9.3 (Loom 1.17 padal na `NumberFormatException "3-mojang"`).
  Prechod z pre-2 na finálnu: bez zmeny kódu, celý `runClientGameTest` prešiel (161 kontrol, 2026-12-09).
- Zdrojáky 26.4: `gradlew genSources` (Loom cache `.gradle/caches/fabric-loom/26.4/`).
- **Čo sa v 26.4 zmenilo a ako sme to riešili** (nech sa to nehľadá znova):
  - bloky bez `codec()`; zvuky blokov sú dáta (`BlockSoundSets.X` v `.sound(...)`, `state.getSounds(level).placeSound()`,
    vanilla zvuk podľa mena `ModSounds.vanilla("block.glass.break")`); `PushReaction.BLOCK/DESTROY` → `IMMOVEABLE/POPPED`
  - nástroje sú vlastnosti: `new Item.Properties().axe/hoe/shovel(...)` + `Item::new`; nožnice `delayedComponent(TOOL, ShearsItem::createToolProperties)`; vajce `.spawns(type)`
  - `swing(hand, SwingAnimation.DEFAULT)`, `hurtMarked` → `syncVelocity`, `drop(..)` hádže rukou → `createItemStackToDrop` + `addFreshEntity`,
    `Slot(..., Slot.Section.X)`, `getDrops(state, level, pos, be, breaker, tool)`, `invulnerableTime` → setter, `Mth.clamp` → `Math.clamp`
  - príkazy: `CommandPermissionLevels.LEVEL_*`, `requires` berie iba PermissionProviderCheck (host-only kontrola `/wardenprobook` je v príkaze)
  - brewing = dátové recepty `recipe/brewing/*.json` (`tools/datagen/gen_brewing.py`), nie Fabric builder
  - worldgen: feature = record + kodek v `FEATURE_TYPE`; dáta `configured_feature` → `feature` (bez `config`), bloky `{"id","properties"}`,
    poskytovateľ bloku `{"id": ...}` (holý reťazec = odkaz na pomenovaného poskytovateľa!), `noise_settings` s `material_rule` (súbor),
    density functions `left/right`, `input`, `interpolated` → `upscale` 8×4×8, `y_clamped_gradient` → `gradient`, `end_islands` → `minecraft:end/islands`,
    noise `base_octave`, `random_offset` → `offset`, spawny v bióme = atribút `natural_mob_spawns`; loot `condition`/`modifier`/`type`, `match_block`.
    Prevod: `tools/port/port_data_26_4.py` + `_pass2.py` (raz spustené, ostávajú ako záznam).
  - klient: renderery do `BuiltInClientRegistries.ENTITY_RENDERER/BLOCK_ENTITY_RENDERER/MENU_SCREEN`, `GuiPipeline.TEXTURED`, `poseStack.rotate(q)`,
    `submitModel` bez posledného null, `extractBackground(graphics)` (myš `graphics.mouseX()`), HUD element `graphics -> ...`, klávesy SDL `InputConstants.KEY_G`
  - mixiny: `JukeboxBlockEntity.tickWithRecord`, `AvatarRenderer.submitHand`, creative sloty v `showTab`
  - chýbajúci tag je chyba → `tags/block/incorrect_for_warden_tool.json` (prázdny)
- **Rozdiely v hre**: Colossus ťah `PULL_SPEED` 1.8 → 1.0 (fyzika v 26.4 ťahala 8,9 bloku namiesto 5); zombík v 26.4 nezamrzne (mení sa na Frostbite),
  takže Frost Hound ho iba spomalí. Test hrnca: `sherds` sú pomenované strany.
- Celý beh testov v 26.4 prešiel (po opravách).
- **Verzia vetvy 1.7.0** (26.4). Novinky iba vo vetve (sú iba v 26.4):
  - **Frozen Cache v ľadových jaskyniach** (biome `ice_caves`): druh `ICE_CAVE`, v stene z packed ice s jaskynným vzduchom z jednej strany,
    obalená Deep Ice. Hustota (Lonzi: „ako v ice spikes, o 25 % menej“): ice spikes majú 1/7 + 1/28 = 0,179 pokusu/chunk → tu
    12-21 Lonzi „nespawnujú sa tam vôbec“: náhodná výška (−48..256) + filter biómu v tej výške skoro nikdy netrafili jaskyňu → teraz
    `random_chance` 0,375 (12-21 1,5×) na chunk bez výšky a filtra, `iceCave` prejde celý chunk (y od dna po 160) a vyberie stenu z packed ice s 1 vzduchom,
    bez oblohy, v bióme ice_caves. Test `iceCaveCache` (`IceCaveCacheTest`, normálny svet so seedom): 15 cache v 81 chunkoch.
  - **Frostbite** (nový studený zombík 26.4): 2 % Frozen Echo Shard, iba keď ho zabije hráč (ako vzácna korisť zombíka) –
    `item/FrostbiteLoot` cez Fabric `LootTableEvents.MODIFY` (pridá pool, vanilla korisť ostane). Pro kniha: strana Ice caves / Frostbite (BOOK_VERSION 27).
  - **Shift + ťahanie myšou** (Lonzi, platí aj pre main): Shift + ľavé tlačidlo a prejsť myšou po veciach = každá sa presunie ako pri Shift+kliku
    (`client/mixin/ShiftDragMixin`, iba keď hráč nič nedrží; prvý slot presunie už vanilla klik).
  - Test `v264`: Frostbite 1000 zabití hráčom ≈ 21 shardov, 0 bez hráča; `/place feature` do steny z packed ice; Shift-ťahanie cez 3 sloty.
    Pozor: testovacie rozhranie v 26.4 neprenáša Shift do kliknutí a ľavé tlačidlo je 1 (SDL) – udalosti sa posielajú priamo obrazovke.

## v1.6.5 (2026-11-28) – Echo Sentinel ako echo golem, balík nerobený
- Lonzi poslal obrázok echo golema (z Minecraft románov): kamenné tyrkysovo-sivé telo so špirálami, nohy, ruky, hranatá hlava s tvárou
  (oči, bledý nos), okraj na temene a navrchu svietiaca „soul“ kocka. Model `EchoSentinelModel` (64×64): hlava + okraj + kocka + nos sa
  otáčajú spolu za cieľom, telo nie; pri útoku ruky -0,5 rad. Hitbox a správanie nezmenené.
- Textúry generuje `python3 tools/texgen/gen_echo_golem.py` (UV musia sedieť s modelom). Stavy cez GlowLayer ako predtým:
  spí = zatvorené oči, sleduje = svietiace otvorené oči, útočí = oči + rozžiarená kocka; „tired“ verzie na 45 %.
  `gen_v12_art.py` Sentinela už nepíše (prepísal by nový vzhľad).
- Test `sentinel`: screenshoty v165_golem_asleep / watching / striking (striking čaká, kým stav uvidí aj klient).

## Kompatibilita s inými módmi (2026-11-27)
- **26.4.1 (2026-12-22, v2.0)**: hráčsky balík `C:\Users\lonzi\Downloads\christmasMods2\` (+ `christmasMods2.zip`, NAVOD.txt):
  wardenheart 2.0.0, fabric-api 0.170.0+26.4.1, JEI 32.5.0.18 (beta) + **MezzConfig 0.7.6** (nová povinná knižnica JEI, beta), Sodium 0.9.4+mc26.4,
  Lithium 0.27.1+mc26.4, Mod Menu 22.0.0-rc.3 (Text Placeholder API má v sebe), Waystones 26.4.0.1 + Balm 26.4.0.3 (povinná knižnica). SHA-512 overené z Modrinth, test v159+lanternCharm+v151+bookPages
  s `-PextraMods` = 31 OK. **e4mc 6.2.3-modern na 26.4 padá** (`Mixin transformation of net.minecraft.network.Connection failed`,
  `killDoubleEncryption`), novšia verzia pre 26.4 nie je (ani World Host) → v balíku nie je; hranie cez LAN alebo VPN (napr. Tailscale/ZeroTier).
  Varovanie `AmecsKeyModifiersEarlyInit ClassNotFound` od Mod Menu je neškodné.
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
  Colossus vajce abecedne za lososom. Tajné (Double Claw, rosite náramok) a Lantern Gem v creative nie sú; Rosite a ruda áno (12-20).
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
  Dosahy od chestky (Lonziho obava „aby nevybehol na lúku“): plodiny a zvieratá 16, stromy iba v zóne z plánu, nečinný sa túla max 10 (`setHomeTo`). 50 sme zamietli: väčšinu práce má pri dome.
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
- **Warden Pickaxe 3x3 – kláves R** (12-21 Lonzi): v režime 3x3 R prepne stojaté (stena naprieč smerom, kam hráč stojí – aj keď sa pozerá
  dole) ↔ ležaté (vrstva podlahy/stropu). Uložené na nástroji `ModDataComponents.TOOL_PLANE` (0/1), `ToggleToolPlanePayload`,
  `ToolModes.flipPlane`; v inom režime alebo s iným nástrojom R nerobí nič. Predtým sa rovina hádala podľa smeru pohľadu. Test `pickaxePlane`.
- **Sculk Tyrant – vzhľad v2.0** (12-22 Lonzi skúšal 10 variantov zo spawn vajíčok a vybral „X“; ostatné sú zmazané, je iba jeden Tyrant):
  päste visia z ramien na sculk predlaktí (5×10,5×5, UV stĺpa) a stoja na zemi na pazúroch (predtým sa vznášali; dýchanie ich už nedvíha),
  nepárne šírky, aby stredné oko (3 px) malo stredný pixel: trup 27, hruď a pás 15, hlava 13 (UV 110,64), sánka 11 (UV 160,64).
  Tvár: bočné oči o 1 px bližšie k stredu, stredné oko o 2 px a bočné o 1 px nižšie, ústa 1 px pás – stred (5) o riadok vyššie v hlave,
  boky v hornom riadku sánky. Konštanty v `SculkTyrantModel` (BODY_HALF…, FIST_X 17, FIST_Y = FIST_FLOOR).
  **Textúra**: `gen_tyrant.py` nakreslí hlavu 15 a sánku 13 a `narrow_copy` z nich vystrihne 2. stĺpec od každého okraja (13 / 11) – tak ju
  Lonzi videl a schválil („zachovaj jej farby aj otvor“); nakresliť rovno 13 by hodilo iné náhodné pixely. Rovnako pri ďalších úpravách
  tvaru: meniť hotové pixely, nie prekresľovať. `gen_tyrant.py` zapíše aj `grafika/entity/tyrant/` (skin, glow, mapa častí, `casti.txt`).
