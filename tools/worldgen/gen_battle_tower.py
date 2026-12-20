# Battle Tower in the Sculk Realm (12-15, Lonzi: "začni stavať vežu a bossa"): a square deepslate tower, a trial spawner on each
# floor, stairs along the walls - every floor has to be crossed to reach the next stairs. On top an overhanging arena with the
# Sculk Tyrant (boss, asleep until a survival player comes close), soul campfires in the corners.
# 12-20 Lonzi: 6, 7 or 8 floors (70 / 25 / 5 %, one template each), harder going up - floors 5-8 armored mobs, better armor each
# floor; each floor's chest better than the one below (7 = great, 8 = mega); on the roof 4 vaults (trial keys from the floors) and
# 1 ominous vault (its key drops from the Tyrant). The plain Sculk Towers' rich loot (max-level books...) moved up here.
# About 1 per 6 Sculk Towers (spacing 49 = 20 * sqrt 6 chunks), never right next to one (exclusion zone).
# Run: python3 tools/worldgen/gen_battle_tower.py  (gen_sculk_realm.py runs it too)
import random

from gen_sculk_realm import NS, WASTES, Double, state, write_json, write_nbt
from gen_dwellings import template

SPACING = 49
SEPARATION = 16
EXCLUDE_SCULK_TOWER_CHUNKS = 4

W = 15                       # template width: arena 15x15, tower body 11x11 in the middle (x, z 2..12)
BODY0, BODY1 = 2, 12
IN0, IN1 = 3, 11             # inside of the walls, 9x9
MID = 7
STOREY = 6                   # floor block layer of storey k is k * STOREY; walls 5 high above it
VARIANTS = {6: 14, 7: 5, 8: 1}  # floors -> pool weight (70 / 25 / 5 %)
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


