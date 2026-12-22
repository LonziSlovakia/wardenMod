package sk.kormos.wardenway.entity;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.wish.WishWitch;

public class ModEntities {
	public static final EntityType<TuffMason> TUFF_MASON = register("tuff_mason",
			EntityType.Builder.of(TuffMason::new, MobCategory.CREATURE).sized(0.6F, 0.95F).eyeHeight(0.7F).clientTrackingRange(10));
	public static final EntityType<SculkWisp> SCULK_WISP = register("sculk_wisp",
			EntityType.Builder.of(SculkWisp::new, MobCategory.CREATURE).sized(0.4F, 0.5F).eyeHeight(0.3F).clientTrackingRange(10).updateInterval(2));

	public static final EntityType<SculkColossus> SCULK_COLOSSUS = register("sculk_colossus",
			EntityType.Builder.of(SculkColossus::new, MobCategory.MISC).sized(4.0F, 9.0F).eyeHeight(7.5F).clientTrackingRange(16));

	public static final EntityType<EchoSentinel> ECHO_SENTINEL = register("echo_sentinel",
			EntityType.Builder.of(EchoSentinel::new, MobCategory.MISC).sized(0.98F, 1.95F).eyeHeight(1.5F).clientTrackingRange(10));
	public static final EntityType<SculkHound> SCULK_HOUND = register("sculk_hound",
			EntityType.Builder.of(SculkHound::new, MobCategory.CREATURE).sized(0.6F, 0.85F).eyeHeight(0.68F).clientTrackingRange(10));

	// v1.5: a tamed wolf + a dropped Frozen Echo Shard (SculkHound.convertNearbyWolves).
	public static final EntityType<FrostHound> FROST_HOUND = register("frost_hound",
			EntityType.Builder.of(FrostHound::new, MobCategory.CREATURE).sized(0.6F, 0.85F).eyeHeight(0.68F).clientTrackingRange(10));

	public static final EntityType<WishWitch> WISH_WITCH = register("wish_witch",
			EntityType.Builder.of(WishWitch::new, MobCategory.MISC).sized(0.6F, 1.95F).eyeHeight(1.62F).clientTrackingRange(8));

	// Frozen in a block of ice in 20 % of igloos (IglooPieceMixin); the hitbox is that block.
	public static final EntityType<IceWisp> ICE_WISP = register("ice_wisp",
			EntityType.Builder.of(IceWisp::new, MobCategory.MISC).sized(1.2F, 1.3F).eyeHeight(0.6F).clientTrackingRange(10));

	// 12-15: the boss on top of the Battle Tower and its blue soul fireball.
	public static final EntityType<SculkTyrant> SCULK_TYRANT = register("sculk_tyrant",
			EntityType.Builder.of(SculkTyrant::new, MobCategory.MISC).sized(2.3F, 3.5F).eyeHeight(2.7F).fireImmune().clientTrackingRange(16));
	// 12-22 Lonzi: Tyrant 2 (arms from the shoulders, fists on the ground) and 3 (the same, wider) - spawn eggs only, the same fight
	// (SculkTyrant); only the model differs (SculkTyrantModel.Variant). The Battle Tower keeps Tyrant 1.
	public static final EntityType<SculkTyrant> SCULK_TYRANT_2 = register("sculk_tyrant_2",
			EntityType.Builder.of(SculkTyrant::new, MobCategory.MISC).sized(2.3F, 3.5F).eyeHeight(2.7F).fireImmune().clientTrackingRange(16));
	public static final EntityType<SculkTyrant> SCULK_TYRANT_3 = register("sculk_tyrant_3",
			EntityType.Builder.of(SculkTyrant::new, MobCategory.MISC).sized(3.0F, 3.5F).eyeHeight(2.7F).fireImmune().clientTrackingRange(16));
	// 12-22 Lonzi: IV = II, V = III, both with a wider head
	public static final EntityType<SculkTyrant> SCULK_TYRANT_4 = register("sculk_tyrant_4",
			EntityType.Builder.of(SculkTyrant::new, MobCategory.MISC).sized(2.3F, 3.5F).eyeHeight(2.7F).fireImmune().clientTrackingRange(16));
	public static final EntityType<SculkTyrant> SCULK_TYRANT_5 = register("sculk_tyrant_5",
			EntityType.Builder.of(SculkTyrant::new, MobCategory.MISC).sized(3.0F, 3.5F).eyeHeight(2.7F).fireImmune().clientTrackingRange(16));
	// 12-22 Lonzi: VIII = IV with odd widths and a 3-wide middle eye
	public static final EntityType<SculkTyrant> SCULK_TYRANT_8 = register("sculk_tyrant_8",
			EntityType.Builder.of(SculkTyrant::new, MobCategory.MISC).sized(2.3F, 3.5F).eyeHeight(2.7F).fireImmune().clientTrackingRange(16));
	// 12-22 Lonzi: VI = VIII with another face (side eyes closer, a stepped 1 px mouth)
	public static final EntityType<SculkTyrant> SCULK_TYRANT_6 = register("sculk_tyrant_6",
			EntityType.Builder.of(SculkTyrant::new, MobCategory.MISC).sized(2.3F, 3.5F).eyeHeight(2.7F).fireImmune().clientTrackingRange(16));
	// 12-22 Lonzi: VII = VI with the side eyes 1 px further out
	public static final EntityType<SculkTyrant> SCULK_TYRANT_7 = register("sculk_tyrant_7",
			EntityType.Builder.of(SculkTyrant::new, MobCategory.MISC).sized(2.3F, 3.5F).eyeHeight(2.7F).fireImmune().clientTrackingRange(16));
	// 12-22 Lonzi: X = VI with a head and mouth 1 px narrower on each side
	public static final EntityType<SculkTyrant> SCULK_TYRANT_10 = register("sculk_tyrant_10",
			EntityType.Builder.of(SculkTyrant::new, MobCategory.MISC).sized(2.3F, 3.5F).eyeHeight(2.7F).fireImmune().clientTrackingRange(16));
	// 12-22 Lonzi: IX = X with a narrower raised middle of the mouth
	public static final EntityType<SculkTyrant> SCULK_TYRANT_9 = register("sculk_tyrant_9",
			EntityType.Builder.of(SculkTyrant::new, MobCategory.MISC).sized(2.3F, 3.5F).eyeHeight(2.7F).fireImmune().clientTrackingRange(16));
	public static final EntityType<SoulFireball> SOUL_FIREBALL = register("soul_fireball",
			EntityType.Builder.<SoulFireball>of(SoulFireball::new, MobCategory.MISC).sized(0.6F, 0.6F).clientTrackingRange(6).updateInterval(2));

