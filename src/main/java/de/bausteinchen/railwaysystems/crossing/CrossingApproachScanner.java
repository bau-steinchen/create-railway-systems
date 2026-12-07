package de.bausteinchen.railwaysystems.crossing;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.Create;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.entity.TravellingPoint;
import com.simibubi.create.content.trains.graph.TrackEdge;
import com.simibubi.create.content.trains.graph.TrackGraph;
import com.simibubi.create.content.trains.graph.TrackNode;

/**
 * Looks for trains approaching a level crossing or standing on it.
 * <p>
 * From the track point, the track network is walked in both directions up to a maximum distance
 * (shortest path to every node, separately for side A and B of the crossing). Only real track
 * connections are followed; crossings with other tracks (e.g. a road made of phantom tracks) are not
 * connections in Create and are therefore never entered.
 * <p>
 * A train switches the level crossing on if
 * <ul>
 * <li>it is approaching and, at its current speed, reaches it within the warning time, or</li>
 * <li>it is passing over it right now (cars on both sides) or a bogey stands right next to it.</li>
 * </ul>
 * A train standing in front of the crossing (e.g. at a signal) does not count; it only switches it on
 * again when it starts moving. A train approaching slower than the warning time requires does not switch
 * it on, but keeps a crossing that is already on switched on while it is close enough
 * ({@link Result#NEAR}); this way the crossing stays closed, e.g. while a train starts at the protecting signal.
 * <p>
 * With a direction filter, only trains travelling in the arrow direction of the track point count, i.e. coming
 * from side B (against the arrow direction). Create puts the point's first node in the arrow direction.
 */
public class CrossingApproachScanner {

	/** Minimum speed (blocks/tick) above which a train counts as moving */
	private static final double MIN_SPEED = 0.01;
	/** Distance (blocks) up to which a bogey counts as "on the crossing" */
	private static final double ON_CROSSING = 1.5;
	/** Walk the path network again after this many queries, in case tracks have changed */
	private static final int REBUILD_INTERVAL = 5;

	/** Distance (blocks) up to which a slowly approaching train keeps a crossing that is on switched on */
	public static final double KEEP_ALIVE_DISTANCE = 100;

	public enum Result {
		/** no train affecting the crossing */
		NONE,
		/** train approaching slowly nearby: only keep switched on */
		NEAR,
		/** switch on */
		TRIGGER
	}

	private record Reach(double distance, boolean sideA) {}

	private record Visit(TrackNode node, double distance, boolean sideA) {}

	private final Map<TrackNode, Reach> reach = new HashMap<>();
	private final Map<UUID, Double> lastDistance = new HashMap<>();
	@Nullable
	private TrackGraph graph;
	@Nullable
	private TrackNode nodeA, nodeB;
	@Nullable
	private TrackEdge crossingEdge;
	private double pointPosition;
	private double builtFor;
	private int age;

	/**
	 * @param warningTicks warning time: switch on this long before a train arrives
	 * @param maxDistance  maximum search distance in blocks
	 * @param arrowOnly    only watch trains in the arrow direction of the track point
	 */
	public Result scan(@Nullable LevelCrossingPoint point, int warningTicks, double maxDistance, boolean arrowOnly) {
		TrackGraph current = point == null ? null : findGraph(point);
		if (current == null) {
			reset();
			return Result.NONE;
		}
		if (current != graph || builtFor != maxDistance || age++ % REBUILD_INTERVAL == 0 || !isValid(current))
			rebuild(current, point, maxDistance);
		if (crossingEdge == null)
			return Result.NONE;

		Result result = Result.NONE;
		Set<UUID> seen = new HashSet<>();
		for (Train train : Create.RAILWAYS.trains.values()) {
			if (train.graph != graph || train.derailed || train.invalid)
				continue;
			Double distance = trainDistance(train, arrowOnly);
			if (distance == null)
				continue;
			seen.add(train.id);
			// look at all trains so that lastDistance stays up to date for each
			Double previous = lastDistance.put(train.id, Math.max(distance, 0));
			if (distance < 0) {
				// passing over the crossing
				result = Result.TRIGGER;
				continue;
			}
			double speed = Math.abs(train.speed);
			boolean approaching = previous != null && distance < previous - 1e-3;
			if (!approaching || speed < MIN_SPEED)
				continue;
			if (distance / speed <= warningTicks)
				result = Result.TRIGGER;
			else if (distance <= KEEP_ALIVE_DISTANCE && result == Result.NONE)
				result = Result.NEAR;
		}
		lastDistance.keySet()
			.retainAll(seen);
		return result;
	}

