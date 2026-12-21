# Generates every data file of the Sculk Realm dimension (v1.1): dimension + type, noise settings,
# biomes, features, the sculk tower structure (NBT template) and its chest loot table.
# Run: python3 tools/worldgen/gen_sculk_realm.py   (vanilla enchantment max levels are read from the Loom-cached jar)
# Change numbers HERE, not in the generated JSON - the next run overwrites them.
import gzip
import json
import os
import random
import re
import struct
import zipfile

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
DATA = os.path.join(ROOT, "src/main/resources/data/wardenheart")
CAPS_JAVA = os.path.join(ROOT, "src/main/java/sk/kormos/wardenway/item/EnchantLevelCaps.java")
MC_JAR = os.environ.get("MC_JAR", "/mnt/c/Users/lonzi/.gradle/caches/fabric-loom/26.2/minecraft-common.jar")
DATA_VERSION = 4903  # world_version of 26.2 (version.json in the jar)

NS = "wardenheart"
REALM = NS + ":sculk_realm"
WASTES = NS + ":sculk_wastes"        # the whole world
CLEARING = NS + ":silent_clearing"   # flat circle around the portal + boss arena (~66 blocks from 0,0)

GROUND_Y = 64        # first air block above flat ground (PocketDimensionSetup.FLOOR_SURFACE_Y must match)
HILL_MATERIAL_Y = 70  # surface above this is a hill -> tuff/calcite instead of sculk

# Tower: 1 per spacing x spacing chunks on average (20 chunks = 320 blocks).
# Rosite is a tiny structure (not a feature) so that /locate structure wardenheart:rosite_vein finds it.
# random_spread 7/2 = about one per 49 chunks (Lonzi: half as often as the first 5/2 = one per 25).
ROSITE_SPACING = 7
ROSITE_SEPARATION = 2
TOWER_SPACING = 20
TOWER_SEPARATION = 8

ENCHANT_SKIP = {"minecraft:binding_curse", "minecraft:vanishing_curse"}


# --- helpers -------------------------------------------------------------------------------------

