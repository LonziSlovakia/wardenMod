package sk.kormos.wardenway.client.entity;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.jspecify.annotations.Nullable;

import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.world.item.DyeColor;

public class TuffMasonRenderState extends ArmedEntityRenderState {  // armed: the fighter's sword and bow (12-20)
	public int tier;
	public int load;
	public boolean sitting;   // on a cushion
	public boolean asleep;    // eyes closed: asleep on its cushion, or hungry
	public boolean cushion;   // 12-27: asleep with nothing to do - a cushion is drawn under it (TuffMasonRenderer)
	public DyeColor cushionColor = DyeColor.WHITE;
	public @Nullable DyeColor beltColor;
	public final ItemStackRenderState activityIcon = new ItemStackRenderState();
}
