package de.bausteinchen.railwaysystems.crossing;

import com.simibubi.create.content.trains.graph.EdgePointType;
import com.simibubi.create.content.trains.signal.SingleBlockEntityEdgePoint;

import de.bausteinchen.railwaysystems.RailwaySystems;

/**
 * Track point of a level crossing: the spot where the road crosses the track. It has no logic of its
 * own; the {@link CrossingControllerBlockEntity} looks for approaching trains from here.
 */
public class LevelCrossingPoint extends SingleBlockEntityEdgePoint {

	public static final EdgePointType<LevelCrossingPoint> TYPE =
		EdgePointType.register(RailwaySystems.asResource("level_crossing"), LevelCrossingPoint::new);

	/** Loads the class and thereby registers the track point type with Create (call in the mod constructor). */
	public static void register() {}

}
