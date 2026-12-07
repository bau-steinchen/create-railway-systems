package de.bausteinchen.railwaysystems.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SmartBlockEntityRenderer;

import de.bausteinchen.railwaysystems.RailwaySystems;
import de.bausteinchen.railwaysystems.crossing.BarrierSide;
import de.bausteinchen.railwaysystems.crossing.CrossingBarrierBlock;
import de.bausteinchen.railwaysystems.crossing.CrossingBarrierBlockEntity;
import net.createmod.catnip.math.AngleHelper;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draws the barrier boom from segments one block long each ({@link #BOOM}), swung around the pivot
 * at the front of the drive. Value box and frequency slots are drawn by the {@link SmartBlockEntityRenderer}.
 */
public class CrossingBarrierRenderer extends SmartBlockEntityRenderer<CrossingBarrierBlockEntity> {

	/** Boom segment: from x = 0 to 16 px, centered on y = 0 and z = 0 (pivot at the origin) */
	public static final ResourceLocation BOOM = RailwaySystems.asResource("block/bue_schrankenbaum");
	/** End piece with red light, at the end of the last segment */
	public static final ResourceLocation BOOM_TIP = RailwaySystems.asResource("block/bue_schrankenbaum_ende");

	public CrossingBarrierRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	protected void renderSafe(CrossingBarrierBlockEntity be, float partialTicks, PoseStack ms,
		MultiBufferSource buffer, int light, int overlay) {
		super.renderSafe(be, partialTicks, ms, buffer, light, overlay);
		BlockState state = be.getBlockState();
		if (!(state.getBlock() instanceof CrossingBarrierBlock))
			return;

		// models are designed facing north; a viewer in front sees +x as "left"
		boolean left = state.getValue(CrossingBarrierBlock.SIDE) == BarrierSide.LEFT;
		float sign = left ? 1 : -1;
		VertexConsumer consumer = buffer.getBuffer(RenderType.cutout());

		ms.pushPose();
		ms.translate(0.5, 0, 0.5);
		ms.mulPose(Axis.YP.rotationDegrees(AngleHelper.horizontalAngle(state.getValue(CrossingBarrierBlock.FACING)
			.getOpposite())));
		ms.translate(-0.5, 0, -0.5);
		ms.translate(0.5, CrossingBarrierBlock.PIVOT_Y / 16, CrossingBarrierBlock.PIVOT_Z / 16);
		ms.mulPose(Axis.ZP.rotationDegrees(sign * be.getAngle(partialTicks)));
		if (!left)
			// segments point along +x; turn them to the right side around the vertical axis through the pivot
			ms.mulPose(Axis.YP.rotationDegrees(180));

		int length = be.getLength();
		for (int i = 0; i < length; i++) {
			SignalOverlayRenderer.draw(ms, consumer, state, BOOM, light, overlay);
			ms.translate(1, 0, 0);
		}
		SignalOverlayRenderer.draw(ms, consumer, state, BOOM_TIP, light, overlay);
		ms.popPose();
	}

	@Override
	public boolean shouldRenderOffScreen(CrossingBarrierBlockEntity be) {
		return true;
	}

}
