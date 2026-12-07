package de.bausteinchen.railwaysystems.signal;

import java.util.Locale;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;

/**
 * Mounting of a signal screen: free on its own mast, flush against a wall ({@link #BACK}),
 * flush in front of a {@link SignalMastBlock} with two short bracket rods up to its surface
 * ({@link #MAST}, {@link #MAST_PLATE}, {@link #MAST_LATTICE}; they only differ in the
 * rod length) or with a horizontal bracket arm on a neighbouring block to the side. Left/right are
 * from the view of an observer in front of the screen.
 */
public enum SignalMount implements StringRepresentable {
	NONE(0),
	BACK(9.5),
	LEFT(0),
	RIGHT(0),
	/** Light mast or edge of the standard mast: surface 6.5 px behind the block edge. */
	MAST(9.5),
	/** Plate of the standard mast: 5.5 px behind the block edge. */
	MAST_PLATE(9.5),
	/** Braces of the lattice mast: 3.25 px behind the block edge. */
	MAST_LATTICE(9.5);

	private final double flushShift;

	SignalMount(double flushShift) {
		this.flushShift = flushShift;
	}

	/**
	 * Direction to the supporting block, or null when free-standing.
	 */
	@Nullable
	public Direction getSupportDirection(Direction facing) {
		return switch (this) {
			case NONE -> null;
			case BACK, MAST, MAST_PLATE, MAST_LATTICE -> facing.getOpposite();
			case LEFT -> facing.getClockWise();
			case RIGHT -> facing.getCounterClockWise();
		};
	}

	/**
	 * Whether the screen sits flush at the back block edge instead of centered in the block.
	 */
	public boolean isFlush() {
		return flushShift > 0;
	}

	/**
	 * Whether the signal hangs on a {@link SignalMastBlock} and follows its rotation.
	 */
	public boolean isMast() {
		return this == MAST || this == MAST_PLATE || this == MAST_LATTICE;
	}

	/**
	 * Offset of the signal head to the back in pixels. Mounted centered, the head ends at z = 6.5;
	 * mounted at the back, at the block edge. tools/generate_assets.py uses the same value.
	 */
	public double getFlushShift() {
		return flushShift;
	}

	public static SignalMount fromSupportDirection(Direction facing, Direction support) {
		for (SignalMount mount : values())
			if (mount.getSupportDirection(facing) == support)
				return mount;
		return NONE;
	}

	@Override
	public String getSerializedName() {
		return name().toLowerCase(Locale.ROOT);
	}
}
