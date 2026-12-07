package de.bausteinchen.railwaysystems.signal;

import java.util.List;

import com.simibubi.create.content.redstone.displayLink.ClickToLinkBlockItem;
import com.simibubi.create.content.trains.signal.SignalBlockEntity;

import de.bausteinchen.railwaysystems.Config;
import de.bausteinchen.railwaysystems.RailwaySystems;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;

/**
 * Places a signal: first bind it to a Create signal with a right click, then place it.
 * Binding, range check and highlighting of the target are handled by Create's {@link ClickToLinkBlockItem}.
 */
public class LinkedSignalBlockItem extends ClickToLinkBlockItem {

	public LinkedSignalBlockItem(Block block, Properties properties) {
		super(block, properties);
	}

	@Override
	public int getMaxDistanceFromSelection() {
		return Config.SIGNAL_LINK_RANGE.get();
	}

	@Override
	public String getMessageTranslationKey() {
		// ClickToLinkBlockItem prepends "create."
		return RailwaySystems.MOD_ID + ".signal";
	}

	@Override
	public boolean isValidTarget(LevelAccessor level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof SignalBlockEntity;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, context, tooltip, flag);
		tooltip.add(Component.translatable(RailwaySystems.MOD_ID + ".signal.tooltip.link")
			.withStyle(ChatFormatting.GRAY));
		if (getBlock() instanceof LinkedSignal signal && signal.getWrenchTooltipKey() != null)
			tooltip.add(Component.translatable(signal.getWrenchTooltipKey())
				.withStyle(ChatFormatting.GRAY));
	}

}
