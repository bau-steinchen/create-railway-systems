package de.bausteinchen.railwaysystems.signal.hv;

import java.util.Locale;

import net.minecraft.util.StringRepresentable;

/**
 * Aspects of an H/V main signal.
 */
public enum HpAspect implements StringRepresentable {
	/** Stop */
	HP0,
	/** Proceed */
	HP1,
	/** Proceed at reduced speed */
	HP2,
	/** Signal switched off, identification light only */
	OFF;

	@Override
	public String getSerializedName() {
		return name().toLowerCase(Locale.ROOT);
	}
}
