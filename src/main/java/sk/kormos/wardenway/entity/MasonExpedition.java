package sk.kormos.wardenway.entity;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * 12-20 Lonzi: the Mason's expeditions - a layer between the Lumberjack (copper axe) and the Farmer (diamond hoe): give it a
 * compass. With a compass in its hand it walks away from you; once nobody has been near it for 1-2 minutes it is gone (hidden at
 * its chest, it ticks there). 12-21 Lonzi: it says goodbye in the chat and walks off at once - gone in a puff after ~20 s or
 * 20 blocks, watched or not; back home it says "I'm home!" in the chat. After 1.5-3.75 Minecraft days (2-5 "trip days" x 3/4, sleeping counts) it turns up 20-28 blocks from its chest: bells ring at
 * the chest, it walks home with a swollen pouch, puts things typical of rare biomes into the chest, villagers cheer. It goes again
 * once you have taken most of that out of the chest and it has slept a day at home. A compass on it again = it stays home
 * (you get the compass back), once more = it goes again. Only around its chest (a fighter must be back at work).
 */
public final class MasonExpedition {
	public static final int HOME = 0;
	public static final int LEAVING = 1;
	public static final int AWAY = 2;
	public static final int RETURNING = 3;

	private static final long DAY = 24000;
	private static final int MIN_DAYS = 2;
	private static final int MAX_DAYS = 5;
	private static final long TRIP_TICKS_PER_DAY = DAY * 3 / 4;   // 12-28 Lonzi: trips 25 % shorter (1.5-3.75 days), loot still counts whole days
	private static final int VANISH_TICKS = 400;          // 12-21 Lonzi: it just walks off and is gone after 20 s ...
	private static final double VANISH_DISTANCE = 20.0;   // ... or 20 blocks from its chest, whoever watches
	private static final int CHECK_TICKS = 100;
	private static final int RETURN_MIN = 20;
	private static final int RETURN_MAX = 28;
	private static final int RETURN_GIVE_UP = 20 * 120;   // stuck on the way home for 2 minutes: it hops to the chest
	private static final int BELLS = 3;
	private static final double LEFT_IN_CHEST = 0.25;     // it goes again once 3/4 of what it brought is out of the chest

	public static boolean fastForTests = false;           // gametest: out of sight for 2 s is enough

	// One thing it can bring from a biome: count min-max, taken with this chance.
	private record Find(Item item, int min, int max, float chance) {
	}

	private record Kit(String biome, int weight, List<Find> finds) {
	}

	private static Find f(final Item item, final int min, final int max) {
		return new Find(item, min, max, 1.0F);
	}

	private static Find f(final Item item, final int min, final int max, final float chance) {
		return new Find(item, min, max, chance);
	}

