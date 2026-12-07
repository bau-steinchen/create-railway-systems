package de.bausteinchen.railwaysystems.crossing;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Invisible collision under the closed barrier boom. The {@link CrossingBarrierBlockEntity drive}
 * places it in the air blocks along the boom and removes it again when opening. A narrow bar,
 * 1.5 blocks tall like a fence, so that nobody jumps over it. Not clickable, no item, no loot.
 * <p>
 * {@link #FACING} is the front of the drive; the bar lies in line with the boom accordingly. Orphaned blocks
 * (drive broken, length or side changed) remove themselves via a regular tick.
 */
public class CrossingBarrierCollisionBlock extends Block {

	public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
	private static final int CHECK_TICKS = 10;

	private static final VoxelShape[] SHAPES = {
		// south, west, north, east (2D data value); boom at z = 3.25 px with the front facing north
		Block.box(0, 0, 11.5, 16, 24, 14), Block.box(2, 0, 0, 4.5, 24, 16),
		Block.box(0, 0, 2, 16, 24, 4.5), Block.box(11.5, 0, 0, 14, 24, 16) };

	public CrossingBarrierCollisionBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACING));
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Shapes.empty();
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
		CollisionContext context) {
		return SHAPES[state.getValue(FACING)
			.get2DDataValue()];
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		level.scheduleTick(pos, this, CHECK_TICKS);
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (isHeld(level, pos))
			level.scheduleTick(pos, this, CHECK_TICKS);
		else
			level.removeBlock(pos, false);
	}

	/** Belongs to a closed drive in line with this block */
	private static boolean isHeld(Level level, BlockPos pos) {
		for (Direction direction : Direction.Plane.HORIZONTAL)
			for (int i = 1; i <= CrossingBarrierBlockEntity.MAX_LENGTH; i++) {
				BlockPos barrier = pos.relative(direction, i);
				if (!level.isLoaded(barrier))
					// the drive could be in an unloaded area: rather keep it
					return true;
				if (level.getBlockEntity(barrier) instanceof CrossingBarrierBlockEntity be && be.holdsCollisionAt(pos))
					return true;
			}
		return false;
	}

}
