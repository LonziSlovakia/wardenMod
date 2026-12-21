# Battle Tower in the Sculk Realm (12-15, Lonzi: "začni stavať vežu a bossa"): a square deepslate tower, a trial spawner on each
# floor, stairs along the walls - every floor has to be crossed to reach the next stairs. On top an overhanging arena with the
# Sculk Tyrant (boss, asleep until a survival player comes close), soul campfires in the corners.
# 12-20 Lonzi: 6, 7 or 8 floors (70 / 25 / 5 %, one template each), harder going up - floors 5-8 armored mobs, better armor each
# floor; each floor's chest better than the one below (7 = great, 8 = mega); on the roof 4 vaults (trial keys from the floors) and
# 1 ominous vault (its key drops from the Tyrant). The plain Sculk Towers' rich loot (max-level books...) moved up here.
# 12-20 second round (Lonzi): the roof arena 1 block bigger each side (17x17), under it a corbelled gallery like a castle tower
# (brackets stepping out with gaps between), holes in the floors from floor 4 up (more each floor), the last 0, 1 or 2 floors
# (at random) with 3x3 windows (2x1 by the stairs), armor 5-6 chainmail/iron, 7 diamond, 8 netherite with random level I
# enchantments per piece, and Lonzi's loot lists per floor (1-2 junk, 3-4 basic, 5-6 good, 7 great, 8 mega: 1-2 god items).
# About 1 per 4 Sculk Towers (spacing 40, was 49 = 20 * sqrt 6 chunks), never right next to one (exclusion zone).
# Run: python3 tools/worldgen/gen_battle_tower.py  (gen_sculk_realm.py runs it too)
import random

from gen_sculk_realm import NS, WASTES, Double, state, write_json, write_nbt
from gen_dwellings import template

SPACING = 36   # 12-20 Lonzi: +50 % towers (49 / sqrt 1.5 = 40); 12-21: +25 % more (40 / sqrt 1.25 = 35.8)
AMBER_CHANCE = 0.6           # 12-21 Lonzi: Amber in 60 % of the floor chests
AMBER_LOW_CHANCE = 0.25      # ... but less on floors 1-3
HEART_VAULT_CHANCE = 0.03    # 12-21 Lonzi: a Warden Heart in 3 % of the roof vaults
SEPARATION = 16
EXCLUDE_SCULK_TOWER_CHUNKS = 4

W = 17                       # template width: arena 17x17, tower body 11x11 in the middle (x, z 3..13)
BODY0, BODY1 = 3, 13
IN0, IN1 = 4, 12             # inside of the walls, 9x9
MID = 8
STOREY = 6                   # floor block layer of storey k is k * STOREY; walls 5 high above it
VARIANTS = {6: 14, 7: 5, 8: 1}  # floors -> pool weight (70 / 25 / 5 %)
BIG_WINDOWS = (0, 1, 2)      # how many top floors have 3x3 windows - one template per (floors, big), equally likely
HOLES = {3: 2, 4: 3, 5: 4, 6: 6, 7: 8}  # storey index (floor 4 = 3) -> holes in its floor
BROKEN_FLOOR = 14  # 12-20 Lonzi (3rd round): the floor of the second-to-top storey is much more broken
# trial spawner config per floor, easiest at the bottom: vanilla trial chamber ones, then our armored ones (trial_spawner/battle_tower)
SPAWNERS = ["minecraft:trial_chamber/melee/zombie", "minecraft:trial_chamber/ranged/skeleton", "minecraft:trial_chamber/melee/spider",
            "minecraft:trial_chamber/breeze", f"{NS}:battle_tower/floor_5", f"{NS}:battle_tower/floor_6",
            f"{NS}:battle_tower/floor_7", f"{NS}:battle_tower/floor_8"]
BOSS = f"{NS}:sculk_tyrant"


def on_body(x, z):
    return BODY0 <= x <= BODY1 and BODY0 <= z <= BODY1


def on_wall(x, z):
    return on_body(x, z) and (x in (BODY0, BODY1) or z in (BODY0, BODY1))


def corner(x, z):
    return x in (BODY0, BODY1) and z in (BODY0, BODY1)


# Stair cells of floor k: (x, z, facing) for steps 0..5 going up one storey. Even floors along the east wall northward,
# odd ones along the west wall southward - the player crosses the room (and its spawner) between them.
def stair_cells(k):
    if k % 2 == 0:
        return [(IN1, IN1 - i, "north") for i in range(6)]
    return [(IN0, IN0 + i, "south") for i in range(6)]


