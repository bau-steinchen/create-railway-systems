package de.bausteinchen.railwaysystems.crossing;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import de.bausteinchen.railwaysystems.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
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
 * Switched by redstone at the block or the built-in wireless link (back). The mast runs
 * through the whole block, so that a St. Andrew's cross or a signal mast fits on top.
 */
public class CrossingLightBlock extends Block implements IBE<CrossingLightBlockEntity>, IWrenchable {

	public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
	public static final EnumProperty<CrossingPhase> PHASE = EnumProperty.create("phase", CrossingPhase.class);
	public static final EnumProperty<CrossingPhase> BLINKER_PHASE =
		EnumProperty.create("phase", CrossingPhase.class, CrossingPhase.OFF, CrossingPhase.RED);

	private static final VoxelShape POST = Block.box(6.5, 0, 6.5, 9.5, 16, 9.5);
	private static final VoxelShape[] SHAPES = {
		// south, west, north, east (2D data value): screen with lamps in front of the mast
		Shapes.or(POST, Block.box(3, 1, 9.5, 13, 15, 12.5)),
		Shapes.or(POST, Block.box(3.5, 1, 3, 6.5, 15, 13)),
		Shapes.or(POST, Block.box(3, 1, 3.5, 13, 15, 6.5)),
		Shapes.or(POST, Block.box(9.5, 1, 3, 12.5, 15, 13)) };

	public CrossingLightBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(phaseProperty(), CrossingPhase.OFF));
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
		super.createBlockStateDefinition(builder.add(FACING, phaseProperty()));
	}

	@Override
	@Nullable
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection()
			.getOpposite());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES[state.getValue(FACING)
			.get2DDataValue()];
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
