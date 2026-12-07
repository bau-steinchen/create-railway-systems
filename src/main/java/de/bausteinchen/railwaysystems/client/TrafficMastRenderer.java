package de.bausteinchen.railwaysystems.client;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.joml.Vector3f;

import com.simibubi.create.foundation.blockEntity.renderer.SmartBlockEntityRenderer;

import de.bausteinchen.railwaysystems.RailwaySystems;
import de.bausteinchen.railwaysystems.traffic.AbstractMastBlock;
import de.bausteinchen.railwaysystems.traffic.CrosswalkMastBlock;
import de.bausteinchen.railwaysystems.traffic.MastConfig;
import de.bausteinchen.railwaysystems.traffic.TrafficAspect;
import de.bausteinchen.railwaysystems.traffic.TrafficLightBlockEntity;
import de.bausteinchen.railwaysystems.traffic.TrafficMastBlock;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Draws the bend, arm and attachments of a mast arm pole: the signal heads on a traffic light mast, lamp
 * and sign on a crosswalk mast. The pole itself is made of blocks with their own model.
 * The frequency slots of the wireless link are drawn by the {@link SmartBlockEntityRenderer}.
 * <p>
 * Model space as for the signals: signal heads face north; from the driver's view (looking
 * south) left is +x.
 */
public class TrafficMastRenderer<T extends TrafficLightBlockEntity> extends SmartBlockEntityRenderer<T> {

	public static final ResourceLocation BEAM = RailwaySystems.asResource("block/traffic/beam");
	public static final ResourceLocation END_CAP = RailwaySystems.asResource("block/traffic/end_cap");
	public static final ResourceLocation HEAD = RailwaySystems.asResource("block/traffic/vehicle_head");
	public static final ResourceLocation ZEBRA_LAMP = RailwaySystems.asResource("block/traffic/zebra_lamp");
	public static final ResourceLocation ZEBRA_LAMP_ON = RailwaySystems.asResource("block/traffic/zebra_lamp_on");
	public static final ResourceLocation ZEBRA_SIGN = RailwaySystems.asResource("block/traffic/zebra_sign");
	private static final String[] LAMPS = { "red", "yellow", "green" };

	/** Signal head moved forward so that the back of the housing (7 px) touches the pipe (6..10 px) */
	private static final double HEAD_OFFSET_Z = -1 / 16.0;
	private static final int BEND_SEGMENTS = 16;
	private static final Direction[] SIDES = { Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH,
		Direction.WEST, Direction.EAST, null };
	private static final RandomSource RANDOM = RandomSource.create();

	public TrafficMastRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	/**
	 * All models of the renderer, for registration when models are loaded.
	 */
	public static List<ResourceLocation> getModels() {
		List<ResourceLocation> models = new java.util.ArrayList<>(List.of(BEAM, END_CAP, HEAD, ZEBRA_LAMP, ZEBRA_LAMP_ON, ZEBRA_SIGN));
		for (String lamp : LAMPS) {
			models.add(lamp(lamp, false));
			models.add(lamp(lamp, true));
		}
		models.add(RailwaySystems.asResource("block/traffic/vehicle_yellow_blink"));
		return models;
	}

	private static ResourceLocation lamp(String color, boolean on) {
		return RailwaySystems.asResource("block/traffic/vehicle_" + color + (on ? "_on" : "_off"));
	}

	@Override
	protected void renderSafe(T be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
		super.renderSafe(be, partialTicks, ms, buffer, light, overlay);
		BlockState state = be.getBlockState();
		if (!(state.getBlock() instanceof AbstractMastBlock) || be.getLevel() == null)
			return;
		MastConfig config = be.getConfig();
		Direction facing = state.getValue(AbstractMastBlock.FACING);
		VertexConsumer consumer = buffer.getBuffer(RenderType.cutout());

		ms.pushPose();
		ms.translate(0.5, 0, 0.5);
		ms.mulPose(Axis.YP.rotationDegrees(-yRotation(facing)));
		ms.translate(-0.5, 0, -0.5);

		double side = config.right() ? -1 : 1;
		double radius = AbstractMastBlock.bendRadius(config.reach());
		double poleTop = config.height();
		double armY = poleTop + radius;

		// bend: quarter circle from the top of the pole to horizontal
		double prevX = 0.5;
		double prevY = poleTop - 0.1;
		for (int i = 1; i <= BEND_SEGMENTS; i++) {
			double t = i / (double) BEND_SEGMENTS * Math.PI / 2;
			double x = 0.5 + side * radius * (1 - Math.cos(t));
			double y = poleTop + radius * Math.sin(t);
			beam(be, ms, consumer, state, facing, prevX, prevY, x, y, overlay);
			prevX = x;
			prevY = y;
		}

		// arm up to just behind the signal head
		double tipX = 0.5 + side * config.reach();
		double endX = tipX + side * 3 / 16.0;
		beam(be, ms, consumer, state, facing, prevX, prevY, endX, armY, overlay);
		ms.pushPose();
		ms.translate(endX, armY, 0.5);
		if (side < 0)
			ms.mulPose(Axis.YP.rotationDegrees(180));
		draw(ms, consumer, state, END_CAP, lightAt(be, facing, endX, armY), overlay);
		ms.popPose();

		if (state.getBlock() instanceof CrosswalkMastBlock) {
			// lamp hangs from the arm by its bracket, sign sits at the front of the pole
			boolean lit = state.getValue(CrosswalkMastBlock.LIT);
			ms.pushPose();
			ms.translate(tipX - 0.5, armY - 1, 0);
			draw(ms, consumer, state, ZEBRA_LAMP, lightAt(be, facing, tipX, armY - 0.5), overlay);
			if (lit)
				draw(ms, consumer, state, ZEBRA_LAMP_ON, LightTexture.FULL_BRIGHT, overlay, false);
			ms.popPose();
			ms.pushPose();
			ms.translate(0, config.signHeight(), 0);
			draw(ms, consumer, state, ZEBRA_SIGN, lightAt(be, facing, 0.5, config.signHeight() + 0.3), overlay);
			ms.popPose();
		} else if (state.getBlock() instanceof TrafficMastBlock) {
			TrafficAspect aspect = state.getValue(TrafficMastBlock.ASPECT);
			// signal head centered on the arm, the pipe runs behind the housing
			head(be, ms, consumer, state, facing, aspect, tipX - 0.5, armY - 0.5, HEAD_OFFSET_Z, overlay);
			if (config.mastHead())
				// on the pole, back of the housing touches the pole
				head(be, ms, consumer, state, facing, aspect, 0, config.mastHeadY(), HEAD_OFFSET_Z, overlay);
		}

		ms.popPose();
	}

