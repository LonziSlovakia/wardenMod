# Underground dwellings in the Sculk Realm (12-15, Lonzi's idea from NAPADY.md): a 5x5 room 2 blocks high, dug in under the sculk,
# where someone tried to live before. Crafting table, a chest with rotten flesh / poisonous potatoes / cobwebs and sometimes useful
# things, sometimes a bed, 1-3 villager workstations, 10 % a painting.
# Entrances (Lonzi): 30 % trapdoor + ladder, 30 % stairs, 30 % an entrance mobs can't use (iron door + buttons), 10 % piston door.
# Claude's additions: furnace with something left inside, barrel, lectern with a diary page (hints), sculk creeping in, cobwebs, candles.
# Every entrance has DWELLING_LAYOUTS rooms furnished differently (seeded), the jigsaw pool picks one and rotates it -> each looks different;
# the chest and barrel roll their loot table when opened.
# 12-20 second round (Lonzi): 2x rarer, the trapdoor flush with the ground, more and random workstations, damaged tools and armor
# (weak enchants, rarely diamond/netherite) in the loot, armor stands with a piece or two of armor, more paintings, a lever inside
# the piston door too, and in 5 % a vault under the room: the way in is a painting on the wall (signs behind it hold it up and let
# the player through) with a ladder shaft down. Inside: the vault chest, a fully armored stand and the owner's remains with his
# last diary page (Claude's twist).
# Run: python3 tools/worldgen/gen_dwellings.py  (gen_sculk_realm.py runs it too)
import json
import random

from gen_sculk_realm import NS, WASTES, DATA_VERSION, Byte, Double, IntArray, output_state, state, write_json, write_nbt

DWELLING_SPACING = 17        # 12-20 Lonzi: 2x rarer than 1 per 12x12 chunks (17x17 is about twice the area)
DWELLING_SEPARATION = 5
DWELLING_LAYOUTS = 20        # rooms per entrance type
VAULT_LAYOUT = 1             # the one with the vault under the room = 1/20 = 5 %
ENTRANCES = {"hatch": 3, "stairs": 3, "iron_door": 3, "piston_door": 1}   # pool weights = 30/30/30/10 %

ROOM = 7                     # room with walls, interior 5x5 (x 1..5)
CEIL = 3                     # floor y 0, air y 1-2, ceiling y 3 (all y here are relative to the room's floor)
GROUND = 5                   # top block of the ground above the floor; the trapdoor sits in it
BASE = 4                     # template y of the room's floor: the vault goes down under it (its floor at y -4)
HEIGHT = BASE + GROUND + 3   # 2 air blocks above the ground clear small bumps over the entrance
TRENCH = 7                   # stair entrances: the stairs go 7 blocks north of the room

WORKSTATIONS = ["composter", "smoker", "blast_furnace", "cartography_table", "brewing_stand", "fletching_table", "loom",
                "smithing_table", "stonecutter", "grindstone", "cauldron", "anvil", "chipped_anvil", "damaged_anvil", "bookshelf",
                "jukebox", "note_block", "decorated_pot", "flower_pot", "potted_dead_bush"]
BED_COLORS = ["red", "brown", "gray", "light_gray", "cyan", "white", "green", "blue"]
PAINTINGS = ["kebab", "aztec", "alban", "aztec2", "bomb", "plant", "wasteland", "meditative"]   # 1x1
TALL_PAINTINGS = ["wanderer", "graham", "prairie_ride"]   # 1x2 - over the vault's hidden way in, and common in rooms too
PAINTING_CHANCE = 0.5        # besides layout 0 (always, the test counts it) and the vault layout
SECOND_PAINTING = 0.25
TALL_PAINTING_CHANCE = 0.6   # 12-20 Lonzi (3rd round): tall paintings are common, so the one over a vault doesn't give it away

