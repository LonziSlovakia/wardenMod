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
- Trezor v domčekoch (12-20 druhé kolo): základ je v hre (obraz → rebrík → miestnosť pod izbou). Ďalšie nápady (Claude, neodsúhlasené):
  zámok z pák (správna kombinácia otvorí železné dvere), nastražená truhlica s TNT pod podlahou, sculk senzor pri vchode, ktorý zavolá
  shrieker, ender truhlica s pár vecami, decorated poty so šardmi.
- Mason výpravy (Lonzi 12-20, brainstorming): poslať Masona po item / zviera / piesok. Návrh Claude: výprava sa simuluje mimo sveta –
  Mason odíde (zmizne v portáli/za horizontom), časovač podľa vzdialenosti a ťažkosti, vráti sa s lootom podľa biómov okolo
  (bez držania chunkov). Riziko: môže sa vrátiť zranený alebo s prázdnymi rukami. Ešte nerozhodnuté.
- Decrafting table (Lonzi 12-15, rozhodnuté): zakopaný v trail ruins (v 1 z 5 ruín), aby sa oplatilo ich hľadať. Vráti toľko percent surovín,
  koľko percent životnosti vec má, zaokrúhlene (čižmy 4 ingoty na 50 % → 2; nohavice 7 ingotov na 30 % → 2,1 → 2; nová vec → všetko).
  Autodecrafter = recept vanilla craftera, len s decrafting table namiesto crafting table.
- Mason: keď dlho nemá robotu, ide si sadnúť na cushion (26.4) a zavrie oči, akoby driemal (Lonzi 12-15; bojovník už na cushion sedí na rozkaz).
- Mapa k ancient city (vanilla ju nemá): u kartografa a ako drop z vaultov trial chambers.
- Ľadové jaskyne (iba 26.4).
- Verzie (Lonzi 12-20): ostávame iba na 26.4 (vetva `26.4`), `main` (26.2) sa už neudržiava.

## Zamietnuté (nerob)
- Glacier Heart, Mason sklenár, Echo Pearl ako kompas, sculk tábory (to sú domčeky), zvyšok nápadov z 26.3/26.4 okrem ľadových jaskýň (Lonzi 12-15).
- Mason, ktorý enchantuje (Lonzi 12-20: „na enchanting masona zabudni“) – rosite level je namiesto toho bojovník.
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

