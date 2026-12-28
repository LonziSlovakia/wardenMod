# Kontrolný zoznam – ručný test v hre (v1.3 2. dávka, v1.4, v1.5, v1.5.1)

Automatické testy všetko nižšie prešli, ale v hre to nikto neskúšal. Zaškrtni `[x]`, čo funguje, a čo nie, napíš.
Vlastný svet, cheaty zapnuté. Kniha: `/wardenbook`, tajná kniha: `/wardenprobook`.

## Colossus
`/give @s wardenheart:sculk_colossus_spawn_egg`, potom `/gamemode survival`
- [ ] Ide **rovno** za tebou, netočí sa na mieste.
- [ ] Hlava sa otočí prvá, telo ju pomaly dobieha.
- [ ] **Úder rukami** ťa trafí aj na ~9 blokov a je rýchly (ruky hore a hneď o zem).
- [ ] Keď stojíš pri ňom, udrie skoro, ale nie stále dokola: medzi tým aj zareve, strieľa lúč, priťahuje.
- [ ] Pri napriahnutí lúča sa za tebou neotáča, dá sa uskočiť.
- [ ] **Charge** (zriedka, keď si 9–30 blokov ďaleko): otvorí ústa, beží na miesto, kde si stál, potom je chvíľu omráčený.
- [ ] Pri charge v Realme zanecháva **brázdu** (sculk → cobbled deepslate), ale portál a bloky výziev ostanú celé.

## Echo Sentinel
Sculk Sensor polož na Sculk Catalyst.
- [ ] Oči otvorí a zavrie so zvukom brúsneho kameňa, útok má hlboký hum.
- [ ] Na tvári má pár jemných sculk bodiek.
- [ ] Monštrum zbadá do **25** blokov.
- [ ] Viac Sentinelov pri sebe: tlmenejšie oči, útočia zriedkavejšie a slabšie.

## Wisp
- [ ] Amethyst Shard na wispa: zmení sa na ametystového, **prvá ruda svieti fialovo**.
- [ ] Vlna ide po žile pomalšie, každá ruda cinkne raz a celé to trvá najviac ~5 s.
- [ ] Druhý ametyst už nezoberie.
- [ ] Pri **rosite** (v Realme `/locate structure wardenheart:rosite_vein`) zaznie zvláštny zvuk.

## Mason
- [ ] Nad hlavou má ikonku podľa práce. Keď mu niečo chýba, ukáže bariéru.
- [ ] Ako drevorubač zreže aj bambus a trstinu a zasadí ich späť.

## Jedlo a nápoje
- [ ] **Spore Honey** (honey bottle + spore blossom) sa dá vypiť: 3 s nevoľnosť, +1 stehienko, +2 srdcia, fľaša ostane.
- [ ] **Potion of Satiation** (Thick Potion + Spore Honey v brewing stande): naplní hunger bar, ten neklesá a stehienka majú zlatý obrys.

## Echo Pearl
- [ ] Ender pearl + echo shard. V Realme ťa hodí do Overworldu ďaleko od vstupu, mimo Realmu nerobí nič.

## Siphoning Table
- [ ] Má vlastný zvuk pri siphonovaní.

## Ice Wisp, Cloud Boots, Frost Hound
`/locate structure minecraft:igloo`
- [ ] **Ice Wisp** je v **pivnici** igloo (asi každé 5. igloo), nie hore.
- [ ] 3 horiace campfiry do 4 blokov ho roztopia a nechá Frozen Echo Shard.
- [ ] **Cloud Boots** (Frozen Echo Shard + gold ingot + feather + leather boots): druhý skok ~6 blokov vysoko a dopad nebolí.
- [ ] Piglini berú Cloud Boots ako zlato.
- [ ] **Frost Hound**: krotenému vlkovi polož k nohám Frozen Echo Shard. Zmení sa, uhryznutie spomalí a obeť je zamrznutá, snehová guľa ho lieči.