	// Was 1 in 3, Lonzi found barely one Wisp and wanted about 3x more (= always); then a fifth fewer again.
	private static final float WISP_SPAWN_CHANCE = 0.8F;

	private ModEntities() {
	}

	private static <T extends Entity> EntityType<T> register(final String name, final EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, WardenHeart.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	// Natural spawns (spawner list of the Sculk Realm's biome): only on sculk, and only with WISP_SPAWN_CHANCE.
	private static boolean canWispSpawn(final EntityType<SculkWisp> type, final ServerLevelAccessor level, final EntitySpawnReason reason,
			final BlockPos pos, final RandomSource random) {
		return level.getBlockState(pos.below()).is(Blocks.SCULK) && random.nextFloat() < WISP_SPAWN_CHANCE;
	}

	public static void initialize() {
		FabricDefaultAttributeRegistry.register(TUFF_MASON, TuffMason.createAttributes());
		FabricDefaultAttributeRegistry.register(SCULK_WISP, SculkWisp.createAttributes());
		FabricDefaultAttributeRegistry.register(SCULK_COLOSSUS, SculkColossus.createAttributes());
		FabricDefaultAttributeRegistry.register(ECHO_SENTINEL, EchoSentinel.createAttributes());
		FabricDefaultAttributeRegistry.register(WISH_WITCH, WishWitch.createAttributes());
		FabricDefaultAttributeRegistry.register(ICE_WISP, IceWisp.createAttributes());
		FabricDefaultAttributeRegistry.register(SCULK_TYRANT, SculkTyrant.createAttributes());
		FabricDefaultAttributeRegistry.register(SCULK_TYRANT_2, SculkTyrant.createAttributes());
		FabricDefaultAttributeRegistry.register(SCULK_TYRANT_3, SculkTyrant.createAttributes());
		FabricDefaultAttributeRegistry.register(SCULK_TYRANT_4, SculkTyrant.createAttributes());
		FabricDefaultAttributeRegistry.register(SCULK_TYRANT_5, SculkTyrant.createAttributes());
		FabricDefaultAttributeRegistry.register(SCULK_TYRANT_8, SculkTyrant.createAttributes());
		FabricDefaultAttributeRegistry.register(SCULK_TYRANT_6, SculkTyrant.createAttributes());
		FabricDefaultAttributeRegistry.register(SCULK_TYRANT_7, SculkTyrant.createAttributes());
		FabricDefaultAttributeRegistry.register(SCULK_TYRANT_10, SculkTyrant.createAttributes());
		FabricDefaultAttributeRegistry.register(SCULK_TYRANT_9, SculkTyrant.createAttributes());
		WishWitch.register();
		FabricDefaultAttributeRegistry.register(SCULK_HOUND, Wolf.createAttributes());
		FabricDefaultAttributeRegistry.register(FROST_HOUND, Wolf.createAttributes());
		ServerTickEvents.END_LEVEL_TICK.register(SculkHound::convertNearbyWolves);
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> !(entity instanceof SculkHound hound && hound.useRevive()));
		SpawnPlacements.register(SCULK_WISP, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ModEntities::canWispSpawn);
	}
}
