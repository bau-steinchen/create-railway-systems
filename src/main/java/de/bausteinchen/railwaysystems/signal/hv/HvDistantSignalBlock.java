package de.bausteinchen.railwaysystems.signal.hv;

import de.bausteinchen.railwaysystems.signal.SignalInput;
import de.bausteinchen.railwaysystems.signal.SignalInput.NextSignal;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * Standalone H/V light distant signal: Vr0 / Vr1 / Vr2. It is bound to the Create signal of the
 * announced main signal.
 */
public class HvDistantSignalBlock extends HvSignalBlock {

	public static final EnumProperty<VrAspect> ASPECT =
		EnumProperty.create("aspect", VrAspect.class, VrAspect.VR0, VrAspect.VR1, VrAspect.VR2);

	public HvDistantSignalBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(ASPECT, VrAspect.VR0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(ASPECT));
	}

	@Override
	public BlockState updateAspect(BlockState state, SignalInput input) {
		NextSignal next = input.getLinkedSignal();
		input.getBlockEntity()
			.announce(next);
		return state.setValue(ASPECT, distantAspect(next));
	}

}
