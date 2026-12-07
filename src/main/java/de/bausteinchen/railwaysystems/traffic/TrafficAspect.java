package de.bausteinchen.railwaysystems.traffic;

import java.util.Locale;

import net.minecraft.util.StringRepresentable;

/**
 * Aspect of a traffic light. Pedestrian lights only know {@link #OFF}, {@link #RED} and {@link #GREEN}.
 */
public enum TrafficAspect implements StringRepresentable {
	OFF,
	RED,
	RED_YELLOW,
	GREEN,
	YELLOW,
	/** Night mode: yellow flashes, traffic follows the right-of-way rules */
	YELLOW_BLINK;

	/**
	 * Whether vehicles (Create trains) must stop at this aspect.
	 */
	public boolean holdsTraffic() {
		return this == RED || this == RED_YELLOW || this == YELLOW;
	}

	public boolean isRedLit() {
		return this == RED || this == RED_YELLOW;
	}

	public boolean isYellowLit() {
		return this == RED_YELLOW || this == YELLOW || this == YELLOW_BLINK;
	}

	public boolean isGreenLit() {
		return this == GREEN;
	}

	@Override
	public String getSerializedName() {
		return name().toLowerCase(Locale.ROOT);
	}
}
