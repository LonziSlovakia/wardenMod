package sk.kormos.wardenway.client.block;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.Direction;
import org.jspecify.annotations.Nullable;

public class FrozenCacheRenderState extends BlockEntityRenderState {
	public final ItemStackRenderState itemState = new ItemStackRenderState();
	public float progress; // 0 frozen in, 1 about to fall out
	public float spin;
	public @Nullable Direction face;
}