# Armor: (item prefix, durability multiplier) - max damage = slot base x multiplier like vanilla; copper a bit lower to be safe.
ARMOR_SLOTS = [("head", "helmet", 11), ("chest", "chestplate", 16), ("legs", "leggings", 15), ("feet", "boots", 13)]
ARMOR_MATERIALS = {"leather": 5, "copper": 10, "golden": 7, "chainmail": 15, "iron": 15, "diamond": 33, "netherite": 37}
STAND_MATERIALS = [("leather", 5), ("iron", 3), ("chainmail", 2), ("golden", 1.5), ("copper", 1.5)]
VAULT_MATERIALS = [("iron", 6), ("chainmail", 3), ("diamond", 1)]
# 12-21 Lonzi ("furt som len iron, leather, chainmail stretával"): sometimes one piece of a stand is diamond / netherite
# (rooms 20 %, the vault 50 %), and that piece is cursed 40 % of the time
RICH_PIECE = {"room": 0.2, "vault": 0.5}
RICH_MATERIALS = [("diamond", 3), ("netherite", 1)]
RICH_CURSE = 0.4
CURSES = {"head": ["binding_curse", "vanishing_curse"], "chest": ["binding_curse", "vanishing_curse"],
          "legs": ["binding_curse", "vanishing_curse"], "feet": ["binding_curse", "vanishing_curse"]}
GEAR_CURSE = 0.3   # 12-21 Lonzi: "trošku viac curse enchantov na veci v trezore" - each enchanted vault piece, per curse
ARMOR_ENCHANTS = {"head": ["protection", "blast_protection", "projectile_protection", "unbreaking", "respiration"],
                  "chest": ["protection", "fire_protection", "blast_protection", "unbreaking"],
                  "legs": ["protection", "projectile_protection", "unbreaking"],
                  "feet": ["protection", "feather_falling", "unbreaking"]}
STAND_CHANCE = 0.65          # 12-20 Lonzi (3rd round): "armor standy som moc nevidel" (was 0.3, and only at the north wall)
VAULT_CHESTS = 6             # a row of chests in the vault
DRAGON_HEAD = 0.01           # the skull on the vault wall is a dragon head (processor rule)
AMBER_CHANCE = 0.1           # 12-21 Lonzi: Amber in 10 % of the chests (vault chests too)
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
    if name.endswith("anvil"):
        return state(name, facing=facing), None
    if name == "jukebox":
        return state(name, has_record=False), None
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


# One armor piece as an item stack: sometimes damaged, sometimes a level I-II enchant (each piece on its own -> mostly a few, rarely all).
def armor_piece(rnd, material, slot, damaged, enchanted, max_level=1):
    _, name, base = next(a for a in ARMOR_SLOTS if a[0] == slot)
    components = {}
    if rnd.random() < damaged:
        components["minecraft:damage"] = int(base * ARMOR_MATERIALS[material] * rnd.uniform(0.25, 0.8))
    if rnd.random() < enchanted:
        components["minecraft:enchantments"] = {"minecraft:" + rnd.choice(ARMOR_ENCHANTS[slot]): rnd.randint(1, max_level)}
    if material == "leather" and rnd.random() < 0.5:
        components["minecraft:dyed_color"] = rnd.choice([0x6B4A2B, 0x3B5A3B, 0x5A3B3B, 0x3B3B5A, 0x8A8A8A, 0x2B2B2B])
    item = {"id": f"minecraft:{material}_{name}", "count": 1}
    if components:
        item["components"] = components
    return item


# One piece of the stand's armor swapped for a diamond / netherite one, sometimes with a curse (12-21 Lonzi).
def rich_piece(rnd, equipment, chance):
    if not equipment or rnd.random() >= chance:
        return equipment
    slot = rnd.choice(sorted(equipment))
    piece = armor_piece(rnd, weighted(rnd, RICH_MATERIALS), slot, 0.5, 0.5, max_level=2)
    if rnd.random() < RICH_CURSE:
        components = piece.setdefault("components", {})
        components.setdefault("minecraft:enchantments", {})["minecraft:" + rnd.choice(CURSES[slot])] = 1
    return {**equipment, slot: piece}


