package de.bausteinchen.railwaysystems.traffic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.content.redstone.link.LinkBehaviour;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;

import de.bausteinchen.railwaysystems.crossing.CrossingLinkSlot;
import de.bausteinchen.railwaysystems.registry.ModBlockEntities;

import net.createmod.catnip.nbt.NBTHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Traffic light controller: runs the {@link SignalPlan} every second and switches all connected
 * traffic lights according to their signal group. Redstone at the controller switches to night mode
 * (vehicle lights flashing yellow, pedestrian lights off).
 * <p>
 * Coupling with the level crossing via the wireless link on the back (same frequency as the level crossing
 * controller): while the level crossing is on, vehicle groups that just had green show yellow and then
 * red, all other groups red. The cycle keeps running meanwhile. Afterwards the traffic lights follow the plan
 * again; a vehicle group whose green is running shows red-yellow first. The level crossing takes priority over night mode.
 */
public class TrafficControllerBlockEntity extends SmartBlockEntity {

	private SignalPlan plan = SignalPlan.DEFAULT;
	/** traffic light (position relative to the controller) -> index of the signal group */
	private final Map<BlockPos, Integer> lights = new LinkedHashMap<>();
	/** second in the cycle */
	private int time;
	private int ticks;
	private boolean night;
	private boolean dirty = true;

	private int receivedStrength;
	/** Ticks since the level crossing switched on; -1 = off */
	private int crossingTicks = -1;
	/** Second in the cycle when the level crossing switched on */
	private int crossingStart;
	/** Groups that still show red after the level crossing until the plan releases them regularly (bit mask) */
	private int held;
	/** Ticks since the level crossing switched off */
	private int releaseTicks;
	/**
	 * After loading, the wireless signal only arrives once the transmitter is loaded too; do not end a running
	 * level crossing until then.
	 */
	private int loadGrace = 20;

