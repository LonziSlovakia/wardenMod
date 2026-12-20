# Nápady na pokračovanie módu (NEROBENÉ – ešte rozoberáme, Lonzi rozhodne)

Zapísané 2026-12-12, upratané 12-15. Hotové veci sa odtiaľto mažú (popis je v CLAUDE.md). Nič nerob bez Lonziho „sprav“.

## Problém: koniec hry po warden sete
- Plný warden set (hlavne nástroje) = hráč už nemusí ťažiť, takže chýba cieľ. Lonzi to zistil pri hraní so sestrou.
- Smer (Claude): warden set nemá byť koniec, ale vstupenka do ďalšej časti. Drahšie veci iba vtedy, keď dajú novú schopnosť, nie len väčšie čísla.
- Aether / Twilight Forest: Lonzi váhal („načo“). Claude: warden set by ich prevalcoval a pre 26.x možno neexistujú (neoverené).

## Esencie – veľké zbierky, ktoré sa dajú zohnať iba efektívnym ťažením (Lonzi)
- Essence of Mining: po stacku uhlia, železných ingotov, zlata, emeraldov, diamantov, lapisu, redstonu + 1 netherite ingot + 64 netherite scrapu.
- Essence of Wood: stack z každého druhu dreva.
- Ďalšie esencie podobne. Všetky spolu → Essence of Minecraft: „ohník“ (Lonziho skica: plameň s kvapkou v strede a iskrami hore),
  možno trošku creeper tvár, alebo vizuál nether reactor core. Alebo sa z esencie vyrobí reactor core (bez slova nether), „aby to bolo OG“.
- Až položený reactor core pustí hráča do warden dimenzie (Sculk Realm, Colossus). Tým má warden set cieľ: nazbierať esencie.
- Pomoc v netheri: warden lopata by v netheri kopala ako krompáč plochu 7×7 pred sebou (ako režim „solid blocks“) → ľahšie hľadanie netheritu.

## Sculk Realm
- Obrnení mobi, ktorí sa spawnujú až ďalej než ~300 blokov od miesta, kde sa spawnol warden.
- Niečo špeciálne, iný rozmer bossa: obrovský obor, ktorý pomaly vyjde spoza horizontu a pozerá sa okom na hráča (Lonziho strach, ako v Minecraft Story Mode).
- Podzemný labyrint (Lonzi 12-15, spojenie „Reliquary“ a „malého dungeonu“): klasické spawnery obrnených mobov (svetlo ich nezastaví),
  obtiažnosť rastie od vchodu: bez brnenia → meď → chainmail → diamant → netherit. Poschovávané truhlice, niektoré pasce. Jednorazové (nie trial chambers).
  Odmena: niečo špeciálne (hotové elytry, nether star, hlava kostlivca…) a Amber / Cloning Gem. Pasce v truhliciach: Lonzi súhlasí
  (výbuch, alebo vylezú silverfish / sculk mobi).
- Amber / Cloning Gem (Lonzi 12-15, rozhodnuté): oranžový jantárový drahokam, funguje IBA na netherite scrap: gem + scrap → 2 scrap.
  V labyrinte 2–16 kusov rozhádzaných po truhliciach.

## Ďalšie (Lonzi 12-15)
- Domčeky v Realme (Lonzi 12-20, neskôr): s 5 % šancou ešte jedno podlažie nižšie – trezor: sudy, ender truhlice, poty, truhlice a vaulty.
- Sculk Tyrant (Lonzi 12-20): vzhľad hotový, správanie a mechaniky boja preberieme potom.
- Battle Tower loot po poschodiach (12-20): môj návrh je v hre, Lonzi povie, čo zmeniť (hlavne 7. a 8. poschodie – „mega itemy“).
- Decrafting table (Lonzi 12-15, rozhodnuté): zakopaný v trail ruins (v 1 z 5 ruín), aby sa oplatilo ich hľadať. Vráti toľko percent surovín,
  koľko percent životnosti vec má, zaokrúhlene (čižmy 4 ingoty na 50 % → 2; nohavice 7 ingotov na 30 % → 2,1 → 2; nová vec → všetko).
  Autodecrafter = recept vanilla craftera, len s decrafting table namiesto crafting table.