# Which slots a dwelling's armor stand wears (Lonzi 12-20): mostly 1 piece (just a helmet / chestplate / leggings), sometimes 2,
# rarely 3 - never a full set, that is only in the vault.
def stand_slots(rnd):
    r = rnd.random()
    slots = [a[0] for a in ARMOR_SLOTS]
    if r < 0.55:
        return [rnd.choice(["head", "head", "chest", "legs", "feet"])]
    if r < 0.85:
        return rnd.sample(slots, 2)
    return rnd.sample(slots, 3)


# Armor stand entity standing on the cell (x, y, z) of the template, facing south (yaw 0 - the stands stand at a north wall).
def armor_stand(x, y, z, equipment):
    return {"pos": [Double(x + 0.5), Double(y), Double(z + 0.5)], "blockPos": [x, y, z],
            "nbt": {"id": "minecraft:armor_stand", "equipment": equipment}}


# Painting entity in the interior cell (x, y, z) hanging on the wall the facing turns its back to (facing = into the room).
# Facing bytes: 0 south, 1 west, 2 north, 3 east. A 1x2 painting covers y and y + 1.
def painting(x, y, z, facing, variant, tall=False):
    off = {0: (0, -1), 1: (1, 0), 2: (0, 1), 3: (-1, 0)}[facing]
    # 12-20 fix: Pos must lie inside the anchor block - the game takes the block it is in as the anchor (a tall one used to get
    # y + 1.0 = the block above, then hung into the ceiling and broke after a few seconds).
    pos = [Double(x + 0.5 + off[0] * 0.46875), Double(y + 0.5), Double(z + 0.5 + off[1] * 0.46875)]
    return {"pos": pos, "blockPos": [x, y, z],
            "nbt": {"id": "minecraft:painting", "variant": "minecraft:" + variant, "facing": Byte(facing), "block_pos": IntArray([x, y, z])}}


# The wall cells a 1x1 painting can hang in front of: (x, z, facing) for every interior cell next to a wall.
def painting_spots():
    out = []
    for x in range(1, 6):
        out.append((x, 5, 2))
        if x != 3:   # x 3 at the north wall is the entrance (ladder / door)
            out.append((x, 1, 0))
    for z in range(1, 6):
        out.append((1, z, 3))
        out.append((5, z, 1))
    return out


# Builds one dwelling as ({(x, y, z): (state, nbt)}, [entities], size). Room at z0..z0+6; stair entrances add a trench north of it.
def build_dwelling(entrance, seed):
    rnd = random.Random(f"{entrance}-{seed}")
    blocks, entities = {}, []
    z0 = 0 if entrance == "hatch" else TRENCH
    wall = lambda: state(weighted(rnd, WALLS))
    floor = rnd.choice(FLOORS)
    vault = seed == VAULT_LAYOUT

    def put(x, y, z, s, nbt=None):
        blocks[(x, BASE + y, z0 + z)] = (s, nbt)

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
    if vault:
        reserved.add((5, 3))      # the tall painting over the vault's way in hangs here
        upper.add((5, 3))
        build_vault(rnd, put, wall, entities, z0, blocks)
    # A tall painting on a side or the back wall (its cell stays free at both heights).
    if rnd.random() < TALL_PAINTING_CHANCE:
        walls = [(1, z, 3) for z in (2, 3, 4)] + [(5, z, 1) for z in (2, 4)] + [(x, 5, 2) for x in (2, 3, 4)]
        walls = [w for w in walls if (w[0], w[1]) not in reserved]
        x, z, facing = rnd.choice(walls)
        reserved.add((x, z))
        upper.add((x, z))
        entities.append(painting(x, BASE + 1, z0 + z, facing, rnd.choice(TALL_PAINTINGS), tall=True))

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
        if entrance == "piston_door":
            # 12-20 Lonzi: a lever inside too (OFF; either lever ON = closed, so the one you came through is always OFF).
            put(1, 2, 1, state("lever", face="wall", facing="east", powered=False))
            upper.add((1, 1))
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
    for name in rnd.sample(WORKSTATIONS, rnd.randint(1, 4)):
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

    # Armor stand by a wall with a piece or two of armor (Lonzi 12-20).
    if rnd.random() < STAND_CHANCE:
        c = take(lambda c: c not in upper)
        if c:
            same = weighted(rnd, STAND_MATERIALS) if rnd.random() < 0.5 else None
            equipment = {slot: armor_piece(rnd, same or weighted(rnd, STAND_MATERIALS), slot, 0.6, 0.3) for slot in stand_slots(rnd)}
            equipment = rich_piece(rnd, equipment, RICH_PIECE["room"])
            entities.append(armor_stand(c[0], BASE + 1, z0 + c[1], equipment))
            upper.add(c)

    # Paintings (12-20 Lonzi: "obrazy som moc nevidel"): always in layout 0, otherwise 50 %, sometimes a second one.
    count = 1 if seed == 0 else int(rnd.random() < PAINTING_CHANCE) + int(rnd.random() < SECOND_PAINTING)
    for _ in range(count):
        free = [p for p in painting_spots() if (p[0], p[1]) not in upper]
        if free:
            x, z, facing = rnd.choice(free)
            entities.append(painting(x, BASE + 2, z0 + z, facing, rnd.choice(PAINTINGS)))
            upper.add((x, z))
    return blocks, entities, [ROOM + (2 if vault else 0), HEIGHT, z0 + ROOM]


