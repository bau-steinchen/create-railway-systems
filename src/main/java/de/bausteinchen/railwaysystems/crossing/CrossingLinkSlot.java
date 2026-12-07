package de.bausteinchen.railwaysystems.crossing;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;

import dev.engine_room.flywheel.lib.transform.TransformStack;
import de.bausteinchen.railwaysystems.signal.SignalMount;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Frequency slot of the wireless link on level crossing blocks: on the back, the first above the
 * second as on the Redstone Link. If the block hangs on a signal mast ({@link CrossingMount}), the back
 * is against the mast; then the slots sit at the side next to the screen (left as seen from the front).
 */
public class CrossingLinkSlot extends ValueBoxTransform.Dual {

	/** Crossing light: just behind the mast (6.5..9.5 px) */
	public static final float BEHIND_POST = 9.75f;
	/** On a signal mast: next to the screen (x 3..13 px), centered in its depth (13..16 px) */
	private static final float BESIDE_PANEL = 13.25f, PANEL_DEPTH = 14.5f;

	private final float depth;

	public CrossingLinkSlot(boolean first) {
		this(first, BEHIND_POST);
	}

	/**
	 * @param depth distance of the slots from the front in pixels (model facing north)
	 */
	public CrossingLinkSlot(boolean first, float depth) {
		super(first);
		this.depth = depth;
	}

	@Override
	public Vec3 getLocalOffset(LevelAccessor level, BlockPos pos, BlockState state) {
		if (!state.hasProperty(HorizontalDirectionalBlock.FACING))
			return null;
		double y = isFirst() ? 11.5 : 5.5;
		Vec3 location = onMast(state) ? VecHelper.voxelSpace(BESIDE_PANEL, y, PANEL_DEPTH)
			: VecHelper.voxelSpace(8, y, depth);
		return VecHelper.rotateCentered(location, AngleHelper.horizontalAngle(back(state)), Axis.Y);
	}

	@Override
	public void rotate(LevelAccessor level, BlockPos pos, BlockState state, PoseStack ms) {
		TransformStack.of(ms)
			.rotateYDegrees(AngleHelper.horizontalAngle(onMast(state) ? side(state) : back(state)) + 180);
	}

	private static boolean onMast(BlockState state) {
		return state.getOptionalValue(CrossingMount.MOUNT)
			.orElse(SignalMount.NONE) != SignalMount.NONE;
	}

	private static Direction back(BlockState state) {
		return state.getValue(HorizontalDirectionalBlock.FACING)
			.getOpposite();
	}

	/** Side on which +x lies in model space */
	private static Direction side(BlockState state) {
		return state.getValue(HorizontalDirectionalBlock.FACING)
			.getClockWise();
	}

	@Override
	public float getScale() {
		return 0.4f;
	}

}