	/**
	 * Straight mast pipe from (x0, y0) to (x1, y1) in the plane z = block center. The model is a pipe
	 * one block long along +x, which is rotated and stretched here.
	 */
	private static void beam(TrafficLightBlockEntity be, PoseStack ms, VertexConsumer consumer, BlockState state,
		Direction facing, double x0, double y0, double x1, double y1, int overlay) {
		double dx = x1 - x0;
		double dy = y1 - y0;
		double length = Math.sqrt(dx * dx + dy * dy);
		if (length < 1e-4)
			return;
		// slightly longer so that no gaps appear at the kinks of the bend
		double overlap = 1.5 / 16;
		ms.pushPose();
		ms.translate(x0, y0, 0.5);
		ms.mulPose(Axis.ZP.rotation((float) Math.atan2(dy, dx)));
		ms.translate(-overlap / 2, 0, 0);
		ms.scale((float) (length + overlap), 1, 1);
		draw(ms, consumer, state, BEAM, lightAt(be, facing, (x0 + x1) / 2, (y0 + y1) / 2), overlay);
		ms.popPose();
	}

	private static void head(TrafficLightBlockEntity be, PoseStack ms, VertexConsumer consumer, BlockState state,
		Direction facing, TrafficAspect aspect, double x, double y, double z, int overlay) {
		int light = lightAt(be, facing, x + 0.5, y + 0.5);
		ms.pushPose();
		ms.translate(x, y, z);
		draw(ms, consumer, state, HEAD, light, overlay);
		boolean[] lit = { aspect.isRedLit(), aspect.isYellowLit(), aspect.isGreenLit() };
		for (int i = 0; i < LAMPS.length; i++) {
			ResourceLocation model = lit[i] && aspect == TrafficAspect.YELLOW_BLINK
				? RailwaySystems.asResource("block/traffic/vehicle_yellow_blink") : lamp(LAMPS[i], lit[i]);
			// do not darken lit lamps
			draw(ms, consumer, state, model, lit[i] ? LightTexture.FULL_BRIGHT : light, overlay, !lit[i]);
		}
		ms.popPose();
	}

	/**
	 * Light at point (x, y) of model space (z = block center), so that arm and signal head do not take the
	 * light of the base block.
	 */
	private static int lightAt(TrafficLightBlockEntity be, Direction facing, double x, double y) {
		double cx = x - 0.5;
		// model +x points east for signal heads facing north, in general clockwise next to FACING
		BlockPos pos = be.getBlockPos()
			.relative(facing.getClockWise(), Mth.floor(cx + 0.5))
			.above(Mth.floor(y));
		return LevelRenderer.getLightColor(be.getLevel(), pos);
	}

	private static float yRotation(Direction facing) {
		return switch (facing) {
			case EAST -> 90;
			case SOUTH -> 180;
			case WEST -> 270;
			default -> 0;
		};
	}

	/**
	 * Draw the model with the face shading that blocks in the world get (top bright, sides darker).
	 * Without it, bend and arm would be as bright as the top face on all sides and look almost white next
	 * to the pole. The direction comes from the rotated normal, because the parts can be tilted.
	 */
	private static void draw(PoseStack ms, VertexConsumer consumer, BlockState state, ResourceLocation location,
		int light, int overlay) {
		draw(ms, consumer, state, location, light, overlay, true);
	}

	private static void draw(PoseStack ms, VertexConsumer consumer, BlockState state, ResourceLocation location,
		int light, int overlay, boolean shaded) {
		BakedModel model = Minecraft.getInstance()
			.getModelManager()
			.getModel(ModelResourceLocation.standalone(location));
		PoseStack.Pose pose = ms.last();
		int[] lights = { light, light, light, light };
		for (Direction side : SIDES) {
			RANDOM.setSeed(42);
			for (BakedQuad quad : model.getQuads(state, side, RANDOM, ModelData.EMPTY, RenderType.cutout())) {
				float shade = shaded && quad.isShade() ? shade(pose, quad.getDirection()) : 1;
				consumer.putBulkData(pose, quad, new float[] { shade, shade, shade, shade }, 1, 1, 1, 1, lights,
					overlay, false);
			}
		}
	}

	/**
	 * Brightness as for blocks (top 1, bottom 0.5, north/south 0.8, east/west 0.6), mixed by the
	 * components of the normal for tilted faces.
	 */
	private static float shade(PoseStack.Pose pose, Direction direction) {
		Vector3f n = pose.normal()
			.transform(new Vector3f(direction.getStepX(), direction.getStepY(), direction.getStepZ()))
			.normalize();
		float up = n.y > 0 ? 1 : 0.5f;
		return n.x * n.x * 0.6f + n.y * n.y * up + n.z * n.z * 0.8f;
	}

	@Override
	public int getViewDistance() {
		return 128;
	}

}