# Writes a JSON file under data/wardenheart/<rel>.
def write_json(rel, obj):
    if rel.startswith("loot_table/") and mc_version() >= (26, 4):
        obj = loot_26_4(obj)
    path = os.path.join(DATA, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", newline="\n") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


# Minecraft version of this branch (gradle.properties), e.g. (26, 4).
def mc_version():
    with open(os.path.join(ROOT, "gradle.properties")) as f:
        line = next(l for l in f if l.startswith("minecraft_version="))
    return tuple(int(n) for n in line.split("=")[1].strip().split("-")[0].split(".")[:2])


# Loot syntax of 26.4 (12-15; 26.4 silently IGNORES the old keys, e.g. a random_chance pool then always rolls):
# "conditions": [...] -> "condition" (one, or all_of), {"condition": x} -> {"type": x}, "functions": [{"function": x}] -> "modifier": [{"type": x}].
def loot_26_4(node):
    if isinstance(node, list):
        return [loot_26_4(v) for v in node]
    if not isinstance(node, dict):
        return node
    out = {}
    for key, value in node.items():
        if key == "conditions" and isinstance(value, list):
            terms = [loot_26_4(retype(c, "condition")) for c in value]
            out["condition"] = terms[0] if len(terms) == 1 else {"type": "minecraft:all_of", "terms": terms}
        elif key == "functions" and isinstance(value, list):
            out["modifier"] = [loot_26_4(retype(f, "function")) for f in value]
        else:
            out[key] = loot_26_4(value)
    return out


# {"<kind_key>": x, ...} -> {"type": x, ...}
def retype(node, kind_key):
    node = dict(node)
    return {"type": node.pop(kind_key), **node}


# A processor rule's output block: 26.4 wants just the id ("minecraft:air"), 26.2 a state {"Name": ...}.
def output_state(name):
    return "minecraft:" + name if mc_version() >= (26, 4) else {"Name": "minecraft:" + name}


# Shorthand for a block state {"Name": ..., "Properties": ...}.
def state(name, **props):
    s = {"Name": "minecraft:" + name}
    if props:
        s["Properties"] = {k: str(v).lower() for k, v in props.items()}
    return s


# Shorthand for a 2D noise density function (y_scale 0 -> same value at every height).
def noise2d(name, xz_scale=1.0):
    return {"type": "minecraft:noise", "noise": f"{NS}:sculk_realm/{name}", "xz_scale": xz_scale, "y_scale": 0.0}


# --- dimension -----------------------------------------------------------------------------------

# Dark dimension type: no skylight, no ambient light -> pitch black without torches or night vision.
# Fog + sky must be pure black: night vision rescales the fog color to full brightness (any dark blue
# turned into a bright blue sky with the Warden Helmet on), black stays black.
def dimension_type():
    return {
        "ambient_light": 0.0,
        "attributes": {
            "minecraft:visual/sky_color": "#000000",
            "minecraft:visual/fog_color": "#000000",
            "minecraft:visual/ambient_light_color": "#06121a",
            "minecraft:audio/background_music": {"default": {"max_delay": 24000, "min_delay": 6000, "sound": "minecraft:music.overworld.deep_dark"}},
            "minecraft:audio/ambient_sounds": {"mood": {"block_search_extent": 8, "offset": 2.0, "sound": "minecraft:ambient.cave", "tick_delay": 3000}},
            "minecraft:gameplay/bed_rule": {"can_set_spawn": "never", "can_sleep": "never", "explodes": True},
            "minecraft:gameplay/respawn_anchor_works": False,
            "minecraft:gameplay/can_start_raid": False,
            "minecraft:gameplay/monsters_burn": False,
        },
        "coordinate_scale": 1.0,
        "has_ceiling": False,
        "has_ender_dragon_fight": False,
        "has_fixed_time": True,
        "has_skylight": False,
        "height": 256,
        "infiniburn": "#minecraft:infiniburn_overworld",
        "logical_height": 256,
        "min_y": 0,
        "monster_spawn_block_light_limit": 0,
        "monster_spawn_light_level": 0,
        "skybox": "none",
    }


# Two biomes picked by the router's "temperature" = clearing mask (1 near 0,0, 0 far away).
def dimension():
    other = {"humidity": 0.0, "continentalness": 0.0, "erosion": 0.0, "depth": 0.0, "weirdness": 0.0, "offset": 0.0}
    return {
        "type": f"{NS}:sculk_realm",
        "generator": {
            "type": "minecraft:noise",
            "settings": REALM,
            "biome_source": {
                "type": "minecraft:multi_noise",
                "biomes": [
                    {"biome": WASTES, "parameters": dict(other, temperature=[-1.0, 0.5])},
                    {"biome": CLEARING, "parameters": dict(other, temperature=[0.5, 1.0])},
                ],
            },
        },
    }


# --- terrain -------------------------------------------------------------------------------------

# 1 within ~66 blocks of 0,0, fading to 0 at ~118 blocks. end_islands is vanilla's only
# distance-from-origin function: (clamp(100 - dist, -100, 80) - 8) / 128 near the center.
def clearing_mask():
    return {
        "type": "minecraft:clamp",
        "input": {
            "type": "minecraft:mul",
            "argument1": 2.5,
            "argument2": {"type": "minecraft:add", "argument1": 0.2, "argument2": {"type": "minecraft:cache_2d", "argument": {"type": "minecraft:end_islands"}}},
        },
        "min": 0.0,
        "max": 1.0,
    }


# Height variation (density units, 1 block = 1/32): gentle rolling ground, rare big hills, small bumps.
def terrain_variation():
    rolling = {"type": "minecraft:mul", "argument1": 0.18, "argument2": noise2d("rolling")}
    hills = {
        "type": "minecraft:mul",
        "argument1": 1.8,
        "argument2": {"type": "minecraft:max", "argument1": 0.0, "argument2": {"type": "minecraft:add", "argument1": -0.12, "argument2": noise2d("hills")}},
    }
    bumps = {"type": "minecraft:mul", "argument1": 0.04, "argument2": {"type": "minecraft:noise", "noise": f"{NS}:sculk_realm/bumps", "xz_scale": 1.0, "y_scale": 1.0}}
    return {"type": "minecraft:add", "argument1": rolling, "argument2": {"type": "minecraft:add", "argument1": hills, "argument2": bumps}}


# Solid below GROUND_Y (gradient crosses 0 exactly there), plus variation scaled by (1 - clearing mask).
# Measured in-game (SculkRealmTest height survey): ~65 % of columns at y 60-67, hills up to ~110.
def final_density():
    # Over the WHOLE world height (slope 1/32 per block, 0 at GROUND_Y). A short clamped gradient (v1.1 first
    # try: -1 above y=96) let tall hills stay solid all the way up -> pillars to the build limit.
    gradient = {"type": "minecraft:y_clamped_gradient", "from_y": 0, "to_y": 256, "from_value": GROUND_Y / 32, "to_value": (GROUND_Y - 256) / 32}
    outside = {"type": "minecraft:add", "argument1": 1.0, "argument2": {"type": "minecraft:mul", "argument1": -1.0, "argument2": f"{NS}:sculk_realm/clearing_mask"}}
    return {
        "type": "minecraft:interpolated",
        "argument": {"type": "minecraft:add", "argument1": gradient, "argument2": {"type": "minecraft:mul", "argument1": outside, "argument2": terrain_variation()}},
    }


# Surface: bedrock floor, tuff/calcite hills, sculk ground (a few blocks deep), deepslate below.
def surface_rule():
    def block(s):
        return {"type": "minecraft:block", "result_state": s}

    def cond(if_true, then_run):
        return {"type": "minecraft:condition", "if_true": if_true, "then_run": then_run}

    surface_layer = {"type": "minecraft:stone_depth", "add_surface_depth": True, "offset": 0, "secondary_depth_range": 0, "surface_type": "floor"}
    on_hill = {"type": "minecraft:y_above", "add_stone_depth": False, "anchor": {"absolute": HILL_MATERIAL_Y}, "surface_depth_multiplier": 0}
    calcite_band = {"type": "minecraft:noise_threshold", "noise": f"{NS}:sculk_realm/calcite", "min_threshold": 0.35, "max_threshold": 1.0}
    return {
        "type": "minecraft:sequence",
        "sequence": [
            cond({"type": "minecraft:vertical_gradient", "random_name": f"{NS}:bedrock_floor", "true_at_and_below": {"above_bottom": 0}, "false_at_and_above": {"above_bottom": 5}}, block(state("bedrock"))),
            cond(surface_layer, {
                "type": "minecraft:sequence",
                "sequence": [
                    cond(on_hill, {"type": "minecraft:sequence", "sequence": [cond(calcite_band, block(state("calcite"))), block(state("tuff"))]}),
                    block(state("sculk")),
                ],
            }),
        ],
    }


def noise_settings():
    zero = 0.0
    return {
        "aquifers_enabled": False,
        "default_block": state("deepslate", axis="y"),
        "default_fluid": state("air"),
        "disable_mob_generation": True,
        "legacy_random_source": False,
        "noise": {"height": 256, "min_y": 0, "size_horizontal": 2, "size_vertical": 1},
        "noise_router": {
            "barrier": zero, "continents": zero, "depth": zero, "erosion": zero,
            "final_density": final_density(),
            "fluid_level_floodedness": zero, "fluid_level_spread": zero, "lava": zero,
            "preliminary_surface_level": float(GROUND_Y),
            "ridges": zero,
            "temperature": f"{NS}:sculk_realm/clearing_mask",
            "vegetation": zero, "vein_gap": zero, "vein_ridged": zero, "vein_toggle": zero,
        },
        "ore_veins_enabled": False,
        "sea_level": 0,
        "spawn_target": [],
        "surface_rule": surface_rule(),
    }


NOISES = {
    "rolling": {"firstOctave": -7, "amplitudes": [1.0, 1.0]},
    "hills": {"firstOctave": -8, "amplitudes": [1.0, 0.5, 0.25]},
    "bumps": {"firstOctave": -4, "amplitudes": [1.0, 0.5]},
    "calcite": {"firstOctave": -6, "amplitudes": [1.0, 1.0]},
}


# --- features ------------------------------------------------------------------------------------

def rarity(chance):
    return {"type": "minecraft:rarity_filter", "chance": chance}


IN_SQUARE = {"type": "minecraft:in_square"}
SURFACE = {"type": "minecraft:heightmap", "heightmap": "WORLD_SURFACE_WG"}
BIOME = {"type": "minecraft:biome"}


# Only on top of the given blocks (checked one block below the feature's origin).
def standing_on(*blocks):
    return {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:matching_blocks", "offset": [0, -1, 0], "blocks": ["minecraft:" + b for b in blocks]}}


# Returns {name: (configured, placed)}; the order of names = order inside the biome's feature step.
def features():
    f = {}

    # "Ponds": flat disks of another block sunk into the sculk ground, 2 blocks deep.
    def pond(block, radius_max, chance):
        configured = {"type": "minecraft:disk", "config": {
            "half_height": 2,
            "radius": {"type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": radius_max},
            "state_provider": {"type": "minecraft:simple_state_provider", "state": state(block)},
            "target": {"type": "minecraft:matching_blocks", "blocks": ["minecraft:sculk", "minecraft:deepslate"]},
        }}
        placed = [rarity(chance), IN_SQUARE, SURFACE, BIOME]
        return configured, placed

    f["cobblestone_pond"] = pond("cobblestone", 6, 4)
    f["cobbled_deepslate_pond"] = pond("cobbled_deepslate", 4, 9)

    # Boulders: 3 small blobs next to each other = one lumpy rock.
    def boulder(block, chance):
        configured = {"type": "minecraft:block_blob", "config": {
            "state": state(block),
            "can_place_on": {"type": "minecraft:matching_blocks", "blocks": ["minecraft:sculk", "minecraft:tuff", "minecraft:calcite", "minecraft:cobblestone"]},
        }}
        spread = {"type": "minecraft:random_offset", "xz_spread": {"type": "minecraft:uniform", "min_inclusive": -2, "max_inclusive": 2}, "y_spread": 0}
        placed = [rarity(chance), IN_SQUARE, {"type": "minecraft:count", "count": 3}, spread, SURFACE, BIOME]
        return configured, placed

    f["tuff_boulder"] = boulder("tuff", 5)
    f["deepslate_boulder"] = boulder("cobbled_deepslate", 8)

    # Lone birch trees - white bark against the dark sculk. Moss under the trunk instead of dirt.
    birch = {"type": "minecraft:tree", "config": {
        "below_trunk_provider": {"type": "minecraft:rule_based_state_provider", "rules": [
            {"if_true": {"type": "minecraft:true"}, "then": {"type": "minecraft:simple_state_provider", "state": state("moss_block")}}]},
        "decorators": [],
        "foliage_placer": {"type": "minecraft:blob_foliage_placer", "height": 3, "offset": 0, "radius": 2},
        "foliage_provider": {"type": "minecraft:simple_state_provider", "state": state("birch_leaves", distance=7, persistent=False, waterlogged=False)},
        "ignore_vines": True,
        "minimum_size": {"type": "minecraft:two_layers_feature_size"},
        "trunk_placer": {"type": "minecraft:straight_trunk_placer", "base_height": 5, "height_rand_a": 3, "height_rand_b": 0},
        "trunk_provider": {"type": "minecraft:simple_state_provider", "state": state("birch_log", axis="y")},
    }}
    f["lone_birch"] = (birch, [rarity(14), IN_SQUARE, SURFACE, standing_on("sculk"), BIOME])

    # Sculk bits on the ground: sensors (click when you walk by), rare shriekers, catalysts.
    def single(block, chance, **props):
        configured = {"type": "minecraft:simple_block", "config": {"to_place": {"type": "minecraft:simple_state_provider", "state": state(block, **props)}}}
        return configured, [rarity(chance), IN_SQUARE, SURFACE, standing_on("sculk"), BIOME]

    f["sculk_sensor"] = single("sculk_sensor", 2)
    f["sculk_shrieker"] = single("sculk_shrieker", 10)
    f["sculk_catalyst"] = single("sculk_catalyst", 6)
    return f


LOCAL_MODIFICATIONS = ["cobblestone_pond", "cobbled_deepslate_pond", "tuff_boulder", "deepslate_boulder"]
VEGETAL = ["lone_birch", "sculk_catalyst", "sculk_sensor", "sculk_shrieker"]
VANILLA_ORES = ["minecraft:ore_coal_lower", "minecraft:ore_iron_middle", "minecraft:ore_iron_small", "minecraft:ore_gold_lower",
                "minecraft:ore_redstone_lower", "minecraft:ore_diamond", "minecraft:ore_diamond_large", "minecraft:ore_lapis", "minecraft:ore_copper"]


def biome(with_features):
    steps = [[] for _ in range(11)]
    if with_features:
        steps[2] = [f"{NS}:sculk_realm/{n}" for n in LOCAL_MODIFICATIONS]
        steps[6] = list(VANILLA_ORES)
        steps[7] = ["minecraft:sculk_vein"]
        steps[9] = [f"{NS}:sculk_realm/{n}" for n in VEGETAL]
    spawners = {k: [] for k in ["ambient", "axolotls", "creature", "misc", "monster", "underground_water_creature", "water_ambient", "water_creature"]}
    if with_features:  # no monsters on purpose (Lonzi), only wild Sculk Wisps; extra rarity in ModEntities.canWispSpawn
        spawners["creature"] = [{"type": f"{NS}:sculk_wisp", "weight": 1, "minCount": 2, "maxCount": 3}]
    return {
        "attributes": {
            "minecraft:visual/sky_color": "#000000",
            "minecraft:visual/fog_color": "#000000",
            "minecraft:visual/ambient_particles": [{"particle": {"type": "minecraft:sculk_soul"}, "probability": 0.0008}],
        },
        "carvers": ["minecraft:cave"] if with_features else [],
        "downfall": 0.0,
        "effects": {"water_color": "#1d3a44"},
        "features": steps,
        "has_precipitation": False,
        "spawn_costs": {},
        "spawners": spawners,
        "temperature": 0.5,
    }


# --- tower structure -----------------------------------------------------------------------------

# Wrappers for NBT types a plain python value can't tell apart (container Slot is a byte, entity Pos doubles, block_pos an int array).
class Byte(int):
    pass


class Double(float):
    pass


class IntArray(list):
    pass


# Minimal NBT writer: python values -> tagged binary. Ints are TAG_Int, lists of dicts TAG_List of compounds.
def nbt_payload(value):
    if isinstance(value, (bool, Byte)):
        return 1, struct.pack(">b", int(value))
    if isinstance(value, (Double, float)):
        return 6, struct.pack(">d", value)
    if isinstance(value, IntArray):
        return 11, struct.pack(">i", len(value)) + b"".join(struct.pack(">i", v) for v in value)
    if isinstance(value, int):
        return 3, struct.pack(">i", value)
    if isinstance(value, str):
        raw = value.encode("utf-8")
        return 8, struct.pack(">H", len(raw)) + raw
    if isinstance(value, dict):
        out = b""
        for key, v in value.items():
            tag, payload = nbt_payload(v)
            k = key.encode("utf-8")
            out += struct.pack(">bH", tag, len(k)) + k + payload
        return 10, out + b"\x00"
    if isinstance(value, list):
        if not value:
            return 9, struct.pack(">bi", 0, 0)
        parts = [nbt_payload(v) for v in value]
        return 9, struct.pack(">bi", parts[0][0], len(parts)) + b"".join(p for _, p in parts)
    raise TypeError(value)


def write_nbt(rel, root):
    path = os.path.join(DATA, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    tag, payload = nbt_payload(root)
    with gzip.open(path, "wb") as f:
        f.write(struct.pack(">bH", tag, 0) + payload)


TOWER_W = 9          # footprint 9x9, corners cut -> octagon
TOWER_FLOORS = [0, 8, 16]
TOWER_ROOF = 22
TOWER_H = TOWER_ROOF + 2


# True if (x, z) is inside the octagon footprint (corners cut by 2).
def in_octagon(x, z):
    a, b = min(x, TOWER_W - 1 - x), min(z, TOWER_W - 1 - z)
    return a + b >= 2


# True if (x, z) is on the octagon's outer ring.
def on_wall(x, z):
    if not in_octagon(x, z):
        return False
    return any(not in_octagon(x + dx, z + dz) or not (0 <= x + dx < TOWER_W and 0 <= z + dz < TOWER_W)
               for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)))


# Builds the tower as {(x, y, z): (state, nbt or None)}. Ancient City palette: deepslate bricks/tiles,
# polished deepslate trim, chiseled bands, soul lanterns. Ladder on the north wall to the top room with the chest.
def build_tower(seed=7):
    rnd = random.Random(seed)
    blocks = {}
    mid = TOWER_W // 2

    def put(x, y, z, s, nbt=None):
        blocks[(x, y, z)] = (s, nbt)

    for y in range(TOWER_H):
        for x in range(TOWER_W):
            for z in range(TOWER_W):
                if not in_octagon(x, z):
                    continue
                if y in TOWER_FLOORS or y == TOWER_ROOF:
                    hole = (x, z) == (mid, 1) and y not in (0, TOWER_ROOF)  # ladder shaft
                    if hole:
                        put(x, y, z, state("air"))
                    elif on_wall(x, z):
                        put(x, y, z, state("polished_deepslate"))
                    else:
                        put(x, y, z, state("deepslate_tiles") if rnd.random() > 0.08 else state("sculk"))
                elif y < TOWER_ROOF and on_wall(x, z):
                    window = (x == mid or z == mid) and (y % 8) in (4, 5) and y > 1
                    door = z == TOWER_W - 1 and x == mid and y in (1, 2)
                    if window or door:
                        put(x, y, z, state("air"))
                    elif y % 8 == 7:
                        put(x, y, z, state("chiseled_deepslate"))
                    else:
                        put(x, y, z, state("deepslate_bricks"))
                elif y < TOWER_ROOF:
                    put(x, y, z, state("air"))
                elif y == TOWER_ROOF + 1 and on_wall(x, z) and (x + z) % 2 == 0:
                    put(x, y, z, state("deepslate_brick_wall", east="none", north="none", south="none", west="none", up=True, waterlogged=False))

    # Ladder up the north wall (on the inner face, facing south) from the ground to the top room.
    for y in range(1, TOWER_FLOORS[-1] + 1):
        put(mid, y, 1, state("ladder", facing="south", waterlogged=False))

    # Soul lanterns hanging under each ceiling.
    for ceiling in TOWER_FLOORS[1:] + [TOWER_ROOF]:
        put(mid, ceiling - 1, mid, state("soul_lantern", hanging=True, waterlogged=False))

    # Top room: the chest (always exactly one), candles, a little sculk.
    top = TOWER_FLOORS[-1] + 1
    put(mid, top, mid + 1, state("chest", facing="south", type="single", waterlogged=False),
        {"id": "minecraft:chest", "LootTable": f"{NS}:chests/sculk_tower"})
    put(mid - 2, top, mid + 1, state("gray_candle", candles=3, lit=False, waterlogged=False))
    put(mid + 2, top, mid - 1, state("gray_candle", candles=2, lit=False, waterlogged=False))
    put(mid - 2, top, mid - 1, state("sculk_sensor"))

    # Middle floor: cobwebs and a skull, someone didn't make it.
    m = TOWER_FLOORS[1] + 1
    put(mid + 2, m, mid + 2, state("cobweb"))
    put(mid - 2, m + 5, mid - 2, state("cobweb"))
    put(mid + 1, m, mid - 2, state("skeleton_skull", rotation=3))

    # Ground floor: stair step at the door.
    put(mid, 0, TOWER_W - 1, state("polished_deepslate"))
    return blocks


def tower_nbt():
    blocks = build_tower()
    palette, index = [], {}
    entries = []
    for (x, y, z), (s, nbt) in sorted(blocks.items(), key=lambda kv: (kv[0][1], kv[0][2], kv[0][0])):
        key = json.dumps(s, sort_keys=True)
        if key not in index:
            index[key] = len(palette)
            palette.append(s)
        e = {"pos": [x, y, z], "state": index[key]}
        if nbt:
            e["nbt"] = nbt
        entries.append(e)
    return {"DataVersion": DATA_VERSION, "size": [TOWER_W, TOWER_H, TOWER_W], "palette": palette, "blocks": entries, "entities": []}


def tower_structure():
    return {
        "type": "minecraft:jigsaw",
        "biomes": f"#{NS}:has_structure/sculk_tower",
        "max_distance_from_center": 80,
        "project_start_to_heightmap": "WORLD_SURFACE_WG",
        "size": 1,
        "spawn_overrides": {},
        "start_height": {"absolute": -1},
        "start_pool": f"{NS}:sculk_tower/start",
        "step": "surface_structures",
        "terrain_adaptation": "beard_thin",
        "use_expansion_hack": False,
    }


def tower_pool():
    return {
        "fallback": "minecraft:empty",
        "elements": [{
            "weight": 1,
            "element": {"element_type": "minecraft:single_pool_element", "location": f"{NS}:sculk_tower/tower",
                        "processors": "minecraft:ancient_city_generic_degradation", "projection": "rigid"},
        }],
    }


def tower_structure_set():
    return {
        "placement": {"type": "minecraft:random_spread", "salt": 191846203, "separation": TOWER_SEPARATION, "spacing": TOWER_SPACING},
        "structures": [{"structure": f"{NS}:sculk_tower", "weight": 1}],
    }


# --- colossus remains (v1.5.1 Lonzi) ------------------------------------------------------------------
# A long-dead Colossus lying in the wastes: spine, ribs (some broken), skull with quartz teeth and end-rod horns, arm bones,
# pelvis, bleached white carpet around - and a chest inside the skull. 10x rarer than the towers: spacing 63 = 20 * sqrt(10).
REMAINS_SPACING = 63
REMAINS_SEPARATION = 24
REMAINS_L, REMAINS_W, REMAINS_H = 23, 15, 12
REMAINS_CHEST_CHANCE = 0.4  # v1.5.2 Lonzi: not always a chest - now and then, like a shipwreck's (processor_list/colossus_remains)


def build_remains(seed=11):
    rnd = random.Random(seed)
    blocks = {}
    mid = REMAINS_W // 2

    def put(x, y, z, s, nbt=None):
        if 0 <= x < REMAINS_L and 0 <= y < REMAINS_H and 0 <= z < REMAINS_W:
            blocks[(x, y, z)] = (s, nbt)

    bone = lambda axis: state("bone_block", axis=axis)
    for x in range(4, 20):                                   # spine, half sunk into the ground
        put(x, 0, mid, bone("x"))
        if x % 3 == 0 and x < 17:
            put(x, 1, mid, state("end_rod", facing="up"))    # spikes along the back
    for i, x in enumerate((7, 9, 11, 13, 15, 17)):          # ribs: out, up and back in over the spine
        for side in (-1, 1):
            if rnd.random() < 0.18:
                continue                                     # this one is gone
            broken = rnd.random() < 0.35
            path = [(1, 1), (2, 1), (3, 2), (4, 3), (4, 4), (4, 5), (3, 6), (2, 7)]
            for n, (dz, y) in enumerate(path[:5 if broken else len(path)]):
                axis = "z" if y <= 1 or n >= 6 else "y"
                put(x, y, mid + side * dz, bone(axis))
    for x in range(0, 4):                                    # skull: a hollow box with eye holes
        for y in range(0, 5):
            for z in range(mid - 2, mid + 3):
                shell = x in (0, 3) or y in (0, 4) or z in (mid - 2, mid + 2)
                eye = x == 0 and y == 3 and z in (mid - 1, mid + 1)
                if shell and not eye:
                    put(x, y, z, state("bone_block", axis="y"))
    for z in range(mid - 2, mid + 3, 2):
        put(0, 1, z, state("quartz_block"))                  # teeth along the jaw
    put(0, 2, mid, state("quartz_pillar", axis="x"))
    # v1.5.2 Lonzi: the Colossus' own horns (gen_colossus.py): out of the side of the head, then bending up and outward,
    # the tip leaning back in - the right one broken off, as on the living Colossus
    horn = [(3, 3, "z"), (4, 3, "z"), (5, 4, "y"), (5, 5, "y"), (6, 6, "y"), (6, 7, "y"), (6, 8, "y"), (5, 9, "y"), (5, 10, "y")]
    for side in (-1, 1):
        length = len(horn) if side < 0 else 6                # the right horn is a stump
        for dz, y, axis in horn[:length]:
            for x in (1, 2):
                if dz <= 4 or x == 1:                         # thick at the root, one block thin further up
                    put(x, y, mid + side * dz, bone(axis))
        if side < 0:
            put(1, 11, mid + side * 5, state("end_rod", facing="up"))
    put(2, 1, mid, state("chest", facing="west"), {"id": "minecraft:chest", "LootTable": f"{NS}:chests/colossus_remains"})
    for side in (-1, 1):                                     # the arms, thrown out beside the ribs
        z = mid + side * 5
        for x in range(6, 13):
            put(x, 0, z + side * (1 if x > 9 else 0), bone("x"))
        put(13, 0, z + side, state("bone_block", axis="y"))
    for x in range(19, 22):                                  # pelvis
        for z in range(mid - 2, mid + 3):
            if abs(z - mid) != 1 or x == 20:
                put(x, 0, z, bone("z"))
    put(20, 1, mid - 2, state("quartz_block"))
    put(20, 1, mid + 2, state("quartz_block"))
    for _ in range(40):                                      # bleached patches on the ground
        x, z = rnd.randrange(REMAINS_L), rnd.randrange(REMAINS_W)
        if (x, 0, z) not in blocks and (x, 1, z) not in blocks:
            put(x, 1, z, state("white_carpet"))
    return blocks


def remains_nbt():
    blocks = build_remains()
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
    return {"DataVersion": DATA_VERSION, "size": [REMAINS_L, REMAINS_H, REMAINS_W], "palette": palette, "blocks": entries, "entities": []}


def remains_structure():
    return {
        "type": "minecraft:jigsaw",
        "biomes": f"#{NS}:has_structure/colossus_remains",
        "max_distance_from_center": 80,
        "project_start_to_heightmap": "WORLD_SURFACE_WG",
        "size": 1,
        "spawn_overrides": {},
        "start_height": {"absolute": -1},  # the spine and the pelvis lie half sunk in the sculk
        "start_pool": f"{NS}:colossus_remains/start",
        "step": "surface_structures",
        "terrain_adaptation": "beard_thin",
        "use_expansion_hack": False,
    }


def remains_pool():
    return {"fallback": "minecraft:empty", "elements": [{"weight": 1, "element": {
        "element_type": "minecraft:single_pool_element", "location": f"{NS}:colossus_remains/remains",
        "processors": f"{NS}:colossus_remains", "projection": "rigid"}}]}


# The chest in the skull is there only REMAINS_CHEST_CHANCE of the time.
def remains_processors():
    return {"processors": [{"processor_type": "minecraft:rule", "rules": [{
        "input_predicate": {"predicate_type": "minecraft:random_block_match", "block": "minecraft:chest", "probability": 1.0 - REMAINS_CHEST_CHANCE},
        "location_predicate": {"predicate_type": "minecraft:always_true"},
        "output_state": output_state("air")}]}]}


def remains_structure_set():
    return {
        "placement": {"type": "minecraft:random_spread", "salt": 552019877, "separation": REMAINS_SEPARATION, "spacing": REMAINS_SPACING},
        "structures": [{"structure": f"{NS}:colossus_remains", "weight": 1}],
    }


# Echo shards and bones mostly, sometimes sculk or an enchanted book, rarely a Warden Heart.
def remains_loot():
    def item(name, weight, lo=1, hi=1, extra=None):
        e = {"type": "minecraft:item", "name": name, "weight": weight}
        f = [] if lo == hi == 1 else [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]
        if extra:
            f.append(extra)
        if f:
            e["functions"] = f
        return e
    return {"type": "minecraft:chest", "pools": [
        {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 5}, "entries": [
            item("minecraft:echo_shard", 25, 2, 5), item("minecraft:bone", 25, 4, 12), item("minecraft:bone_block", 10, 1, 3),
            item("minecraft:experience_bottle", 12, 2, 5), item("minecraft:sculk", 12, 4, 10), item("minecraft:sculk_catalyst", 6),
            item("minecraft:book", 8, 1, 1, {"function": "minecraft:enchant_randomly"})]},
        {"rolls": 1, "entries": [{"type": "minecraft:empty", "weight": 95}, item(f"{NS}:warden_heart", 5)]}]}


