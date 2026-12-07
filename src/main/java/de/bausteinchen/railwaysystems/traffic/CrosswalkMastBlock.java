package de.bausteinchen.railwaysystems.traffic;

import de.bausteinchen.railwaysystems.registry.ModBlockEntities;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Crosswalk mast: mast arm pole with a lamp above the pedestrian crossing that carries
 * sign 350 on both sides, and a flat sign 350 on the pole (style as in Hamburg). The lamp is switched by
 * a built-in wireless link (Create Redstone Link, receiver) in the base block; {@link #LIT} is its state.
 */
public class CrosswalkMastBlock extends AbstractMastBlock {

	public static final BooleanProperty LIT = BlockStateProperties.LIT;

	public CrosswalkMastBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(LIT, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(LIT));
	}

	@Override
	public MastConfig defaultConfig() {
		return MastConfig.DEFAULT_CROSSWALK;
	}

	@Override
	public boolean isCrosswalk() {
		return true;
	}

	@Override
	public BlockEntityType<? extends TrafficLightBlockEntity> getBlockEntityType() {
		return ModBlockEntities.CROSSWALK_MAST.get();
	}

}