	public TrafficControllerBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.TRAFFIC_CONTROLLER.get(), pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		// same housing as the level crossing controller: slots at the same spot on the back
		behaviours.add(LinkBehaviour.receiver(this,
			ValueBoxTransform.Dual.makeSlots(first -> new CrossingLinkSlot(first, 12.75f)),
			strength -> receivedStrength = strength));
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null)
			return;
		if (++ticks >= 20) {
			ticks = 0;
			time = (time + 1) % plan.cycle();
			dirty = true;
		}
		if (level.isClientSide)
			return;
		tickCrossing();
		if (!dirty)
			return;
		dirty = false;
		boolean powered = level.hasNeighborSignal(worldPosition);
		if (powered != night) {
			night = powered;
			sendData();
		}
		applyAspects();
	}

	private void tickCrossing() {
		boolean active = receivedStrength > 0;
		if (loadGrace > 0) {
			loadGrace--;
			if (crossingTicks >= 0)
				active = true;
		}
		if (active && crossingTicks < 0) {
			crossingTicks = 0;
			crossingStart = time;
			dirty = true;
		} else if (!active && crossingTicks >= 0) {
			crossingTicks = -1;
			held = (1 << plan.groups()
				.size()) - 1;
			releaseTicks = 0;
			dirty = true;
		} else if (crossingTicks >= 0) {
			// yellow ends after the plan's yellow time
			if (++crossingTicks == plan.yellow() * 20)
				dirty = true;
		} else if (held != 0) {
			// red-yellow ends after the plan's red-yellow time
			if (++releaseTicks == plan.redYellow() * 20)
				dirty = true;
		}
	}

	/** Current aspect of a signal group; releases groups after the level crossing */
	private TrafficAspect groupAspect(int index) {
		if (index < 0 || index >= plan.groups()
			.size())
			return TrafficAspect.OFF;
		boolean pedestrian = plan.groups()
			.get(index)
			.pedestrian();
		if (crossingTicks >= 0) {
			if (pedestrian)
				return TrafficAspect.RED;
			TrafficAspect atStart = plan.aspectAt(index, crossingStart);
			// green: full yellow time; already yellow: yellow runs out according to the plan
			if (atStart == TrafficAspect.GREEN && crossingTicks < plan.yellow() * 20
				|| atStart == TrafficAspect.YELLOW && plan.aspectAt(index, time) == TrafficAspect.YELLOW)
				return TrafficAspect.YELLOW;
			return TrafficAspect.RED;
		}
		if (night)
			return TrafficAspect.YELLOW_BLINK;
		TrafficAspect aspect = plan.aspectAt(index, time);
		int bit = 1 << index;
		if ((held & bit) == 0)
			return aspect;
		// after the level crossing never red -> yellow and never red -> green
		if (aspect == TrafficAspect.YELLOW)
			return TrafficAspect.RED;
		if (aspect == TrafficAspect.GREEN && !pedestrian && releaseTicks < plan.redYellow() * 20)
			return TrafficAspect.RED_YELLOW;
		held &= ~bit;
		return aspect;
	}

	private void applyAspects() {
		TrafficAspect[] aspects = new TrafficAspect[plan.groups()
			.size()];
		for (int i = 0; i < aspects.length; i++)
			aspects[i] = groupAspect(i);
		List<BlockPos> gone = new ArrayList<>();
		for (Map.Entry<BlockPos, Integer> entry : lights.entrySet()) {
			BlockPos pos = worldPosition.offset(entry.getKey());
			if (!level.isLoaded(pos))
				continue;
			if (!isLinkedHere(pos)) {
				gone.add(entry.getKey());
				continue;
			}
			int group = entry.getValue();
			TrafficLight.setAspect(level, pos, group < aspects.length ? aspects[group] : TrafficAspect.OFF);
		}
		if (!gone.isEmpty()) {
			gone.forEach(lights::remove);
			notifyUpdate();
		}
	}

	/**
	 * Whether a traffic light belonging to this controller still stands at {@code pos}.
	 */
	private boolean isLinkedHere(BlockPos pos) {
		return level.getBlockEntity(pos) instanceof TrafficLightBlockEntity light
			&& worldPosition.equals(light.getControllerPosition());
	}

	public SignalPlan getPlan() {
		return plan;
	}

	public int getTime() {
		return time;
	}

	public boolean isNight() {
		return night;
	}

	/**
	 * Connected traffic lights with absolute position.
	 */
	public Map<BlockPos, Integer> getLights() {
		Map<BlockPos, Integer> result = new LinkedHashMap<>();
		lights.forEach((offset, group) -> result.put(worldPosition.offset(offset), group));
		return Collections.unmodifiableMap(result);
	}

	public boolean isLinked(BlockPos lightPos) {
		return lights.containsKey(lightPos.subtract(worldPosition));
	}

	/**
	 * Connect a traffic light. It goes into the first group of its kind; if there is none, one is created.
	 *
	 * @return index of the group
	 */
	public int addLight(BlockPos lightPos, boolean pedestrian) {
		int group = -1;
		List<SignalGroup> groups = plan.groups();
		for (int i = 0; i < groups.size(); i++)
			if (groups.get(i)
				.pedestrian() == pedestrian) {
				group = i;
				break;
			}
		if (group < 0 && groups.size() < SignalPlan.MAX_GROUPS) {
			List<SignalGroup> list = new ArrayList<>(groups);
			long sameKind = groups.stream()
				.filter(g -> g.pedestrian() == pedestrian)
				.count();
			list.add(new SignalGroup((pedestrian ? "F" : "K") + (sameKind + 1), pedestrian, 0, 0, 0));
			plan = plan.withGroups(list);
			group = list.size() - 1;
		}
		lights.put(lightPos.subtract(worldPosition), Math.max(group, 0));
		if (level.getBlockEntity(lightPos) instanceof TrafficLightBlockEntity light)
			light.setControllerPosition(worldPosition);
		changed();
		return Math.max(group, 0);
	}

	public void removeLight(BlockPos lightPos) {
		if (lights.remove(lightPos.subtract(worldPosition)) == null)
			return;
		unlink(lightPos);
		changed();
	}

	private void unlink(BlockPos lightPos) {
		if (level == null || !level.isLoaded(lightPos))
			return;
		if (level.getBlockEntity(lightPos) instanceof TrafficLightBlockEntity light
			&& worldPosition.equals(light.getControllerPosition())) {
			light.setControllerPosition(null);
			TrafficLight.setAspect(level, lightPos, TrafficAspect.OFF);
		}
	}

	/**
	 * Take over a new plan and group assignment from the menu. Traffic lights missing from {@code assignments}
	 * are disconnected; the menu cannot add new traffic lights.
	 *
	 * @param assignments absolute traffic light position -> group
	 */
	public void apply(SignalPlan newPlan, Map<BlockPos, Integer> assignments) {
		plan = newPlan.sanitized();
		for (BlockPos offset : new ArrayList<>(lights.keySet())) {
			BlockPos pos = worldPosition.offset(offset);
			Integer group = assignments.get(pos);
			if (group == null) {
				lights.remove(offset);
				unlink(pos);
			} else
				lights.put(offset, Math.clamp(group, 0, Math.max(0, plan.groups()
					.size() - 1)));
		}
		time %= plan.cycle();
		changed();
	}

	private void changed() {
		dirty = true;
		notifyUpdate();
	}

	@Override
	public void remove() {
		super.remove();
		// controller broken: switch the traffic lights dark and release them
		if (level != null && !level.isClientSide)
			lights.keySet()
				.forEach(offset -> unlink(worldPosition.offset(offset)));
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		tag.put("Plan", plan.write());
		ListTag list = new ListTag();
		lights.forEach((offset, group) -> {
			CompoundTag entry = new CompoundTag();
			entry.put("Offset", NbtUtils.writeBlockPos(offset));
			entry.putInt("Group", group);
			list.add(entry);
		});
		tag.put("Lights", list);
		tag.putInt("Time", time);
		tag.putBoolean("Night", night);
		if (!clientPacket) {
			tag.putInt("CrossingTicks", crossingTicks);
			tag.putInt("CrossingStart", crossingStart);
			tag.putInt("Held", held);
			tag.putInt("ReleaseTicks", releaseTicks);
		}
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		plan = SignalPlan.read(tag.getCompound("Plan"));
		lights.clear();
		for (Tag t : tag.getList("Lights", Tag.TAG_COMPOUND)) {
			CompoundTag entry = (CompoundTag) t;
			lights.put(NBTHelper.readBlockPos(entry, "Offset"), entry.getInt("Group"));
		}
		time = tag.getInt("Time") % plan.cycle();
		night = tag.getBoolean("Night");
		if (!clientPacket && tag.contains("CrossingTicks")) {
			crossingTicks = tag.getInt("CrossingTicks");
			crossingStart = tag.getInt("CrossingStart");
			held = tag.getInt("Held");
			releaseTicks = tag.getInt("ReleaseTicks");
		}
		dirty = true;
	}

	@Nullable
	public static TrafficControllerBlockEntity get(net.minecraft.world.level.Level level, BlockPos pos) {
		return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof TrafficControllerBlockEntity be ? be : null;
	}

}