# --- rosite vein structure ----------------------------------------------------------------------

# Rosite: always exactly ONE pink ore block (Lonzi), 1-3 blocks under the top block - the template's y 0..2 is
# picked at random. Blocks not listed in a template are left as they are, so only the ore is placed.
# The template is 1 block wide: the game reads the surface height in the template's middle column, so it must be the ore's column
# (2x3x2 read the next column over and the ore landed up to 5 under the top on bumpy sculk).
ROSITE_VEINS = {
    "deep": ([(0, 0, 0)], 1),
    "middle": ([(0, 1, 0)], 1),
    "high": ([(0, 2, 0)], 1),
}


def rosite_vein_nbt(cells):
    return {"DataVersion": DATA_VERSION, "size": [1, 3, 1], "palette": [{"Name": f"{NS}:rosite_ore"}],
            "blocks": [{"pos": list(c), "state": 0} for c in cells], "entities": []}


def rosite_structure():
    return {
        "type": "minecraft:jigsaw",
        "biomes": f"#{NS}:has_structure/rosite_vein",
        "max_distance_from_center": 16,
        "project_start_to_heightmap": "OCEAN_FLOOR_WG",   # height = top solid block + 1
        "size": 1,
        "spawn_overrides": {},
        "start_height": {"absolute": -3},                   # template y 0..2 = 3..1 blocks under the top block (the game itself moves a jigsaw start 1 down)
        "start_pool": f"{NS}:rosite_vein/start",
        "step": "underground_ores",
        "terrain_adaptation": "none",
        "use_expansion_hack": False,
    }