	// Rarer biomes weigh less, but bring more of their own. 1 biome a trip, 2 when it was away 4-5 days.
	private static final List<Kit> KITS = List.of(
			new Kit("mushroom_fields", 4, List.of(f(Items.MYCELIUM, 8, 16), f(Items.RED_MUSHROOM, 4, 10), f(Items.BROWN_MUSHROOM, 4, 10),
					f(Items.RED_MUSHROOM_BLOCK, 4, 8, 0.6F), f(Items.BROWN_MUSHROOM_BLOCK, 4, 8, 0.6F), f(Items.MUSHROOM_STEM, 4, 8, 0.5F))),
			new Kit("cherry_grove", 8, List.of(f(Items.CHERRY_LOG, 12, 24), f(Items.CHERRY_SAPLING, 2, 4), f(Items.PINK_PETALS, 6, 16),
					f(Items.HONEYCOMB, 2, 4, 0.3F))),
			new Kit("pale_garden", 6, List.of(f(Items.PALE_OAK_LOG, 12, 24), f(Items.PALE_OAK_SAPLING, 2, 4), f(Items.PALE_MOSS_BLOCK, 4, 12),
					f(Items.PALE_HANGING_MOSS, 4, 8, 0.7F), f(Items.RESIN_CLUMP, 2, 6, 0.6F), f(Items.OPEN_EYEBLOSSOM, 2, 4, 0.5F),
					f(Items.CLOSED_EYEBLOSSOM, 2, 4, 0.5F), f(Items.CREAKING_HEART, 1, 1, 0.05F))),
			new Kit("bamboo_jungle", 7, List.of(f(Items.BAMBOO, 12, 32), f(Items.JUNGLE_LOG, 12, 24), f(Items.JUNGLE_SAPLING, 2, 4),
					f(Items.COCOA_BEANS, 4, 10, 0.8F), f(Items.MELON_SLICE, 6, 12, 0.6F))),
			new Kit("badlands", 5, List.of(f(Items.RED_SAND, 16, 32), f(Items.TERRACOTTA, 8, 16), f(Items.DYED_TERRACOTTA.orange(), 4, 12, 0.7F),
					f(Items.DYED_TERRACOTTA.yellow(), 4, 12, 0.7F), f(Items.GOLD_NUGGET, 6, 18, 0.8F), f(Items.RAW_GOLD, 1, 3, 0.3F), f(Items.DEAD_BUSH, 2, 4, 0.5F))),
			new Kit("mangrove_swamp", 6, List.of(f(Items.MANGROVE_LOG, 12, 24), f(Items.MANGROVE_PROPAGULE, 2, 4), f(Items.MUD, 8, 16),
					f(Items.MANGROVE_ROOTS, 4, 8, 0.6F), f(Items.LILY_PAD, 2, 6, 0.7F), f(Items.SLIME_BALL, 2, 6, 0.4F), f(Items.FIREFLY_BUSH, 1, 3, 0.4F))),
			new Kit("savanna", 5, List.of(f(Items.ACACIA_LOG, 12, 24), f(Items.ACACIA_SAPLING, 2, 4), f(Items.LEATHER, 2, 5, 0.4F),
					f(Items.ARMADILLO_SCUTE, 1, 3, 0.3F))),
			new Kit("dark_forest", 5, List.of(f(Items.DARK_OAK_LOG, 12, 24), f(Items.DARK_OAK_SAPLING, 2, 4), f(Items.RED_MUSHROOM, 2, 6, 0.5F),
					f(Items.BROWN_MUSHROOM, 2, 6, 0.5F))),
			new Kit("desert", 6, List.of(f(Items.SAND, 16, 32), f(Items.CACTUS, 4, 8), f(Items.DEAD_BUSH, 2, 4), f(Items.RABBIT_HIDE, 2, 5, 0.5F),
					f(Items.RABBIT_FOOT, 1, 1, 0.15F))),
			new Kit("beach", 6, List.of(f(Items.SAND, 8, 16), f(Items.KELP, 8, 16), f(Items.SEA_PICKLE, 2, 6, 0.7F), f(Items.COD, 2, 6, 0.5F),
					f(Items.PRISMARINE_SHARD, 2, 6, 0.4F), f(Items.TURTLE_SCUTE, 1, 2, 0.1F), f(Items.NAUTILUS_SHELL, 1, 1, 0.1F))),
			new Kit("lush_caves", 5, List.of(f(Items.MOSS_BLOCK, 8, 16), f(Items.AZALEA, 1, 3), f(Items.FLOWERING_AZALEA, 1, 3), f(Items.GLOW_BERRIES, 4, 12),
					f(Items.SMALL_DRIPLEAF, 1, 3, 0.6F), f(Items.BIG_DRIPLEAF, 1, 3, 0.6F), f(Items.SPORE_BLOSSOM, 1, 1, 0.25F))),
			new Kit("meadow", 5, List.of(f(Items.CORNFLOWER, 4, 8), f(Items.OXEYE_DAISY, 4, 8), f(Items.ALLIUM, 2, 6, 0.6F), f(Items.POPPY, 4, 8, 0.6F),
					f(Items.HONEYCOMB, 2, 4, 0.4F))),
			new Kit("snowy_taiga", 5, List.of(f(Items.SPRUCE_LOG, 12, 24), f(Items.SPRUCE_SAPLING, 2, 4), f(Items.SWEET_BERRIES, 6, 12),
					f(Items.FERN, 2, 6, 0.6F), f(Items.PODZOL, 4, 8, 0.6F), f(Items.SNOW_BLOCK, 4, 8, 0.5F))),
			new Kit("windswept_hills", 3, List.of(f(Items.GRAVEL, 8, 16), f(Items.EMERALD, 1, 3), f(Items.RAW_IRON, 2, 6, 0.6F))),
			new Kit("dripstone_caves", 3, List.of(f(Items.DRIPSTONE_BLOCK, 8, 16), f(Items.POINTED_DRIPSTONE, 4, 8), f(Items.RAW_COPPER, 4, 12, 0.7F))));