def build(floors, seed=5):
    rnd = random.Random(seed)
    blocks, entities = {}, []
    FLOORS = [k * STOREY for k in range(floors)]
    ARENA = floors * STOREY

    def put(x, y, z, s, nbt=None):
        blocks[(x, y, z)] = (s, nbt)

    # body: walls, floors, air inside
    for y in range(ARENA):
        storey = max(k for k, f in enumerate(FLOORS) if f <= y)
        for x in range(BODY0, BODY1 + 1):
            for z in range(BODY0, BODY1 + 1):
                if corner(x, z):
                    put(x, y, z, state("polished_deepslate"))
                elif on_wall(x, z):
                    band = y in FLOORS
                    window = y - FLOORS[storey] in (2, 3) and (x == MID or z == MID) and not (storey == 0 and z == BODY1)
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

    # arena: 15x15 floor overhanging the body by 2, corbels under the overhang, a parapet with gaps
    for x in range(W):
        for z in range(W):
            ring = x in (0, W - 1) or z in (0, W - 1)
            put(x, ARENA, z, state("polished_deepslate") if ring else state("sculk") if rnd.random() < 0.15
                else state("deepslate_tiles") if (x + z) % 2 == 0 else state("deepslate_bricks"))
            if ring and (x + z) % 2 == 0:
                put(x, ARENA + 1, z, state("deepslate_brick_wall", east="none", north="none", south="none", west="none", up=True, waterlogged=False))
            if not on_body(x, z):
                out = "west" if x == BODY0 - 1 else "east" if x == BODY1 + 1 else "north" if z == BODY0 - 1 else "south" if z == BODY1 + 1 else None
                if out and not (x in (BODY0 - 1, BODY1 + 1) and z in (BODY0 - 1, BODY1 + 1)):
                    facing = {"west": "east", "east": "west", "north": "south", "south": "north"}[out]
                    put(x, ARENA - 1, z, state("deepslate_brick_stairs", facing=facing, half="top", shape="straight", waterlogged=False))
    for x, z in ((1, 1), (1, W - 2), (W - 2, 1), (W - 2, W - 2)):   # soul campfires on posts in the corners
        put(x, ARENA + 1, z, state("soul_campfire", facing="south", lit=True, signal_fire=False, waterlogged=False))
    # 4 vaults for the floors' trial keys and the ominous one (key from the boss) in the middle, along the north edge
    for x in (MID - 4, MID - 2, MID + 2, MID + 4):
        put(x, ARENA + 1, 1, state("vault", facing="south", ominous=False, vault_state="inactive"),
            {"id": "minecraft:vault", "config": {"key_item": {"count": 1, "id": "minecraft:trial_key"},
                                                 "loot_table": "minecraft:chests/trial_chambers/reward"}})
    put(MID, ARENA + 1, 1, state("vault", facing="south", ominous=True, vault_state="inactive"),
        {"id": "minecraft:vault", "config": {"key_item": {"count": 1, "id": "minecraft:ominous_trial_key"},
                                             "loot_table": "minecraft:chests/trial_chambers/reward_ominous"}})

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
        "element_type": "minecraft:single_pool_element", "location": f"{NS}:battle_tower/tower_{floors}", "processors": "minecraft:empty",
        "projection": "rigid"}} for floors, weight in VARIANTS.items()]}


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
        pool = {"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"minecraft:{name}",
                                         "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]}]}
        if chance:
            pool["conditions"] = [{"condition": "minecraft:random_chance", "chance": chance}]
        return pool
    return {"type": "minecraft:entity", "pools": [item("totem_of_undying"), item("ominous_trial_key"), item("echo_shard", 6, 12),
                                                   item("diamond", 3, 6), item("netherite_ingot", 1, 1, 0.3),
                                                   item("enchanted_golden_apple", 1, 1, 0.25)]}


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


def floor_loot(floor, books):
    supplies = [entry("bread", 3, 2, 5), entry("cooked_beef", 2, 2, 4), entry("arrow", 3, 4, 12), entry("torch", 2, 4, 10),
                entry("golden_carrot", 1, 1, 3)]
    pools = {
        1: [lpool(supplies, 2, 3), lpool([entry("iron_ingot", 1, 1, 3)])],
        2: [lpool(supplies, 2, 3), lpool([entry("iron_ingot", 3, 2, 5), entry("gold_ingot", 1, 1, 3)]),
            lpool([entry("potion", 1, functions=[{"function": "minecraft:set_potion", "id": "minecraft:healing"}])], chance=0.5)],
        3: [lpool(supplies, 1, 2), lpool([entry("gold_ingot", 2, 2, 6), entry("emerald", 2, 2, 6), entry("iron_ingot", 2, 3, 6)], 2, 3),
            lpool([entry("echo_shard", 1, 1, 3)]), lpool([entry("book", 1, functions=[random_book()])], chance=0.5)],
        4: [lpool([entry("emerald", 2, 4, 8), entry("gold_ingot", 2, 3, 7)], 2, 3), lpool([entry("diamond", 1, 1, 2)], chance=0.5),
            lpool([entry("iron_chestplate", 1, functions=[enchanted(10, 20)]), entry("iron_helmet", 1, functions=[enchanted(10, 20)]),
                  entry("iron_sword", 1, functions=[enchanted(10, 20)])]),
            lpool([entry("name_tag"), entry("saddle"), entry("lead", 1, 1, 2)], chance=0.6)],
        5: [lpool([entry("diamond", 1, 1, 3)]), lpool([entry("book", 1, functions=[enchanted(20, 30)])]),
            lpool([entry("golden_apple", 1, 1, 2)]), lpool([entry("echo_shard", 1, 2, 5)]),
            lpool([entry("saddle", 2), entry("iron_horse_armor", 2), entry("golden_horse_armor", 1)], chance=0.4)],
        6: [lpool([entry("diamond", 1, 2, 4)]), lpool(books), lpool([entry("golden_apple", 1, 2, 3)]),
            lpool([entry("netherite_scrap", 1)], chance=0.2), lpool([entry("diamond_horse_armor", 1)], chance=0.2),
            lpool([entry("echo_shard", 1, 3, 6)])],
        # 7 = great
        7: [lpool([entry("diamond", 1, 3, 6)]), lpool(books, 1, 2),
            lpool([entry("diamond_sword", 1, functions=[enchanted(30, 39, True)]), entry("diamond_pickaxe", 1, functions=[enchanted(30, 39, True)]),
                  entry("diamond_chestplate", 1, functions=[enchanted(30, 39, True)]), entry("bow", 1, functions=[enchanted(30, 39, True)])]),
            lpool([entry("netherite_scrap", 1, 1, 2)]), lpool([entry("echo_shard", 1, 4, 10)]),
            lpool([entry("enchanted_golden_apple", 1)], chance=0.05), lpool([entry(f"{NS}:warden_heart", 1)], chance=0.03),
            lpool([entry("silence_armor_trim_smithing_template", 1)], chance=0.05)],
        # 8 = mega
        8: [lpool([entry("netherite_ingot", 1)]), lpool(books, 2, 3), lpool([entry("diamond", 1, 4, 8)]),
            lpool([entry("enchanted_golden_apple", 1)], chance=0.25), lpool([entry(f"{NS}:warden_heart", 1)], chance=0.15),
            lpool([entry("silence_armor_trim_smithing_template", 1)], chance=0.2), lpool([entry("heavy_core", 1)], chance=0.15),
            lpool([entry("totem_of_undying", 1)], chance=0.3),
            lpool([entry("netherite_sword", 1, functions=[enchanted(39, 39, True)]), entry("netherite_helmet", 1, functions=[enchanted(39, 39, True)])],
                 chance=0.2)],
    }[floor]
    return {"type": "minecraft:chest", "pools": pools, "random_sequence": f"{NS}:chests/battle_tower/floor_{floor}"}


# --- armored mobs on floors 5-8 (better armor each floor) -------------------------------------------

def armor_piece(item, chance, enchant=None):
    functions = [{"function": "minecraft:set_enchantments", "enchantments": enchant}] if enchant else []
    return {"rolls": 1, "conditions": [{"condition": "minecraft:random_chance", "chance": chance}],
            "entries": [{"type": "minecraft:item", "name": f"minecraft:{item}", "functions": functions}]}


ARMOR = {  # floor -> (material per slot, chance per piece, armor enchantments)
    5: (["chainmail"] * 4, 0.6, None),
    6: (["iron"] * 4, 0.6, None),
    7: (["diamond", "iron", "iron", "iron"], 0.75, {"minecraft:protection": 1}),
    8: (["diamond"] * 4, 0.75, {"minecraft:protection": 2}),
}
WEAPONS = {  # (floor, melee / ranged) -> weapon entries (one of them)
    (5, "melee"): [("stone_sword", None), ("iron_sword", None)],
    (6, "ranged"): [("bow", {"minecraft:power": 1})],
    (7, "ranged"): [("bow", {"minecraft:power": 2}), ("bow", {"minecraft:punch": 1})],
    (8, "melee"): [("diamond_sword", {"minecraft:sharpness": 2})],
    (8, "ranged"): [("bow", {"minecraft:power": 3})],
}
SPAWNER_MOBS = {5: [("zombie", "melee")], 6: [("stray", "ranged")], 7: [("skeleton", "ranged")], 8: [("zombie", "melee"), ("skeleton", "ranged")]}


def equipment(floor, kind):
    materials, chance, enchant = ARMOR[floor]
    weapons = WEAPONS[(floor, kind)]
    pools = [armor_piece(f"{m}_{slot}", chance, enchant) for m, slot in zip(materials, ("helmet", "chestplate", "leggings", "boots"))]
    pools.append({"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"minecraft:{w}",
                                           "functions": [{"function": "minecraft:set_enchantments", "enchantments": e}] if e else []}
                                          for w, e in weapons]})
    return {"type": "minecraft:equipment", "pools": pools, "random_sequence": f"{NS}:equipment/battle_tower/floor_{floor}_{kind}"}


