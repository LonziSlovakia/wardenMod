package sk.kormos.wardenway.wish;

import com.mojang.serialization.Codec;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.entity.ModEntities;

/**
 * Wishing Witch: now and then a swamp hut holds her instead of a witch (HUT_CHANCE, SwampHutPieceMixin) -
 * a healthy-looking witch in a dark blue robe and red belt. Each player gets exactly ONE deal with her kind
 * in the whole game: she names one random thing she wants (any item a survival player can get; fixed per
 * player, so closing the window doesn't reroll it) and gives one piece of anything the player names.
 * Both facts live on the player and survive death. She can't be hurt, so nobody loses their wish to a stray arrow.
 */
public class WishWitch extends PathfinderMob {
	public static final float HUT_CHANCE = 0.5F;
	private static final int HOME_RADIUS = 4;

	private static final AttachmentType<Boolean> WISHED = AttachmentRegistry.create(WardenHeart.id("wish_used"),
			builder -> builder.persistent(Codec.BOOL).copyOnDeath());

	// Spent = she already granted a wish: the stone on her hat is out and she gives no more.
	private static final EntityDataAccessor<Boolean> SPENT = SynchedEntityData.defineId(WishWitch.class, EntityDataSerializers.BOOLEAN);

	private @Nullable String request;

	public WishWitch(final EntityType<? extends WishWitch> type, final Level level) {
		super(type, level);
		this.setPersistenceRequired();
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(WishTextPayload.TYPE, WishTextPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(WishTextPayload.TYPE, (payload, context) -> {
			if (context.player().containerMenu instanceof WishMenu menu) {
				menu.setWishText(payload.text());
			}
		});
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 26.0).add(Attributes.MOVEMENT_SPEED, 0.25);
	}

	// Called for every witch a swamp hut is about to spawn: true = a Wishing Witch took her place.
	public static boolean tryReplace(final ServerLevelAccessor level, final Entity witch, final RandomSource random) {
		if (!(witch instanceof Witch) || random.nextFloat() >= HUT_CHANCE) {
			return false;
		}

		WishWitch wishWitch = ModEntities.WISH_WITCH.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
		if (wishWitch == null) {
			return false;
		}

		wishWitch.snapTo(witch.getX(), witch.getY(), witch.getZ(), 0.0F, 0.0F);
		level.addFreshEntityWithPassengers(wishWitch);
		return true;
	}

	public static boolean hasWished(final ServerPlayer player) {
		return player.getAttachedOrElse(WISHED, false);
	}

	public static void markWished(final ServerPlayer player) {
		player.setAttached(WISHED, true);
	}

	// What this witch asks for: one random item picked when she is created and kept (so closing the window
	// doesn't reroll it) - every witch wants something different. (v1.2 first stored it on the player, which
	// made every witch ask for the same thing.)
	public Item getRequest() {
		Item item = this.request == null ? null : BuiltInRegistries.ITEM.getOptional(Identifier.parse(this.request)).orElse(null);
		if (item == null) {
			item = WishPool.randomRequest(this.getRandom(), this.level().enabledFeatures());
			this.request = BuiltInRegistries.ITEM.getKey(item).toString();
		}
		return item;
	}

	public boolean isSpent() {
		return this.entityData.get(SPENT);
	}

	// The wish is granted: the stone goes out with a little puff of smoke and a fizz.
	public void markSpent(final ServerLevel level) {
		this.entityData.set(SPENT, true);
		Vec3 hat = this.position().add(0.0, this.getBbHeight() + 0.35, 0.0);
		level.sendParticles(ParticleTypes.SMOKE, hat.x, hat.y, hat.z, 14, 0.08, 0.08, 0.08, 0.01);
		level.sendParticles(ParticleTypes.DUST_PLUME, hat.x, hat.y, hat.z, 5, 0.05, 0.05, 0.05, 0.0);
		level.playSound(null, hat.x, hat.y, hat.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.6F, 1.6F);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(SPENT, false);
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putString("Request", getRequest() == null ? "" : this.request);
		output.putBoolean("Spent", isSpent());
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		this.request = input.getString("Request").filter(text -> !text.isEmpty()).orElse(null);
		this.entityData.set(SPENT, input.getBooleanOr("Spent", false));
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8.0F));
		this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.6));
		this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		if (!this.hasHome()) {
			this.setHomeTo(this.blockPosition(), HOME_RADIUS); // stays in and around her hut
		}
	}

	@Override
	protected InteractionResult mobInteract(final Player player, final InteractionHand hand) {
		if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer serverPlayer) {
			serverPlayer.openMenu(new SimpleMenuProvider((id, inventory, user) -> new WishMenu(id, inventory, this),
					Component.translatable("container.wardenheart.wish")));
			this.playSound(SoundEvents.WITCH_AMBIENT, 1.0F, 1.4F);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float damage) {
		return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurtServer(level, source, damage);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.WITCH_AMBIENT;
	}

	@Override
	public float getVoicePitch() {
		return 1.4F; // a friendlier, higher voice than a real witch
	}
}
