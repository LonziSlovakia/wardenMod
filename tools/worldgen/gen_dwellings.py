# Underground dwellings in the Sculk Realm (12-15, Lonzi's idea from NAPADY.md): a 5x5 room 2 blocks high, dug in under the sculk,
# where someone tried to live before. Crafting table, a chest with rotten flesh / poisonous potatoes / cobwebs and sometimes useful
# things, sometimes a bed, 1-3 villager workstations, 10 % a painting.
# Entrances (Lonzi): 30 % trapdoor + ladder, 30 % stairs, 30 % an entrance mobs can't use (iron door + buttons), 10 % piston door.
# Claude's additions: furnace with something left inside, barrel, lectern with a diary page (hints), sculk creeping in, cobwebs, candles.
# Every entrance has DWELLING_LAYOUTS rooms furnished differently (seeded), the jigsaw pool picks one and rotates it -> each looks different;
# the chest and barrel roll their loot table when opened.
# Run: python3 tools/worldgen/gen_dwellings.py  (gen_sculk_realm.py runs it too)
import json
import random

from gen_sculk_realm import NS, WASTES, DATA_VERSION, Byte, Double, IntArray, output_state, state, write_json, write_nbt

DWELLING_SPACING = 12        # 1 per 12x12 chunks on average - more often than towers (20), it should feel like a settlement
DWELLING_SEPARATION = 4
DWELLING_LAYOUTS = 10        # rooms per entrance type; the painting is in one of them = 10 %
ENTRANCES = {"hatch": 3, "stairs": 3, "iron_door": 3, "piston_door": 1}   # pool weights = 30/30/30/10 %

ROOM = 7                     # room with walls, interior 5x5 (x 1..5)
CEIL = 3                     # floor y 0, air y 1-2, ceiling y 3
GROUND = 5                   # top block of the ground in the template; the trapdoor sits in it
HEIGHT = GROUND + 3          # 2 air blocks above the ground clear small bumps over the entrance
TRENCH = 7                   # stair entrances: the stairs go 7 blocks north of the room

WORKSTATIONS = ["composter", "smoker", "blast_furnace", "cartography_table", "brewing_stand", "fletching_table", "loom",
                "smithing_table", "stonecutter", "grindstone", "cauldron"]
BED_COLORS = ["red", "brown", "gray", "light_gray", "cyan", "white", "green", "blue"]
PAINTINGS = ["kebab", "aztec", "alban", "aztec2", "bomb", "plant", "wasteland"]   # 1x1, fit a room 2 blocks high
WALLS = [("cobbled_deepslate", 60), ("deepslate_bricks", 20), ("tuff", 10), ("mossy_cobblestone", 10)]
FLOORS = ["spruce_planks", "dark_oak_planks", "oak_planks"]

# Lectern diaries (English like the rest of the mod): small hints for the Realm.
DIARIES = [
    ["Day 12. The ground here listens. We dug down to sleep in peace.", "If you hear the shriek, stop moving. Then walk. Slowly."],
    ["Put a lodestone by the portal and a compass on it.", "It always points home. I lost mine in the towers."],
    ["Traded everything for an Echo Pearl.", "Throw it and the dark lets go of you - you wake up in the world above."],
    ["The big one sleeps past the arena. Its heart beats like these walls.", "I am not going back there."],
    ["Pink stone under the sculk. Rosite, the wisp calls it.", "A wisp in a bucket finds ore - let it out and listen."],
]


# Facing that points from a wall into the room for an interior cell next to a wall (x 1..5, z 1..5 in room coordinates).
def into_room(x, z):
    if z == 1:
        return "south"
    if z == ROOM - 2:
        return "north"
    return "east" if x == 1 else "west"


# Weighted pick from [(item, weight)].
def weighted(rnd, pairs):
    return rnd.choices([p for p, _ in pairs], [w for _, w in pairs])[0]