# Trial spawner configs of floors 5-8: the mobs wear the floor's equipment. Normal ones drop trial keys like vanilla's (default
# loot); ominous like vanilla's ominous (ominous keys / consumables), a few more mobs.
def spawner_config(floor, ominous):
    potentials = [{"data": {"entity": {"id": f"minecraft:{mob}"},
                            "equipment": {"loot_table": f"{NS}:equipment/battle_tower/floor_{floor}_{kind}", "slot_drop_chances": 0.0}},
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
        blocks, entities = build(floors)
        size = [W, floors * STOREY + 4, W]
        write_nbt(f"structure/battle_tower/tower_{floors}.nbt", template(blocks, entities, size))
        print(f"ok: battle tower {floors} floors {size}, {len(blocks)} blocks")
    write_json("worldgen/structure/battle_tower.json", structure())
    write_json("worldgen/template_pool/battle_tower/start.json", pool())
    write_json("worldgen/structure_set/battle_tower.json", structure_set())
    write_json("tags/worldgen/biome/has_structure/battle_tower.json", {"values": [WASTES]})
    write_json("loot_table/entities/sculk_tyrant.json", boss_loot())
    books = max_books(realm.vanilla_enchant_max_levels(realm.MC_JAR), realm.raised_caps(realm.CAPS_JAVA), realm.ENCHANT_SKIP)
    for floor in range(1, max(VARIANTS) + 1):
        write_json(f"loot_table/chests/battle_tower/floor_{floor}.json", floor_loot(floor, books))
    for floor, kind in WEAPONS:
        write_json(f"loot_table/equipment/battle_tower/floor_{floor}_{kind}.json", equipment(floor, kind))
    for floor in ARMOR:
        for kind in ("normal", "ominous"):
            write_json(f"trial_spawner/battle_tower/floor_{floor}/{kind}.json", spawner_config(floor, kind == "ominous"))


if __name__ == "__main__":
    write_all()
