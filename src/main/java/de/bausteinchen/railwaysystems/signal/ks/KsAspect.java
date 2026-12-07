package de.bausteinchen.railwaysystems.signal.ks;

import java.util.Locale;

import net.minecraft.util.StringRepresentable;

/**
 * Aspects of the Ks signals.
 */
public enum KsAspect implements StringRepresentable {
	/** Stop */
	HP0,
	/** Proceed */
	KS1,
	/** Proceed, expect the displayed speed (Zs3v) */
	KS1_BLINK,
	/** Expect stop */
	KS2,
	/** Signal switched off, identification light only */
	OFF;

	@Override
	public String getSerializedName() {
		return name().toLowerCase(Locale.ROOT);
	}
}
