package de.bausteinchen.railwaysystems.traffic;

import net.minecraft.nbt.CompoundTag;

/**
 * Signal group of a controller: all traffic lights of a group show the same.
 *
 * @param name         display name, e.g. "K1" or "F2"
 * @param pedestrian   pedestrian group (red/green without yellow)
 * @param greenStart   start of green in seconds from the start of the cycle
 * @param greenEnd     end of green in seconds; less than the start = green across the end of the cycle,
 *                     equal to the start = never green
 * @param conflictMask bit i set = conflicting with group i (must not be green at the same time)
 */
public record SignalGroup(String name, boolean pedestrian, int greenStart, int greenEnd, int conflictMask) {

	public static final int MAX_NAME_LENGTH = 6;

	public boolean conflictsWith(int index) {
		return (conflictMask >> index & 1) != 0;
	}

	public SignalGroup withName(String name) {
		return new SignalGroup(name, pedestrian, greenStart, greenEnd, conflictMask);
	}

	public SignalGroup withPedestrian(boolean pedestrian) {
		return new SignalGroup(name, pedestrian, greenStart, greenEnd, conflictMask);
	}

	public SignalGroup withGreen(int start, int end) {
		return new SignalGroup(name, pedestrian, start, end, conflictMask);
	}

	public SignalGroup withConflictMask(int mask) {
		return new SignalGroup(name, pedestrian, greenStart, greenEnd, mask);
	}

	public CompoundTag write() {
		CompoundTag tag = new CompoundTag();
		tag.putString("Name", name);
		tag.putBoolean("Pedestrian", pedestrian);
		tag.putInt("Start", greenStart);
		tag.putInt("End", greenEnd);
		tag.putInt("Conflicts", conflictMask);
		return tag;
	}

	public static SignalGroup read(CompoundTag tag) {
		return new SignalGroup(tag.getString("Name"), tag.getBoolean("Pedestrian"), tag.getInt("Start"),
			tag.getInt("End"), tag.getInt("Conflicts"));
	}

}