## Lastúra, perla, prsteň a sloty
`/locate biome minecraft:deep_ocean`, vo vode sa pozeraj po svetlých bodoch na dne.
- [ ] **Pearl Clam** na dne svieti a je pootvorená.
- [ ] Pri pohľade na ňu sa pod zameriavačom ukáže nápoveda.
- [ ] Pravý klik ti dá perlu a lastúra zhasne.
- [ ] Rukou sa nedá rozbiť.
- [ ] **Kovadlina**: Dried Kelp Block vľavo + Pearl vpravo = Tide Ring. Zo stohu kelp blokov zoberie iba 1.
- [ ] **Šperk**: ring + string + copper/iron/gold nugget alebo diamond. Šperk je vidieť na ikone aj v tooltipe.
- [ ] V inventári sú **2 nové sloty** nad off-handom (totem, prsteň), s rámčekom a sivou ikonkou.
- [ ] Shift-klik presunie totem alebo prsteň do slotu.
- [ ] **Totem** v slote ťa zachráni pred smrťou.
- [ ] **Prsteň** v slote:
  - šprint je viditeľne rýchlejší, chôdza nie,
  - plávanie je rýchlejšie,
  - vzduch pod vodou vydrží dlhšie.
- [ ] Šperk funguje: diamant +2 srdcia, železo +2 brnenie, zlato = piglini ťa nechajú, meď = rýchlejšie kopanie.
- [ ] Po smrti sloty vypadnú, s keepInventory ostanú. Po odhlásení a prihlásení tam veci ostanú.
- [ ] V creative inventári sloty nie sú vidieť a nič sa nepokazí.

## Frozen Cache (ľadovce)
`/locate biome minecraft:frozen_ocean`, prípadne `ice_spikes` alebo `frozen_peaks`.
- [ ] Na niektorých ľadovcoch je **tmavšia škvrna** ľadu, žila vedie dovnútra a vyzerá prirodzene (nie guľa, nie priveľa).
- [ ] Krompáčom bez silk touch skrýšu nevykopeš. **So silk touch** ide aj s itemom a tooltip ukáže, čo je vnútri.
- [ ] Fakľa alebo ohnisko do 3 blokov, prípadne fakľa v ruke, ju topí: pribúdajú **praskliny** a item vychádza zo strany.
- [ ] Na konci item vypadne a blok zmizne.
- [ ] Na slnku sa topí sama, ale veľmi pomaly.
- [ ] Mapa z nej ukazuje na vrak lode.
- [ ] Creative: pravý klik itemom na skrýšu vloží ten item dovnútra.

## Kniha
- [ ] `/wardenbook`: nové strany, nadpisy pri Leggings, Boots a nástrojoch, recepty Echo Pearl, Spore Honey a Cloud Boots, nič nepretečie.
- [ ] `/wardenprobook`: Frozen Cache loot, vzorec Sentinelov, Cloud Boots.

## v1.5.1 (nové po tvojom teste)
- [ ] Lastúra je osemhranná, po vzatí perly sa pomaly zaklapne a pustí pár bubliniek.
- [ ] Lastúry sú iba hlboko (20+ blokov vody) a vzácne.
- [ ] Nápoveda pri lastúre je nad hotbarom (ako pri koni).
- [ ] Tooltipy s popismi zmizli.
- [ ] Lesk na Pearl, Echo Pearl, Frozen Echo Shard a Resonant Igniter.
- [ ] Kovadlina funguje aj s perlou vľavo.
- [ ] **Tide Bracelet**: perleťová obruč, kamienok má farbu podľa šperku.
- [ ] Náramok je vidieť na zápästí z 3. osoby (F5) aj na vlastnej ruke z 1. osoby.
- [ ] Na LAN náramok vidí aj kamarát.
- [ ] Sloty totem a náramok sú aj v creative inventári.
- [ ] Deep Ice je iba jemne tmavší než Packed Ice.
- [ ] Frozen Cache je priehľadná a vo vnútri sa točí item.
- [ ] Sentinel pri útoku nebzučí.
- [ ] Colossus:
  - rev dáva Darkness,
  - úder o zem dáva hlad a nevoľnosť,
  - zásah behom spomalí,
  - za behom ostane jama a kôpky po bokoch, portál a výzvy ostanú celé.