	/**
	 * Smallest distance of the train to the crossing in blocks; negative while it is passing over it; null if
	 * it is outside the search range.
	 */
	@Nullable
	private Double trainDistance(Train train, boolean arrowOnly) {
		double minA = Double.MAX_VALUE, minB = Double.MAX_VALUE;
		for (Carriage carriage : train.carriages) {
			for (TravellingPoint tp : new TravellingPoint[] { carriage.getLeadingPoint(), carriage.getTrailingPoint() }) {
				if (tp == null || tp.edge == null)
					continue;
				Reach at = locate(tp);
				if (at == null)
					continue;
				if (at.sideA())
					minA = Math.min(minA, at.distance());
				else
					minB = Math.min(minB, at.distance());
			}
		}
		double min = Math.min(minA, minB);
		if (min == Double.MAX_VALUE)
			return null;
		if (min <= ON_CROSSING)
			return -1d;
		// cars on both sides that together are no further apart than the train is long
		if (minA != Double.MAX_VALUE && minB != Double.MAX_VALUE && minA + minB <= trainLength(train) + 4)
			return -1d;
		if (arrowOnly)
			return minB == Double.MAX_VALUE ? null : minB;
		return min;
	}

	@Nullable
	private Reach locate(TravellingPoint tp) {
		double length = tp.edge.getLength();
		if ((tp.node1 == nodeA && tp.node2 == nodeB) || (tp.node1 == nodeB && tp.node2 == nodeA)) {
			double fromA = tp.node1 == nodeA ? tp.position : length - tp.position;
			double delta = fromA - pointPosition;
			return new Reach(Math.abs(delta), delta < 0);
		}
		Reach r1 = reach.get(tp.node1), r2 = reach.get(tp.node2);
		Reach via1 = r1 == null ? null : new Reach(r1.distance() + tp.position, r1.sideA());
		Reach via2 = r2 == null ? null : new Reach(r2.distance() + length - tp.position, r2.sideA());
		if (via1 == null)
			return via2;
		if (via2 == null)
			return via1;
		return via1.distance() <= via2.distance() ? via1 : via2;
	}

	private static double trainLength(Train train) {
		double length = 0;
		for (Carriage carriage : train.carriages)
			length += carriage.bogeySpacing;
		for (Integer spacing : train.carriageSpacing)
			length += spacing;
		return length;
	}

	private boolean isValid(TrackGraph current) {
		return nodeA != null && nodeB != null && current.getConnectionsFrom(nodeA) != null
			&& current.getConnectionsFrom(nodeA)
				.get(nodeB) == crossingEdge;
	}

	private void rebuild(TrackGraph current, LevelCrossingPoint point, double maxDistance) {
		reach.clear();
		graph = current;
		builtFor = maxDistance;
		nodeA = current.locateNode(point.edgeLocation.getFirst());
		nodeB = current.locateNode(point.edgeLocation.getSecond());
		Map<TrackNode, TrackEdge> fromA = nodeA == null ? null : current.getConnectionsFrom(nodeA);
		crossingEdge = fromA == null || nodeB == null ? null : fromA.get(nodeB);
		if (crossingEdge == null)
			return;
		pointPosition = point.getLocationOn(crossingEdge);

		// Dijkstra from both ends of the edge the crossing lies on
		PriorityQueue<Visit> queue = new PriorityQueue<>((x, y) -> Double.compare(x.distance(), y.distance()));
		queue.add(new Visit(nodeA, pointPosition, true));
		queue.add(new Visit(nodeB, crossingEdge.getLength() - pointPosition, false));
		while (!queue.isEmpty()) {
			Visit visit = queue.poll();
			if (reach.containsKey(visit.node()))
				continue;
			reach.put(visit.node(), new Reach(visit.distance(), visit.sideA()));
			Map<TrackNode, TrackEdge> connections = current.getConnectionsFrom(visit.node());
			if (connections == null)
				continue;
			connections.forEach((next, edge) -> {
				if (edge == crossingEdge || reach.containsKey(next))
					return;
				if ((visit.node() == nodeB && next == nodeA) || (visit.node() == nodeA && next == nodeB))
					return;
				double distance = visit.distance() + edge.getLength();
				if (distance <= maxDistance)
					queue.add(new Visit(next, distance, visit.sideA()));
			});
		}
	}

	@Nullable
	private TrackGraph findGraph(LevelCrossingPoint point) {
		if (graph != null && graph.getPoint(LevelCrossingPoint.TYPE, point.getId()) == point)
			return graph;
		for (TrackGraph candidate : Create.RAILWAYS.trackNetworks.values())
			if (candidate.getPoint(LevelCrossingPoint.TYPE, point.getId()) != null)
				return candidate;
		return null;
	}

	private void reset() {
		graph = null;
		nodeA = nodeB = null;
		crossingEdge = null;
		reach.clear();
		lastDistance.clear();
	}

}