def build(floors, big=0, seed=5):
    rnd = random.Random(seed * 31 + floors * 7 + big)
    blocks, entities = {}, []
    FLOORS = [k * STOREY for k in range(floors)]
    ARENA = floors * STOREY

    def put(x, y, z, s, nbt=None):
        blocks[(x, y, z)] = (s, nbt)

    # 3x3 window (12-20): on the top `big` floors, except the wall the stairs run along (there a 2x1 like below)
    def big_window(storey, x, z, dy):
        if storey < floors - big or not 2 <= dy <= 4:
            return False
        stairs_wall = BODY1 if storey % 2 == 0 else BODY0
        if x == stairs_wall and storey < floors - 1:   # 12-21 Lonzi: the top floor has 3x3 on all four sides, by the stairs too
            return False
        return (x in (BODY0, BODY1) and MID - 1 <= z <= MID + 1) or (z in (BODY0, BODY1) and MID - 1 <= x <= MID + 1)

    # body: walls, floors, air inside
    for y in range(ARENA):
        storey = max(k for k, f in enumerate(FLOORS) if f <= y)
        for x in range(BODY0, BODY1 + 1):
            for z in range(BODY0, BODY1 + 1):
                if corner(x, z):
                    put(x, y, z, state("polished_deepslate"))
                elif on_wall(x, z):
                    band = y in FLOORS
                    window = (y - FLOORS[storey] in (2, 3) and (x == MID or z == MID) and not (storey == 0 and z == BODY1)
                              or big_window(storey, x, z, y - FLOORS[storey]))
                    door = storey == 0 and z == BODY1 and MID - 1 <= x <= MID + 1 and 1 <= y <= 3
                    if window or door:
                        put(x, y, z, state("air"))
                    elif band:
                        put(x, y, z, state("deepslate_tiles"))
                    elif y - FLOORS[storey] == 5 and (x - BODY0) % 2 == 0:
                        put(x, y, z, state("chiseled_deepslate"))
                    else:
                        put(x, y, z, state("cracked_deepslate_bricks") if rnd.random() < 0.07 else state("deepslate_bricks"))
                elif y in FLOORS:
                    edge = x in (IN0, IN1) or z in (IN0, IN1)
                    pick = "polished_deepslate" if edge else "deepslate_tiles" if (x + z) % 2 == 0 else "polished_deepslate"
                    put(x, y, z, state("sculk") if rnd.random() < 0.12 else state(pick))
                else:
                    put(x, y, z, state("air"))

    # arena: 17x17 floor overhanging the body by 3 (12-20: 1 more each side), a parapet with gaps (Lonzi likes that somewhere you
    # can fall and somewhere the wall saves you)
    for x in range(W):
        for z in range(W):
            ring = x in (0, W - 1) or z in (0, W - 1)
            put(x, ARENA, z, state("polished_deepslate") if ring else state("sculk") if rnd.random() < 0.15
                else state("deepslate_tiles") if (x + z) % 2 == 0 else state("deepslate_bricks"))
            if ring and (x + z) % 2 == 0:
                put(x, ARENA + 1, z, state("deepslate_brick_wall", east="none", north="none", south="none", west="none", up=True, waterlogged=False))
    corbels(put, ARENA)
    for x, z in ((1, 1), (1, W - 2), (W - 2, 1), (W - 2, W - 2)):   # soul campfires on posts in the corners
        put(x, ARENA + 1, z, state("soul_campfire", facing="south", lit=True, signal_fire=False, waterlogged=False))
    # 4 vaults for the floors' trial keys and the ominous one (key from the boss) in the middle, along the north edge
    for x in (MID - 4, MID - 2, MID + 2, MID + 4):
        put(x, ARENA + 1, 1, state("vault", facing="south", ominous=False, vault_state="inactive"),
            {"id": "minecraft:vault", "config": {"key_item": {"count": 1, "id": "minecraft:trial_key"},
                                                 "loot_table": f"{NS}:chests/battle_tower/vault"}})
    put(MID, ARENA + 1, 1, state("vault", facing="south", ominous=True, vault_state="inactive"),
        {"id": "minecraft:vault", "config": {"key_item": {"count": 1, "id": "minecraft:ominous_trial_key"},
                                             "loot_table": f"{NS}:chests/battle_tower/vault_ominous"}})

    # stairs, holes in the floor above them, spawners, light, loot
    for k, f in enumerate(FLOORS):
        cells = stair_cells(k)
        for i, (x, z, facing) in enumerate(cells):
            put(x, f + 1 + i, z, state("polished_deepslate_stairs", facing=facing, half="bottom", shape="straight", waterlogged=False))
            if i < 5:
                put(x, f + i, z, state("polished_deepslate"))      # solid under each step
        top = FLOORS[k + 1] if k + 1 < len(FLOORS) else ARENA
        for x, z, _ in cells[1:5]:
            put(x, top, z, state("air"))
        if k in HOLES or k == len(FLOORS) - 2:
            holes(put, rnd, k, f, BROKEN_FLOOR if k == len(FLOORS) - 2 else HOLES[k])
        config = SPAWNERS[k]
        put(MID, f + 1, MID, state("trial_spawner", ominous=False, trial_spawner_state="waiting_for_players"),
            {"id": "minecraft:trial_spawner", "normal_config": f"{config}/normal", "ominous_config": f"{config}/ominous"})
        for x, z in ((IN0 + 1, IN0 + 1), (IN1 - 1, IN1 - 1), (IN0 + 1, IN1 - 1), (IN1 - 1, IN0 + 1)):
            put(x, f + 5, z, state("soul_lantern", hanging=True, waterlogged=False))
        # supplies by the north wall (the stairs and the holes above them are on the east and west walls): a chest, two pots
        put(MID, f + 1, IN0, state("chest", facing="south", type="single", waterlogged=False),
            {"id": "minecraft:chest", "LootTable": f"{NS}:chests/battle_tower/floor_{k + 1}"})
        for x in (MID - 2, MID + 2):
            put(x, f + 1, IN0, state("decorated_pot", facing="south", cracked=False, waterlogged=False),
                {"id": "minecraft:decorated_pot", "LootTable": "minecraft:pots/trial_chambers/corridor"})
        for _ in range(2):
            x, z = rnd.choice([(IN0, IN0), (IN1, IN0), (IN0, IN1), (IN1, IN1)])
            if blocks[(x, f + 4, z)][0]["Name"] == "minecraft:air":
                put(x, f + 4, z, state("cobweb"))

    # doorstep
    for x in range(MID - 1, MID + 2):
        put(x, 0, BODY1, state("polished_deepslate"))
        put(x, 0, BODY1 + 1, state("deepslate_tiles"))

    # the boss sleeps in the middle of the arena
    entities.append({"pos": [Double(MID + 0.5), Double(ARENA + 1.0), Double(MID + 0.5)], "blockPos": [MID, ARENA + 1, MID],
                     "nbt": {"id": BOSS, "PersistenceRequired": True}})
    return blocks, entities


