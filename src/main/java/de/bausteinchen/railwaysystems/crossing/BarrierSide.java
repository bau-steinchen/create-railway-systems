package de.bausteinchen.railwaysystems.crossing;

import java.util.Locale;

import net.minecraft.util.StringRepresentable;

/**
 * Side the barrier boom points to from the drive, seen from the front (from road traffic
 * approaching the barrier).
 */
public enum BarrierSide implements StringRepresentable {

	LEFT, RIGHT;

	public BarrierSide opposite() {
		return this == LEFT ? RIGHT : LEFT;
	}

	@Override
	public String getSerializedName() {
		return name().toLowerCase(Locale.ROOT);
	}

}
