package sk.kormos.wardenway.item;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.entity.PotDecorations;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

/**
 * Sherd shrines: a Decorated Pot with the SAME sherd on all 4 sides works as a mini beacon. The block
 * right under each pot sets that pot's tier (Lonzi's table, see ShrineTier). Colored orbs (custom
 * particle ModParticles.SHRINE_ORB, color per effect) rise around and above an active pot.
 * No new block: pots are moved with vanilla rules (empty hand or Silk Touch keeps the pot whole).
 *
 * Polls around each player instead of ticking pots - vanilla pots have no ticker.
 */
public class SherdShrines {
	private static final int BASE_RADIUS = 12;
	private static final int WIDE_RADIUS = 24;
	private static final int CHUNK_RADIUS = 2; // covers WIDE_RADIUS from anywhere inside the player's chunk
	private static final int PARTICLE_TICKS = 10;
	private static final int EFFECT_TICKS = 80;
	// Lonzi 12-15: refreshed while near the shrine - so it stays after the player walks away; 12-20: 20 minutes (was 30).
	private static final int EFFECT_DURATION = 20 * 60 * 20;

	private static final int ORBS_BASE = 5;
	private static final int ORBS_PER_TIER = 2;
	private static final double ORB_RING_MIN = 0.45;
	private static final double ORB_RING_MAX = 1.5;
	private static final int RING_DOT_DIVISOR = 1;
	private static final int RING_SEARCH_UP = 3;
	private static final int RING_SEARCH_DOWN = 6;

	private enum Strength { WEAK, STRONG, FULL }

	// The block under the pot. Each pot checks only its own block.
	private enum ShrineTier {
		PLAIN(BASE_RADIUS, Strength.WEAK),
		METAL(WIDE_RADIUS, Strength.WEAK),
		GOLD(BASE_RADIUS, Strength.STRONG),
		GEM(WIDE_RADIUS, Strength.STRONG),
		NETHERITE(WIDE_RADIUS, Strength.FULL);

		private final int radius;
		private final Strength strength;

		ShrineTier(final int radius, final Strength strength) {
			this.radius = radius;
			this.strength = strength;
		}

		private static ShrineTier under(final BlockState base) {
			if (base.is(Blocks.NETHERITE_BLOCK)) {
				return NETHERITE;
			} else if (base.is(Blocks.DIAMOND_BLOCK) || base.is(Blocks.EMERALD_BLOCK)) {
				return GEM;
			} else if (base.is(Blocks.GOLD_BLOCK)) {
				return GOLD;
			} else if (base.is(Blocks.IRON_BLOCK) || base.is(Blocks.COAL_BLOCK) || base.is(BlockTags.COPPER)) {
				return METAL; // the tag = every oxidation stage, a shrine must not weaken as its copper ages
			}
			return PLAIN;
		}
	}

	// strong / full = amplifier at those strengths (0 = level I). Both 0: an effect with only one level.
	private record ShrineEffect(Holder<MobEffect> effect, int strong, int full, int color) {
		private boolean isSingleLevel() {
			return this.full == 0;
		}

		private int amplifier(final ShrineTier tier) {
			return switch (tier.strength) {
				case WEAK -> 0;
				case STRONG -> this.strong;
				case FULL -> this.full;
			};
		}

		// One-level effects can't get stronger, so Gold shouldn't be a step down from Iron for them.
		private int radius(final ShrineTier tier) {
			return this.isSingleLevel() && tier != ShrineTier.PLAIN ? WIDE_RADIUS : tier.radius;
		}
	}