- [ ] Colossus pod 40 % HP: hlava a ruky hore, sonic boom nahor, hláška v chate, luk nejde. Po jeho smrti hláška a luk ide znova.
- [ ] Každých 90 s prídu moby a po smrti Colossa zomrú (wispy a psy ostanú).
- [ ] Žiariace body na Colossovi blikajú (niektoré stále, niektoré rýchlo, niektoré pomaly).
- [ ] **Colossus Remains**: v Realme `/locate structure wardenheart:colossus_remains`, kostra s truhlicou v lebke.

## v1.5.3
- [ ] Náramok: nasadenie a zloženie (aj v creative) sa hneď prejaví na ruke.
- [ ] Na ruke je tenká obruč a kamienok s tvarom podľa šperku. Ikona je natočená, v strede slotu a dobre viditeľná.
- [ ] Nabitý náramok má fialové meno.
- [ ] Shift-klik na kovadline vyrobí viac náramkov naraz.
- [ ] Cloud Boots chodia po prašnom snehu.
- [ ] Warden Heart sa nestackuje. Pearl a Frozen Echo Shard sa stackujú po 16.
- [ ] Colossus: rev raz dá nevoľnosť a hlad, druhýkrát tmu na 10 s. Charge spomalí na 6 s. Úder rukami dá iba damage.
- [ ] Shriek: hlasný a strašidelný rev, sonic boom nad ním drží 5 s.
- [ ] Bodky na Colossovi menia farbu pomaly a každá inak, oči a srdce svietia stále.
- [ ] Pri charge sa už nezasekáva a beží nad jamou.
- [ ] Warden Skull má farby ako Warden brnenie.
- [ ] Remains: parohy ako Colossus, truhlica iba niekedy.

## v1.5.4
- [ ] Nabité náramky majú na ikone nuget, diamant alebo scrap.
- [ ] Na ruke je malý 3D item šperku a obruč je na predlaktí, nie pri dlani.
- [ ] Netherite Scrap + string + náramok = +2 damage.

## v1.5.5
- [ ] Vanilla Warden má 400 HP a slabší sonic boom. Colossus má zase 1250 HP.
- [ ] Z Colossa padá 3× viac XP a bodky na ňom menia farbu rýchlejšie.
- [ ] Shriek pri 40 % HP vyskúšaj v survivale (v creative ťa Colossus nevidí ako cieľ).
- [ ] Frozen Cache po roztopení dá trochu XP. Deep Ice je o kúsok modrejší.
- [ ] Kniha: kapitola 3 iba nápovedy, kapitola 5 začína stranou SPOILERS.

## v1.5.6
- [ ] Frozen Cache pod zamrznutou riekou (Deep Ice v ľade rieky), zahrabaná v zemi a v stene jaskyne v studených biómoch.
- [ ] Na ľadovcoch je skrýš menej.
- [ ] Deep Ice má odtieň medzi poslednými dvoma verziami.
- [ ] Colossus zareve (shriek) pri 90 % aj pri 40 % HP, aj keď si v creative.
- [ ] Vo vežiach občas padne enchanted golden apple. Recept: zlaté bloky okolo jablka, glow berries hore v strede.
- [ ] Smaragdový náramok pridá slot na Claw a Claw v ňom dá dosah. Po zložení náramku Claw vypadne.
- [ ] Rosite náramok: päsť dá +10, so zbraňou nič navyše.

## v1.5.7
- [ ] Enchanted golden apple: zlaté bloky v rohoch, glow berries na hranách, golden apple v strede.
- [ ] Colossus nemá meno nad hlavou, iba boss bar.
- [ ] Shriek je iba pri 40 %.
- [ ] V rieke je skrýša zriedka (1–2 na rieku) a je obalená v kupole z Deep Ice, ktorá visí z ľadu.

## v1.5.8 (finálna 1.5)
- [ ] Skrýša v rieke je v guli Deep Ice 3–4 bloky pod ľadom.
- [ ] Deep Ice sa na okrajoch rozpadá do stratena.
- [ ] Skrýša je aj v bočnej stene ľadovca alebo ľadovej hory (tmavá škvrna na stene).

