package sk.kormos.wardenway.client.entity;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.jspecify.annotations.Nullable;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.item.DyeColor;

public class TuffMasonRenderState extends LivingEntityRenderState {
	public int tier;
	public int load;
	public @Nullable DyeColor beltColor;
	public final ItemStackRenderState activityIcon = new ItemStackRenderState();
}
