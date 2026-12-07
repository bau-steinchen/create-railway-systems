package de.bausteinchen.railwaysystems.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import de.bausteinchen.railwaysystems.RailwaySystems;
import de.bausteinchen.railwaysystems.signal.LinkedSignal;
import de.bausteinchen.railwaysystems.signal.LinkedSignalBlockEntity;
import de.bausteinchen.railwaysystems.signal.MountedSignalBlock;
import de.bausteinchen.railwaysystems.signal.SignalFeature;
import de.bausteinchen.railwaysystems.signal.SignalLetterBehaviour;
import de.bausteinchen.railwaysystems.signal.SignalOptions.Supplement;
import de.bausteinchen.railwaysystems.signal.hv.SemaphoreSignalBlock;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Draws a signal's supplementary indicators (Zs2, Zs2v, Zs3, Zs3v, Zs1/Zs7/Zs8, Zs6, identification light) from
 * the block entity's data, plus the swinging arms of semaphore signals. The models are at
 * {@code block/overlay/<signal>/<part>} or {@code block/semaphore_arm} and, like the signal models, are
 * designed with the screen facing north.
 */
public class SignalOverlayRenderer extends SafeBlockEntityRenderer<LinkedSignalBlockEntity> {

	/** Arm model; pivot at (8, 8, 8) px, the arm points along -x (to the right as seen from the train). */
	public static final ResourceLocation SEMAPHORE_ARM = RailwaySystems.asResource("block/semaphore_arm");
	/** Pivots of the upper and lower arm in model space (pixels), as in the asset generator. */
	private static final double[][] ARM_PIVOTS = { { 6, 42, 5 }, { 6, 26, 5 } };

	public SignalOverlayRenderer(BlockEntityRendererProvider.Context context) {}

	/**
	 * All overlay models of a signal, for registration when models are loaded.
	 */
	public static List<ResourceLocation> getModels(Block block, Set<SignalFeature> features) {
		List<String> parts = new ArrayList<>();
		for (SignalFeature feature : features) {
			switch (feature) {
				case ZS3, ZS3V -> {
					String name = feature == SignalFeature.ZS3 ? "zs3" : "zs3v";
					parts.add(name + "_box");
					for (int n = 1; n <= 9; n++)
						parts.add(name + "_" + n);
				}
				case ZS2, ZS2V -> {
					String name = feature == SignalFeature.ZS2 ? "zs2" : "zs2v";
					parts.add(name + "_box");
					for (int n = 1; n <= SignalLetterBehaviour.LETTERS; n++)
						parts.add(name + "_" + n);
				}
				// Zs8 uses the Zs6 box
				case SUPPLEMENT -> parts.addAll(List.of("zs1_off", "zs1_on", "zs7_off", "zs7_on", "zs8_on"));
				case ZS6 -> parts.addAll(List.of("zs6_box", "zs6_on"));
				case IDENT_LIGHT -> parts.addAll(List.of("ident_light_off", "ident_light_on"));
			}
		}
		return parts.stream()
			.map(part -> model(block, part))
			.toList();
	}

	private static ResourceLocation model(Block block, String part) {
		return RailwaySystems.asResource("block/overlay/" + BuiltInRegistries.BLOCK.getKey(block)
			.getPath() + "/" + part);
	}

