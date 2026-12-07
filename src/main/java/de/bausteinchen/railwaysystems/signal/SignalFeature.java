package de.bausteinchen.railwaysystems.signal;

/**
 * Supplementary indicators a signal can carry. They are not drawn via block states but by the
 * {@code SignalOverlayRenderer} from the block entity's data, so that the number of
 * block states stays small.
 */
public enum SignalFeature {
	/** Speed indicator (white digit, set with the wrench) */
	ZS3,
	/** Speed pre-indicator (yellow digit, announces the next main signal) */
	ZS3V,
	/** Route indicator (white letter, triggered by redstone) */
	ZS2,
	/** Route pre-indicator (yellow letter, announces the Zs2 of the next main signal) */
	ZS2V,
	/** Substitute signal Zs1, caution signal Zs7 or opposite track substitute signal Zs8, triggered by redstone */
	SUPPLEMENT,
	/** Opposite track indicator */
	ZS6,
	/** Identification light for switched-off signals */
	IDENT_LIGHT
}
