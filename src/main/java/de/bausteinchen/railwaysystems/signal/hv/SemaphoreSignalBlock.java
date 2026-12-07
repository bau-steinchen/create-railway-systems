package de.bausteinchen.railwaysystems.signal.hv;

import java.util.Set;

import org.jetbrains.annotations.Nullable;

import de.bausteinchen.railwaysystems.signal.LinkedSignalBlockEntity;
import de.bausteinchen.railwaysystems.signal.SignalFeature;
import de.bausteinchen.railwaysystems.signal.SignalInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/**
 * Semaphore main signal (H/V), three blocks tall: one arm Hp0/Hp1, two arms Hp0/Hp1/Hp2. The
 * arms swing animated (drawn by the overlay renderer, see {@link #armAngle}); the
 * lanterns for the night aspects are part of the block model.
 */
public class SemaphoreSignalBlock extends HvSignalBlock {

	private final int arms;

	public SemaphoreSignalBlock(int arms, Properties properties) {
		super(properties);
		this.arms = arms;
		registerDefaultState(defaultBlockState().setValue(MAIN_ASPECT, HpAspect.HP0));
	}

	public int getArms() {
		return arms;
	}

	@Override
	protected int getHeight() {
		return 3;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(MAIN_ASPECT));
	}

	@Override
	public BlockState updateAspect(BlockState state, SignalInput input) {
		HpAspect aspect = mainAspect(input);
		// no identification light; one arm has no Hp2
		if (aspect == HpAspect.OFF)
			aspect = HpAspect.HP0;
		if (arms == 1 && aspect == HpAspect.HP2)
			aspect = HpAspect.HP1;
		return state.setValue(MAIN_ASPECT, aspect);
	}

	/**
	 * Position of an arm in degrees around the axis across the track, 0 = horizontal to the right (seen from
	 * the train), negative = upwards. Upper arm (0): Hp0 horizontal, proceed 45° diagonally up.
	 * Lower arm (1): hangs vertically along the mast at Hp0, at proceed (Hp1 and Hp2) also 45° up;
	 * Hp1 and Hp2 are then only told apart by the lantern.
	 */
	public static float armAngle(BlockState state, int arm) {
		HpAspect aspect = state.hasProperty(MAIN_ASPECT) ? state.getValue(MAIN_ASPECT) : HpAspect.HP0;
		boolean proceed = aspect == HpAspect.HP1 || aspect == HpAspect.HP2;
		if (arm == 0)
			return proceed ? -45 : 0;
		return proceed ? -45 : 90;
	}

	@Override
	public Set<SignalFeature> getFeatures() {
		// supplementary indicators come later
		return Set.of();
	}

	@Override
	public int getSpeedLimit(BlockState state, LinkedSignalBlockEntity blockEntity) {
		return arms == 1 ? 0 : super.getSpeedLimit(state, blockEntity);
	}

	@Override
	@Nullable
	public String getWrenchTooltipKey() {
		return arms == 1 ? null : super.getWrenchTooltipKey();
	}

	@Override
	protected boolean wrenchSelectsHp2() {
		// Hp2 only exists with two arms; otherwise the wrench rotates as with the distant signals
		return arms == 2;
	}

}