## v1.5.9
- [ ] Kniha strana 3 = obsah: klik na kapitolu otvorí jej titulnú stranu, „Last page“ poslednú stranu.
- [ ] Mason: daj mu plán na stavbu, dostavia a potom stojí (nekŕmi, nežne, nerúbe), kým nedostane nový plán.
- [ ] Mason: nový plán nahradí starý (napr. kopal a dostal plán na stromy → už iba stromy v boxe).
- [ ] Mason: plán iba s chestkou (bez boxu) → znova robí všetko okolo chestky.
- [ ] Mason s plánom „farm“ zasieva semienka z chestky na prázdnu farmland v boxe.
- [ ] Mason pri stavaní neberie semienka ani sadenice z chestky, iba bloky.
- [ ] Ofarbi Masona inou farbou a otvor chestku: v titulku je nová farba.

## v1.5.10
- [ ] Cloud Boots: vo vzduchu je nad hotbarom svetlomodrý bar, po druhom skoku tmavý, po dopade znova XP bar.
- [ ] Kniha, kapitola 4: obrázky receptu náramku (kovadlina), Potion of Satiation (brewing) a Echo Shard (pec).
- [ ] Pravý klik s náramkom ho nasadí; s iným náramkom v ruke sa vymenia.

## v1.5.11
- [ ] Kniha, kapitola 4: dve strany Ring charms s obrázkami; plusy pri brewing a kovadline sú súmerné.
- [ ] Cloud Boots: pri behaní a skoku o blok sa bar neukáže; ukáže sa až po chvíli vo vzduchu alebo hneď po druhom skoku.
- [ ] Cloud Boots v survivale: skok zo zeme + druhý skok vo vzduchu (v creative dvojité stlačenie zapne lietanie).

## v1.5.12
- [ ] Bar Cloud Boots vyzerá ako konský jump bar: svetlomodrý pripravený, tmavý použitý.
- [ ] Creative: skok zo zeme + druhý skok vo vzduchu = vysoký skok, nie lietanie. Tri rýchle stlačenia stále zapnú lietanie.

## v1.5.14
- [ ] Cloud Boots: po skoku zo zeme hneď svetlomodrý bar, po druhom skoku tmavý; pri zídení z bloku sa nič neukáže.
- [ ] Po cloud skoku z výšky dopad nezraní (v survivale).

## v1.5.15
- [ ] Cloud Boots: skok zo zeme ~3 bloky, vzdušný ~8 blokov navyše; obyčajný skok ani dopad nezraní.

## v1.6.0
- [ ] Cloud Boots: žiadne zranenie z pádu z akejkoľvek výšky.
- [ ] Bar Cloud Boots sa ukáže asi 0,3 s po odlepení zo zeme.
- [ ] Balík `WardenHeart-v1.6` u kamaráta: jar + fabric-api do mods, hra naštartuje.

## v1.6.1
- [ ] Lantern charm: vyrob ho (náramok v strede, string do kríža, v rohoch 3 lampáše + drevené uhlie) – výsledok má žltý kamienok.
- [ ] S náramkom v slote svieti okolo teba ako fakľa aj pri chôdzi; po zložení svetlo zmizne.
- [ ] S Claw v ruke alebo off-hande sa rozsvieti miesto, kam sa pozeráš.
- [ ] Kniha: obrázok receptu Lantern charm v kapitole 4 a strana v kapitole 5.
- [ ] Frozen Cache: horiaci hráč (survival) vedľa neho ho roztápa; oheň vedľa roztápa, kým horí.

## v1.6.3
- [ ] Lantern charm: po nasadení sa svetlo rozžiari plynulo, po zložení plynulo zhasne.
- [ ] Pri behu za tebou ostáva slabnúca stopa svetla, nebliká to.

## v1.6.4
- [ ] Creative, záložka Combat: za Totem of Undying je 8 náramkov (bez šperku + 7 so šperkom).
- [ ] Itemy módu sú pri príbuzných vanilla itemoch (napr. Echo Shears za nožnicami, Deep Ice za modrým ľadom, Spore Honey za medom).
- [ ] Lantern charm svieti o kúsok silnejšie (15).

