package de.bausteinchen.railwaysystems.signal.hv;

import java.util.Locale;

import net.minecraft.util.StringRepresentable;

/**
 * Aspects of a light shunting signal.
 */
public enum ShAspect implements StringRepresentable {
	/** Stop! Movement prohibited */
	SH0,
	/** Movement permitted */
	SH1;

	@Override
	public String getSerializedName() {
		return name().toLowerCase(Locale.ROOT);
	}
}