# One workstation block (some have extra properties).
def workstation(rnd, name, facing):
    if name in ("smoker", "blast_furnace"):
        return state(name, facing=facing, lit=False), None
    if name in ("loom", "stonecutter"):
        return state(name, facing=facing), None
    if name == "grindstone":
        return state(name, face="floor", facing=facing), None
    if name == "composter":
        return state(name, level=rnd.randint(0, 7)), None
    if name == "brewing_stand":
        return state(name, has_bottle_0=False, has_bottle_1=False, has_bottle_2=False), None
    if name == "cauldron" and rnd.random() < 0.5:
        return state("water_cauldron", level=rnd.randint(1, 3)), None
    return state(name), None


# What was left in the furnace (input / fuel / result), or None for an empty one.
def furnace_items(rnd):
    options = [
        [("raw_iron", 0, 1, 4), ("coal", 1, 1, 3)],
        [("mutton", 0, 1, 3), ("charcoal", 1, 1, 2)],
        [("cooked_porkchop", 2, 1, 2)],
        [("iron_ingot", 2, 1, 3), ("coal", 1, 1, 1)],
        [("potato", 0, 2, 5)],
        [],
    ]
    return [{"Slot": Byte(slot), "id": "minecraft:" + item, "count": rnd.randint(lo, hi)} for item, slot, lo, hi in rnd.choice(options)]


