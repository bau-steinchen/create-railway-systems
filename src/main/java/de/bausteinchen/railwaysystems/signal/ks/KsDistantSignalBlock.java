package de.bausteinchen.railwaysystems.signal.ks;

import java.util.EnumSet;
import java.util.Set;

import de.bausteinchen.railwaysystems.signal.SignalFeature;
import de.bausteinchen.railwaysystems.signal.SignalInput;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * Ks distant signal: Ks1 / Ks1 flashing with Zs3v / Ks2, plus Zs2v. It is bound to the Create signal of the announced
 * main signal.
 */
public class KsDistantSignalBlock extends KsSignalBlock {

	public static final EnumProperty<KsAspect> ASPECT =
		EnumProperty.create("aspect", KsAspect.class, KsAspect.KS1, KsAspect.KS1_BLINK, KsAspect.KS2);

	public KsDistantSignalBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(ASPECT, KsAspect.KS2));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(ASPECT));
	}

	@Override
	public Set<SignalFeature> getFeatures() {
		return EnumSet.of(SignalFeature.ZS3V, SignalFeature.ZS2V);
	}

	@Override
	public BlockState updateAspect(BlockState state, SignalInput input) {
		return withDistantAspect(state, input.getLinkedSignal(), ASPECT, input);
	}

}