def rosite_pool():
    return {
        "fallback": "minecraft:empty",
        "elements": [{"weight": weight, "element": {"element_type": "minecraft:single_pool_element", "location": f"{NS}:rosite_vein/{name}",
                                                     "processors": "minecraft:empty", "projection": "rigid"}}
                     for name, (_, weight) in ROSITE_VEINS.items()],
    }


def rosite_structure_set():
    return {
        "placement": {"type": "minecraft:random_spread", "salt": 734190265, "separation": ROSITE_SEPARATION, "spacing": ROSITE_SPACING},
        "structures": [{"structure": f"{NS}:rosite_vein", "weight": 1}],
    }


# --- loot ----------------------------------------------------------------------------------------

# Vanilla max level of every enchantment, read from the jar's data/minecraft/enchantment/*.json.
def vanilla_enchant_max_levels(jar_path):
    levels = {}
    with zipfile.ZipFile(jar_path) as jar:
        for name in jar.namelist():
            m = re.fullmatch(r"data/minecraft/enchantment/([a-z_]+)\.json", name)
            if m:
                levels["minecraft:" + m.group(1)] = json.loads(jar.read(name))["max_level"]
    return levels


# Our raised caps from EnchantLevelCaps.java (Enchantments.FORTUNE, 5 -> minecraft:fortune: 5).
def raised_caps(java_path):
    text = open(java_path).read()
    return {"minecraft:" + k.lower(): int(v) for k, v in re.findall(r"Enchantments\.([A-Z_]+),\s*(\d+)", text)}


