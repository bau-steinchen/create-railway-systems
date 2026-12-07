package de.bausteinchen.railwaysystems.crossing;

import java.util.Locale;

import net.minecraft.util.StringRepresentable;

/**
 * Aspect of a level crossing light: dark, yellow (warning) or red. The flashing light only knows
 * {@link #OFF} and {@link #RED} (flashing red).
 */
public enum CrossingPhase implements StringRepresentable {

	OFF, YELLOW, RED;

	@Override
	public String getSerializedName() {
		return name().toLowerCase(Locale.ROOT);
	}

}