# Builds one dwelling as ({(x, y, z): (state, nbt)}, [entities], size). Room at z0..z0+6; stair entrances add a trench north of it.
def build_dwelling(entrance, seed):
    rnd = random.Random(f"{entrance}-{seed}")
    blocks, entities = {}, []
    z0 = 0 if entrance == "hatch" else TRENCH
    wall = lambda: state(weighted(rnd, WALLS))
    floor = rnd.choice(FLOORS)

    def put(x, y, z, s, nbt=None):
        blocks[(x, y, z0 + z)] = (s, nbt)

    # Shell: floor, walls (log pillars in the corners), ceiling with a log beam across the middle.
    for x in range(ROOM):
        for z in range(ROOM):
            edge = x in (0, ROOM - 1) or z in (0, ROOM - 1)
            corner = x in (0, ROOM - 1) and z in (0, ROOM - 1)
            put(x, 0, z, state(floor) if not edge else wall())
            for y in (1, 2):
                if corner:
                    put(x, y, z, state("stripped_spruce_log", axis="y"))
                elif edge:
                    put(x, y, z, wall())
                else:
                    put(x, y, z, state("air"))
            beam = z == 3 and not edge
            put(x, CEIL, z, state("stripped_spruce_log", axis="x") if beam else state(floor) if not edge else wall())

    # Sculk creeping in through the floor.
    for _ in range(rnd.randint(1, 4)):
        put(rnd.randint(1, 5), 0, rnd.randint(1, 5), state("sculk"))

    reserved = {(3, 1), (3, 2)}   # entrance and the step in front of it stay free
    upper = set()                 # cells at y 2 already used (candle, cobweb, torch, painting)

    if entrance == "hatch":
        # Ladder on the north wall from the floor through the ceiling, closed trapdoor flush with the ground.
        for y in range(1, GROUND):
            put(3, y, 1, state("ladder", facing="south", waterlogged=False))
        for y in range(CEIL + 1, GROUND + 1):
            for x, z in ((3, 0), (2, 1), (4, 1), (3, 2)):
                put(x, y, z, wall())
        put(3, GROUND, 1, state("spruce_trapdoor", facing="south", half="top", open=False, powered=False, waterlogged=False))
        for y in (GROUND + 1, GROUND + 2):
            put(3, y, 1, state("air"))
        upper.add((3, 1))
    else:
        trench(put, wall, entrance)
        if entrance == "iron_door":
            # Buttons on both sides power the wall block next to the door; zombies and spiders can't press them.
            put(2, 2, 1, state("stone_button", face="wall", facing="south", powered=False))
            upper.add((2, 1))

    # Furniture along the walls, in a different order in every layout.
    spots = [(x, z) for x in range(1, 6) for z in range(1, 6) if (x in (1, 5) or z in (1, 5)) and (x, z) not in reserved]
    rnd.shuffle(spots)

    def take(pred=lambda c: True):
        for c in spots:
            if pred(c):
                spots.remove(c)
                return c
        return None

    x, z = take()
    put(x, 1, z, state("crafting_table"))
    if rnd.random() < 0.6:
        put(x, 2, z, state("candle", candles=rnd.randint(1, 3), lit=False, waterlogged=False))
        upper.add((x, z))
    x, z = take()
    put(x, 1, z, state("chest", facing=into_room(x, z), type="single", waterlogged=False),
        {"id": "minecraft:chest", "LootTable": f"{NS}:chests/sculk_dwelling"})
    if rnd.random() < 0.7:
        x, z = take()
        put(x, 1, z, state("furnace", facing=into_room(x, z), lit=False), {"id": "minecraft:furnace", "Items": furnace_items(rnd)})
    if rnd.random() < 0.5:
        # Bed: head against the south wall, foot one block into the room.
        c = take(lambda c: c[1] == 5 and (c[0], 4) not in reserved and c[0] != 3)
        if c:
            color = rnd.choice(BED_COLORS)
            put(c[0], 1, 5, state(f"{color}_bed", facing="south", part="head", occupied=False))
            put(c[0], 1, 4, state(f"{color}_bed", facing="south", part="foot", occupied=False))
            spots[:] = [s for s in spots if s != (c[0], 4)]
    for name in rnd.sample(WORKSTATIONS, rnd.randint(1, 3)):
        c = take()
        if c:
            s, nbt = workstation(rnd, name, into_room(*c))
            put(c[0], 1, c[1], s, nbt)
    if rnd.random() < 0.4:
        x, z = take()
        put(x, 1, z, state("barrel", facing="up", open=False), {"id": "minecraft:barrel", "LootTable": f"{NS}:chests/sculk_dwelling"})
    if rnd.random() < 0.35:
        x, z = take()
        diary = rnd.choice(DIARIES)
        book = {"id": "minecraft:written_book", "count": 1, "components": {"minecraft:written_book_content": {
            "title": {"raw": "Diary"}, "author": "a lost miner", "pages": [{"raw": page} for page in diary], "resolved": True}}}
        put(x, 1, z, state("lectern", facing=into_room(x, z), has_book=True, powered=False),
            {"id": "minecraft:lectern", "Book": book, "Page": 0})

    # Cobwebs in upper corners, a soul torch on a side wall.
    corners = [(1, 1), (5, 1), (1, 5), (5, 5)]
    rnd.shuffle(corners)
    for c in corners[:rnd.randint(1, 2)]:
        if c not in upper:
            put(c[0], 2, c[1], state("cobweb"))
            upper.add(c)
    if rnd.random() < 0.6:
        side = [(1, z) for z in (2, 3, 4)] + [(5, z) for z in (2, 3, 4)]
        side = [c for c in side if c not in upper]
        if side:
            x, z = rnd.choice(side)
            put(x, 2, z, state("soul_wall_torch", facing="east" if x == 1 else "west"))
            upper.add((x, z))

    # Painting (layout 0 only = 10 %) on the south wall, facing into the room.
    if seed == 0:
        free = [x for x in (1, 2, 3, 4, 5) if (x, 5) not in upper]
        x = rnd.choice(free)
        entities.append({"pos": [Double(x + 0.5), Double(2.5), Double(z0 + 5 + 0.96875)], "blockPos": [x, 2, z0 + 5],
                         "nbt": {"id": "minecraft:painting", "variant": "minecraft:" + rnd.choice(PAINTINGS),
                                 "facing": Byte(2), "block_pos": IntArray([x, 2, z0 + 5])}})
    return blocks, entities, [ROOM, HEIGHT, z0 + ROOM]