	private static final ShrineEffect WATER_BREATHING = new ShrineEffect(MobEffects.WATER_BREATHING, 0, 0, 0x3FA9F5);
	private static final ShrineEffect SPEED = new ShrineEffect(MobEffects.SPEED, 1, 2, 0x9CE8FF);
	private static final ShrineEffect JUMP_BOOST = new ShrineEffect(MobEffects.JUMP_BOOST, 1, 2, 0x7CFF6B);
	private static final ShrineEffect STRENGTH = new ShrineEffect(MobEffects.STRENGTH, 1, 2, 0xE8392F);
	private static final ShrineEffect ABSORPTION = new ShrineEffect(MobEffects.ABSORPTION, 1, 3, 0xFFC83D);
	private static final ShrineEffect FIRE_RESISTANCE = new ShrineEffect(MobEffects.FIRE_RESISTANCE, 0, 0, 0xFF8A1F);
	private static final ShrineEffect NIGHT_VISION = new ShrineEffect(MobEffects.NIGHT_VISION, 0, 0, 0x7F6BFF);
	private static final ShrineEffect DOLPHINS_GRACE = new ShrineEffect(MobEffects.DOLPHINS_GRACE, 0, 0, 0x2FE0C8);
	private static final ShrineEffect HERO = new ShrineEffect(MobEffects.HERO_OF_THE_VILLAGE, 1, 4, 0x6BE36B);
	private static final ShrineEffect SLOW_FALLING = new ShrineEffect(MobEffects.SLOW_FALLING, 0, 0, 0xF4F4E8);
	private static final ShrineEffect REGENERATION = new ShrineEffect(MobEffects.REGENERATION, 1, 2, 0xFF7AB6);
	private static final ShrineEffect HEALTH_BOOST = new ShrineEffect(MobEffects.HEALTH_BOOST, 1, 3, 0xFF3D7A);
	private static final ShrineEffect HASTE = new ShrineEffect(MobEffects.HASTE, 1, 2, 0xFFE45C);
	private static final ShrineEffect INVISIBILITY = new ShrineEffect(MobEffects.INVISIBILITY, 0, 0, 0xC9CFDA);
	private static final ShrineEffect LUCK = new ShrineEffect(MobEffects.LUCK, 1, 2, 0x4FD66A);
	private static final ShrineEffect SATURATION = new ShrineEffect(MobEffects.SATURATION, 0, 0, 0xE3A857);
	private static final ShrineEffect RESISTANCE = new ShrineEffect(MobEffects.RESISTANCE, 1, 2, 0x8A93A6);

	private static final Map<Item, ShrineEffect> SHRINE_EFFECTS = Map.ofEntries(
			Map.entry(Items.ANGLER_POTTERY_SHERD, WATER_BREATHING),
			Map.entry(Items.ARCHER_POTTERY_SHERD, SPEED),
			Map.entry(Items.ARMS_UP_POTTERY_SHERD, JUMP_BOOST),
			Map.entry(Items.BLADE_POTTERY_SHERD, STRENGTH),
			Map.entry(Items.BREWER_POTTERY_SHERD, ABSORPTION),
			Map.entry(Items.BURN_POTTERY_SHERD, FIRE_RESISTANCE),
			Map.entry(Items.DANGER_POTTERY_SHERD, NIGHT_VISION),
			Map.entry(Items.EXPLORER_POTTERY_SHERD, SPEED),
			Map.entry(Items.FLOW_POTTERY_SHERD, DOLPHINS_GRACE),
			Map.entry(Items.FRIEND_POTTERY_SHERD, HERO),
			Map.entry(Items.GUSTER_POTTERY_SHERD, SLOW_FALLING),
			Map.entry(Items.HEART_POTTERY_SHERD, REGENERATION),
			Map.entry(Items.HEARTBREAK_POTTERY_SHERD, HEALTH_BOOST),
			Map.entry(Items.HOWL_POTTERY_SHERD, STRENGTH),
			Map.entry(Items.MINER_POTTERY_SHERD, HASTE),
			Map.entry(Items.MOURNER_POTTERY_SHERD, INVISIBILITY),
			Map.entry(Items.PLENTY_POTTERY_SHERD, LUCK),
			Map.entry(Items.PRIZE_POTTERY_SHERD, LUCK),
			Map.entry(Items.SCRAPE_POTTERY_SHERD, HASTE),
			Map.entry(Items.SHEAF_POTTERY_SHERD, SATURATION),
			Map.entry(Items.SHELTER_POTTERY_SHERD, RESISTANCE),
			Map.entry(Items.SKULL_POTTERY_SHERD, STRENGTH),
			Map.entry(Items.SNORT_POTTERY_SHERD, SPEED));

	// 12-20 Lonzi: no "a gold block for a moment" trick - every effect a shrine gave is remembered with its pot; once that pot's
	// block is gone or weaker (or the pot is no shrine any more), the effect drops to what the pot gives now (level I without a
	// block) and keeps its time. Only shrine effects are touched (they are the ambient ones - a potion of the same effect stays).
	// In memory only: after a restart the remembered pots are forgotten.
	private record Grant(GlobalPos pot, int amplifier) {
	}

