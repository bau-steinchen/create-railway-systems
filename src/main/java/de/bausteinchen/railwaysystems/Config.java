package de.bausteinchen.railwaysystems;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {

	private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

	public static final ModConfigSpec.IntValue SIGNAL_LINK_RANGE = BUILDER
		.comment("Maximum distance (blocks) between a Create signal and a linked signal")
		.defineInRange("signalLinkRange", 32, 1, 256);

	public static final ModConfigSpec.IntValue TRAFFIC_LINK_RANGE = BUILDER
		.comment("Maximum distance (blocks) between a traffic light controller and a connected traffic light")
		.defineInRange("trafficLinkRange", 64, 1, 256);

	public static final ModConfigSpec.IntValue CROSSING_WARNING_TIME = BUILDER
		.comment("Level crossing: the controller switches on this many seconds before a train arrives",
			"(crossing lights 3 s yellow, barrier lowers after 5 s within 6 s)")
		.defineInRange("crossingWarningTime", 20, 5, 120);

	public static final ModConfigSpec.IntValue CROSSING_SCAN_DISTANCE = BUILDER
		.comment("Level crossing: the controller looks for trains up to this track distance (blocks).",
			"Should be at least warning time x maximum train speed.")
		.defineInRange("crossingScanDistance", 600, 32, 4096);

	public static final ModConfigSpec.BooleanValue CROSSING_BELL = BUILDER
		.comment("Level crossing: barriers ring their bell while closing")
		.define("crossingBell", true);

	public static final ModConfigSpec SPEC = BUILDER.build();

}
