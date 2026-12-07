package de.bausteinchen.railwaysystems.crossing;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import de.bausteinchen.railwaysystems.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Barrier drive at a level crossing. The boom is only drawn ({@code CrossingBarrierRenderer}) and
 * swings between vertical (open) and horizontal (closed); its length is a value box on top
 * of the drive. When closed, invisible {@link CrossingBarrierCollisionBlock collision blocks} lie
 * under it. {@link #CLOSED} is the target state the block entity derives from redstone or the
 * wireless link.
 * <p>
 * Wrench on the front: boom to the other side; on any other side: rotate.
 */
public class CrossingBarrierBlock extends Block implements IBE<CrossingBarrierBlockEntity>, IWrenchable {

	public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
	public static final EnumProperty<BarrierSide> SIDE = EnumProperty.create("side", BarrierSide.class);
	public static final BooleanProperty CLOSED = BooleanProperty.create("closed");

	/** Pivot of the boom in the model facing north (pixels) */
	public static final double PIVOT_Y = 10, PIVOT_Z = 3.25;

	private static final VoxelShape[] SHAPES = {
		// south, west, north, east (2D data value): housing with bearing at the front
		Block.box(3, 0, 3, 13, 14, 14), Block.box(2, 0, 3, 13, 14, 13),
		Block.box(3, 0, 2, 13, 14, 13), Block.box(3, 0, 3, 14, 14, 13) };

	public CrossingBarrierBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(SIDE, BarrierSide.LEFT)
			.setValue(CLOSED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACING, SIDE, CLOSED));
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
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		Level level = context.getLevel();
		// the boom then points elsewhere: remove the old collision, the next tick places the new one
		if (!level.isClientSide && level.getBlockEntity(context.getClickedPos()) instanceof CrossingBarrierBlockEntity be)
			be.removeCollision();
		if (context.getClickedFace() != state.getValue(FACING))
			return IWrenchable.super.onWrenched(state, context);
		if (!level.isClientSide) {
			level.setBlock(context.getClickedPos(), state.setValue(SIDE, state.getValue(SIDE)
				.opposite()), 3);
			IWrenchable.playRotateSound(level, context.getClickedPos());
		}
		return InteractionResult.SUCCESS;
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
		BlockState rotated = state.rotate(mirror.getRotation(state.getValue(FACING)));
		return mirror == Mirror.NONE ? rotated : rotated.setValue(SIDE, state.getValue(SIDE)
			.opposite());
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CrossingBarrierBlockEntity be)
			be.removeCollision();
		IBE.onRemove(state, level, pos, newState);
	}

	@Override
	public Class<CrossingBarrierBlockEntity> getBlockEntityClass() {
		return CrossingBarrierBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends CrossingBarrierBlockEntity> getBlockEntityType() {
		return ModBlockEntities.CROSSING_BARRIER.get();
	}

}
