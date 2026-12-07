package de.bausteinchen.railwaysystems.signal;

import com.simibubi.create.content.equipment.wrench.IWrenchable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Signal mast that signals sit flush in front of with bracket rods, or that they are placed on.
 * There are three types, see {@link Type}. {@link #ROTATION} turns the mast in 16 steps of 22.5°
 * clockwise from north: when placing in the look direction, afterwards with the wrench.
 * Signals on the mast turn with it (see {@link #attachmentFor}).
 */
public class SignalMastBlock extends Block implements IWrenchable {

	public static final IntegerProperty ROTATION = BlockStateProperties.ROTATION_16;

	public enum Type {
		/** Standard mast: two plates with rungs in between, facing north and south at step 0. */
		STANDARD(6.5, 5.5, 9.5, 10.5),
		/** Light mast: a single pole. */
		LIGHT(6.5, 6.5, 9.5, 9.5),
		/** Lattice mast: wide and square, corner posts with braces in between. */
		LATTICE(3, 3, 13, 13);

		private final VoxelShape[] shapes = new VoxelShape[16];

		/**
		 * Footprint at step 0 in pixels; it is rotated around the block center, the hitbox is the
		 * axis-aligned rectangle around the rotated footprint.
		 */
		Type(double x0, double z0, double x1, double z1) {
			for (int step = 0; step < 16; step++) {
				double angle = Math.toRadians(step * 22.5);
				double cos = Math.abs(Math.cos(angle)), sin = Math.abs(Math.sin(angle));
				double halfX = (x1 - x0) / 2, halfZ = (z1 - z0) / 2;
				double extentX = halfX * cos + halfZ * sin, extentZ = halfX * sin + halfZ * cos;
				double cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
				shapes[step] = Block.box(cx - extentX, 0, cz - extentZ, cx + extentX, 16, cz + extentZ);
			}
		}
	}

	/**
	 * Mounting of a signal on this mast: kind (determines the length of the bracket rods) and tilt
	 * relative to the signal's cardinal direction, see {@link MountedSignalBlock#TILT}.
	 */
	public record Attachment(SignalMount mount, int tilt) {}

	private final Type type;

	public SignalMastBlock(Type type, Properties properties) {
		super(properties);
		this.type = type;
		registerDefaultState(defaultBlockState().setValue(ROTATION, 0));
	}

	public Type getType() {
		return type;
	}

	/**
	 * Mounting of a signal that sits in front of this mast towards side {@code towardSignal}. The head turns
	 * to the nearest mast side; the tilt is therefore the mast step modulo 4.
	 */
	public Attachment attachmentFor(BlockState state, Direction towardSignal) {
		int rotation = state.getValue(ROTATION);
		int tilt = rotation % 4;
		SignalMount mount = switch (type) {
			case LATTICE -> SignalMount.MAST_LATTICE;
			// standard mast: plates face north/south at step 0; the side towards the signal (in 22.5° steps)
			// is a plate if it differs from the front of the mast by a multiple of 180°
			case STANDARD -> Math.floorMod(faceStep(towardSignal, tilt) - rotation, 8) == 0 ? SignalMount.MAST_PLATE
				: SignalMount.MAST;
			case LIGHT -> SignalMount.MAST;
		};
		return new Attachment(mount, tilt);
	}

	/**
	 * Direction of the mast side towards the signal in 22.5° steps from north: cardinal direction of the signal plus
	 * folded tilt.
	 */
	private static int faceStep(Direction towardSignal, int tilt) {
		int cardinal = switch (towardSignal) {
			case EAST -> 4;
			case SOUTH -> 8;
			case WEST -> 12;
			default -> 0;
		};
		return cardinal + MountedSignalBlock.tiltSteps(tilt);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(ROTATION));
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		// look direction of the player (yaw 180° = north) to the nearest 22.5° step from north
		return defaultBlockState().setValue(ROTATION, Mth.floor((context.getRotation() - 180) / 22.5 + 0.5) & 15);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return type.shapes[state.getValue(ROTATION)];
	}

	@Override
	public BlockState getRotatedBlockState(BlockState originalState, Direction targetedFace) {
		return originalState.setValue(ROTATION, (originalState.getValue(ROTATION) + 1) & 15);
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(ROTATION, rotation.rotate(state.getValue(ROTATION), 16));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.setValue(ROTATION, mirror.mirror(state.getValue(ROTATION), 16));
	}

}