# 12-20 Lonzi (a castle tower picture): the gallery under the arena. Brackets step out 1-2-3 blocks over three layers on every
# second block of each side (MID+-2, MID+-4) and on the corners; between them only the outer lip, so from below there are
# dark gaps between the brackets. Stairs upside down, their tall side against the tower.
def corbels(put, arena):
    def stair(facing):
        return state("deepslate_brick_stairs", facing=facing, half="top", shape="straight", waterlogged=False)
    solid = state("polished_deepslate")
    sides = [("west", lambda d, p: (BODY0 - d, p)), ("east", lambda d, p: (BODY1 + d, p)),
             ("north", lambda d, p: (p, BODY0 - d)), ("south", lambda d, p: (p, BODY1 + d))]
    back = {"west": "east", "east": "west", "north": "south", "south": "north"}
    for out, at in sides:
        for p in range(BODY0, BODY1 + 1):
            bracket = (p - MID) % 2 == 0 and abs(p - MID) >= 2
            if bracket:
                for d in (1, 2, 3):
                    y = arena - 4 + d
                    put(at(d, p)[0], y, at(d, p)[1], stair(back[out]))
                    for inner in range(1, d):
                        put(at(inner, p)[0], y, at(inner, p)[1], solid)
            else:
                put(at(3, p)[0], arena - 1, at(3, p)[1], stair(back[out]))
    # the four corners: a diagonal bracket, filled behind it
    for sx, sz, facing in ((-1, -1, "east"), (1, -1, "west"), (-1, 1, "east"), (1, 1, "west")):
        cx, cz = (BODY0 if sx < 0 else BODY1), (BODY0 if sz < 0 else BODY1)
        for dx in (1, 2, 3):
            for dz in (1, 2, 3):
                x, z, m = cx + sx * dx, cz + sz * dz, max(dx, dz)
                if m <= 2:
                    put(x, arena - 1, z, solid)
                else:
                    put(x, arena - 1, z, stair(facing))
                if m == 1:
                    put(x, arena - 2, z, solid)
                elif dx == dz == 2:
                    put(x, arena - 2, z, stair(facing))
        put(cx + sx, arena - 3, cz + sz, stair(facing))


# Cells that must stay floor: the stairs of this storey and of the one below (and around them), the spawner's 3x3, the chest
# row by the north wall and the row in front of it.
def keep_floor(k):
    keep = set()
    for x, z, _ in stair_cells(k) + (stair_cells(k - 1) if k > 0 else []):
        keep |= {(x, z), (x - 1, z), (x + 1, z)}  # the stairs and a step beside them
    keep |= {(MID + dx, MID + dz) for dx in (-1, 0, 1) for dz in (-1, 0, 1)}
    keep |= {(x, z) for x in range(IN0, IN1 + 1) for z in (IN0, IN0 + 1)}
    return keep


# 12-20 Lonzi: holes in the floors from floor 4 up, more each floor - 1x1 or 1x2, two never side by side.
def holes(put, rnd, k, f, count):
    keep = keep_floor(k)
    free = [(x, z) for x in range(IN0, IN1 + 1) for z in range(IN0, IN1 + 1) if (x, z) not in keep]
    made, tries = 0, 0
    while made < count and tries < 600 and free:
        tries += 1
        x, z = rnd.choice(free)
        cells = [(x, z)] + ([(x + 1, z)] if rnd.random() < 0.5 else [(x, z + 1)] if rnd.random() < 0.5 else [])
        if all(c in free for c in cells):
            for cx, cz in cells:
                put(cx, f, cz, state("air"))
            near = {(cx + dx, cz + dz) for cx, cz in cells for dx, dz in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1))}
            free = [c for c in free if c not in near]
            made += 1


def structure():
    return {
        "type": "minecraft:jigsaw",
        "biomes": f"#{NS}:has_structure/battle_tower",
        "max_distance_from_center": 80,
        "project_start_to_heightmap": "WORLD_SURFACE_WG",
        "size": 1,
        "spawn_overrides": {},
        "start_height": {"absolute": -1},
        "start_pool": f"{NS}:battle_tower/start",  # 6 / 7 / 8 floors, see VARIANTS
        "step": "surface_structures",
        "terrain_adaptation": "beard_thin",
        "use_expansion_hack": False,
    }


def pool():
    return {"fallback": "minecraft:empty", "elements": [{"weight": weight, "element": {
        "element_type": "minecraft:single_pool_element", "location": f"{NS}:battle_tower/tower_{floors}_{big}", "processors": "minecraft:empty",
        "projection": "rigid"}} for floors, weight in VARIANTS.items() for big in BIG_WINDOWS]}


def structure_set():
    return {
        "placement": {"type": "minecraft:random_spread", "salt": 734119052, "separation": SEPARATION, "spacing": SPACING,
                      "exclusion_zone": {"other_set": f"{NS}:sculk_tower", "chunk_count": EXCLUDE_SCULK_TOWER_CHUNKS}},
        "structures": [{"structure": f"{NS}:battle_tower", "weight": 1}],
    }