def count(lo, hi):
    return {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}


def item(name, weight, lo, hi):
    return {"type": "minecraft:item", "name": "minecraft:" + name, "weight": weight, "functions": [count(lo, hi)]}


# Chest loot of the plain Sculk Towers. 12-20 Lonzi (3rd round, his list; counts and chances mine): a ruin's chest - always a few
# echo shards and max-level books (our raised caps weigh double), then junk: rotten flesh, bones, seeds, diorite, andesite and
# bottles o' enchanting; sculk, cobwebs, a Warden Heart, a netherite ingot. Later the same day: chances and amounts 2x.
def tower_loot(max_levels, caps):
    books = [{"type": "minecraft:item", "name": "minecraft:book", "weight": 2 if ench in caps else 1,
              "functions": [{"function": "minecraft:set_enchantments", "enchantments": {ench: caps.get(ench, top)}}]}
             for ench, top in sorted(max_levels.items()) if ench not in ENCHANT_SKIP]

    def rare(name, chance):
        return {"rolls": 1, "bonus_rolls": 0.0, "conditions": [{"condition": "minecraft:random_chance", "chance": chance}],
                "entries": [{"type": "minecraft:item", "name": name}]}
    # 12-20 Lonzi (3rd round, later): chances and amounts 2x
    return {
        "type": "minecraft:chest",
        "pools": [
            {"rolls": 1, "bonus_rolls": 0.0, "entries": [item("echo_shard", 1, 2, 8)]},
            {"rolls": {"type": "minecraft:uniform", "min": 2, "max": 4}, "bonus_rolls": 0.0, "entries": books},
            {"rolls": {"type": "minecraft:uniform", "min": 4, "max": 8}, "bonus_rolls": 0.0, "entries": [
                item("rotten_flesh", 25, 4, 12), item("bone", 25, 4, 12), item("diorite", 15, 4, 16), item("andesite", 15, 4, 16),
                item("experience_bottle", 12, 2, 8), item("wheat_seeds", 8, 4, 10), item("beetroot_seeds", 4, 2, 8),
                item("pumpkin_seeds", 4, 2, 6), item("melon_seeds", 4, 2, 6)]},
            {"rolls": {"type": "minecraft:uniform", "min": 2, "max": 6}, "bonus_rolls": 0.0,
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.6}], "entries": [item("sculk", 1, 2, 12)]},
            {"rolls": 1, "bonus_rolls": 0.0,
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.6}], "entries": [item("cobweb", 1, 2, 4)]},
            rare(f"{NS}:warden_heart", 0.06),
            rare("minecraft:netherite_ingot", 0.04),
            # 12-21 Lonzi: Amber in 20 % of the Sculk Towers' chests
            {"rolls": 1, "bonus_rolls": 0.0, "conditions": [{"condition": "minecraft:random_chance", "chance": 0.2}],
             "entries": [{"type": "minecraft:item", "name": f"{NS}:amber", "functions": [count(1, 2)]}]},
            # 12-21 Lonzi: "kopec gunpowderu", 3-14 a structure (one chest a tower)
            {"rolls": 1, "bonus_rolls": 0.0, "entries": [{"type": "minecraft:item", "name": "minecraft:gunpowder", "functions": [count(3, 14)]}]},
        ],
        "random_sequence": f"{NS}:chests/sculk_tower",
    }


