# Brewing recipes for the Potion of Satiation (26.4: brewing is data - recipe type minecraft:brewing, one file per
# combination, like vanilla's data/minecraft/recipe/brewing). Same set as 26.2's FabricPotionBrewingBuilder.addMix gave:
#   any bottle (potion, splash, lingering): Thick + Spore Honey -> Satiation, Satiation + Redstone -> Long Satiation
#   potion + Gunpowder -> splash, splash + Dragon's Breath -> lingering (for both satiation potions)
# Run: python3 tools/datagen/gen_brewing.py
import json
import os

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
OUT = os.path.join(ROOT, "src/main/resources/data/wardenheart/recipe/brewing")
BOTTLES = ("potion", "splash_potion", "lingering_potion")


# One recipe: input bottle with a potion, a reagent, output bottle with a potion.
def recipe(bottle_in, potion_in, reagent, bottle_out, potion_out):
    return {"type": "minecraft:brewing",
            "input": {"item": f"minecraft:{bottle_in}", "potion_contents": {"potions": potion_in}},
            "output": {"components": {"minecraft:potion_contents": {"potion": potion_out}}, "id": f"minecraft:{bottle_out}"},
            "reagent": {"item": reagent}}


def recipes():
    out = {}
    for bottle in BOTTLES:
        out[f"{bottle}_thick_spore_honey"] = recipe(bottle, "minecraft:thick", "wardenheart:spore_honey", bottle, "wardenheart:satiation")
        out[f"{bottle}_satiation_redstone"] = recipe(bottle, "wardenheart:satiation", "minecraft:redstone", bottle, "wardenheart:long_satiation")
    for potion in ("satiation", "long_satiation"):
        out[f"potion_{potion}_gunpowder"] = recipe("potion", f"wardenheart:{potion}", "minecraft:gunpowder", "splash_potion", f"wardenheart:{potion}")
        out[f"splash_potion_{potion}_dragon_breath"] = recipe("splash_potion", f"wardenheart:{potion}", "minecraft:dragon_breath", "lingering_potion", f"wardenheart:{potion}")
    return out


def main():
    os.makedirs(OUT, exist_ok=True)
    for name, data in recipes().items():
        with open(os.path.join(OUT, name + ".json"), "w", newline="\n") as f:
            json.dump(data, f, indent=2)
            f.write("\n")
        print(name)


if __name__ == "__main__":
    main()
