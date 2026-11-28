# Second pass of the 26.2 -> 26.4 data port (after port_data_26_4.py), for what the first game start reported:
#   - a block state provider written as a plain "id" string is read as a reference to a named provider -> {"id": ...}
#   - noise: firstOctave -> base_octave
#   - placement random_offset {xz_spread, y_spread} -> offset {x, y, z}
#   - loot tables / predicates: "conditions": [...] -> "condition" (one, or all_of), "condition": "x" -> "type": "x",
#     "functions": [{"function": "x"}] -> "modifier": [{"type": "x"}], block_state_property -> match_block
# Run once from the repository root: python3 tools/port/port_data_26_4_pass2.py
import json
import os

DATA = os.path.join(os.path.dirname(__file__), "..", "..", "src/main/resources/data/wardenheart")
WG = os.path.join(DATA, "worldgen")


def load(path):
    with open(path) as f:
        return json.load(f)


def save(path, data):
    with open(path, "w", newline="\n") as f:
        json.dump(data, f, indent=2)
        f.write("\n")


def files(folder):
    for root, _, names in os.walk(folder):
        for name in names:
            if name.endswith(".json"):
                yield os.path.join(root, name)


def provider(value):
    if isinstance(value, str):
        return {"id": value}
    if isinstance(value, dict) and value.get("type") == "minecraft:rule_based":
        value["rules"] = [{**rule, "then": provider(rule["then"])} for rule in value["rules"]]
        if "fallback" in value:
            value["fallback"] = provider(value["fallback"])
    return value


def features():
    for path in files(os.path.join(WG, "feature")):
        data = load(path)
        for key in list(data):
            if key.endswith("provider") or key == "to_place":
                data[key] = provider(data[key])
        save(path, data)


def noises():
    for path in files(os.path.join(WG, "noise")):
        data = load(path)
        data["base_octave"] = data.pop("firstOctave")
        save(path, data)


def placements():
    for path in files(os.path.join(WG, "placed_feature")):
        data = load(path)
        new = []
        for step in data["placement"]:
            if step.get("type") == "minecraft:random_offset":
                step = {"type": "minecraft:offset", "x": step["xz_spread"], "y": step["y_spread"], "z": step["xz_spread"]}
            new.append(step)
        data["placement"] = new
        save(path, data)


def condition(node):
    node = loot(node)
    kind = node.pop("condition")
    if kind == "minecraft:block_state_property":
        out = {"type": "minecraft:match_block", "blocks": node.pop("block")}
        if "properties" in node:
            out["state"] = node.pop("properties")
        return out
    return {"type": kind, **node}


def function(node):
    node = loot(node)
    return {"type": node.pop("function"), **node}


def conditions(items):
    converted = [condition(c) for c in items]
    return converted[0] if len(converted) == 1 else {"type": "minecraft:all_of", "terms": converted}


# Loot syntax anywhere in a JSON tree.
def loot(node):
    if isinstance(node, list):
        return [loot(v) for v in node]
    if not isinstance(node, dict):
        return node
    out = {}
    for key, value in node.items():
        if key == "conditions" and isinstance(value, list):
            out["condition"] = conditions(value)
        elif key == "functions" and isinstance(value, list):
            out["modifier"] = [function(f) for f in value]
        elif key in ("merchant_predicate", "predicate") and isinstance(value, dict) and "condition" in value:
            out[key] = condition(value)
        else:
            out[key] = loot(value)
    return out


def loot_files():
    for folder in ("loot_table", "villager_trade", "trade_set"):
        for path in files(os.path.join(DATA, folder)):
            data = load(path)
            new = loot(data)
            if new != data:
                save(path, new)


def main():
    features()
    noises()
    placements()
    loot_files()


if __name__ == "__main__":
    main()
