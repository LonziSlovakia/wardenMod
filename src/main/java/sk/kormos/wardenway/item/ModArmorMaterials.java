package sk.kormos.wardenway.item;

import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

import sk.kormos.wardenway.WardenHeart;

public class ModArmorMaterials {
	// The armor render/texture layers live at assets/wardenheart/equipment/warden.json
	// (referencing textures/entity/equipment/humanoid[_leggings]/warden.png), per the newer
	// data-driven equipment asset system - not the old per-armor-piece PNG layer approach.
	public static final ResourceKey<EquipmentAsset> WARDEN_ASSET =
			ResourceKey.create(EquipmentAssets.ROOT_ID, WardenHeart.id("warden"));

	// Reference (vanilla NETHERITE): durability 37, defense (boots3/legs6/chest8/helm3),
	// enchantmentValue 15, toughness 3.0, knockbackResistance 0.1.
	// defense left identical to netherite - per DESIGN.md math, plain armor points are already
	// at the 80% damage-reduction cap with netherite's 20, so raising them further is a no-op.
	// toughness 5.0 (netherite 3.0) and enchantmentValue 19 match the tool material decisions.
	// durability is mostly moot (see ModItems - warden armor also gets UNBREAKABLE), scaled up
	// for consistency's sake only. equipSound placeholder-reuses netherite's until we have our own.
	public static final ResourceKey<EquipmentAsset> CLOUD_ASSET =
			ResourceKey.create(EquipmentAssets.ROOT_ID, WardenHeart.id("cloud"));

	// Cloud Boots: like gold (piglins leave you alone, tag piglin_safe_armor), a bit tougher (2 armor), gold repairs them.
	public static final ArmorMaterial CLOUD = new ArmorMaterial(
			15,
			ArmorMaterials.makeDefense(2, 3, 5, 2, 7),
			25,
			SoundEvents.ARMOR_EQUIP_GOLD,
			0.0F,
			0.0F,
			ItemTags.REPAIRS_GOLD_ARMOR,
			CLOUD_ASSET
	);

	public static final ArmorMaterial WARDEN = new ArmorMaterial(
			2775,
			ArmorMaterials.makeDefense(3, 6, 8, 3, 19),
			19,
			SoundEvents.ARMOR_EQUIP_NETHERITE,
			5.0F,
			0.1F,
			ModToolMaterials.WARDEN_REPAIR_MATERIALS,
			WARDEN_ASSET
	);
}