# What the Sculk Tyrant drops: a Totem of Undying and the Ominous Trial Key for the roof's ominous vault always, echo shards and
# diamonds, sometimes netherite or an enchanted golden apple.
def boss_loot():
    def item(name, lo=1, hi=1, chance=None):
        pool = {"rolls": 1, "entries": [{"type": "minecraft:item", "name": name if ":" in name else f"minecraft:{name}",
                                         "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]}]}
        if chance:
            pool["conditions"] = [{"condition": "minecraft:random_chance", "chance": chance}]
        return pool
    return {"type": "minecraft:entity", "pools": [item("totem_of_undying"), item("ominous_trial_key"), item("echo_shard", 6, 12),
                                                   item("diamond", 3, 6), item("netherite_ingot", 1, 1, 0.3),
                                                   item("enchanted_golden_apple", 1, 1, 0.25),
                                                   item(f"{NS}:sculk_armor_trim_smithing_template", 1, 1, 0.5)]}   # 12-20 the sculk trim


# --- floor chests (12-20 proposal: each floor better than the one below; Lonzi corrects them) -----

def entry(name, weight=1, lo=1, hi=1, functions=()):
    name = name if ":" in name else f"minecraft:{name}"
    fns = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}] if hi > 1 else []
    return {"type": "minecraft:item", "name": name, "weight": weight, "functions": fns + list(functions)}


def lpool(entries, lo=1, hi=1, chance=None):
    out = {"rolls": {"type": "minecraft:uniform", "min": lo, "max": hi} if hi > lo else lo, "bonus_rolls": 0.0, "entries": entries}
    if chance is not None:
        out["conditions"] = [{"condition": "minecraft:random_chance", "chance": chance}]
    return out


def enchanted(levels_lo, levels_hi, treasure=False):
    return {"function": "minecraft:enchant_with_levels", "levels": {"type": "minecraft:uniform", "min": levels_lo, "max": levels_hi},
            **({"options": "#minecraft:on_random_loot"} if not treasure else {})}


def random_book():
    return {"function": "minecraft:enchant_randomly"}


# Max-level books (our raised caps weigh double) - what the plain Sculk Towers used to give, now floors 6-8 only.
def max_books(max_levels, caps, skip):
    return [{"type": "minecraft:item", "name": "minecraft:book", "weight": 2 if ench in caps else 1,
             "functions": [{"function": "minecraft:set_enchantments", "enchantments": {ench: caps.get(ench, top)}}]}
            for ench, top in sorted(max_levels.items()) if ench not in skip]


SHERDS = ["angler", "archer", "arms_up", "blade", "brewer", "burn", "danger", "explorer", "flow", "friend", "guster", "heart",
          "heartbreak", "howl", "miner", "mourner", "plenty", "prize", "scrape", "sheaf", "shelter", "skull", "snort"]
PATTERNS = ["bordure_indented", "creeper", "field_masoned", "flow", "flower", "globe", "guster", "mojang", "piglin", "skull"]
COLOURS = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue",
           "brown", "green", "red", "black"]
DISCS = ["11", "13", "5", "blocks", "bounce", "cat", "chirp", "creator", "creator_music_box", "far", "lava_chicken", "mall",
         "mellohi", "otherside", "pigstep", "precipice", "relic", "stal", "strad", "tears", "wait", "ward"]
SPAWN_EGGS = ["allay", "armadillo", "axolotl", "bee", "camel", "cat", "chicken", "cow", "fox", "frog", "goat", "horse", "llama",
              "mooshroom", "ocelot", "panda", "parrot", "pig", "rabbit", "sheep", "sniffer", "turtle", "wolf", "creeper", "skeleton",
              "zombie", "spider", "slime", "witch", "happy_ghast", "copper_golem", "villager"]


# Weights x10, so lists of many items (sherds, discs, harnesses) can each weigh 1 without crowding out the rest.
def x10(entries):
    return [{**e, "weight": e["weight"] * 10} for e in entries]


def potion(item, potion_id, weight):
    return entry(item, weight, functions=[{"function": "minecraft:set_potion", "id": f"minecraft:{potion_id}"}])


def curse():
    return {"function": "minecraft:set_enchantments", "enchantments": {"minecraft:vanishing_curse": 1}, "add": True}