# The vault under the room (VAULT_LAYOUT): a 1x2 painting on the east wall hides a doorway of two standing signs (paintings only
# need a "solid" block behind them and signs count as solid but have no collision -> the player walks through), behind it a
# ladder shaft down to a room under the floor: the vault chest, a fully armored stand, soul lanterns, and the owner's remains
# (skull + bone blocks) with his last diary page - Claude's twist: he hid in his own vault and never came out.
def build_vault(rnd, put, wall, entities, z0, blocks):
    air = set()
    for y in range(-3, 3):
        air.add((7, y, 3))                       # the shaft
    for x in range(1, 7):
        for z in range(1, 6):
            for y in (-3, -2):
                air.add((x, y, z))               # the vault, 6x5, 2 high
    for x, y, z in air:
        put(x, y, z, state("air"))
    for x, y, z in air:                          # wrap it in walls where nothing is built yet
        for dx, dy, dz in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
            n = (x + dx, y + dy, z + dz)
            if n not in air and (n[0], BASE + n[1], z0 + n[2]) not in blocks:
                put(*n, wall())
    for y in range(-3, 3):
        put(7, y, 3, state("ladder", facing="west", waterlogged=False))
    for y in (1, 2):
        put(6, y, 3, state("spruce_sign", rotation=12, waterlogged=False))
    entities.append(painting(5, BASE + 1, z0 + 3, 1, rnd.choice(TALL_PAINTINGS), tall=True))

    # 12-20 Lonzi (3rd round): "oveľa viac v tom trezore" - a row of chests along the north wall, two more in the south corners
    for x in range(1, 1 + VAULT_CHESTS - 2):
        put(x, -3, 1, state("chest", facing="south", type="single", waterlogged=False),
            {"id": "minecraft:chest", "LootTable": f"{NS}:chests/sculk_dwelling_vault"})
    for x in (1, 6):
        put(x, -3, 5, state("chest", facing="north", type="single", waterlogged=False),
            {"id": "minecraft:chest", "LootTable": f"{NS}:chests/sculk_dwelling_vault"})
    put(2, -3, 5, state("barrel", facing="up", open=False), {"id": "minecraft:barrel", "LootTable": f"{NS}:chests/sculk_dwelling"})
    for x, z in ((5, 1), (1, 4)):                 # on the floor: the vault is only 2 high (a hanging one is in the way) and a chest's
        put(x, -3, z, state("soul_lantern", hanging=False, waterlogged=False))   # top can't hold one
    # a trophy on the west wall: a skeleton skull, 1 % a dragon head (processors())
    put(1, -2, 3, state("skeleton_wall_skull", facing="east"))
    # the remains: a skull on bone blocks in the corner, the last diary page next to him
    put(4, -3, 5, state("bone_block", axis="x"))
    put(5, -3, 5, state("bone_block", axis="y"))
    put(5, -2, 5, state("skeleton_skull", rotation=rnd.randint(6, 10)))
    book = {"id": "minecraft:written_book", "count": 1, "components": {"minecraft:written_book_content": {
        "title": {"raw": "Last page"}, "author": "the owner", "resolved": True, "pages": [{"raw": page} for page in (
            "They found the hatch. I hid down here with everything I had.",
            "The walls hum. The heart beats closer every night. Take the armor - I never got to wear it.")]}}}
    put(3, -3, 5, state("lectern", facing="north", has_book=True, powered=False), {"id": "minecraft:lectern", "Book": book, "Page": 0})
    material = weighted(rnd, VAULT_MATERIALS)
    equipment = {slot: armor_piece(rnd, material, slot, 0.3, 0.5, max_level=2) for slot, _, _ in ARMOR_SLOTS}
    equipment = rich_piece(rnd, equipment, RICH_PIECE["vault"])
    entities.append(armor_stand(6, BASE - 3, z0 + 1, equipment))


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
        # template y BASE + GROUND = the ground's top block; 12-20 Lonzi found the trapdoor one block above the ground with 1 - GROUND
        "start_height": {"absolute": -GROUND - BASE},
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
    # the vault's wall skull: 1 % a dragon head (only vaults have a skeleton WALL skull)
    rules.append({"input_predicate": {"predicate_type": "minecraft:random_block_match", "block": "minecraft:skeleton_wall_skull",
                                      "probability": DRAGON_HEAD},
                  "location_predicate": {"predicate_type": "minecraft:always_true"},
                  "output_state": {"id": "minecraft:dragon_wall_head", "properties": {"facing": "east", "powered": "false"}}})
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

    def worn(name, weight, lo=0.15, hi=0.7, enchant=0.5):
        e = item(name, weight)
        e["functions"] = [{"function": "minecraft:set_damage", "damage": {"type": "minecraft:uniform", "min": lo, "max": hi}},
                          {"function": "minecraft:enchant_with_levels", "levels": {"type": "minecraft:uniform", "min": 1, "max": 8},
                           "conditions": [{"condition": "minecraft:random_chance", "chance": enchant}]}]
        return e

    armor = []
    for material, weight in (("copper", 50), ("golden", 50), ("chainmail", 20), ("iron", 20), ("diamond", 4), ("netherite", 1)):
        for _, piece, _ in ARMOR_SLOTS:
            armor.append(worn(f"{material}_{piece}", weight, 0.1, 0.6, 0.35))

    return {"type": "minecraft:chest", "pools": [
        {"rolls": 1, "entries": [item("rotten_flesh", 1, 2, 7)]},
        # 12-20 Lonzi: worn-out tools (pickaxes, shears, echo shears, claw) with a weak enchant, rarely diamond / netherite
        chance(0.35, None) | {"entries": [
            worn("stone_pickaxe", 80), worn("iron_pickaxe", 70), worn("shears", 70), worn(f"{NS}:echo_shears", 30), worn(f"{NS}:claw", 25),
            worn("iron_axe", 35), worn("iron_shovel", 35), worn("golden_pickaxe", 25), worn("copper_pickaxe", 35),
            worn("diamond_pickaxe", 8, 0.1, 0.4), worn("netherite_pickaxe", 2, 0.05, 0.3)]},
        # ... and rarer still worn armor: copper / gold, iron / chainmail rarer, diamond / netherite very rarely
        chance(0.18, None) | {"entries": armor},
        chance(0.6, item("poisonous_potato", 1, 1, 3)),
        chance(0.4, item("cobweb", 1, 1, 2)),
        chance(AMBER_CHANCE, item(f"{NS}:amber", 1, 1, 2)),   # 12-21 Lonzi: Amber in 10 % of the dwellings' chests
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
        # 12-21 Lonzi: "kopec gunpowderu", 3-14 a structure - a dwelling has 1-3 such chests / barrels, so 2-7 each
        {"rolls": 1, "entries": [item("gunpowder", 1, 2, 7)]},
    ], "random_sequence": f"{NS}:chests/sculk_dwelling"}


