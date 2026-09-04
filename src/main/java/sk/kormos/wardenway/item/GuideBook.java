package sk.kormos.wardenway.item;

import java.util.List;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

import sk.kormos.wardenway.WardenHeart;

/**
 * Roadmap step 13 (last step, by the user's own explicit ordering - after everything else,
 * including step 12 cosmetics): an in-game written_book explaining the mod's own systems, handed to
 * the player automatically the first time they join a world. Deliberately structured in five
 * chapters of INCREASING spoiler level, per the user's own design - a player can stop reading
 * whenever they've learned enough and not have later chapters (recipes, exact bonuses, the whole
 * boss fight) spoiled for them:
 *   1. Just the special items' names.
 *   2. Just the raw ingredients needed overall - no amounts, no recipes.
 *   3. Where the 4 non-craftable items actually come from.
 *   4. Every actual recipe.
 *   5. What everything actually does - armor bonuses, tool modes, the whole Ancient Portal/pocket
 *      dimension boss fight, all of it.
 *
 * "First join" is tracked via a persistent Fabric data attachment (RECEIVED_GUIDE_BOOK) rather than
 * e.g. checking inventory contents - the player could have moved/dropped/used the book by the time
 * they reconnect, and this needs to fire exactly once per player, ever, not "once per session they
 * happen not to be carrying it".
 */
public class GuideBook {
	private static final String TITLE = "WardenHeart Guide";
	private static final String AUTHOR = "Lonzi & Claude";

	private static final AttachmentType<Boolean> RECEIVED_GUIDE_BOOK =
			AttachmentRegistry.createPersistent(WardenHeart.id("received_guide_book"), Codec.BOOL);

	private GuideBook() {
	}

