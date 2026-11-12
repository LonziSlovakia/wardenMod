# Kontrolný zoznam – ručný test v hre (v1.3 2. dávka, v1.4, v1.5)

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