# The vault's chests (VAULT_LAYOUT): what the owner hid - his treasure.
def vault_loot():
    def item(name, weight, lo=1, hi=1):
        e = {"type": "minecraft:item", "name": name if ":" in name else "minecraft:" + name, "weight": weight}
        if (lo, hi) != (1, 1):
            e["functions"] = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]
        return e

    def chance(p, entry):
        return {"rolls": 1, "conditions": [{"condition": "minecraft:random_chance", "chance": p}], "entries": [entry]}

    def gear(name, weight, lo=30, hi=39):
        e = item(name, weight)
        e["functions"] = [{"function": "minecraft:enchant_with_levels", "levels": {"type": "minecraft:uniform", "min": lo, "max": hi}}]
        curses = [] if name == "book" else ["vanishing_curse"] + (["binding_curse"] if name.split("_")[-1] in ("helmet", "chestplate", "leggings", "boots") else [])
        for curse in curses:   # 12-21 Lonzi: more curses in the vault
            e["functions"].append({"function": "minecraft:set_enchantments", "enchantments": {f"minecraft:{curse}": 1}, "add": True,
                                   "conditions": [{"condition": "minecraft:random_chance", "chance": GEAR_CURSE}]})
        return e

    # 12-20 Lonzi (3rd round): "bomby, je to trezor a vzácny" - treasure in every chest, enchanted gear, netherite, Warden armor
    pieces = ("sword", "pickaxe", "axe", "shovel", "helmet", "chestplate", "leggings", "boots")
    return {"type": "minecraft:chest", "pools": [
        {"rolls": 1, "entries": [item("emerald", 3, 6, 20), item("gold_ingot", 2, 6, 16), item("diamond", 1, 2, 6)]},
        {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 5}, "entries": [
            item("diamond", 10, 2, 6), item("netherite_scrap", 6, 1, 3), item("netherite_ingot", 4, 1, 2), item("gold_block", 4),
            item("emerald_block", 3, 1, 2), item("diamond_block", 2), item("golden_apple", 6, 1, 3), item("enchanted_golden_apple", 2),
            item("experience_bottle", 8, 4, 12), item("echo_shard", 6, 3, 8), item("name_tag", 3), item("totem_of_undying", 2),
            item("heart_of_the_sea", 1), item("nautilus_shell", 2, 1, 3), item("amethyst_shard", 4, 4, 12), item("trial_key", 2, 1, 2),
            item("ominous_trial_key", 1)]},
        {"rolls": 1, "conditions": [{"condition": "minecraft:random_chance", "chance": 0.6}],
         "entries": [gear(f"diamond_{p}", 2) for p in pieces] + [gear(f"netherite_{p}", 1) for p in pieces]},
        {"rolls": 1, "conditions": [{"condition": "minecraft:random_chance", "chance": 0.15}],
         "entries": [item(f"{NS}:warden_{p}", 1) for p in pieces]},
        {"rolls": {"type": "minecraft:uniform", "min": 1, "max": 2}, "entries": [gear("book", 1)]},
        chance(0.25, item(f"{NS}:echo_pearl", 1)),
        chance(0.15, item(f"{NS}:warden_heart", 1)),
        chance(0.05, item("elytra", 1)),
        chance(0.004, item("dragon_egg", 1)),   # ~2 % a vault (6 chests)
        chance(AMBER_CHANCE, item(f"{NS}:amber", 1, 1, 2)),
    ], "random_sequence": f"{NS}:chests/sculk_dwelling_vault"}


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
    write_json("loot_table/chests/sculk_dwelling_vault.json", vault_loot())
    print(f"ok: {len(ENTRANCES) * DWELLING_LAYOUTS} dwelling templates")


if __name__ == "__main__":
    write_all()
