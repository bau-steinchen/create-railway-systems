package de.bausteinchen.railwaysystems.signal;

import java.util.Locale;

import net.minecraft.util.StringRepresentable;

/**
 * Part of a three-block-tall signal, from bottom to top.
 */
public enum SignalPart implements StringRepresentable {
	LOWER,
	MIDDLE,
	UPPER;

	@Override
	public String getSerializedName() {
		return name().toLowerCase(Locale.ROOT);
	}
}
