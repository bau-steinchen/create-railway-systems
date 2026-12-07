package de.bausteinchen.railwaysystems.signal;

import java.util.Set;

import org.jetbrains.annotations.Nullable;

import net.minecraft.world.level.block.state.BlockState;

/**
 * A signal block that is bound to a Create signal and shows its state as a
 * prototypical signal aspect.
 */
public interface LinkedSignal {

	/**
	 * Derives the block state to display from the bound Create signal.
	 */
	BlockState updateAspect(BlockState state, SignalInput input);

	/**
	 * Speed (in 10 km/h) that distant signals announce for this signal; 0 = no
	 * restriction, -1 if the signal is not a main signal and has nothing announced.
	 */
	default int getSpeedLimit(BlockState state, LinkedSignalBlockEntity blockEntity) {
		return -1;
	}

	/**
	 * Supplementary indicators of this signal, drawn by the overlay renderer.
	 */
	default Set<SignalFeature> getFeatures() {
		return Set.of();
	}

	/**
	 * Whether the aspect allows proceeding; Zs2, Zs3 and Zs6 only light up then.
	 */
	default boolean showsProceed(BlockState state) {
		return false;
	}

	/**
	 * Whether the signal shows stop; only then can Zs1/Zs7/Zs8 light up.
	 */
	default boolean showsStop(BlockState state) {
		return false;
	}

	/**
	 * Tooltip key for the wrench function, or null.
	 */
	@Nullable
	default String getWrenchTooltipKey() {
		return null;
	}

}