## v1.6.5
- [ ] Echo Sentinel vyzerá ako echo golem; keď príde monštrum, otvorí oči; pri útoku sa kocka na hlave rozžiari.

## mc-26.4 (1.7.0)
- [ ] Hra 26.4-pre-2 s módom naštartuje, svet sa vytvorí, Sculk Realm vyzerá ako predtým.
- [ ] V ľadových jaskyniach sú občas Frozen Caches v stenách z packed ice.
- [ ] Frostbite občas hodí Frozen Echo Shard.
- [ ] Shift + ľavé tlačidlo a ťahanie po veciach v truhlici/inventári ich presúva.

## v2.0.0
- [ ] Sculk Tyrant v Battle Tower má nový vzhľad: päste visia z ramien na predlaktiach a stoja na zemi; bojuje ako predtým.
- [ ] V creative je iba jedno vajíčko Sculk Tyranta (žiadne II–X).
- [ ] Frozen Cache v ľadovej jaskyni / pri rieke nikdy nie je prázdna (aj keď by mala mať mapu a štruktúra nie je blízko).

## v2.0.1
- [ ] Na serveri s tímami: Echo Shard / Frozen Echo Shard hodený ku skrotenému vlkovi ho premení na Hounda a server nespadne.

## v2.1.1
- [ ] Copper Golem: truhlica so železom v slote 6 a prázdnym slotom 1 – golem doloží železo do slotu 6, nie do 1.
- [ ] Copper Golem (v2.1.2): 2 plné stacky železa pod sebou (stĺpec) – ďalšie železo dá do slotu pod ne; 2 vedľa seba – za ne doprava.
- [ ] Copper Golem: item, ktorý žiadna truhlica nemá, dá do Brick Chest v dosahu, aj keď je pri nej prázdna drevená truhlica; bez Brick Chest do prázdnej drevenej; bez nich ho vráti do copper chest (posledný slot) a vezme iný.
- [ ] Brick Chest: recept 8 Brick + Chest, dvojitá truhlica, hopper; golem do nej rovno nesie item, ktorý už v nej je.
- [ ] Mason: nápoveda pri pohľade (No job…, Mark its chest…) je riadok nad správou po kliknutí, neprepisujú sa.
- [ ] Mason výprava trvá cca 1,5–3,75 dňa.
- [ ] Nový svet: Frozen Cache vo frozen river zase častejšie.
- [ ] Mason: prvý kompas ho naučí, ale neodíde; ďalší klik kompasom = výpravy zap (odíde) / vyp, kompas ostane hráčovi.
- [ ] Mason seje náhodne rôzne semená z truhlice.
- [ ] Server: reštart počas boja s Colossom – po návrate má Colossus znova boss bar a fázy.
- [ ] Server: reštart, keď je hráč v Sculk Realm – portál ho vráti do jeho Ancient City, nie na spawn.
- [ ] Warden Bow R: Sonic Boom nezraní vlastného psa ani dedinčana, zombie áno.

## v2.1.0
- [ ] Mason: plán s boxom = jeho jediná práca; 2. a 3. box tej istej práce pribudne, 4. nahradí najstarší; dvojklik tým istým plánom nič nezmaže.
- [ ] Mason bez práce na robenie si ľahne na cushion pri truhlici a spí; keď je práca (dozreté obilie, strom), vstane.
- [ ] Plná truhlica: Mason nič nehádže na zem, píše „Its chest is full“.
- [ ] Cooked Porkchop klikom (max 16); bez mäsa stojí so zavretými očami a mäsom nad hlavou.
- [ ] Prázdna ruka na Masona: boxy zasvietia, nad hlavou ikona práce.
- [ ] Ohrada: zvierat najviac toľko, koľko má ohrada blokov, druhy vyrovnané.
- [ ] Amber v truhliciach jungle temple, pyramídy a outpostu (nové truhlice).
- [ ] Frozen Cache pri zamrznutej rieke: zhora cez ľad sa k nej dá prekopať po suchu.
- [ ] Trail ruins sú častejšie (v nových chunkoch).
- [ ] `/wardenprobookrecipe` dá knihu receptov s krátkymi poznámkami.