# Floor chests, Lonzi 12-20 (his lists; counts and chances mine). Low floors are mostly junk, every floor up gets better;
# at the top 1-2 god-tier items a chest and the rest "bordelík".
def floor_loot(floor, top_books, max_books_vanilla):
    junk = [entry("bread", 4, 1, 3), entry("baked_potato", 3, 1, 3), entry("cooked_porkchop", 2, 1, 2), entry("apple", 3, 1, 3),
            entry("carrot", 2, 2, 4), entry("arrow", 4, 4, 12), entry("iron_ingot", 3, 1, 3), entry("iron_nugget", 3, 3, 9),
            entry("torch", 4, 4, 12), entry("wheat_seeds", 3, 2, 6), entry("beetroot_seeds", 2, 2, 5), entry("pumpkin_seeds", 1, 1, 3),
            entry("melon_seeds", 1, 1, 3), entry("bowl", 2, 1, 3), entry("stone", 3, 4, 12), entry("cobblestone", 3, 6, 16),
            entry("sculk", 3, 2, 6), entry("echo_shard", 2, 1, 2), entry("redstone", 3, 2, 8), entry("rotten_flesh", 4, 2, 6),
            entry("spider_eye", 3, 1, 3)]
    # 3-4: basic stuff, copper / chainmail gear with basic enchantments
    valuables = [entry("gold_ingot", 5, 2, 5), entry("emerald", 5, 2, 5), entry("lapis_lazuli", 4, 3, 9), entry("diamond", 1, 1, 2)]
    basic = [entry("book", 3, functions=[random_book()]), entry("sugar_cane", 3, 2, 6), entry("oak_sapling", 1, 1, 3),
             entry("birch_sapling", 1, 1, 3), entry("spruce_sapling", 1, 1, 3), entry("leather", 3, 2, 5), entry("string", 3, 2, 6),
             entry("copper_lantern", 2, 1, 2), entry("lantern", 2, 1, 2), entry("copper_bulb", 1), entry("item_frame", 2, 1, 3),
             entry("flower_pot", 2, 1, 2), entry("straw_bed", 1), entry("white_banner", 1), entry("bone", 3, 2, 5),
             entry("feather", 3, 2, 6), potion("potion", "swiftness", 1), potion("potion", "healing", 1), potion("potion", "regeneration", 1),
             entry("bundle", 1), entry(f"{NS}:mason_plan", 1), entry("name_tag", 1)]
    copper_gear = [entry(f"{m}_{piece}", 1, functions=[enchanted(5, 15)]) for m in ("copper", "chainmail")
                   for piece in ("helmet", "chestplate", "leggings", "boots")] + \
                  [entry(f"copper_{tool}", 1, functions=[enchanted(5, 15)]) for tool in ("sword", "pickaxe", "axe", "shovel")]
    # 5-6: good - diamond gear with the old (vanilla) top enchantments, vanilla max-level books, strong / long potions
    diamond_gear = [entry(f"diamond_{piece}", 1, functions=[enchanted(20, 30)])
                    for piece in ("sword", "pickaxe", "axe", "shovel", "helmet", "chestplate", "leggings", "boots")]
    strong = [potion(form, pid, 1) for form in ("potion", "splash_potion", "lingering_potion")
              for pid in ("strong_healing", "strong_strength", "long_swiftness", "long_regeneration", "long_fire_resistance", "long_night_vision")]
    good = x10([entry(f"{NS}:pearl", 3, 1, 2), entry("ender_pearl", 3, 1, 2), entry(f"{NS}:claw", 1), entry("shears", 2),
                entry(f"{NS}:echo_shears", 1), entry("amethyst_shard", 3, 2, 6), entry("bone", 2, 2, 5), entry("snowball", 2, 4, 12),
                entry("glow_ink_sac", 2, 1, 4), entry("armadillo_scute", 2, 1, 3), entry("turtle_scute", 1, 1, 2),
                entry("golden_apple", 3, 1, 2), entry(f"{NS}:echo_pearl", 1)]) + strong + \
        [entry(f"{m}_horse_armor", 3) for m in ("iron", "golden", "diamond")] + [entry(f"{m}_nautilus_armor", 3) for m in ("iron", "golden", "diamond")]
    # 7: great
    sherds = [entry(f"{n}_pottery_sherd", 1) for n in SHERDS]          # 23 sherds ~ weight 2.3 of 10
    patterns = [entry(f"{n}_banner_pattern", 1) for n in PATTERNS]     # 10 patterns = 1 of 10
    buckets = [entry(b, 2) for b in ("water_bucket", "lava_bucket", "milk_bucket", "powder_snow_bucket", "cod_bucket", "salmon_bucket",
                                     "tropical_fish_bucket", "pufferfish_bucket", "axolotl_bucket", "tadpole_bucket")]
    great = x10([entry("fire_charge", 3, 1, 4), entry("shulker_shell", 2, 1, 2), entry("phantom_membrane", 3, 1, 3),
                 entry("cooked_beef", 3, 3, 8), entry("carrot", 2, 3, 8), entry("potato", 2, 3, 8), entry("resin_clump", 3, 2, 8),
                 entry("slime_block", 1, 1, 2), entry("honey_block", 1, 1, 2), entry("oak_shelf", 1, 1, 3), entry("bookshelf", 2, 1, 3),
                 entry("chiseled_bookshelf", 1), entry("note_block", 1, 1, 2), entry("redstone_lamp", 1, 1, 3), entry("armor_stand", 2),
                 entry("tnt", 2, 4, 12), entry("diamond", 3, 2, 5), entry("emerald", 3, 4, 10), entry("gold_block", 1),
                 entry("iron_block", 2, 1, 2), entry("copper_block", 2, 1, 4)]) + sherds + patterns + buckets
    great_god = [entry("enchanted_golden_apple", 2), entry(f"{NS}:warden_upgrade_smithing_template", 2),
                 entry("ward_armor_trim_smithing_template", 2), entry("silence_armor_trim_smithing_template", 1), entry("heart_of_the_sea", 2),
                 entry(f"{NS}:sculk_armor_trim_smithing_template", 1)] + \
                [entry(f"diamond_{piece}", 1, functions=[enchanted(30, 39, True)]) for piece in ("sword", "pickaxe", "chestplate", "helmet")]
    # 8: mega - 1-2 god items, the rest junk ("bordelík")
    mega_god = [entry("nether_star", 2), entry("heavy_core", 3), entry("enchanted_golden_apple", 3), entry(f"{NS}:cloud_boots", 2),
                entry("trident", 2), entry(f"{NS}:warden_bow", 2), entry(f"{NS}:warden_horn", 2), entry(f"{NS}:sculk_armor_trim_smithing_template", 2)] + \
               [entry(f"netherite_{piece}", 1, functions=[enchanted(39, 39, True)])
                for piece in ("sword", "pickaxe", "axe", "helmet", "chestplate", "leggings", "boots")] + \
               [entry(f"{NS}:warden_{piece}", 1) for piece in ("sword", "pickaxe", "axe", "shovel", "helmet", "chestplate", "leggings", "boots")] + \
               [entry(f"{NS}:warden_{piece}", 1, functions=[enchanted(30, 39, True), curse()]) for piece in ("sword", "pickaxe", "helmet", "chestplate")] + \
               [entry(f"{NS}:tide_ring", 1, functions=[{"function": "minecraft:set_components", "components": {f"{NS}:ring_charm": gem}}])
                for gem in ("diamond", "emerald", "netherite")]
    mega = x10([entry("scaffolding", 3, 4, 16), entry("obsidian", 3, 2, 8), entry("crying_obsidian", 2, 1, 4), entry("soul_campfire", 2),
                entry(f"{NS}:siphoning_table", 1), entry(f"{NS}:sculk_digester", 1), entry("sniffer_egg", 1), entry("pumpkin", 2, 1, 3),
                entry("sculk_shrieker", 1), entry("sculk_catalyst", 1), entry("sculk_sensor", 2, 1, 2), entry("cobweb", 3, 1, 4),
                entry("shield", 2), entry("pufferfish", 2, 1, 3), entry("cake", 1), entry("cookie", 3, 4, 12), entry("ender_eye", 2, 1, 3),
                entry("fermented_spider_eye", 2, 1, 3), entry("sugar", 2, 2, 6), entry("stick", 3, 4, 12), entry("glass_bottle", 3, 2, 6),
                entry("bamboo", 2, 4, 12), entry("red_mushroom", 1, 1, 3), entry("brown_mushroom", 1, 1, 3), entry("bow", 1),
                entry("crossbow", 1), entry("dirt", 3, 8, 24), entry("coarse_dirt", 2, 4, 16), entry("rooted_dirt", 1, 2, 8),
                entry("mud", 1, 4, 12), entry("oak_log", 1, 4, 12), entry("spruce_log", 1, 4, 12), entry("dark_oak_log", 1, 4, 12),
                entry("end_crystal", 1), entry("flint_and_steel", 2), entry("fishing_rod", 2), entry(f"{NS}:staff", 1),
                entry("lead", 2, 1, 2), entry("brush", 2), entry("clock", 2), entry("firework_rocket", 3, 3, 8)]) + \
        [entry(f"{n}_froglight", 10) for n in ("ochre", "verdant", "pearlescent")] + \
        [entry(f"{c}_candle", 2, 1, 3) for c in COLOURS] + [entry(f"{c}_harness", 1) for c in COLOURS] + \
        [entry(n, 5) for n in ("cherry_sapling", "pale_oak_sapling", "mangrove_propagule", "azalea", "flowering_azalea")] + \
        [entry(n, 5) for n in ("skeleton_skull", "zombie_head", "creeper_head", "piglin_head")] + \
        [entry(f"music_disc_{d}", 1) for d in DISCS]
    # 12-20 Lonzi (3rd round): "4x more good stuff" - the good rolls about 4x as likely / as many as before.
    pools = {
        1: [lpool(junk, 4, 6), lpool(valuables, chance=0.3)],
        2: [lpool(junk, 5, 7), lpool([entry("iron_ingot", 1, 1, 3)]), lpool(valuables, chance=0.5)],
        3: [lpool(valuables, 2, 4), lpool(junk, 2, 3), lpool(basic, 3, 5), lpool(copper_gear, 1, 2), lpool(diamond_gear, chance=0.15)],
        4: [lpool(valuables, 3, 5), lpool(junk, 1, 2), lpool(basic, 4, 6), lpool(copper_gear, 1, 2), lpool(diamond_gear, chance=0.3),
            lpool(max_books_vanilla, chance=0.3)],
        5: [lpool(diamond_gear, 1, 2), lpool(max_books_vanilla, 1, 2), lpool(good, 4, 6), lpool(basic, 1, 2), lpool(great_god, chance=0.15),
            lpool([entry("netherite_scrap", 1)], chance=0.16), lpool([entry(f"{NS}:warden_heart", 1)], chance=0.12)],
        6: [lpool(diamond_gear, 2, 3), lpool(max_books_vanilla, 1, 3), lpool(good, 5, 7), lpool(basic, 1, 2), lpool(great_god, chance=0.3),
            lpool([entry("netherite_scrap", 1, 1, 2)], chance=0.28), lpool([entry(f"{NS}:warden_heart", 1)], chance=0.12)],
        7: [lpool(great_god, 2, 4), lpool(max_books_vanilla, 2, 3), lpool(great, 6, 9), lpool([entry("netherite_scrap", 2, 2, 4)]),
            lpool([entry("netherite_ingot", 1)], chance=0.3), lpool(mega_god, chance=0.25), lpool([entry(f"{NS}:warden_heart", 1)], chance=0.28)],
        8: [lpool(mega_god, 4, 6), lpool(great_god, 1, 2), lpool(top_books, 1, 3), lpool(mega, 8, 12),
            lpool([entry(f"{NS}:warden_heart", 1, 1, 2)], chance=0.8), lpool([entry("totem_of_undying", 1)], chance=0.4),
            lpool([entry("netherite_ingot", 1, 1, 3)], chance=0.5), lpool([entry(f"{NS}:frozen_echo_shard", 1)], chance=0.04),
            lpool([entry(f"{e}_spawn_egg", 1) for e in SPAWN_EGGS], chance=0.5)],  # at most one egg a chest
    }[floor]
    # 12-21 Lonzi: Amber in 60 % of the tower's chests (1, from floor 5 up 1-2); floors 1-3 only 25 % ("menej amberu v 1-3")
    pools.append(lpool([entry(f"{NS}:amber", 1, 1, 1 if floor < 5 else 2)], chance=AMBER_CHANCE if floor > 3 else AMBER_LOW_CHANCE))
    return {"type": "minecraft:chest", "pools": pools, "random_sequence": f"{NS}:chests/battle_tower/floor_{floor}"}


