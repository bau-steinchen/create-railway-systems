package de.bausteinchen.railwaysystems.signal;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.INamedIconOptions;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/**
 * Create value box for a signal option. Create stores behaviours per type and sends
 * settings via a network ID; so that several value boxes work on one block entity,
 * each box gets its own type, its own network ID and its own NBT key.
 */
public class SignalOptionBehaviour<E extends Enum<E> & INamedIconOptions> extends ScrollOptionBehaviour<E> {

	private final BehaviourType<SignalOptionBehaviour<?>> type;
	private final int netId;
	private final String nbtKey;

	public SignalOptionBehaviour(Class<E> options, Component label, SmartBlockEntity be, ValueBoxTransform slot,
		BehaviourType<SignalOptionBehaviour<?>> type, int netId, String nbtKey) {
		super(options, label, be, slot);
		this.type = type;
		this.netId = netId;
		this.nbtKey = nbtKey;
		requiresWrench();
	}

	@Override
	public BehaviourType<?> getType() {
		return type;
	}

	@Override
	public int netId() {
		return netId;
	}

	@Override
	public void write(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
		nbt.putInt(nbtKey, value);
	}

	@Override
	public void read(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
		value = nbt.getInt(nbtKey);
	}

}
