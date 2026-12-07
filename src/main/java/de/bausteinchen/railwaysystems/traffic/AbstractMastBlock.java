package de.bausteinchen.railwaysystems.traffic;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import de.bausteinchen.railwaysystems.client.TrafficClientHooks;
import de.bausteinchen.railwaysystems.registry.ModBlocks;
import de.bausteinchen.railwaysystems.registry.ModDataComponents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;

/**
 * Base block of a mast arm pole (traffic light mast, crosswalk mast). Above it stand
 * {@link TrafficMastPoleBlock}s up to the configured height; bend, arm and attachments are drawn by the
 * TrafficMastRenderer without collision. Attachments face {@link #FACING}, towards the oncoming
 * traffic.
 */
public abstract class AbstractMastBlock extends Block implements IBE<TrafficLightBlockEntity>, IWrenchable {

	public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

	/** Largest radius of the bend between pole and arm, in blocks */
	public static final double BEND_RADIUS = 2.5;

	/**
	 * Radius of the bend for this reach: smaller for short arms, so that the bend becomes horizontal before the
	 * traffic light or lamp at the end of the arm.
	 */
	public static double bendRadius(int reach) {
		return Math.min(BEND_RADIUS, reach - 0.5);
	}

	private static final VoxelShape SHAPE = Shapes.or(Block.box(4.5, 0, 4.5, 11.5, 1, 11.5), Block.box(6, 0, 6, 10, 16, 10));

	protected AbstractMastBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACING));
	}

	/** Configuration of a new item without a saved setting */
	public abstract MastConfig defaultConfig();

	/** Crosswalk mast (lamp and sign) instead of traffic light mast; determines the menu */
	public abstract boolean isCrosswalk();

	public MastConfig getConfig(ItemStack stack) {
		MastConfig config = stack.get(ModDataComponents.MAST_CONFIG.get());
		return config == null ? defaultConfig() : config.clamped();
	}

	@Override
	@Nullable
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		MastConfig config = getConfig(context.getItemInHand());
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		for (int i = 1; i < config.height(); i++) {
			BlockPos above = pos.above(i);
			if (above.getY() >= level.getMaxBuildHeight() || !level.getBlockState(above)
				.canBeReplaced(context))
				return null;
		}
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection()
			.getOpposite());
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		MastConfig config = getConfig(stack);
		placePole(level, pos, config.height());
		withBlockEntityDo(level, pos, be -> be.setConfig(config));
	}

	/**
	 * Bring the pole to {@code height} blocks (including the base): place missing parts, remove extra ones.
	 *
	 * @return whether there was enough room
	 */
	public static boolean placePole(Level level, BlockPos base, int height) {
		for (int i = 1; i < height; i++) {
			BlockPos above = base.above(i);
			BlockState existing = level.getBlockState(above);
			if (!existing.is(ModBlocks.TRAFFIC_MAST_POLE.get()) && (!existing.canBeReplaced()
				|| above.getY() >= level.getMaxBuildHeight()))
				return false;
		}
		for (int i = 1; i < height; i++)
			if (!level.getBlockState(base.above(i))
				.is(ModBlocks.TRAFFIC_MAST_POLE.get()))
				level.setBlock(base.above(i), ModBlocks.TRAFFIC_MAST_POLE.get()
					.defaultBlockState(), 3);
		// taller than needed: remove the topmost parts
		BlockPos top = base.above(height);
		while (level.getBlockState(top)
			.is(ModBlocks.TRAFFIC_MAST_POLE.get())) {
			top = top.above();
		}
		for (BlockPos p = top.below(); p.getY() >= base.getY() + height; p = p.below())
			level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
		return true;
	}

	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		// in creative mode, do not drop pedestrian lights from the pole
		if (!level.isClientSide && player.isCreative())
			TrafficMastPoleBlock.detachAllPedestrians(level, pos);
		return super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
		LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
		// pole part removed (e.g. by an explosion): the whole mast falls
		if (direction == Direction.UP && !neighborState.is(ModBlocks.TRAFFIC_MAST_POLE.get()))
			return Blocks.AIR.defaultBlockState();
		return state;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		// the wrench opens the configuration menu
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		if (level.isClientSide && FMLEnvironment.dist == Dist.CLIENT && level.getBlockEntity(pos) instanceof TrafficLightBlockEntity be)
			TrafficClientHooks.openMastScreen(pos, be.getConfig(), isCrosswalk());
		return InteractionResult.SUCCESS;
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
	public Class<TrafficLightBlockEntity> getBlockEntityClass() {
		return TrafficLightBlockEntity.class;
	}

}