# Stairs in an open trench north of the room (z -1 = landing in front of the door, steps up to the ground at z -7).
def trench(put, wall, entrance):
    put(3, 0, -1, wall())
    put(3, 1, -1, state("air"))
    put(3, 2, -1, state("air"))
    # No ceiling over the landing: stepping onto the first stair the head goes up to y 3.3, a block at y 3 here stopped the player (Lonzi 12-15).
    put(3, CEIL, -1, state("air"))
    for i in range(1, GROUND + 1):
        z = -1 - i
        for y in range(i):
            put(3, y, z, wall())
        put(3, i, z, state("cobbled_deepslate_stairs", facing="north", half="bottom", shape="straight", waterlogged=False))
        for y in range(i + 1, HEIGHT):
            put(3, y, z, state("air"))
    for z in range(-TRENCH, 0):
        for y in range(0, GROUND + 1):
            put(2, y, z, wall())
            put(4, y, z, wall())
    if entrance == "stairs":
        put(3, 1, 0, state("spruce_door", facing="south", half="lower", hinge="left", open=False, powered=False))
        put(3, 2, 0, state("spruce_door", facing="south", half="upper", hinge="left", open=False, powered=False))
    elif entrance == "iron_door":
        put(3, 1, 0, state("iron_door", facing="south", half="lower", hinge="left", open=False, powered=False))
        put(3, 2, 0, state("iron_door", facing="south", half="upper", hinge="left", open=False, powered=False))
        put(3, 2, -1, state("stone_button", face="wall", facing="east", powered=False))   # on the trench wall next to the door
    else:
        # Piston door: two sticky pistons in the wall push wall blocks into the doorway. The lever (ON = closed) powers the block
        # behind the upper piston; the lower one is switched through the upper one's space (quasi-connectivity, vanilla).
        for y in (1, 2):
            put(1, y, 0, state("sticky_piston", facing="east", extended=True))
            put(2, y, 0, state("piston_head", facing="east", short=False, type="sticky"))
            put(3, y, 0, state("cobbled_deepslate"))
        put(1, 2, -1, state("cobbled_deepslate"))
        put(2, 2, -1, state("lever", face="wall", facing="east", powered=True))


def template(blocks, entities, size):
    palette, index, entries = [], {}, []
    for (x, y, z), (s, nbt) in sorted(blocks.items(), key=lambda kv: (kv[0][1], kv[0][2], kv[0][0])):
        key = json.dumps(s, sort_keys=True)
        if key not in index:
            index[key] = len(palette)
            palette.append(s)
        e = {"pos": [x, y, z], "state": index[key]}
        if nbt:
            e["nbt"] = nbt
        entries.append(e)
    return {"DataVersion": DATA_VERSION, "size": size, "palette": palette, "blocks": entries, "entities": entities}


def structure():
    return {
        "type": "minecraft:jigsaw",
        "biomes": f"#{NS}:has_structure/sculk_dwelling",
        "max_distance_from_center": 80,
        "project_start_to_heightmap": "WORLD_SURFACE_WG",
        "size": 1,
        "spawn_overrides": {},
        "start_height": {"absolute": 1 - GROUND},  # template y GROUND = the ground's top block (the game moves a jigsaw start 1 down -
                                                    # with -GROUND the test found the floor 7 under the surface instead of 6)
        "start_pool": f"{NS}:sculk_dwelling/start",
        "step": "underground_structures",
        "terrain_adaptation": "none",
        "use_expansion_hack": False,
    }


def pool():
    return {"fallback": "minecraft:empty", "elements": [
        {"weight": weight, "element": {"element_type": "minecraft:single_pool_element", "location": f"{NS}:sculk_dwelling/{name}_{k}",
                                        "processors": f"{NS}:sculk_dwelling", "projection": "rigid"}}
        for name, weight in ENTRANCES.items() for k in range(DWELLING_LAYOUTS)]}