	public static void register() {
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayer player = handler.player;
			if (player.hasAttached(RECEIVED_GUIDE_BOOK)) {
				return;
			}

			player.setAttached(RECEIVED_GUIDE_BOOK, true);
			player.getInventory().add(createBookStack());
		});
	}

	private static ItemStack createBookStack() {
		ItemStack stack = new ItemStack(Items.WRITTEN_BOOK);
		List<Filterable<Component>> pages = PAGES.stream()
				.map(text -> Filterable.<Component>passThrough(Component.literal(text)))
				.toList();
		stack.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(TITLE), AUTHOR, 0, pages, true));
		return stack;
	}

	private static final List<String> PAGES = List.of(
			// --- Cover ---
			"WardenHeart\n\nA guide to everything this world adds - written so you can read only as far as you like. Each chapter reveals more than the last; nothing here is required reading.\n\nCh.1 Special Items\nCh.2 What You'll Need\nCh.3 The Rare Stuff\nCh.4 Every Recipe\nCh.5 What It All Does",

			// --- Chapter 1: names only ---
			"Chapter 1\nSpecial Items\n\nJust the names - what each one does comes later.\n\nWarden Heart\nWarden Upgrade Smithing Template\nWarden Pickaxe\nWarden Axe\nWarden Sword\nWarden Shovel",
			"Warden Hoe\nWarden Bow\nWarden Spear\nWarden Helmet\nWarden Chestplate\nWarden Leggings\nWarden Boots\nEcho Shears\nClaw",
			"Void Shard\nAncient Flint\nResonant Igniter\nWarden Skull\nSiphoning Table\n\nThat's all twenty. On to what you'll need to get them.",

			// --- Chapter 2: raw ingredients, no amounts/recipes ---
			"Chapter 2\nWhat You'll Need\n\nJust the ingredients - not amounts, not recipes. Keep an eye out for these while you explore and you'll be ready when the time comes.\n\nBone\nResin Clump\nEcho Shard\nNether Star",
			"Reinforced Deepslate\nHeavy Core\nPhantom Membrane\nPrismarine Shard\nPrismarine Crystals\nPrismarine (the block)\nBreeze Rod\nIron Ingot",
			"Bookshelf\nSponge\nNetherite tools & armor, plus a plain Bow\n\nAnd a few things you make along the way become ingredients themselves - Warden Heart, Void Shard, Ancient Flint, and the Template.",

			// --- Chapter 3: non-craftable items, where they come from ---
			"Chapter 3\nThe Rare Stuff\n\nFour things in this mod can't be crafted from scratch. Here's where each one actually comes from.",
			"Void Shard\nEnd City. Check the ship's item frame - it replaced what used to sit there.\n\nWarden Heart\nWardens drop it - not guaranteed every kill, so don't count on exactly one per fight.",
			"Warden Upgrade Smithing Template\nA rare find in Ancient City chests. Once you have a single one, you can craft more copies of it yourself - see Chapter 4.",
			"Warden Skull\nA guaranteed trophy from a certain boss fight, reached through a portal you'll need to build deep inside an Ancient City. More on that in Chapter 5.",

			// --- Chapter 4: every recipe ---
			"Chapter 4\nEvery Recipe\n\nExact patterns and ingredients, item by item.",
			"Claw (shaped)\nB R B\n_ B _\nB = Bone\nR = Resin Clump",
			"Echo Shears (shaped)\n_ #\n# _\n# = Echo Shard",
			"Ancient Flint (shapeless)\nVoid Shard + 4x Echo Shard",
			"Resonant Igniter (shapeless)\nAncient Flint + Nether Star",
			"Warden Upgrade Smithing Template - duplicate (shaped, makes 2)\nE T E\nE R E\nE E E\nE = Echo Shard\nT = the Template itself\nR = Reinforced Deepslate",
			"Elytra (shaped)\nP B P\nB H B\nP B P\nP = Phantom Membrane\nB = Bone\nH = Heavy Core",
			"Trident (shaped)\n_ C S\nC B C\nB C _\nS = Prismarine Shard\nC = Prismarine Crystals\nB = Breeze Rod",
			"Siphoning Table (shaped)\nP I P\n_ B _\nP = Prismarine\nI = Iron Ingot\nB = Bookshelf",
			"Warden Gear (smithing table, all 11 pieces)\nSame formula every time:\nWarden Upgrade Smithing Template\n+ the matching Netherite piece\n+ Warden Heart\n\nWorks on: Pickaxe, Axe, Sword, Shovel, Hoe, Helmet, Chestplate, Leggings, Boots, Spear.",
			"Warden Bow is the one exception - it upgrades from a plain vanilla Bow instead of a netherite one. Same Template + Warden Heart otherwise.",

			// --- Chapter 5: everything, fully spoiled ---
			"Chapter 5\nWhat It All Does\n\nEverything, spelled out. If you've read this far, there's nothing left to spoil.",
			"Warden Helmet\nWater Breathing and Night Vision, permanently, no potion needed.",
			"Warden Chestplate\nA good chance to reflect real damage back at anyone who hits you.",
			"Warden Leggings\nSprinting costs no hunger.",
			"Warden Boots\nComplete immunity to fall damage.",
			"Full Warden Armor Set\nWear all four pieces together and Sculk Sensors and Shriekers stop noticing you exist at all - and you become immune to the Darkness effect. Total stealth from the deep dark.",
			"Warden Sword\nA solid hit at full swing strength heals you for part of the damage you just dealt. Spam-clicking won't trigger it - has to be a real, fully-charged swing.",
			"Warden Pickaxe, Axe, Shovel, Hoe\nEach has multiple mining or farming modes you can cycle through - single block, an area, a whole vein, a whole tree, depending on the tool. The Pickaxe is also the only tool that can mine Reinforced Deepslate at all.",
			"Warden Bow\nAlways fires Spectral Arrows, and hits harder than a normal bow: +2 damage flat, plus up to another +2.5 hearts the further the arrow actually flew before hitting (capped at 100 blocks). Point-blank spam won't get that bonus - a real long shot will.",
			"Warden Bow, continued\nHas a second mode too, on a cooldown, that unleashes a Sonic Boom instead of firing an arrow at all - real damage and knockback in an area, no ammo required.",
			"Warden Spear\nA proper thrown weapon in its own right, tougher and harder-hitting than any netherite gear.",
			"Claw\nHeld in your hand, triples how far you can reach - both blocks and entities.",
			"Echo Shears\nOrdinary shears otherwise, but they can clear an entire connected patch of leaves in one go.",
			"Siphoning Table\nDisenchanting, without touching the Grindstone. Combine an enchanted item, a book, and a Sponge to pull ONE specific enchantment off into its own book.",
			"Anvils & Enchanting\nThe old 'Too Expensive!' cap is raised, and repair cost no longer doubles with every single use. Enchantments can now be merged past their old vanilla caps too - Fortune V and beyond are real, if you can find or make the books.",
			"Elytra & Trident\nNeither comes from where you'd expect anymore - see Chapter 4 for the new recipes, and Chapters 2-3 for what feeds into them.",
			"The Ancient Portal\nBuilt from Reinforced Deepslate, found naturally inside Ancient Cities. Light it with a Resonant Igniter (3 uses only) to open a passage to somewhere else entirely.",
			"That somewhere holds one boss: a Warden unlike any other - bigger, slower, and far tougher. It fights in three phases, each demanding a different tool to break its shield: Pickaxe first, then Axe, then Hoe.",
			"Hidden Shriekers watch the arena too - disturb one and something else might answer. Defeat the boss and it drops a real haul: Warden Hearts, sculk materials, its own skull as a trophy, 1-4 Warden Upgrade Smithing Templates, a mountain of XP, and Hero of the Village for a while.",
			"Lost the fight, or want to go again? Build a 3x3 Reinforced Deepslate frame anywhere in that dimension and place a single Sculk block in the center - the boss returns.",

			// --- Closing ---
			"With love,\nLonzi & Claude");
}