	@Override
	protected void renderSafe(LinkedSignalBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
		int light, int overlay) {
		BlockState state = be.getBlockState();
		if (!(state.getBlock() instanceof LinkedSignal signal) || !state.hasProperty(MountedSignalBlock.FACING))
			return;
		Set<SignalFeature> features = signal.getFeatures();
		boolean form = state.getBlock() instanceof SemaphoreSignalBlock;
		if (features.isEmpty() && !form)
			return;

		Block block = state.getBlock();
		boolean proceed = signal.showsProceed(state);
		VertexConsumer consumer = buffer.getBuffer(RenderType.cutout());

		ms.pushPose();
		ms.translate(0.5, 0, 0.5);
		ms.mulPose(Axis.YP.rotationDegrees(-yRotation(state.getValue(MountedSignalBlock.FACING))));
		ms.translate(-0.5, 0, -0.5);
		if (state.hasProperty(MountedSignalBlock.MOUNT)) {
			// on a rotated mast the head turns around the mast center (model space 8/24 px), clockwise
			double tilt = MountedSignalBlock.tiltDegrees(state);
			if (tilt != 0) {
				ms.translate(0.5, 0, 1.5);
				ms.mulPose(Axis.YP.rotationDegrees((float) -tilt));
				ms.translate(-0.5, 0, -1.5);
			}
			// mounted at the back, the head sits at the block edge; the overlay models are modelled centered
			ms.translate(0, 0, state.getValue(MountedSignalBlock.MOUNT)
				.getFlushShift() / 16);
		}
		if (form)
			drawArms(be, (SemaphoreSignalBlock) state.getBlock(), partialTicks, ms, consumer, overlay);

		if (features.contains(SignalFeature.ZS3) && be.getZs3() > 0) {
			draw(ms, consumer, state, model(block, "zs3_box"), light, overlay);
			if (proceed)
				draw(ms, consumer, state, model(block, "zs3_" + be.getZs3()), LightTexture.FULL_BRIGHT, overlay);
		}
		if (features.contains(SignalFeature.ZS3V)) {
			draw(ms, consumer, state, model(block, "zs3v_box"), light, overlay);
			if (be.getZs3v() > 0)
				draw(ms, consumer, state, model(block, "zs3v_" + be.getZs3v()), LightTexture.FULL_BRIGHT, overlay);
		}
		if (features.contains(SignalFeature.ZS2) && be.getZs2() > 0) {
			draw(ms, consumer, state, model(block, "zs2_box"), light, overlay);
			if (be.isZs2Lit())
				draw(ms, consumer, state, model(block, "zs2_" + be.getZs2()), LightTexture.FULL_BRIGHT, overlay);
		}
		if (features.contains(SignalFeature.ZS2V)) {
			draw(ms, consumer, state, model(block, "zs2v_box"), light, overlay);
			if (be.getZs2v() > 0)
				draw(ms, consumer, state, model(block, "zs2v_" + be.getZs2v()), LightTexture.FULL_BRIGHT, overlay);
		}
		Supplement supplement = features.contains(SignalFeature.SUPPLEMENT) ? be.getSupplement() : Supplement.NONE;
		if (supplement == Supplement.ZS1 || supplement == Supplement.ZS7) {
			String name = supplement == Supplement.ZS1 ? "zs1" : "zs7";
			boolean lit = be.isSupplementLit();
			draw(ms, consumer, state, model(block, name + (lit ? "_on" : "_off")), lit ? LightTexture.FULL_BRIGHT : light,
				overlay);
		}
		// Zs6 and Zs8 share one box: Zs6 lights up on proceed, Zs8 flashes on stop
		boolean zs6 = features.contains(SignalFeature.ZS6) && be.hasZs6();
		if (zs6 || supplement == Supplement.ZS8) {
			draw(ms, consumer, state, model(block, "zs6_box"), light, overlay);
			if (zs6 && proceed)
				draw(ms, consumer, state, model(block, "zs6_on"), LightTexture.FULL_BRIGHT, overlay);
			else if (supplement == Supplement.ZS8 && be.isSupplementLit())
				draw(ms, consumer, state, model(block, "zs8_on"), LightTexture.FULL_BRIGHT, overlay);
		}
		if (features.contains(SignalFeature.IDENT_LIGHT)) {
			boolean lit = be.isSwitchedOff();
			draw(ms, consumer, state, model(block, lit ? "ident_light_on" : "ident_light_off"),
				lit ? LightTexture.FULL_BRIGHT : light, overlay);
		}

		ms.popPose();
	}

	/**
	 * Rotate the arms around their pivot into the current (animated) position; lit like the block
	 * at the height of the pivot.
	 */
	private static void drawArms(LinkedSignalBlockEntity be, SemaphoreSignalBlock block, float partialTicks,
		PoseStack ms, VertexConsumer consumer, int overlay) {
		for (int arm = 0; arm < block.getArms(); arm++) {
			double[] pivot = ARM_PIVOTS[arm];
			int light = be.getLevel() == null ? LightTexture.FULL_BRIGHT
				: LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos()
					.above((int) (pivot[1] / 16)));
			ms.pushPose();
			ms.translate(pivot[0] / 16, pivot[1] / 16, pivot[2] / 16);
			ms.mulPose(Axis.ZP.rotationDegrees(be.getArmAngle(arm, partialTicks)));
			ms.translate(-0.5, -0.5, -0.5);
			draw(ms, consumer, be.getBlockState(), SEMAPHORE_ARM, light, overlay);
			ms.popPose();
		}
	}

	/**
	 * Rotation as in the blockstate ("y"): north 0°, east 90°, south 180°, west 270°, clockwise.
	 */
	private static float yRotation(Direction facing) {
		return switch (facing) {
			case EAST -> 90;
			case SOUTH -> 180;
			case WEST -> 270;
			default -> 0;
		};
	}

	public static void draw(PoseStack ms, VertexConsumer consumer, BlockState state, ResourceLocation location,
		int light, int overlay) {
		BakedModel model = Minecraft.getInstance()
			.getModelManager()
			.getModel(ModelResourceLocation.standalone(location));
		Minecraft.getInstance()
			.getBlockRenderer()
			.getModelRenderer()
			.renderModel(ms.last(), consumer, state, model, 1, 1, 1, light, overlay, ModelData.EMPTY, RenderType.cutout());
	}

}