	// A lucky find on top: chance 15 % for each day away (2 days 30 %, 5 days 75 %).
	private static final List<Find> LUCKY = List.of(
			new Find(Items.EMERALD, 2, 6, 30), new Find(Items.AMETHYST_SHARD, 4, 8, 10), new Find(Items.NAME_TAG, 1, 1, 10),
			new Find(Items.GLOW_INK_SAC, 3, 6, 8), new Find(Items.SADDLE, 1, 1, 8), new Find(Items.GOLDEN_APPLE, 1, 1, 8),
			new Find(Items.DIAMOND, 1, 2, 8), new Find(Items.TRIAL_KEY, 1, 1, 4), new Find(Items.MUSIC_DISC_CAT, 1, 1, 4),
			new Find(Items.SNIFFER_EGG, 1, 1, 3), new Find(Items.HEART_OF_THE_SEA, 1, 1, 1));
	private static final float LUCKY_PER_DAY = 0.15F;

	private final TuffMason mason;
	private boolean explorer;   // it got a compass (stays when picked up)
	private boolean homebody;   // a compass on it again: stays home
	private int state = HOME;
	private int days;
	private long startClock;
	private long startGame;
	private long backClock = Long.MIN_VALUE;   // when it came back; MIN_VALUE = never went
	private long backGame;
	private int stateTicks;
	private int unseen;
	private int vanishAfter;
	private int bells;
	private ItemStack stash = ItemStack.EMPTY; // what was in its hand before the compass (a fighter's sword)
	private final List<ItemStack> loot = new ArrayList<>();
	private final List<ItemStack> delivered = new ArrayList<>();

	MasonExpedition(final TuffMason mason) {
		this.mason = mason;
	}

	public boolean isExplorer() {
		return this.explorer;
	}

	public void setExplorer(final boolean explorer) {
		this.explorer = explorer;
	}

	public int getState() {
		return this.state;
	}

	public boolean isHome() {
		return this.state == HOME;
	}

	public boolean isAway() {
		return this.state == AWAY;
	}

	public int lootCount() {
		return this.loot.stream().mapToInt(ItemStack::getCount).sum();
	}

	public List<ItemStack> getDelivered() {
		return this.delivered;
	}

