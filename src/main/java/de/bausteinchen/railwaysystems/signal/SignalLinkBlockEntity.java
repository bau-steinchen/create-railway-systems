package de.bausteinchen.railwaysystems.signal;

import java.util.List;

import com.simibubi.create.content.redstone.link.LinkBehaviour;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;

import de.bausteinchen.railwaysystems.registry.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Built-in wireless link (Create Redstone Link, receiver) in the upper half of tall signals.
 * The two frequency slots are on the back; a received signal acts like redstone
 * at the signal and triggers Zs1/Zs7/Zs8 or Zs2.
 */
public class SignalLinkBlockEntity extends SmartBlockEntity {

	private int receivedStrength;

	public SignalLinkBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.SIGNAL_LINK.get(), pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		behaviours.add(LinkBehaviour.receiver(this, ValueBoxTransform.Dual.makeSlots(SignalLinkSlot::new),
			this::setReceivedStrength));
	}

	public boolean isPowered() {
		return receivedStrength > 0;
	}

	private void setReceivedStrength(int strength) {
		if (receivedStrength == strength)
			return;
		receivedStrength = strength;
		// re-evaluate the signal in the lowest part right away instead of waiting for the next tick
		if (level != null && level.getBlockEntity(MountedSignalBlock.getMainPos(getBlockState(), worldPosition))
			instanceof LinkedSignalBlockEntity signal)
			signal.updateAspect();
	}

}
