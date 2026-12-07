package de.bausteinchen.railwaysystems.crossing;

import java.util.List;

import com.simibubi.create.content.redstone.link.LinkBehaviour;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;

import de.bausteinchen.railwaysystems.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Switches a level crossing light. It is on while redstone is applied to the block or
 * a signal arrives on the frequency of the built-in wireless link. The crossing light then shows
 * yellow for {@link #YELLOW_TICKS} and steady red afterwards, the flashing light flashes red right away.
 */
public class CrossingLightBlockEntity extends SmartBlockEntity {

	/** Yellow phase of the crossing light: 3 s as with the DB */
	public static final int YELLOW_TICKS = 60;

	private int receivedStrength;
	/** Ticks since switching on; -1 = off */
	private int activeTicks = -1;
	/**
	 * After loading, the wireless signal only arrives once the transmitter is loaded too; do not switch off
	 * until then, otherwise a running level crossing would start over after every reload.
	 */
	private int loadGrace = 20;

	public CrossingLightBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.CROSSING_LIGHT.get(), pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		behaviours.add(LinkBehaviour.receiver(this, ValueBoxTransform.Dual.makeSlots(CrossingLinkSlot::new),
			strength -> receivedStrength = strength));
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null || level.isClientSide)
			return;
		BlockState state = getBlockState();
		if (!(state.getBlock() instanceof CrossingLightBlock light))
			return;

		boolean active = receivedStrength > 0 || level.hasNeighborSignal(worldPosition);
		if (loadGrace > 0)
			loadGrace--;
		if (!active && loadGrace > 0 && activeTicks >= 0)
			return;
		if (!active)
			activeTicks = -1;
		else if (activeTicks < YELLOW_TICKS)
			activeTicks++;

		CrossingPhase phase = !active ? CrossingPhase.OFF
			: activeTicks < YELLOW_TICKS ? CrossingPhase.YELLOW : CrossingPhase.RED;
		BlockState shown = light.withPhase(state, phase);
		if (shown != state)
			level.setBlock(worldPosition, shown, 3);
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		if (!clientPacket)
			tag.putInt("ActiveTicks", activeTicks);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		if (!clientPacket && tag.contains("ActiveTicks"))
			activeTicks = tag.getInt("ActiveTicks");
	}

}