	private static final Map<UUID, Map<Holder<MobEffect>, Grant>> GRANTS = new HashMap<>();

	private SherdShrines() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(SherdShrines::tick);
	}

	private static void tick(final MinecraftServer server) {
		if (server.getTickCount() % PARTICLE_TICKS != 0) {
			return;
		}

		boolean giveEffects = server.getTickCount() % EFFECT_TICKS == 0;
		Set<GlobalPos> shown = new HashSet<>(); // two players at one pot must not double its particles
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (!player.isSpectator()) {
				visitNearbyShrines(player, giveEffects, shown);
			}
			if (giveEffects) {
				weakenGrants(server, player);
			}
		}
	}

	// Each remembered shrine effect: if its pot (in a loaded chunk) now gives less, the effect drops to that, time kept.
	private static void weakenGrants(final MinecraftServer server, final ServerPlayer player) {
		Map<Holder<MobEffect>, Grant> grants = GRANTS.get(player.getUUID());
		if (grants == null) {
			return;
		}
		Iterator<Map.Entry<Holder<MobEffect>, Grant>> it = grants.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<Holder<MobEffect>, Grant> entry = it.next();
			MobEffectInstance current = player.getEffect(entry.getKey());
			if (current == null || !current.isAmbient()) {
				it.remove(); // ran out, or replaced by something that isn't a shrine
				continue;
			}
			Grant grant = entry.getValue();
			ServerLevel level = server.getLevel(grant.pot().dimension());
			BlockPos pos = grant.pot().pos();
			if (level == null || level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) {
				continue; // can't look now - checked again once the chunk is loaded
			}
			int now = level.getBlockEntity(pos) instanceof DecoratedPotBlockEntity pot
					? shrineEffect(pot.getDecorations()).filter(effect -> effect.effect().equals(entry.getKey()))
							.map(effect -> effect.amplifier(ShrineTier.under(level.getBlockState(pos.below())))).orElse(0)
					: 0;
			if (now < current.getAmplifier()) {
				player.removeEffect(entry.getKey());
				player.addEffect(new MobEffectInstance(entry.getKey(), current.getDuration(), now, true, false, true));
				entry.setValue(new Grant(grant.pot(), now));
			}
		}
	}

	private static void visitNearbyShrines(final ServerPlayer player, final boolean giveEffects, final Set<GlobalPos> shown) {
		ServerLevel level = player.level();
		ChunkPos center = player.chunkPosition();
		for (int dx = -CHUNK_RADIUS; dx <= CHUNK_RADIUS; dx++) {
			for (int dz = -CHUNK_RADIUS; dz <= CHUNK_RADIUS; dz++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(center.x() + dx, center.z() + dz);
				if (chunk != null) {
					visitChunkShrines(level, player, chunk, giveEffects, shown);
				}
			}
		}
	}

	private static void visitChunkShrines(final ServerLevel level, final ServerPlayer player, final LevelChunk chunk,
			final boolean giveEffects, final Set<GlobalPos> shown) {
		for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
			if (blockEntity instanceof DecoratedPotBlockEntity pot) {
				shrineEffect(pot.getDecorations()).ifPresent(effect -> visitShrine(level, player, pot.getBlockPos(), effect, giveEffects, shown));
			}
		}
	}

	private static void visitShrine(final ServerLevel level, final ServerPlayer player, final BlockPos pot, final ShrineEffect effect,
			final boolean giveEffects, final Set<GlobalPos> shown) {
		ShrineTier tier = ShrineTier.under(level.getBlockState(pot.below()));
		if (shown.add(GlobalPos.of(level.dimension(), pot))) {
			spawnOrbs(level, pot, effect, tier);
			spawnReachLine(level, pot, effect, effect.radius(tier));
		}
		if (giveEffects && isInRange(player, pot, effect.radius(tier))) {
			int amplifier = effect.amplifier(tier);
			MobEffectInstance current = player.getEffect(effect.effect());
			Grant grant = GRANTS.computeIfAbsent(player.getUUID(), uuid -> new HashMap<>()).get(effect.effect());
			if (current != null && current.isAmbient() && current.getAmplifier() > amplifier && grant != null
					&& grant.pot().equals(GlobalPos.of(level.dimension(), pot))) {
				player.removeEffect(effect.effect()); // this pot gave more before (its block was taken away): overwrite, don't keep
			}
			player.addEffect(new MobEffectInstance(effect.effect(), EFFECT_DURATION, amplifier, true, false, true));
			MobEffectInstance after = player.getEffect(effect.effect());
			if (after != null && after.getAmplifier() == amplifier && (grant == null || grant.amplifier() <= amplifier
					|| grant.pot().equals(GlobalPos.of(level.dimension(), pot)))) {
				GRANTS.get(player.getUUID()).put(effect.effect(), new Grant(GlobalPos.of(level.dimension(), pot), amplifier));
			}
		}
	}

	private static boolean isInRange(final ServerPlayer player, final BlockPos pos, final int radius) {
		Vec3 center = Vec3.atCenterOf(pos); // a cube around the pot, not a sphere (Lonzi)
		return Math.abs(player.getX() - center.x) <= radius && Math.abs(player.getY() - center.y) <= radius
				&& Math.abs(player.getZ() - center.z) <= radius;
	}

	private static Optional<Item> item(final Optional<net.minecraft.world.item.ItemStackTemplate> side) {
		return side.map(template -> template.item().value());
	}

	// The effect of a pot with 4 identical sherds, empty for anything else (bricks, mixed sherds).
	private static Optional<ShrineEffect> shrineEffect(final PotDecorations decorations) {
		Optional<Item> sherd = decorations.front().map(template -> template.item().value());
		boolean allSame = sherd.isPresent() && sherd.equals(item(decorations.back()))
				&& sherd.equals(item(decorations.left())) && sherd.equals(item(decorations.right()));
		return allSame ? Optional.ofNullable(SHRINE_EFFECTS.get(sherd.get())) : Optional.empty();
	}

	// A faint dashed square on the ground where the effect ends, in the effect's color. Random points on
	// its edge each round, so it shimmers instead of being a hard line.
	private static void spawnReachLine(final ServerLevel level, final BlockPos pot, final ShrineEffect effect, final int radius) {
		RandomSource random = level.getRandom();
		ColorParticleOption dot = ColorParticleOption.create(ModParticles.SHRINE_ORB, effect.color());
		int dots = radius * 4 / 3 / RING_DOT_DIVISOR;
		for (int i = 0; i < dots; i++) {
			double along = (random.nextDouble() * 2.0 - 1.0) * radius;
			int side = random.nextInt(4);
			double x = pot.getX() + 0.5 + (side == 0 ? -radius : side == 1 ? radius : along);
			double z = pot.getZ() + 0.5 + (side == 2 ? -radius : side == 3 ? radius : along);
			findGround(level, (int) Math.floor(x), pot.getY(), (int) Math.floor(z))
					.ifPresent(y -> level.sendParticles(dot, x, y + 0.08, z, 0, 0.0, 0.0, 0.0, 1.0));
		}
	}

	// The floor near the pot's height: a solid block with air above, so the line follows the room it is in.
	private static Optional<Integer> findGround(final ServerLevel level, final int x, final int potY, final int z) {
		if (level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
			return Optional.empty();
		}

		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, potY + RING_SEARCH_UP, z);
		for (int y = potY + RING_SEARCH_UP; y >= potY - RING_SEARCH_DOWN; y--) {
			pos.setY(y);
			if (level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).isSolid()) {
				return Optional.of(y);
			}
		}
		return Optional.empty();
	}

	// Lonzi 12-15 (the old ones looked "like 1.7.10"): sparkles rise around the pot and die out like flames (ShrineOrbParticle).
	// Sent at the pot's axis; with count 0 the "offsets" reach the particle as-is: x = start angle, y = rise speed, z = start radius
	// (ShrineOrbParticle turns them into the orbit). Better tiers = more of them.
	private static void spawnOrbs(final ServerLevel level, final BlockPos pot, final ShrineEffect effect, final ShrineTier tier) {
		RandomSource random = level.getRandom();
		ColorParticleOption orb = ColorParticleOption.create(ModParticles.SHRINE_ORB, effect.color());
		int count = ORBS_BASE + ORBS_PER_TIER * tier.ordinal();
		for (int i = 0; i < count; i++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double radius = ORB_RING_MIN + random.nextDouble() * (ORB_RING_MAX - ORB_RING_MIN);
			double y = pot.getY() + random.nextDouble() * 0.9;
			level.sendParticles(orb, pot.getX() + 0.5, y, pot.getZ() + 0.5, 0, angle, 0.035 + random.nextDouble() * 0.03, radius, 1.0);
		}
	}
}
