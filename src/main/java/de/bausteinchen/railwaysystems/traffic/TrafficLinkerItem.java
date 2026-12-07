package de.bausteinchen.railwaysystems.traffic;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.content.trains.signal.SignalBlockEntity;

import de.bausteinchen.railwaysystems.Config;
import de.bausteinchen.railwaysystems.RailwaySystems;
import de.bausteinchen.railwaysystems.crossing.CrossingControllerBlock;
import de.bausteinchen.railwaysystems.crossing.CrossingControllerBlockEntity;
import de.bausteinchen.railwaysystems.crossing.CrossingControllerBlockEntity.SignalRole;
import de.bausteinchen.railwaysystems.registry.ModDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Traffic light programmer: a right click on a controller selects it, then every right click on a
 * traffic light connects it to (or disconnects it from) this controller. A click into the air ends connecting.
 * <p>
 * If a level crossing controller is selected, a right click on a Create signal cycles its
 * role: protecting signal → road signal → not bound.
 */
public class TrafficLinkerItem extends Item {

	public TrafficLinkerItem(Properties properties) {
		super(properties.stacksTo(1));
	}

	@Nullable
	public static GlobalPos getSelected(ItemStack stack) {
		return stack.get(ModDataComponents.SELECTED_CONTROLLER.get());
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState state = level.getBlockState(pos);
		Player player = context.getPlayer();
		ItemStack stack = context.getItemInHand();

		if (state.getBlock() instanceof TrafficControllerBlock || state.getBlock() instanceof CrossingControllerBlock) {
			if (!level.isClientSide) {
				stack.set(ModDataComponents.SELECTED_CONTROLLER.get(), GlobalPos.of(level.dimension(), pos));
				message(player, state.getBlock() instanceof CrossingControllerBlock ? "crossing_selected" : "selected",
					ChatFormatting.GREEN);
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}

		GlobalPos selected = getSelected(stack);
		if (selected != null && selected.dimension() == level.dimension()
			&& level.getBlockState(selected.pos())
				.getBlock() instanceof CrossingControllerBlock)
			return linkCrossingSignal(level, pos, player, stack, selected.pos());
		if (!(state.getBlock() instanceof TrafficLight light))
			// do nothing while a selection is active, instead of ending it like a click into the air
			return selected != null ? InteractionResult.FAIL : InteractionResult.PASS;
		if (level.isClientSide)
			return InteractionResult.SUCCESS;

		if (selected == null) {
			message(player, "no_controller", ChatFormatting.RED);
			return InteractionResult.FAIL;
		}
		BlockPos lightPos = light.getMainPos(level, pos, state);
		BlockPos controllerPos = selected.pos();
		TrafficControllerBlockEntity controller = selected.dimension() == level.dimension()
			? TrafficControllerBlockEntity.get(level, controllerPos) : null;
		if (controller == null) {
			stack.remove(ModDataComponents.SELECTED_CONTROLLER.get());
			message(player, "controller_missing", ChatFormatting.RED);
			return InteractionResult.FAIL;
		}
		int range = Config.TRAFFIC_LINK_RANGE.get();
		if (!lightPos.closerThan(controllerPos, range)) {
			message(player, "too_far", ChatFormatting.RED);
			return InteractionResult.FAIL;
		}
		if (!(level.getBlockEntity(lightPos) instanceof TrafficLightBlockEntity lightBe)
			|| !(level.getBlockState(lightPos)
				.getBlock() instanceof TrafficLight mainLight))
			return InteractionResult.FAIL;

		if (controller.isLinked(lightPos) && controllerPos.equals(lightBe.getControllerPosition())) {
			controller.removeLight(lightPos);
			message(player, "removed", ChatFormatting.YELLOW);
			return InteractionResult.SUCCESS;
		}
		// was connected to another controller: remove it there
		BlockPos previous = lightBe.getControllerPosition();
		if (previous != null && !previous.equals(controllerPos)) {
			TrafficControllerBlockEntity old = TrafficControllerBlockEntity.get(level, previous);
			if (old != null)
				old.removeLight(lightPos);
		}
		int group = controller.addLight(lightPos, mainLight.isPedestrian(level.getBlockState(lightPos)));
		String name = controller.getPlan()
			.groups()
			.isEmpty() ? "-"
				: controller.getPlan()
					.groups()
					.get(group)
					.name();
		player.displayClientMessage(Component.translatable(key("added"), name)
			.withStyle(ChatFormatting.GREEN), true);
		return InteractionResult.SUCCESS;
	}

	/**
	 * Level crossing controller selected: bind a Create signal as protecting or road signal.
	 */
	private InteractionResult linkCrossingSignal(Level level, BlockPos pos, @Nullable Player player, ItemStack stack,
		BlockPos controllerPos) {
		if (!(level.getBlockEntity(pos) instanceof SignalBlockEntity))
			return InteractionResult.FAIL;
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		if (!(level.getBlockEntity(controllerPos) instanceof CrossingControllerBlockEntity controller)) {
			stack.remove(ModDataComponents.SELECTED_CONTROLLER.get());
			message(player, "controller_missing", ChatFormatting.RED);
			return InteractionResult.FAIL;
		}
		if (!pos.closerThan(controllerPos, Config.TRAFFIC_LINK_RANGE.get())) {
			message(player, "too_far", ChatFormatting.RED);
			return InteractionResult.FAIL;
		}
		SignalRole role = controller.cycleSignal(pos);
		if (role == null)
			message(player, "crossing_removed", ChatFormatting.YELLOW);
		else
			message(player, "crossing_" + role.name()
				.toLowerCase(), ChatFormatting.GREEN);
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (getSelected(stack) == null)
			return InteractionResultHolder.pass(stack);
		if (!level.isClientSide) {
			stack.remove(ModDataComponents.SELECTED_CONTROLLER.get());
			message(player, "done", ChatFormatting.GRAY);
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return getSelected(stack) != null;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(Component.translatable(key("tooltip"))
			.withStyle(ChatFormatting.GRAY));
	}

	private static String key(String name) {
		return RailwaySystems.MOD_ID + ".traffic_linker." + name;
	}

	private static void message(@Nullable Player player, String name, ChatFormatting color) {
		if (player != null)
			player.displayClientMessage(Component.translatable(key(name))
				.withStyle(color), true);
	}

}