# 12-21 Lonzi ("vieme upraviť loot table vaultov?"): the roof's vaults give a Sculk version of the trial chamber reward - the
# same pools as vanilla's (+ our Ancient City Map), but Echo Shards instead of Emeralds (an Emerald Block = 6-9 shards), the Warden
# Bow instead of the Crossbow, Chiseled Soulshale 4-8 among the common rewards, a Sniffer Egg among the unique ones - plus Amber
# (half the normal vaults 1-2, the ominous one always 2-4) and a Warden Heart in 3 %.
REWARD_PARTS = ("common", "rare", "unique")


def vanilla_reward(name):
    import json, os, zipfile
    import gen_sculk_realm as realm
    ours = os.path.join(realm.ROOT, f"src/main/resources/data/minecraft/loot_table/chests/trial_chambers/{name}.json")
    if os.path.exists(ours):   # our override (Ancient City Map, Heavy Core...)
        return json.load(open(ours))
    return json.loads(zipfile.ZipFile(realm.MC_JAR.replace("minecraft-client", "minecraft-common")).read(f"data/minecraft/loot_table/chests/trial_chambers/{name}.json"))


def sculk_reward_part(ominous, part):
    name = f"reward_{'ominous_' if ominous else ''}{part}"
    table = vanilla_reward(name)
    for pool in table["pools"]:
        for e in pool["entries"]:
            if e.get("name") == "minecraft:emerald":
                e["name"] = "minecraft:echo_shard"
            elif e.get("name") == "minecraft:emerald_block":
                e["name"] = "minecraft:echo_shard"
                e["functions"] = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 6, "max": 9}}]
            elif e.get("name") == "minecraft:crossbow":
                e["name"] = f"{NS}:warden_bow"
        if part == "common":
            pool["entries"].append(entry("chiseled_soulshale", 3, 4, 8))
        if part == "unique":
            pool["entries"].append(entry("sniffer_egg", 2))
    table["random_sequence"] = f"{NS}:chests/battle_tower/vault_{'ominous_' if ominous else ''}{part}"
    return table


