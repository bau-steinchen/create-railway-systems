package de.bausteinchen.railwaysystems.signal;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.simibubi.create.content.trains.signal.SignalBlockEntity;
import com.simibubi.create.content.trains.signal.SignalBoundary;

import net.createmod.catnip.data.Iterate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.level.Level;

/**
 * Holds Create signals at stop as long as at least one block (traffic light, level crossing controller)
 * requires it. For this, the signal is reported as redstone-powered at its {@link SignalBoundary},
 * just as Create does for a redstone signal at the signal block itself; trains then stop in front of it.
 * <p>
 * Server only and not saved: holding blocks register again every tick, because Create
 * resets the entry as soon as real redstone at the signal changes. When broken or unloaded
 * they must call {@link #release}.
 */
public final class SignalHolds {

	private static final Map<GlobalPos, Set<BlockPos>> HOLDS = new ConcurrentHashMap<>();

	private SignalHolds() {}

	/**
	 * Register the request of a holding block and set the signal accordingly.
	 */
	public static void set(Level level, BlockPos signal, BlockPos holder, boolean hold) {
		GlobalPos key = GlobalPos.of(level.dimension(), signal);
		if (hold)
			HOLDS.computeIfAbsent(key, k -> ConcurrentHashMap.newKeySet())
				.add(holder);
		else
			HOLDS.computeIfPresent(key, (k, holders) -> {
				holders.remove(holder);
				return holders.isEmpty() ? null : holders;
			});
		apply(level, signal, HOLDS.containsKey(key));
	}

	public static void release(Level level, BlockPos signal, BlockPos holder) {
		set(level, signal, holder, false);
	}

	public static void clear() {
		HOLDS.clear();
	}

	/**
	 * Set the entry of the Create signal in its {@link SignalBoundary}: forced red as long as a block
	 * holds it, otherwise the way Create itself would set it from the redstone at the signal.
	 */
	private static void apply(Level level, BlockPos target, boolean held) {
		if (!level.isLoaded(target) || !(level.getBlockEntity(target) instanceof SignalBlockEntity sbe))
			return;
		SignalBoundary boundary = sbe.getSignal();
		if (boundary == null)
			return;
		boolean forced = held || sbe.getReportedPower();
		for (boolean side : Iterate.trueAndFalse) {
			Map<BlockPos, Boolean> signals = boundary.blockEntities.get(side);
			Boolean current = signals.get(target);
			if (current != null && current != forced)
				signals.put(target, forced);
		}
	}

}
