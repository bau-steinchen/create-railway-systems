package de.bausteinchen.railwaysystems.signal;

import java.util.EnumMap;
import java.util.Map;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import de.bausteinchen.railwaysystems.registry.ModBlockEntities;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Common base of light signals with a signal screen that stand on a mast or hang on a wall
 * by brackets. The screen faces {@link #FACING} (towards the approaching
 * train); the aspect is derived by {@link LinkedSignalBlockEntity} from the bound Create
 * signal.
 * <p>
 * Tall signals ({@link #getHeight()} > 1) consist of stacked parts like a door:
 * two-block signals of a lower and upper half ({@link #HALF}), three-block signals of a lower,
 * middle and upper part ({@link #PART}). Binding and logic live in the lowest part; the parts
 * above take over its state, the topmost carries a built-in wireless link
 * ({@link SignalLinkBlockEntity}).
 */
public abstract class MountedSignalBlock extends Block
	implements IBE<LinkedSignalBlockEntity>, IWrenchable, LinkedSignal {

	public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
	public static final EnumProperty<SignalMount> MOUNT = EnumProperty.create("mount", SignalMount.class);
	public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
	/** Part of a three-block-tall signal. */
	public static final EnumProperty<SignalPart> PART = EnumProperty.create("part", SignalPart.class);
	/**
	 * Tilt on a rotated signal mast in 22.5° steps relative to {@link #FACING}, see
	 * {@link #tiltSteps}. Only with {@link SignalMount#isMast()}, otherwise 0.
	 */
	public static final IntegerProperty TILT = IntegerProperty.create("tilt", 0, 3);

	/** Mast center in model space (pixels), around which a signal on a rotated mast turns. */
	private static final double PIVOT_X = 8, PIVOT_Z = 24;

	private static final Map<Direction, Map<SignalMount, VoxelShape[]>> SHAPES = buildShapes();

	protected MountedSignalBlock(Properties properties) {
		super(properties);
		BlockState state = defaultBlockState().setValue(MOUNT, SignalMount.NONE)
			.setValue(TILT, 0);
		registerDefaultState(withPart(state, 0));
	}

	/**
	 * Whether the signal is two blocks tall. Already queried in the constructor and may therefore only
	 * return a constant.
	 */
	protected boolean isTall() {
		return false;
	}

	/**
	 * Height in blocks (1–3). Already queried in the constructor and may therefore only return a constant
	 * value.
	 */
	protected int getHeight() {
		return isTall() ? 2 : 1;
	}

	/**
	 * Number of block parts of this signal according to its state.
	 */
	public static int partCount(BlockState state) {
		return state.hasProperty(PART) ? 3 : state.hasProperty(HALF) ? 2 : 1;
	}

	/**
	 * Part counted from the bottom, 0 = lowest part with binding and logic.
	 */
	public static int partIndex(BlockState state) {
		if (state.hasProperty(PART))
			return state.getValue(PART)
				.ordinal();
		return state.hasProperty(HALF) && state.getValue(HALF) == DoubleBlockHalf.UPPER ? 1 : 0;
	}

	private static BlockState withPart(BlockState state, int part) {
		if (state.hasProperty(PART))
			return state.setValue(PART, SignalPart.values()[part]);
		if (state.hasProperty(HALF))
			return state.setValue(HALF, part == 0 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER);
		return state;
	}

	/**
	 * Topmost part of a tall signal, which carries the wireless link.
	 */
	public static boolean isUpper(BlockState state) {
		int count = partCount(state);
		return count > 1 && partIndex(state) == count - 1;
	}

	/**
	 * Position of the lowest part, which carries binding and logic.
	 */
	public static BlockPos getMainPos(BlockState state, BlockPos pos) {
		return pos.below(partIndex(state));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, MOUNT, TILT);
		if (getHeight() == 2)
			builder.add(HALF);
		else if (getHeight() == 3)
			builder.add(PART);
		super.createBlockStateDefinition(builder);
	}

	@Override
	@Nullable
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Level level = context.getLevel();
		for (int part = 1; part < getHeight(); part++) {
			BlockPos above = context.getClickedPos()
				.above(part);
			if (above.getY() >= level.getMaxBuildHeight() || !level.getBlockState(above)
				.canBeReplaced(context))
				return null;
		}

		Direction facing = context.getHorizontalDirection()
			.getOpposite();
		Direction clickedFace = context.getClickedFace();
		// clicked onto a signal mast: the signal faces away from the mast, no matter how slanted the player looks
		if (clickedFace.getAxis()
			.isHorizontal() && context.getLevel()
				.getBlockState(context.getClickedPos()
					.relative(clickedFace.getOpposite()))
				.getBlock() instanceof SignalMastBlock)
			facing = clickedFace;
		BlockState state = defaultBlockState().setValue(FACING, facing);

		// placed against a block: flush at the back against a wall or signal mast, sideways with a bracket arm
		if (clickedFace.getAxis()
			.isHorizontal()) {
			SignalMount mount = SignalMount.fromSupportDirection(facing, clickedFace.getOpposite());
			if (mount != SignalMount.NONE)
				state = attach(state, context.getLevel(), context.getClickedPos(), mount);
		}
		return state;
	}

	/**
	 * Mounting and tilt towards the requested side: a signal mast behind gives a mast mounting with
	 * its tilt, a solid block {@link SignalMount#BACK}; otherwise {@link SignalMount#NONE}.
	 *
	 * @param pos position of the lower half
	 */
	private BlockState attach(BlockState state, LevelReader level, BlockPos pos, SignalMount wanted) {
		Direction facing = state.getValue(FACING);
		if (wanted.isFlush()) {
			BlockState mast = mastBehind(level, pos, facing);
			if (mast != null) {
				SignalMastBlock.Attachment attachment = ((SignalMastBlock) mast.getBlock()).attachmentFor(mast, facing);
				return state.setValue(MOUNT, attachment.mount())
					.setValue(TILT, attachment.tilt());
			}
			wanted = SignalMount.BACK;
		}
		return state.setValue(MOUNT, canAttach(level, pos, facing, wanted) ? wanted : SignalMount.NONE)
			.setValue(TILT, 0);
	}

	/**
	 * Tilt in 22.5° steps clockwise, folded to [−45°, 45°): the head turns to the
	 * nearest side of the mast (0, +1, −2, −1).
	 */
	public static int tiltSteps(int tilt) {
		return tilt >= 2 ? tilt - 4 : tilt;
	}

	/**
	 * Rotation of the head around the mast center in degrees clockwise (seen from above, model space).
	 */
	public static double tiltDegrees(BlockState state) {
		return state.getValue(MOUNT)
			.isMast() ? tiltSteps(state.getValue(TILT)) * 22.5 : 0;
	}

	/**
	 * Signal mast behind the signal, or null. Tall signals need a mast block behind every part;
	 * the lowest one sets type and orientation.
	 */
	@Nullable
	private BlockState mastBehind(LevelReader level, BlockPos pos, Direction facing) {
		BlockPos behind = pos.relative(facing.getOpposite());
		BlockState mast = level.getBlockState(behind);
		if (!(mast.getBlock() instanceof SignalMastBlock))
			return null;
		for (int part = 1; part < getHeight(); part++)
			if (!(level.getBlockState(behind.above(part))
				.getBlock() instanceof SignalMastBlock))
				return null;
		return mast;
	}

	private boolean canAttach(LevelReader level, BlockPos pos, Direction facing, SignalMount mount) {
		Direction support = mount.getSupportDirection(facing);
		if (support == null)
			return true;
		BlockPos supportPos = pos.relative(support);
		return level.getBlockState(supportPos)
			.isFaceSturdy(level, supportPos, support.getOpposite());
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		for (int part = 1; part < getHeight(); part++)
			level.setBlock(pos.above(part), withPart(state, part), 3);
	}

	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		// in creative mode, breaking an upper part must not make the lowest part drop
		if (!level.isClientSide && player.isCreative() && partIndex(state) > 0) {
			BlockPos main = getMainPos(state, pos);
			BlockState lower = level.getBlockState(main);
			if (lower.is(this) && partIndex(lower) == 0) {
				level.setBlock(main, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
				level.levelEvent(player, 2001, main, Block.getId(lower));
			}
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
		LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
		int part = partIndex(state);
		boolean below = direction == Direction.DOWN && part > 0;
		boolean above = direction == Direction.UP && part < getHeight() - 1;
		if (below || above) {
			// neighbouring part removed: remove this one too
			if (!neighborState.is(this) || partIndex(neighborState) != part + (above ? 1 : -1))
				return Blocks.AIR.defaultBlockState();
			// a part takes over aspect, orientation and mounting of the part below; mounting and
			// tilt also from above, in case the mast block there goes away
			return below ? withPart(neighborState, part)
				: state.setValue(MOUNT, neighborState.getValue(MOUNT))
					.setValue(TILT, neighborState.getValue(TILT));
		}

		// supporting block changed (also a rotated mast): determine wall, mast or free-standing again
		SignalMount mount = state.getValue(MOUNT);
		if (direction == mount.getSupportDirection(state.getValue(FACING)))
			return attach(state, level, getMainPos(state, pos), mount);
		return state;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		SignalMount mount = state.getValue(MOUNT);
		return SHAPES.get(state.getValue(FACING))
			.get(mount)[mount.isMast() ? state.getValue(TILT) : 0];
	}

	private static Map<Direction, Map<SignalMount, VoxelShape[]>> buildShapes() {
		Map<Direction, Map<SignalMount, VoxelShape[]>> shapes = new EnumMap<>(Direction.class);
		for (Direction facing : Direction.Plane.HORIZONTAL) {
			Map<SignalMount, VoxelShape[]> byMount = new EnumMap<>(SignalMount.class);
			VoxelShape screen = rotatedBox(facing, 3, 0, 3.5, 13, 16, 9.5);
			byMount.put(SignalMount.NONE, new VoxelShape[] { screen });
			// mounted at the back: head (z 2.5..6.5) moved back by the offset to the block edge; on a rotated
			// mast turned around its center, as an axis-aligned rectangle around the rotated head
			for (SignalMount mount : SignalMount.values()) {
				if (!mount.isFlush())
					continue;
				VoxelShape[] byTilt = new VoxelShape[mount.isMast() ? 4 : 1];
				for (int tilt = 0; tilt < byTilt.length; tilt++) {
					double[] b = tiltedBounds(3, 2.5 + mount.getFlushShift(), 13, 6.5 + mount.getFlushShift(),
						tiltSteps(tilt) * 22.5);
					byTilt[tilt] = rotatedBox(facing, b[0], 0, b[1], b[2], 16, b[3]);
				}
				byMount.put(mount, byTilt);
			}
			byMount.put(SignalMount.LEFT,
				new VoxelShape[] { Shapes.or(screen, rotatedBox(facing, 9.5, 1, 6.5, 16, 15, 9.5)) });
			byMount.put(SignalMount.RIGHT,
				new VoxelShape[] { Shapes.or(screen, rotatedBox(facing, 0, 1, 6.5, 6.5, 15, 9.5)) });
			shapes.put(facing, byMount);
		}
		return shapes;
	}

	/**
	 * Rectangle x0..x1, z0..z1 (model space) rotated around the mast center; result as an axis-aligned
	 * rectangle {x0, z0, x1, z1}.
	 */
	private static double[] tiltedBounds(double x0, double z0, double x1, double z1, double degrees) {
		double minX = Double.MAX_VALUE, minZ = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
		for (double x : new double[] { x0, x1 })
			for (double z : new double[] { z0, z1 }) {
				double[] p = tilt(x, z, degrees);
				minX = Math.min(minX, p[0]);
				maxX = Math.max(maxX, p[0]);
				minZ = Math.min(minZ, p[1]);
				maxZ = Math.max(maxZ, p[1]);
			}
		return new double[] { minX, minZ, maxX, maxZ };
	}

	/**
	 * Rotate a point in model space around the mast center, clockwise as seen from above (north -> east).
	 */
	private static double[] tilt(double x, double z, double degrees) {
		double angle = Math.toRadians(degrees), cos = Math.cos(angle), sin = Math.sin(angle);
		double dx = x - PIVOT_X, dz = z - PIVOT_Z;
		return new double[] { PIVOT_X + dx * cos - dz * sin, PIVOT_Z + dx * sin + dz * cos };
	}

	/**
	 * Point for controls at the side of the screen (model space, pixels), rotated into block coordinates.
	 * {@code plusX}: side at x = 13 (left from the view of an observer in front of the screen), otherwise x = 3.
	 * The depth follows the mounting: screen center in the middle of the block or at the back block edge.
	 */
	public static Vec3 sideSlot(BlockState state, boolean plusX, double y) {
		// center of the screen (z 4..6.5), moved back with the head and turned with the mast
		double[] p = tilt(plusX ? 13.25 : 2.75, 5.25 + state.getValue(MOUNT)
			.getFlushShift(), tiltDegrees(state));
		double x = p[0], z = p[1];
		Direction facing = state.getValue(FACING);
		double rx = switch (facing) {
			case EAST -> 16 - z;
			case SOUTH -> 16 - x;
			case WEST -> z;
			default -> x;
		};
		double rz = switch (facing) {
			case EAST -> x;
			case SOUTH -> 16 - z;
			case WEST -> 16 - x;
			default -> z;
		};
		return new Vec3(rx / 16, y / 16, rz / 16);
	}

	/**
	 * World side on which {@link #sideSlot} lies.
	 */
	public static Direction slotSide(BlockState state, boolean plusX) {
		// normal of the screen side (±x in model space), turned with the mast, to the nearest world direction
		double angle = Math.toRadians(tiltDegrees(state));
		double sign = plusX ? 1 : -1;
		double nx = sign * Math.cos(angle), nz = sign * Math.sin(angle);
		double wx = switch (state.getValue(FACING)) {
			case EAST -> -nz;
			case SOUTH -> -nx;
			case WEST -> nz;
			default -> nx;
		};
		double wz = switch (state.getValue(FACING)) {
			case EAST -> nx;
			case SOUTH -> -nz;
			case WEST -> -nx;
			default -> nz;
		};
		return Direction.getNearest(wx, 0, wz);
	}

	/**
	 * Rotate a box in model space (screen facing north) according to the blockstate rotation.
	 */
	private static VoxelShape rotatedBox(Direction facing, double x0, double y0, double z0, double x1, double y1,
		double z1) {
		return switch (facing) {
			case EAST -> Block.box(16 - z1, y0, x0, 16 - z0, y1, x1);
			case SOUTH -> Block.box(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0);
			case WEST -> Block.box(z0, y0, 16 - x1, z1, y1, 16 - x0);
			default -> Block.box(x0, y0, z0, x1, y1, z1);
		};
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		IBE.onRemove(state, level, pos, newState);
	}

	@Override
	public BlockState getRotatedBlockState(BlockState originalState, Direction targetedFace) {
		return originalState.setValue(FACING, originalState.getValue(FACING)
			.getClockWise());
	}

	@Override
	public BlockState updateAfterWrenched(BlockState newState, UseOnContext context) {
		// after rotating, attach to a suitable neighbouring block: mast or wall behind, otherwise sideways
		if (newState.getValue(MOUNT) == SignalMount.NONE)
			return newState;
		BlockPos main = getMainPos(newState, context.getClickedPos());
		for (SignalMount wanted : new SignalMount[] { SignalMount.BACK, SignalMount.LEFT, SignalMount.RIGHT }) {
			BlockState attached = attach(newState, context.getLevel(), main, wanted);
			if (attached.getValue(MOUNT) != SignalMount.NONE)
				return attached;
		}
		return newState.setValue(MOUNT, SignalMount.NONE)
			.setValue(TILT, 0);
	}

	@Override
	public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
		// picking up with the wrench always goes through the lowest part, which drops the item
		if (partIndex(state) > 0 && context.getPlayer() != null) {
			BlockPos main = getMainPos(state, context.getClickedPos());
			UseOnContext mainContext = new UseOnContext(context.getPlayer(), context.getHand(),
				new BlockHitResult(context.getClickLocation(), context.getClickedFace(), main, context.isInside()));
			return IWrenchable.super.onSneakWrenched(context.getLevel()
				.getBlockState(main), mainContext);
		}
		return IWrenchable.super.onSneakWrenched(state, context);
	}

	@Override
	@Nullable
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		// the lowest part carries binding and logic, the topmost the built-in wireless link
		if (isUpper(state))
			return ModBlockEntities.SIGNAL_LINK.get()
				.create(pos, state);
		return partIndex(state) == 0 ? IBE.super.newBlockEntity(pos, state) : null;
	}

	@Override
	public Class<LinkedSignalBlockEntity> getBlockEntityClass() {
		return LinkedSignalBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends LinkedSignalBlockEntity> getBlockEntityType() {
		return ModBlockEntities.LINKED_SIGNAL.get();
	}

}
