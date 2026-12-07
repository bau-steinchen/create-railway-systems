package de.bausteinchen.railwaysystems.signal;

/**
 * State of the bound Create signal and the line behind it, from which a
 * {@link LinkedSignal} derives its aspect.
 */
public interface SignalInput {

	/**
	 * Whether the bound Create signal shows proceed (green or yellow).
	 */
	boolean isClear();

	/**
	 * State of the bound Create signal including the speed and direction an H/V or
	 * Ks main signal sets there. For standalone distant signals.
	 */
	NextSignal getLinkedSignal();

	/**
	 * Combined state of the signals at the end of the block section behind the bound
	 * Create signal. For distant signals on the mast and multi-section signals.
	 */
	NextSignal getNextSignal();

	LinkedSignalBlockEntity getBlockEntity();

	/**
	 * @param clear      all reachable next signals show proceed
	 * @param speedLimit lowest announced speed (in 10 km/h, 0 = none)
	 * @param direction  announced letter of the Zs2 (1–26 = A–Z, 0 = none)
	 */
	record NextSignal(boolean clear, int speedLimit, int direction) {
		public static final NextSignal STOP = new NextSignal(false, 0, 0);
	}

}
