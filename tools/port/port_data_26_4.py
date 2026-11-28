# One-time port of the mod's data from Minecraft 26.2 to 26.4 (branch mc-26.4). Kept to show what changed:
#   - block states: {"Name": ..., "Properties": ...} -> {"id": ..., "properties": ...}, or just "id" without properties
#   - block state providers: simple_state_provider -> the state itself, rule_based_state_provider -> rule_based
#   - worldgen/configured_feature/* -> worldgen/feature/*, the "config" object flattened into the feature
#   - noise settings: surface_rule + default_block -> a material_rule file (default block = its last rule),
#     no aquifers_enabled / ore_veins_enabled, noise without size_horizontal / size_vertical, router without the
#     aquifer / vein fields, preliminary_surface_level -> chunk_surface_level
#   - density functions: argument1/2 -> left/right, argument -> input, interpolated -> upscale (cells 8 x 4 x 8, the old
#     size_horizontal 2 / size_vertical 1), y_clamped_gradient -> gradient, cache_2d(end_islands) -> minecraft:end/islands
#   - biomes: spawners + spawn_costs -> attribute minecraft:gameplay/natural_mob_spawns, minCount/maxCount -> count
# Run once from the repository root: python3 tools/port/port_data_26_4.py
import json
import os
import shutil

DATA = os.path.join(os.path.dirname(__file__), "..", "..", "src/main/resources/data/wardenheart")
WG = os.path.join(DATA, "worldgen")
REALM_CELLS = {"x": 8, "y": 4, "z": 8}
BINARY = {"add", "mul", "min", "max"}
UNARY = {"abs", "square", "cube", "half_negative", "quarter_negative", "squeeze"}


def load(path):
    with open(path) as f:
        return json.load(f)


def save(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", newline="\n") as f:
        json.dump(data, f, indent=2)
        f.write("\n")


# A block state in the new form.
def state(value):
    if isinstance(value, dict) and "Name" in value:
        return {"id": value["Name"], "properties": value["Properties"]} if value.get("Properties") else value["Name"]
    return value


# Every old block state anywhere in a JSON tree.
def states(node):
    if isinstance(node, dict):
        if "Name" in node and set(node) <= {"Name", "Properties"}:
            return state(node)
        return {k: states(v) for k, v in node.items()}
    if isinstance(node, list):
        return [states(v) for v in node]
    return node


def provider(value):
    kind = value.get("type", "") if isinstance(value, dict) else ""
    if kind == "minecraft:simple_state_provider":
        return state(value["state"])
    if kind == "minecraft:rule_based_state_provider":
        out = {"type": "minecraft:rule_based", "rules": [{"if_true": r["if_true"], "then": provider(r["then"])} for r in value["rules"]]}
        if "fallback" in value:
            out["fallback"] = provider(value["fallback"])
        return out
    if kind:
        raise ValueError("unknown state provider " + kind)
    return state(value)


def features():
    old_root = os.path.join(WG, "configured_feature")
    for folder, _, files in os.walk(old_root):
        for name in files:
            old = os.path.join(folder, name)
            data = load(old)
            config = data.get("config", {})
            out = {"type": data["type"]}
            for key, value in config.items():
                out[key] = provider(value) if key.endswith("provider") or key == "to_place" else state(value) if key == "state" else states(value)
            save(os.path.join(WG, "feature", os.path.relpath(old, old_root)), out)
    shutil.rmtree(old_root)


def density(node):
    if not isinstance(node, dict):
        return node
    kind = node["type"].removeprefix("minecraft:")
    if kind in BINARY:
        return {"type": node["type"], "left": density(node["argument1"]), "right": density(node["argument2"])}
    if kind in UNARY:
        return {"type": node["type"], "input": density(node["argument"])}
    if kind == "interpolated":
        cell = lambda axis: {"cell_size": REALM_CELLS[axis], "mode": "interpolate_linear"}
        return {"type": "minecraft:upscale", "input": density(node["argument"]), "x": cell("x"), "y": cell("y"), "z": cell("z")}
    if kind == "y_clamped_gradient":
        return {"type": "minecraft:gradient", "axis": "y", "from_coordinate": node["from_y"], "to_coordinate": node["to_y"],
                "from_value": node["from_value"], "to_value": node["to_value"]}
    if kind in ("cache_2d", "flat_cache", "cache_once", "cache_all_in_cell"):
        inner = node["argument"]
        if isinstance(inner, dict) and inner.get("type") == "minecraft:end_islands":
            return "minecraft:end/islands"  # 26.4 builds the old end_islands as this vanilla function
        return {"type": "minecraft:cache", "input": density(inner)}
    if kind == "clamp":
        return {"type": node["type"], "input": density(node["input"]), "min": node["min"], "max": node["max"]}
    if kind == "noise":
        return node
    raise ValueError("unknown density function " + kind)


def noise_settings():
    path = os.path.join(WG, "noise_settings", "sculk_realm.json")
    old = load(path)
    rule = states(old["surface_rule"])
    rule["sequence"].append({"type": "minecraft:block", "result_state": state(old["default_block"])})  # the default block, last
    save(os.path.join(WG, "material_rule", "sculk_realm.json"), rule)
    router = old["noise_router"]
    new_router = {k: density(router[k]) for k in ("temperature", "vegetation", "continents", "erosion", "depth", "ridges", "final_density")}
    new_router["chunk_surface_level"] = density(router["preliminary_surface_level"])
    save(path, {
        "noise": {"min_y": old["noise"]["min_y"], "height": old["noise"]["height"]},
        "default_fluid": state(old["default_fluid"]),
        "noise_router": new_router,
        "material_rule": "wardenheart:sculk_realm",
        "spawn_target": old["spawn_target"],
        "sea_level": old["sea_level"],
        "disable_mob_generation": old["disable_mob_generation"],
        "legacy_random_source": old["legacy_random_source"],
    })
    for folder, _, files in os.walk(os.path.join(WG, "density_function")):
        for name in files:
            save(os.path.join(folder, name), density(load(os.path.join(folder, name))))


def spawn(entry):
    low, high = entry.pop("minCount"), entry.pop("maxCount")
    entry["count"] = low if low == high else {"type": "minecraft:uniform", "min_inclusive": low, "max_inclusive": high}
    return entry


def biomes():
    folder = os.path.join(WG, "biome")
    for name in os.listdir(folder):
        path = os.path.join(folder, name)
        data = load(path)
        spawners = {category: [spawn(e) for e in entries] for category, entries in data.pop("spawners").items()}
        costs = data.pop("spawn_costs", {})
        data.setdefault("attributes", {})["minecraft:gameplay/natural_mob_spawns"] = {
            "argument": {"spawn_costs": costs, "spawns_by_category": spawners}, "modifier": "overlay"}
        save(path, states(data))


def everything_else():
    for folder, _, files in os.walk(DATA):
        for name in files:
            if name.endswith(".json"):
                path = os.path.join(folder, name)
                data = load(path)
                new = states(data)
                if new != data:
                    save(path, new)


def main():
    features()
    noise_settings()
    biomes()
    everything_else()


if __name__ == "__main__":
    main()