# --- main ----------------------------------------------------------------------------------------

def write_remains():
    write_nbt("structure/colossus_remains/remains.nbt", remains_nbt())
    write_json("worldgen/structure/colossus_remains.json", remains_structure())
    write_json("worldgen/template_pool/colossus_remains/start.json", remains_pool())
    write_json("worldgen/processor_list/colossus_remains.json", remains_processors())
    write_json("worldgen/structure_set/colossus_remains.json", remains_structure_set())
    write_json("tags/worldgen/biome/has_structure/colossus_remains.json", {"values": [WASTES]})
    write_json("loot_table/chests/colossus_remains.json", remains_loot())


def main():
    write_json("dimension_type/sculk_realm.json", dimension_type())
    write_json("dimension/sculk_realm.json", dimension())
    write_json("worldgen/noise_settings/sculk_realm.json", noise_settings())
    write_json("worldgen/density_function/sculk_realm/clearing_mask.json", clearing_mask())
    for name, params in NOISES.items():
        write_json(f"worldgen/noise/sculk_realm/{name}.json", params)
    write_json("worldgen/biome/sculk_wastes.json", biome(True))
    write_json("worldgen/biome/silent_clearing.json", biome(False))
    for name, (configured, placed) in features().items():
        write_json(f"worldgen/configured_feature/sculk_realm/{name}.json", configured)
        write_json(f"worldgen/placed_feature/sculk_realm/{name}.json", {"feature": f"{NS}:sculk_realm/{name}", "placement": placed})

    write_nbt("structure/sculk_tower/tower.nbt", tower_nbt())
    write_json("worldgen/structure/sculk_tower.json", tower_structure())
    write_json("worldgen/template_pool/sculk_tower/start.json", tower_pool())
    write_json("worldgen/structure_set/sculk_tower.json", tower_structure_set())
    write_json("tags/worldgen/biome/has_structure/sculk_tower.json", {"values": [WASTES]})
    write_remains()
    for name, (cells, _) in ROSITE_VEINS.items():
        write_nbt(f"structure/rosite_vein/{name}.nbt", rosite_vein_nbt(cells))
    write_json("worldgen/structure/rosite_vein.json", rosite_structure())
    write_json("worldgen/template_pool/rosite_vein/start.json", rosite_pool())
    write_json("worldgen/structure_set/rosite_vein.json", rosite_structure_set())
    write_json("tags/worldgen/biome/has_structure/rosite_vein.json", {"values": [WASTES]})

    max_levels = vanilla_enchant_max_levels(MC_JAR)
    caps = raised_caps(CAPS_JAVA)
    write_json("loot_table/chests/sculk_tower.json", tower_loot(max_levels, caps))
    import gen_dwellings  # 12-15: underground dwellings (own file, it uses the helpers above)
    gen_dwellings.write_all()
    import gen_battle_tower  # 12-15: Battle Tower with the Sculk Tyrant (own file)
    gen_battle_tower.write_all()
    print(f"ok: {len(max_levels) - len(ENCHANT_SKIP)} enchanted books in tower loot, raised caps: {caps}")


if __name__ == "__main__":
    main()
