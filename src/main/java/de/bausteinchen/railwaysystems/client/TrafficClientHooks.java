package de.bausteinchen.railwaysystems.client;

import org.jetbrains.annotations.Nullable;

import de.bausteinchen.railwaysystems.traffic.MastConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

/**
 * Entry from common code into client classes. Only call when {@code FMLEnvironment.dist} is the
 * client, otherwise client classes would be loaded on the server.
 */
public class TrafficClientHooks {

	/**
	 * @param pos       placed mast, or null for the item in hand
	 * @param crosswalk crosswalk mast (sign height instead of a traffic light on the pole)
	 */
	public static void openMastScreen(@Nullable BlockPos pos, MastConfig config, boolean crosswalk) {
		Minecraft.getInstance()
			.setScreen(new TrafficMastScreen(pos, config, crosswalk));
	}

	public static void openControllerScreen(BlockPos pos) {
		Minecraft.getInstance()
			.setScreen(new TrafficControllerScreen(pos));
	}

}