def vault_loot(ominous):
    prefix = "ominous_" if ominous else ""
    table = vanilla_reward("reward_ominous" if ominous else "reward")
    for pool in table["pools"]:
        for e in pool["entries"]:
            for part in REWARD_PARTS:
                if e.get("value") == f"minecraft:chests/trial_chambers/reward_{prefix}{part}":
                    e["value"] = f"{NS}:chests/battle_tower/vault_{prefix}{part}"
    amber = {"type": "minecraft:item", "name": f"{NS}:amber", "functions": [{"function": "minecraft:set_count",
             "count": {"type": "minecraft:uniform", "min": 2 if ominous else 1, "max": 4 if ominous else 2}}]}
    table["pools"].append({"rolls": 1, "entries": [amber]})
    if not ominous:
        table["pools"][-1]["conditions"] = [{"condition": "minecraft:random_chance", "chance": 0.5}]
    table["pools"].append(lpool([entry(f"{NS}:warden_heart", 1)], chance=HEART_VAULT_CHANCE))
    table["random_sequence"] = f"{NS}:chests/battle_tower/vault{'_ominous' if ominous else ''}"
    return table


# --- armored mobs on floors 5-8 (better armor each floor) -------------------------------------------

ARMOR = {  # floor -> material weights per piece (12-20 Lonzi: 5-6 chainmail/iron, 7 diamond, 8 netherite;
    # 12-21 Lonzi "nech to je fakt silné": 5 (and partly 6) the weaker ones, 6-7 stronger, 8 the strongest)
    5: {"chainmail": 5, "iron": 4, "diamond": 1},
    6: {"chainmail": 2, "iron": 5, "diamond": 3},
    7: {"iron": 2, "diamond": 7, "netherite": 1},
    8: {"diamond": 4, "netherite": 6},
}
PIECE_CHANCE = 0.85
# per piece, on its own - most mobs have 1-2 enchanted pieces, a fully enchanted one is rare (a bell curve); 12-21: more and
# higher up the tower (floor -> chance, level min, level max; each enchantment capped at its own maximum)
ENCHANT = {5: (0.3, 1, 1), 6: (0.4, 1, 2), 7: (0.55, 2, 3), 8: (0.7, 3, 4)}
ENCHANT_MAX = {"protection": 4, "blast_protection": 4, "fire_protection": 4, "projectile_protection": 4, "respiration": 3,
               "unbreaking": 3, "thorns": 3, "swift_sneak": 3, "feather_falling": 4}
SLOT_DROP_CHANCE = 0.06  # 12-21 Lonzi: their armor and weapons can drop (damaged, like vanilla's); was 0
PIECE_ENCHANTS = {  # level I, one of these per enchanted piece
    "helmet": ["protection", "blast_protection", "fire_protection", "projectile_protection", "respiration", "unbreaking"],
    "chestplate": ["protection", "blast_protection", "fire_protection", "projectile_protection", "thorns", "unbreaking"],
    "leggings": ["protection", "blast_protection", "fire_protection", "projectile_protection", "swift_sneak", "unbreaking"],
    "boots": ["protection", "blast_protection", "fire_protection", "projectile_protection", "feather_falling", "unbreaking"],
}


# One armor slot: a material by the floor's weights, plain or (ENCHANT_CHANCE) with one random level I enchantment of the piece.
def armor_piece(floor, piece):
    entries = []
    chance, lo, hi = ENCHANT[floor]
    for material, weight in ARMOR[floor].items():
        enchants = PIECE_ENCHANTS[piece]
        plain = round(weight * 100 * (1 - chance))
        entries.append({"type": "minecraft:item", "name": f"minecraft:{material}_{piece}", "weight": plain})
        each = round(weight * 100 * chance / len(enchants))
        entries += [{"type": "minecraft:item", "name": f"minecraft:{material}_{piece}", "weight": each,
                     "functions": [{"function": "minecraft:set_enchantments", "enchantments": {f"minecraft:{e}": level(lo, hi, ENCHANT_MAX[e])}}]}
                    for e in enchants]
    return {"rolls": 1, "conditions": [{"condition": "minecraft:random_chance", "chance": PIECE_CHANCE}], "entries": entries}


