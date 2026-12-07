package de.bausteinchen.railwaysystems.traffic;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Block of a traffic light that a controller can switch.
 */
public interface TrafficLight {

	boolean isPedestrian(BlockState state);

	/**
	 * Position of the block with the block entity (for masts the base block).
	 */
	default BlockPos getMainPos(Level level, BlockPos pos, BlockState state) {
		return pos;
	}

	TrafficAspect getAspect(BlockState state);

	/**
	 * Show an aspect; pedestrian lights map everything except green and off to red.
	 */
	BlockState withAspect(BlockState state, TrafficAspect aspect);

	static void setAspect(Level level, BlockPos mainPos, TrafficAspect aspect) {
		BlockState state = level.getBlockState(mainPos);
		if (!(state.getBlock() instanceof TrafficLight light))
			return;
		BlockState newState = light.withAspect(state, aspect);
		if (newState != state)
			level.setBlock(mainPos, newState, 3);
	}

}
