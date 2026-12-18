# Battle Tower in the Sculk Realm (12-15, Lonzi: "začni stavať vežu a bossa"): a square deepslate tower, 5 floors, a trial spawner
# on each (harder going up: zombies, skeletons, spiders, strays, breezes), stairs along the walls - every floor has to be crossed to
# reach the next stairs. On top an overhanging arena with the Sculk Tyrant (boss, asleep until a survival player comes close),
# 2 vaults for the trial keys from the floors, soul campfires in the corners.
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
FLOORS = [0, 6, 12, 18, 24]  # floor block layer of each storey; walls 5 high above it
ARENA = 30                   # arena floor layer
HEIGHT = ARENA + 4
# vanilla trial spawner configs per floor (normal / ominous), easiest at the bottom
SPAWNERS = ["melee/zombie", "ranged/skeleton", "melee/spider", "ranged/stray", "breeze"]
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


def build(seed=5):
    rnd = random.Random(seed)
    blocks, entities = {}, []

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
    for x in (MID - 2, MID + 2):   # vaults for the floors' trial keys, at the north edge
        put(x, ARENA + 1, 1, state("vault", facing="south", ominous=False, vault_state="inactive"))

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
            {"id": "minecraft:trial_spawner", "normal_config": f"minecraft:trial_chamber/{config}/normal",
             "ominous_config": f"minecraft:trial_chamber/{config}/ominous"})
        for x, z in ((IN0 + 1, IN0 + 1), (IN1 - 1, IN1 - 1), (IN0 + 1, IN1 - 1), (IN1 - 1, IN0 + 1)):
            put(x, f + 5, z, state("soul_lantern", hanging=True, waterlogged=False))
        # supplies by the north wall (the stairs and the holes above them are on the east and west walls): a chest, two pots
        put(MID, f + 1, IN0, state("chest", facing="south", type="single", waterlogged=False),
            {"id": "minecraft:chest", "LootTable": "minecraft:chests/trial_chambers/supply"})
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
        "start_pool": f"{NS}:battle_tower/start",
        "step": "surface_structures",
        "terrain_adaptation": "beard_thin",
        "use_expansion_hack": False,
    }


def pool():
    return {"fallback": "minecraft:empty", "elements": [{"weight": 1, "element": {
        "element_type": "minecraft:single_pool_element", "location": f"{NS}:battle_tower/tower", "processors": "minecraft:empty",
        "projection": "rigid"}}]}


def structure_set():
    return {
        "placement": {"type": "minecraft:random_spread", "salt": 734119052, "separation": SEPARATION, "spacing": SPACING,
                      "exclusion_zone": {"other_set": f"{NS}:sculk_tower", "chunk_count": EXCLUDE_SCULK_TOWER_CHUNKS}},
        "structures": [{"structure": f"{NS}:battle_tower", "weight": 1}],
    }


# What the Sculk Tyrant drops: a Totem of Undying always, echo shards and diamonds, sometimes netherite or an enchanted golden apple.
def boss_loot():
    def item(name, lo=1, hi=1, chance=None):
        pool = {"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"minecraft:{name}",
                                         "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]}]}
        if chance:
            pool["conditions"] = [{"condition": "minecraft:random_chance", "chance": chance}]
        return pool
    return {"type": "minecraft:entity", "pools": [item("totem_of_undying"), item("echo_shard", 6, 12), item("diamond", 3, 6),
                                                   item("netherite_ingot", 1, 1, 0.3), item("enchanted_golden_apple", 1, 1, 0.25)]}


def write_all():
    blocks, entities = build()
    write_nbt("structure/battle_tower/tower.nbt", template(blocks, entities, [W, HEIGHT, W]))
    write_json("worldgen/structure/battle_tower.json", structure())
    write_json("worldgen/template_pool/battle_tower/start.json", pool())
    write_json("worldgen/structure_set/battle_tower.json", structure_set())
    write_json("tags/worldgen/biome/has_structure/battle_tower.json", {"values": [WASTES]})
    write_json("loot_table/entities/sculk_tyrant.json", boss_loot())
    print(f"ok: battle tower {W}x{HEIGHT}x{W}, {len(blocks)} blocks")


if __name__ == "__main__":
    write_all()