- Rosite Mason (Lonzi 12-15): moje návrhy (architekt, terraformer, žilový baník) sa mu nepáčili. Jeho nápad: mason enchantuje vec dookola
  (začaruje, ak to nie je chcený enchant, dá ju do grindstonu – vráti XP, cooldown, skúsi znova); keď trafí chcený enchant, dá ho do knihy.
  XP a lapis z truhlice. Ešte domyslieť, odkiaľ berie XP.
  Navyše: keď dlho nemá robotu, ide si sadnúť na sedák (26.4) a zavrie oči, akoby driemal.
- Sculk trim (Lonzi 12-15, 12-18): svietiaci/pulzujúci trim, poschovávaný v Realme ako odmena. Z 5 návrhov (`grafika/trim/sculk_trim_navrhy.gif`)
  sa mu páčili b, c, d (a a e nie). Ďalšie kolo: matica 3x3 vzor × animácia, `grafika/trim/sculk_trim_matica_<iron|diamond|netherite>.gif`
  z `tools/texgen/gen_sculk_trim_matrix.py`. Vzory: spojité čiary (cik-cak slučky okolo trupu, špirály okolo rúk a nôh, čelenka, pásy na
  čižmách), bodky, srdce a žilky (aj dozadu, chrbtica). Animácie: vlna (od čižiem hore, točí sa okolo tela), náhodne blikanie, zo srdca (ako d).
  Jeho požiadavky: všetky kusy brnenia, iba na brnení (nie na koži), všetky 4 strany, hustota stredná (trochu viac ako v 1. kole),
  zložitejšie než prvé kolo. V pokoji tmavé sculk čiary (inak sa stratia na diamante). ČAKÁ na výber, potom vlastná render vrstva.
- Mapa k ancient city (vanilla ju nemá): u kartografa a ako drop z vaultov trial chambers.
- Ľadové jaskyne (iba 26.4).
- Verzie: udržiavať 26.2 aj 26.4. Čo sa dá, dať do oboch; iba veci s 26.4 blokmi ostávajú v 26.4.

## Zamietnuté (nerob)
- Glacier Heart, Mason sklenár, Echo Pearl ako kompas, sculk tábory (to sú domčeky), zvyšok nápadov z 26.3/26.4 okrem ľadových jaskýň (Lonzi 12-15).
- Potion of Silence (nahradil Potion of Satiation), zamrznutý Warden v igloo (nahradil Ice Wisp), Dripstone („necháme tak“).

## Herobrine → Notch (finálny boss, Lonzi)
- Fáza 1: Herobrine bojuje ako hráč (PvP).
- Po zabití sa zmení na Notcha, fáza 2: ružové (rositové) enchantované brnenie, štít, správa sa ako hráč.
  - Ametystové jablko: vylieči sa a teleportuje za hráča.
  - Modré enchantované jablko: teleport ďalej od hráča a na chvíľu obrovská rýchlosť, rozbehne sa na hráča z diaľky.
  - Zelené jablko: privolá všetky druhy zombíkov na pomoc.
- Pred bojom krátka scéna s rozhovorom.
- Koniec ako po drakovi: titulky „Vďaka, že ste došli až sem. S láskou Lonzi a Claude“, biela obrazovka, teleport na spawn sveta, voľné hranie.
  Každý hráč dostane do inventára hlavu Herobrina aj Notcha.

## Chiseled soulshale (vanilla blok 26.4; nedá sa vyrobiť, je iba v truhliciach ancient city, zhruba v každej štvrtej)
- Lonzi chce s ním niečo tajné (ako Claw: nie v knihe ani v tooltipe).
- Návrhy (Claude): 4 kusy do rohov nášho portálu → portál vedie do skrytej krypty s „prebudeným“ Colossom;
  alebo klik echo shardom na blok položený v Realme ukáže smer k skrytej miestnosti.

