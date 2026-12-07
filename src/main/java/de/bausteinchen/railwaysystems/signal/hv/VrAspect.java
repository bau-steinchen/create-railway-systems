package de.bausteinchen.railwaysystems.signal.hv;

import java.util.Locale;

import net.minecraft.util.StringRepresentable;

/**
 * Aspects of an H/V distant signal.
 */
public enum VrAspect implements StringRepresentable {
	/** Expect stop */
	VR0,
	/** Expect proceed */
	VR1,
	/** Expect reduced speed */
	VR2,
	/** Dark (distant signal on the mast of a main signal showing stop) */
	DARK;

	@Override
	public String getSerializedName() {
		return name().toLowerCase(Locale.ROOT);
	}
}