# A level: fixed, or random between lo and hi, never above the enchantment's own maximum.
def level(lo, hi, top):
    lo, hi = min(lo, top), min(hi, top)
    return lo if lo == hi else {"type": "minecraft:uniform", "min": lo, "max": hi}


WEAPONS = {  # (floor, melee / ranged) -> weapon entries (one of them); 12-21 Lonzi: stronger going up
    (5, "melee"): [("stone_sword", None), ("iron_sword", None), ("iron_sword", {"minecraft:sharpness": 1}), ("diamond_sword", None)],
    (6, "ranged"): [("bow", {"minecraft:power": 1}), ("bow", {"minecraft:power": 2})],
    (7, "ranged"): [("bow", {"minecraft:power": 3}), ("bow", {"minecraft:power": 2, "minecraft:punch": 1}), ("bow", {"minecraft:power": 2, "minecraft:flame": 1})],
    (8, "melee"): [("netherite_sword", {"minecraft:sharpness": 4}), ("netherite_axe", {"minecraft:sharpness": 3}),
                   ("diamond_sword", {"minecraft:sharpness": 5, "minecraft:fire_aspect": 1})],
    (8, "ranged"): [("bow", {"minecraft:power": 5}), ("bow", {"minecraft:power": 4, "minecraft:flame": 1, "minecraft:punch": 1})],
}
SPAWNER_MOBS = {5: [("zombie", "melee")], 6: [("stray", "ranged")], 7: [("skeleton", "ranged")], 8: [("zombie", "melee"), ("skeleton", "ranged")]}


def equipment(floor, kind):
    weapons = WEAPONS[(floor, kind)]
    pools = [armor_piece(floor, piece) for piece in ("helmet", "chestplate", "leggings", "boots")]
    pools.append({"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"minecraft:{w}",
                                           "functions": [{"function": "minecraft:set_enchantments", "enchantments": e}] if e else []}
                                          for w, e in weapons]})
    return {"type": "minecraft:equipment", "pools": pools, "random_sequence": f"{NS}:equipment/battle_tower/floor_{floor}_{kind}"}


# Trial spawner configs of floors 5-8: the mobs wear the floor's equipment. Normal ones drop trial keys like vanilla's (default
# loot); ominous like vanilla's ominous (ominous keys / consumables), a few more mobs.
def spawner_config(floor, ominous):
    potentials = [{"data": {"entity": {"id": f"minecraft:{mob}"},
                            "equipment": {"loot_table": f"{NS}:equipment/battle_tower/floor_{floor}_{kind}", "slot_drop_chances": SLOT_DROP_CHANCE}},
                   "weight": 1} for mob, kind in SPAWNER_MOBS[floor]]
    config = {"simultaneous_mobs": 3.0 if ominous else 2.0 + (floor - 5) * 0.5, "simultaneous_mobs_added_per_player": 0.5,
              "spawn_potentials": potentials, "ticks_between_spawn": 20 if ominous else 40}
    if ominous:
        config["loot_tables_to_eject"] = [{"data": "minecraft:spawners/ominous/trial_chamber/key", "weight": 3},
                                          {"data": "minecraft:spawners/ominous/trial_chamber/consumables", "weight": 7}]
    return config


def write_all():
    import gen_sculk_realm as realm
    for floors in VARIANTS:
        for big in BIG_WINDOWS:
            blocks, entities = build(floors, big)
            size = [W, floors * STOREY + 4, W]
            write_nbt(f"structure/battle_tower/tower_{floors}_{big}.nbt", template(blocks, entities, size))
            print(f"ok: battle tower {floors} floors, {big} with big windows {size}, {len(blocks)} blocks")
    write_json("worldgen/structure/battle_tower.json", structure())
    write_json("worldgen/template_pool/battle_tower/start.json", pool())
    write_json("worldgen/structure_set/battle_tower.json", structure_set())
    write_json("tags/worldgen/biome/has_structure/battle_tower.json", {"values": [WASTES]})
    write_json("loot_table/entities/sculk_tyrant.json", boss_loot())
    vanilla_max = realm.vanilla_enchant_max_levels(realm.MC_JAR)
    top_books = max_books(vanilla_max, realm.raised_caps(realm.CAPS_JAVA), realm.ENCHANT_SKIP)
    vanilla_books = max_books(vanilla_max, {}, realm.ENCHANT_SKIP)
    for floor in range(1, max(VARIANTS) + 1):
        write_json(f"loot_table/chests/battle_tower/floor_{floor}.json", floor_loot(floor, top_books, vanilla_books))
    write_json("loot_table/chests/battle_tower/vault.json", vault_loot(False))
    write_json("loot_table/chests/battle_tower/vault_ominous.json", vault_loot(True))
    for ominous in (False, True):
        for part in REWARD_PARTS:
            write_json(f"loot_table/chests/battle_tower/vault_{'ominous_' if ominous else ''}{part}.json", sculk_reward_part(ominous, part))
    for floor, kind in WEAPONS:
        write_json(f"loot_table/equipment/battle_tower/floor_{floor}_{kind}.json", equipment(floor, kind))
    for floor in ARMOR:
        for kind in ("normal", "ominous"):
            write_json(f"trial_spawner/battle_tower/floor_{floor}/{kind}.json", spawner_config(floor, kind == "ominous"))


if __name__ == "__main__":
    write_all()
