package de.bausteinchen.railwaysystems.signal.ks;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.content.equipment.wrench.IWrenchable;

import de.bausteinchen.railwaysystems.signal.LinkedSignalBlockEntity;
import de.bausteinchen.railwaysystems.signal.MountedSignalBlock;
import de.bausteinchen.railwaysystems.signal.SignalFeature;
import de.bausteinchen.railwaysystems.signal.SignalInput;
import de.bausteinchen.railwaysystems.signal.SignalInput.NextSignal;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * Common base of the Ks signals. Main signals carry a speed indicator Zs3
 * (set with the wrench), distant signals a speed pre-indicator Zs3v,
 * which announces the speed of the next main signal. Both values live in the
 * block entity and are displayed by the overlay renderer.
 */
public abstract class KsSignalBlock extends MountedSignalBlock {

	protected KsSignalBlock(Properties properties) {
		super(properties);
	}

	public boolean hasSpeedIndicator() {
		return getFeatures().contains(SignalFeature.ZS3);
	}

	/**
	 * Distant signal aspect: Ks2 at stop, Ks1 flashing with Zs3v when a speed is announced.
	 * The Zs2v announces the direction of the next main signal.
	 */
	protected static BlockState withDistantAspect(BlockState state, NextSignal next, EnumProperty<KsAspect> aspect,
		SignalInput input) {
		input.getBlockEntity()
			.announce(next);
		if (!next.clear())
			return state.setValue(aspect, KsAspect.KS2);
		return state.setValue(aspect, next.speedLimit() > 0 ? KsAspect.KS1_BLINK : KsAspect.KS1);
	}

	protected static boolean isProceed(KsAspect aspect) {
		return aspect == KsAspect.KS1 || aspect == KsAspect.KS1_BLINK || aspect == KsAspect.KS2;
	}

	@Override
	public int getSpeedLimit(BlockState state, LinkedSignalBlockEntity blockEntity) {
		return hasSpeedIndicator() ? blockEntity.getZs3() : -1;
	}

	@Override
	@Nullable
	public String getWrenchTooltipKey() {
		return hasSpeedIndicator() ? "create_railway_systems.ks_signal.tooltip.wrench" : null;
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		if (!hasSpeedIndicator())
			return super.onWrenched(state, context);

		// Create has no speeds: Zs3 is set with the wrench
		Level level = context.getLevel();
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		return onBlockEntityUse(level, getMainPos(state, context.getClickedPos()), be -> {
			int speed = be.cycleZs3();
			if (context.getPlayer() != null)
				context.getPlayer()
					.displayClientMessage(speed == 0 ? Component.translatable("create_railway_systems.ks_signal.zs3_off")
						: Component.translatable("create_railway_systems.ks_signal.zs3", speed * 10), true);
			IWrenchable.playRotateSound(level, context.getClickedPos());
			return InteractionResult.SUCCESS;
		});
	}

}