	// A compass on the Mason: the first one teaches it (the layer before the diamond hoe), then it toggles staying home.
	void useCompass(final Player player, final ItemStack compass) {
		if (!this.explorer) {
			this.explorer = true;
			this.homebody = true;   // 12-28 Lonzi: it learns, but stays home until a compass click sends it
			if (!player.hasInfiniteMaterials()) {
				compass.shrink(1);
			}
			this.mason.playSound(SoundEvents.SMITHING_TABLE_USE, 1.0F, 1.0F);
			if (this.mason.level() instanceof ServerLevel level) {
				level.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.mason.getX(), this.mason.getY() + 0.7, this.mason.getZ(), 12, 0.3, 0.4, 0.3, 0.0);
			}
			TuffMason.tell(player, Component.translatable("entity.wardenheart.tuff_mason.tier_explorer"));
		} else if (this.state != HOME) {
			TuffMason.tell(player, Component.translatable("entity.wardenheart.tuff_mason.expedition_busy"));
		} else if (this.homebody) {   // 12-28: a compass click switches trips on / off, the compass stays with the player
			this.homebody = false;
			TuffMason.tell(player, Component.translatable("entity.wardenheart.tuff_mason.expedition_on"));
		} else {
			this.homebody = true;
			TuffMason.tell(player, Component.translatable("entity.wardenheart.tuff_mason.expedition_off"));
		}
	}

	// Every tick on the server, AI or not (while away it has no AI).
	void tick(final ServerLevel level) {
		this.stateTicks++;
		switch (this.state) {
			case HOME -> {
				if (this.stateTicks % CHECK_TICKS == 0 && canSetOff(level)) {
					setOff(level);
				}
			}
			case LEAVING -> {
				if (this.mason.getGuard() != MasonFighter.WORK || this.mason.getChest() == null) {
					backHome(); // ordered to follow/stay or lost its chest on the way out
				}
			}
			case AWAY -> {
				hide();
				if (this.stateTicks % 20 == 0 && elapsed(level, this.startClock, this.startGame) >= this.days * TRIP_TICKS_PER_DAY) {
					reappear(level);
				}
			}
			case RETURNING -> {
				if (this.bells > 0 && this.stateTicks % 20 == 1 && this.mason.getChest() != null) {
					BlockPos chest = this.mason.getChest();
					level.playSound(null, chest, SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 3.0F, 1.0F);
					this.bells--;
				}
			}
			default -> {
			}
		}
	}

	// Ticks since `clock`/`game`: sleeping or /time moves the overworld clock, so the bigger of the two counts.
	private static long elapsed(final ServerLevel level, final long clock, final long game) {
		return Math.max(level.getOverworldClockTime() - clock, level.getGameTime() - game);
	}

	private boolean canSetOff(final ServerLevel level) {
		BlockPos chest = this.mason.getChest();
		return this.explorer && !this.homebody && this.mason.getGuard() == MasonFighter.WORK && chest != null && level.isLoaded(chest)
				&& !this.mason.isPassenger() && this.mason.carriesNothing()
				&& (this.backClock == Long.MIN_VALUE || elapsed(level, this.backClock, this.backGame) >= DAY)
				&& broughtThingsTaken(level);
	}

	// Most of what it brought last time is out of the chest.
	private boolean broughtThingsTaken(final ServerLevel level) {
		Container container = this.mason.chestContainer(level);
		if (container == null || this.delivered.isEmpty()) {
			return true;
		}
		int total = 0;
		int left = 0;
		for (ItemStack brought : this.delivered) {
			int inChest = 0;
			for (int slot = 0; slot < container.getContainerSize(); slot++) {
				ItemStack stack = container.getItem(slot);
				if (ItemStack.isSameItemSameComponents(stack, brought)) {
					inChest += stack.getCount();
				}
			}
			total += brought.getCount();
			left += Math.min(inChest, brought.getCount());
		}
		return left <= total * LEFT_IN_CHEST;
	}

	private void setOff(final ServerLevel level) {
		this.stash = this.mason.getItemBySlot(EquipmentSlot.MAINHAND).copy();
		this.mason.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.COMPASS));
		this.mason.clearHome();
		this.state = LEAVING;
		this.stateTicks = 0;
		this.unseen = 0;
		RandomSource random = this.mason.getRandom();
		this.vanishAfter = fastForTests ? 40 : VANISH_TICKS;
		this.days = MIN_DAYS + random.nextInt(MAX_DAYS - MIN_DAYS + 1);
		this.mason.sayToOwner(Component.translatable("entity.wardenheart.tuff_mason.expedition_left"));
	}

	// LEAVING, from the goal: keep walking away from the nearest player (or the chest), gone once out of sight long enough.
	private void leaveTick(final ServerLevel level) {
		BlockPos chest = this.mason.getChest();
		if (chest == null) {
			return;
		}
		Player near = level.getNearestPlayer(this.mason, 32.0);
		if (this.mason.getNavigation().isDone() || this.stateTicks % 60 == 0) {
			Vec3 from = near != null ? near.position() : Vec3.atCenterOf(chest);
			Vec3 to = LandRandomPos.getPosAway(this.mason, 16, 7, from);
			if (to != null) {
				this.mason.getNavigation().moveTo(to.x, to.y, to.z, 0.7);
			}
		}
		boolean far = this.mason.distanceToSqr(Vec3.atCenterOf(chest)) > VANISH_DISTANCE * VANISH_DISTANCE;
		if ((this.stateTicks >= this.vanishAfter || far) && level.isLoaded(chest)) {
			level.sendParticles(ParticleTypes.POOF, this.mason.getX(), this.mason.getY() + 0.5, this.mason.getZ(), 12, 0.3, 0.4, 0.3, 0.02);
			level.playSound(null, this.mason.blockPosition(), SoundEvents.CHICKEN_EGG, SoundSource.NEUTRAL, 0.6F, 0.7F);
			vanish(level, chest);
		}
	}

	private void vanish(final ServerLevel level, final BlockPos chest) {
		this.mason.getNavigation().stop();
		this.mason.teleportTo(chest.getX() + 0.5, chest.getY() + 1.0, chest.getZ() + 0.5);
		this.state = AWAY;
		this.stateTicks = 0;
		this.startClock = level.getOverworldClockTime();
		this.startGame = level.getGameTime();
		hide();
	}

	// While away it waits hidden at its chest: invisible, no AI, can't be hit, pushed or targeted (see TuffMason).
	private void hide() {
		this.mason.setInvisible(true);
		this.mason.setPermanentlyInvulnerable(true);
		this.mason.setNoAi(true);
		this.mason.setNoGravity(true);
		this.mason.setSilent(true);
		this.mason.noPhysics = true;
		this.mason.setDeltaMovement(Vec3.ZERO);
	}

	private void show() {
		this.mason.setInvisible(false);
		this.mason.setPermanentlyInvulnerable(false);
		this.mason.setNoAi(false);
		this.mason.setNoGravity(false);
		this.mason.setSilent(false);
		this.mason.noPhysics = false;
	}

	private void reappear(final ServerLevel level) {
		BlockPos chest = this.mason.getChest();
		if (chest == null) {
			show();
			backHome();
			return;
		}
		BlockPos spot = returnSpot(level, chest, this.mason.getRandom());
		this.mason.teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
		show();
		this.loot.clear();
		this.loot.addAll(rollLoot(this.days, this.mason.getRandom()));
		this.state = RETURNING;
		this.stateTicks = 0;
		this.bells = BELLS;
		this.mason.tellOwner(Component.translatable("entity.wardenheart.tuff_mason.expedition_back"));   // action bar, the bells ring
	}

	// A dry spot on the surface 20-28 blocks from the chest (loaded), or right on the chest.
	private static BlockPos returnSpot(final ServerLevel level, final BlockPos chest, final RandomSource random) {
		for (int i = 0; i < 12; i++) {
			double angle = random.nextDouble() * Math.PI * 2;
			int dist = Mth.nextInt(random, RETURN_MIN, RETURN_MAX);
			int x = chest.getX() + (int) Math.round(Math.cos(angle) * dist);
			int z = chest.getZ() + (int) Math.round(Math.sin(angle) * dist);
			if (!level.isLoaded(new BlockPos(x, chest.getY(), z))) {
				continue;
			}
			BlockPos top = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
			if (level.getFluidState(top.below()).isEmpty() && level.getFluidState(top).isEmpty() && Math.abs(top.getY() - chest.getY()) < 24) {
				return top;
			}
		}
		return chest.above();
	}

	// RETURNING, from the goal: walk to the chest and unpack.
	private void returnTick(final ServerLevel level) {
		BlockPos chest = this.mason.getChest();
		if (chest == null) {
			dropLoot(level);
			backHome();
			return;
		}
		if (this.stateTicks > RETURN_GIVE_UP) {
			this.mason.teleportTo(chest.getX() + 0.5, chest.getY() + 1.0, chest.getZ() + 0.5);
		}
		if (this.mason.walkTo(chest, 2.6)) {
			unpack(level, chest);
		}
	}

	private void unpack(final ServerLevel level, final BlockPos chest) {
		Container container = this.mason.chestContainer(level);
		this.delivered.clear();
		for (ItemStack stack : this.loot) {
			this.delivered.add(stack.copy());
			ItemStack rest = container == null ? stack : HopperBlockEntity.addItem(null, container, stack, null);
			if (!rest.isEmpty()) {
				level.addFreshEntity(new ItemEntity(level, this.mason.getX(), this.mason.getY() + 0.5, this.mason.getZ(), rest));
			}
		}
		this.loot.clear();
		// The welcome: villagers cheering and chattering, fireworks crackling (vanilla has no fanfare - this is what a won raid sounds like).
		level.playSound(null, chest, SoundEvents.VILLAGER_CELEBRATE, SoundSource.NEUTRAL, 1.5F, 1.0F);
		level.playSound(null, chest, SoundEvents.VILLAGER_AMBIENT, SoundSource.NEUTRAL, 1.2F, 0.9F);
		level.playSound(null, chest, SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 1.2F, 1.15F);
		level.playSound(null, chest, SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.NEUTRAL, 1.5F, 1.0F);
		level.sendParticles(ParticleTypes.HAPPY_VILLAGER, chest.getX() + 0.5, chest.getY() + 1.2, chest.getZ() + 0.5, 20, 0.6, 0.4, 0.6, 0.0);
		this.mason.sayToOwner(Component.translatable("entity.wardenheart.tuff_mason.expedition_home"));
		this.backClock = level.getOverworldClockTime();
		this.backGame = level.getGameTime();
		backHome();
	}

	// Back to normal life at the chest, the stashed item back in its hand.
	private void backHome() {
		if (this.mason.getItemBySlot(EquipmentSlot.MAINHAND).is(Items.COMPASS)) {
			this.mason.setItemSlot(EquipmentSlot.MAINHAND, this.stash);
		}
		this.stash = ItemStack.EMPTY;
		this.state = HOME;
		this.stateTicks = 0;
		this.mason.goHome();
	}

	private void dropLoot(final ServerLevel level) {
		for (ItemStack stack : this.loot) {
			level.addFreshEntity(new ItemEntity(level, this.mason.getX(), this.mason.getY() + 0.5, this.mason.getZ(), stack));
		}
		this.loot.clear();
	}

	// Picked up or killed on the way: the loot drops, the hand item comes back (the compass stays learnt).
	void cancel(final ServerLevel level) {
		dropLoot(level);
		if (this.state != HOME) {
			if (this.state == AWAY) {
				show();
			}
			backHome();
		}
	}

	// What it brings from a trip of `days` days.
	public static List<ItemStack> rollLoot(final int days, final RandomSource random) {
		List<ItemStack> out = new ArrayList<>();
		int kits = days >= 4 ? 2 : 1;
		int total = KITS.stream().mapToInt(Kit::weight).sum();
		for (int k = 0; k < kits; k++) {
			int roll = random.nextInt(total);
			for (Kit kit : KITS) {
				roll -= kit.weight();
				if (roll < 0) {
					for (Find find : kit.finds()) {
						if (random.nextFloat() < find.chance()) {
							out.add(new ItemStack(find.item(), Mth.nextInt(random, find.min(), find.max())));
						}
					}
					break;
				}
			}
		}
		if (random.nextFloat() < LUCKY_PER_DAY * days) {
			int luckyTotal = (int) LUCKY.stream().mapToDouble(Find::chance).sum();
			int roll = random.nextInt(luckyTotal);
			for (Find find : LUCKY) {
				roll -= (int) find.chance();
				if (roll < 0) {
					out.add(new ItemStack(find.item(), Mth.nextInt(random, find.min(), find.max())));
					break;
				}
			}
		}
		return out;
	}

	void save(final ValueOutput output) {
		output.putBoolean("Explorer", this.explorer);
		output.putBoolean("Homebody", this.homebody);
		output.putInt("Trip", this.state);
		output.putInt("TripDays", this.days);
		output.putLong("TripClock", this.startClock);
		output.putLong("TripGame", this.startGame);
		output.putLong("BackClock", this.backClock);
		output.putLong("BackGame", this.backGame);
		output.putInt("TripTicks", this.stateTicks);
		output.putInt("VanishAfter", this.vanishAfter);
		if (!this.stash.isEmpty()) {
			output.store("TripStash", ItemStack.CODEC, this.stash);
		}
		output.store("TripLoot", ItemStack.CODEC.listOf(), this.loot);
		output.store("TripDelivered", ItemStack.CODEC.listOf(), this.delivered);
	}

	void load(final ValueInput input) {
		this.explorer = input.getBooleanOr("Explorer", false);
		this.homebody = input.getBooleanOr("Homebody", false);
		this.state = input.getIntOr("Trip", HOME);
		this.days = input.getIntOr("TripDays", MIN_DAYS);
		this.startClock = input.getLongOr("TripClock", 0L);
		this.startGame = input.getLongOr("TripGame", 0L);
		this.backClock = input.getLongOr("BackClock", Long.MIN_VALUE);
		this.backGame = input.getLongOr("BackGame", 0L);
		this.stateTicks = input.getIntOr("TripTicks", 0);
		this.vanishAfter = input.getIntOr("VanishAfter", VANISH_TICKS);
		this.stash = input.read("TripStash", ItemStack.CODEC).orElse(ItemStack.EMPTY);
		this.loot.clear();
		input.read("TripLoot", ItemStack.CODEC.listOf()).ifPresent(this.loot::addAll);
		this.delivered.clear();
		input.read("TripDelivered", ItemStack.CODEC.listOf()).ifPresent(this.delivered::addAll);
		if (this.state == AWAY) {
			hide();
		}
	}

	// Walking out and back home; the rest of the trip happens in tick() (while away it has no AI to run goals).
	static final class TripGoal extends Goal {
		private final TuffMason mason;

		TripGoal(final TuffMason mason) {
			this.mason = mason;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			int state = this.mason.expedition().state;
			return state == LEAVING || state == RETURNING;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			if (this.mason.level() instanceof ServerLevel level) {
				MasonExpedition trip = this.mason.expedition();
				if (trip.state == LEAVING) {
					trip.leaveTick(level);
				} else if (trip.state == RETURNING) {
					trip.returnTick(level);
				}
			}
		}
	}
}