# Walls are only built where the world has ground: on a slope the stair trench's walls stuck out above the sculk (test 12-15).
def processors():
    rules = [{"input_predicate": {"predicate_type": "minecraft:block_match", "block": "minecraft:" + name},
              "location_predicate": {"predicate_type": "minecraft:block_match", "block": "minecraft:air"},
              "output_state": output_state("air")} for name, _ in WALLS]
    return {"processors": [{"processor_type": "minecraft:rule", "rules": rules}]}


def structure_set():
    return {"placement": {"type": "minecraft:random_spread", "salt": 418823091, "separation": DWELLING_SEPARATION, "spacing": DWELLING_SPACING},
            "structures": [{"structure": f"{NS}:sculk_dwelling", "weight": 1}]}


# Chest and barrel: always rotten flesh, often poisonous potatoes and cobwebs, 1-3 useful leftovers, 2 % an Echo Pearl (Lonzi's idea:
# a way home found in the Realm).
def loot():
    def item(name, weight, lo=1, hi=1):
        e = {"type": "minecraft:item", "name": name if ":" in name else "minecraft:" + name, "weight": weight}
        if (lo, hi) != (1, 1):
            e["functions"] = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]
        return e

    def chance(p, entry):
        return {"rolls": 1, "conditions": [{"condition": "minecraft:random_chance", "chance": p}], "entries": [entry]}

    return {"type": "minecraft:chest", "pools": [
        {"rolls": 1, "entries": [item("rotten_flesh", 1, 2, 7)]},
        chance(0.6, item("poisonous_potato", 1, 1, 3)),
        chance(0.4, item("cobweb", 1, 1, 2)),
        {"rolls": {"type": "minecraft:uniform", "min": 1, "max": 3}, "entries": [
            item("coal", 20, 2, 8), item("raw_iron", 14, 1, 4), item("iron_ingot", 8, 1, 3), item("string", 12, 1, 4), item("bone", 12, 1, 4),
            item("arrow", 8, 3, 10), item("leather", 8, 1, 3), item("paper", 8, 1, 4), item("candle", 6), item("emerald", 4, 1, 2),
            item("echo_shard", 3, 1, 2)]},
        # Lonzi 12-15: something useful too - plain food, torches, XP bottles (sculk is an XP farm), rarely a water bucket.
        {"rolls": {"type": "minecraft:uniform", "min": 1, "max": 2}, "entries": [
            item("bread", 10, 1, 4), item("baked_potato", 8, 2, 5), item("cooked_beef", 6, 1, 3), item("cooked_cod", 6, 1, 3),
            item("apple", 8, 1, 3), item("carrot", 6, 2, 5)]},
        chance(0.5, item("torch", 1, 3, 10)),
        chance(0.35, item("experience_bottle", 1, 1, 4)),
        chance(0.08, item("water_bucket", 1)),
        chance(0.02, item(f"{NS}:echo_pearl", 1)),
    ], "random_sequence": f"{NS}:chests/sculk_dwelling"}


def write_all():
    for name in ENTRANCES:
        for k in range(DWELLING_LAYOUTS):
            write_nbt(f"structure/sculk_dwelling/{name}_{k}.nbt", template(*build_dwelling(name, k)))
    write_json("worldgen/structure/sculk_dwelling.json", structure())
    write_json("worldgen/template_pool/sculk_dwelling/start.json", pool())
    write_json("worldgen/structure_set/sculk_dwelling.json", structure_set())
    write_json("worldgen/processor_list/sculk_dwelling.json", processors())
    write_json("tags/worldgen/biome/has_structure/sculk_dwelling.json", {"values": [WASTES]})
    write_json("loot_table/chests/sculk_dwelling.json", loot())
    print(f"ok: {len(ENTRANCES) * DWELLING_LAYOUTS} dwelling templates")


if __name__ == "__main__":
    write_all()
