package sk.kormos.wardenway.client.entity;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class SculkTyrantRenderState extends LivingEntityRenderState {
	public boolean awake;
	public int action;
	public float actionTime;
	public boolean punchLeft;
	public float roar; // 0..1, how wide it roars now (the specks flare up with it)
}
