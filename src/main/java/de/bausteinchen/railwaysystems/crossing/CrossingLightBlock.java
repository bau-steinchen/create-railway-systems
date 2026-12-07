package de.bausteinchen.railwaysystems.crossing;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import de.bausteinchen.railwaysystems.registry.ModBlockEntities;
import de.bausteinchen.railwaysystems.signal.SignalMount;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Light signal at a level crossing. Two variants:
 * <ul>
 * <li>Crossing light (DB): yellow above red; when switched on first yellow, then steady red</li>
 * <li>Flashing light: one red light that flashes (animated texture)</li>
 * </ul>
 * Switched by redstone at the block or the built-in wireless link (back, at the side on a signal mast).
 * The mast runs through the whole block, so that a St. Andrew's cross or a signal mast fits on top.
 * Placed against a signal mast, it hangs in front of it without its own mast ({@link CrossingMount}).
 */
public class CrossingLightBlock extends Block implements IBE<CrossingLightBlockEntity>, IWrenchable {

	public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
	public static final EnumProperty<CrossingPhase> PHASE = EnumProperty.create("phase", CrossingPhase.class);
	public static final EnumProperty<CrossingPhase> BLINKER_PHASE =
		EnumProperty.create("phase", CrossingPhase.class, CrossingPhase.OFF, CrossingPhase.RED);

	public static final EnumProperty<SignalMount> MOUNT = CrossingMount.MOUNT;

	private static final VoxelShape POST = Block.box(6.5, 0, 6.5, 9.5, 16, 9.5);
	/** Screen with lamps in front of the mast, index = 2D data value of the orientation */
	private static final VoxelShape[] PANELS = CrossingMount.rotatedBoxes(3, 1, 3.5, 13, 15, 6.5);
	/** On a signal mast: screen at the back block edge, without post */
	private static final VoxelShape[] MAST_PANELS = CrossingMount.rotatedBoxes(3, 1, 3.5 + 9.5, 13, 15, 16);

	public CrossingLightBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(phaseProperty(), CrossingPhase.OFF)
			.setValue(MOUNT, SignalMount.NONE));
	}

	/**
	 * true: flashing light (red only), false: crossing light (yellow, then red). An overridden method instead
	 * of a field, because createBlockStateDefinition already runs in the constructor of Block.
	 */
	public boolean isBlinker() {
		return false;
	}

	public EnumProperty<CrossingPhase> phaseProperty() {
		return isBlinker() ? BLINKER_PHASE : PHASE;
	}

	public CrossingPhase getPhase(BlockState state) {
		return state.getValue(phaseProperty());
	}

	public BlockState withPhase(BlockState state, CrossingPhase phase) {
		if (isBlinker() && phase == CrossingPhase.YELLOW)
			phase = CrossingPhase.RED;
		return state.setValue(phaseProperty(), phase);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACING, MOUNT, phaseProperty()));
	}

	@Override
	@Nullable
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return CrossingMount.forPlacement(defaultBlockState().setValue(FACING, context.getHorizontalDirection()
			.getOpposite()), context);
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
		LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
		return CrossingMount.update(state, direction, level, pos);
	}

	@Override
	public BlockState updateAfterWrenched(BlockState newState, UseOnContext context) {
		// rotated: only stays on the mast if there is one behind the new back side
		return newState.setValue(MOUNT, CrossingMount.mountFor(newState, context.getLevel(), context.getClickedPos()));
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		int index = state.getValue(FACING)
			.get2DDataValue();
		return state.getValue(MOUNT) == SignalMount.NONE ? Shapes.or(POST, PANELS[index]) : MAST_PANELS[index];
	}

	@Override
	public BlockState getRotatedBlockState(BlockState originalState, Direction targetedFace) {
		return originalState.setValue(FACING, originalState.getValue(FACING)
			.getClockWise());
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
	public Class<CrossingLightBlockEntity> getBlockEntityClass() {
		return CrossingLightBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends CrossingLightBlockEntity> getBlockEntityType() {
		return ModBlockEntities.CROSSING_LIGHT.get();
	}

	/** Flashing light: own class, because the block states are fixed in the constructor of Block already */
	public static class Blinker extends CrossingLightBlock {

		public Blinker(Properties properties) {
			super(properties);
		}

		@Override
		public boolean isBlinker() {
			return true;
		}

	}

}
