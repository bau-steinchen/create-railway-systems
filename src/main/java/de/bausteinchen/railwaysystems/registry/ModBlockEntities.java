package de.bausteinchen.railwaysystems.registry;

import java.util.function.Supplier;

import de.bausteinchen.railwaysystems.RailwaySystems;
import de.bausteinchen.railwaysystems.crossing.CrossingBarrierBlockEntity;
import de.bausteinchen.railwaysystems.crossing.CrossingControllerBlockEntity;
import de.bausteinchen.railwaysystems.crossing.CrossingLightBlockEntity;
import de.bausteinchen.railwaysystems.signal.LinkedSignalBlockEntity;
import de.bausteinchen.railwaysystems.signal.SignalLinkBlockEntity;
import de.bausteinchen.railwaysystems.traffic.CrosswalkMastBlockEntity;
import de.bausteinchen.railwaysystems.traffic.TrafficControllerBlockEntity;
import de.bausteinchen.railwaysystems.traffic.TrafficLightBlockEntity;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlockEntities {

	public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
		DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, RailwaySystems.MOD_ID);

	@SuppressWarnings("DataFlowIssue")
	// keep the registry ID "hv_signal" from v0.1, so that existing worlds keep their bindings
	public static final Supplier<BlockEntityType<LinkedSignalBlockEntity>> LINKED_SIGNAL = BLOCK_ENTITIES.register("hv_signal",
		() -> BlockEntityType.Builder.of(LinkedSignalBlockEntity::new,
			ModBlocks.HV_MAIN_SIGNAL.get(), ModBlocks.HV_DISTANT_SIGNAL.get(), ModBlocks.HV_COMBINED_SIGNAL.get(),
			ModBlocks.SH_SHUNTING_SIGNAL.get(), ModBlocks.KS_MAIN_SIGNAL.get(), ModBlocks.KS_DISTANT_SIGNAL.get(),
			ModBlocks.KS_MULTI_SECTION_SIGNAL.get(), ModBlocks.SEMAPHORE_SIGNAL_1.get(),
			ModBlocks.SEMAPHORE_SIGNAL_2.get()).build(null));

	/** Wireless link in the top part of the tall signals */
	@SuppressWarnings("DataFlowIssue")
	public static final Supplier<BlockEntityType<SignalLinkBlockEntity>> SIGNAL_LINK = BLOCK_ENTITIES.register("signal_link",
		() -> BlockEntityType.Builder.of(SignalLinkBlockEntity::new,
			ModBlocks.HV_MAIN_SIGNAL.get(), ModBlocks.HV_COMBINED_SIGNAL.get(), ModBlocks.KS_MAIN_SIGNAL.get(),
			ModBlocks.KS_MULTI_SECTION_SIGNAL.get(), ModBlocks.SEMAPHORE_SIGNAL_1.get(),
			ModBlocks.SEMAPHORE_SIGNAL_2.get()).build(null));

	@SuppressWarnings("DataFlowIssue")
	public static final Supplier<BlockEntityType<TrafficLightBlockEntity>> TRAFFIC_LIGHT = BLOCK_ENTITIES.register("traffic_light",
		() -> BlockEntityType.Builder.of(TrafficLightBlockEntity::new,
			ModBlocks.TRAFFIC_MAST.get(), ModBlocks.TRAFFIC_MAST_POLE.get(), ModBlocks.PEDESTRIAN_LIGHT.get()).build(null));

	/** Crosswalk mast; own type because of the built-in wireless link */
	@SuppressWarnings("DataFlowIssue")
	public static final Supplier<BlockEntityType<CrosswalkMastBlockEntity>> CROSSWALK_MAST = BLOCK_ENTITIES.register("crosswalk_mast",
		() -> BlockEntityType.Builder.of(CrosswalkMastBlockEntity::new, ModBlocks.CROSSWALK_MAST.get()).build(null));

	@SuppressWarnings("DataFlowIssue")
	public static final Supplier<BlockEntityType<TrafficControllerBlockEntity>> TRAFFIC_CONTROLLER = BLOCK_ENTITIES.register("traffic_controller",
		() -> BlockEntityType.Builder.of(TrafficControllerBlockEntity::new, ModBlocks.TRAFFIC_CONTROLLER.get()).build(null));

	/** Level crossing light and flashing light */
	@SuppressWarnings("DataFlowIssue")
	public static final Supplier<BlockEntityType<CrossingLightBlockEntity>> CROSSING_LIGHT = BLOCK_ENTITIES.register("crossing_light",
		() -> BlockEntityType.Builder.of(CrossingLightBlockEntity::new, ModBlocks.CROSSING_LIGHT.get(),
			ModBlocks.CROSSING_FLASHER.get()).build(null));

	/** Barrier drive */
	@SuppressWarnings("DataFlowIssue")
	public static final Supplier<BlockEntityType<CrossingBarrierBlockEntity>> CROSSING_BARRIER = BLOCK_ENTITIES.register("crossing_barrier",
		() -> BlockEntityType.Builder.of(CrossingBarrierBlockEntity::new, ModBlocks.CROSSING_BARRIER.get()).build(null));

	/** Level crossing controller with train detection */
	@SuppressWarnings("DataFlowIssue")
	public static final Supplier<BlockEntityType<CrossingControllerBlockEntity>> CROSSING_CONTROLLER = BLOCK_ENTITIES.register("crossing_controller",
		() -> BlockEntityType.Builder.of(CrossingControllerBlockEntity::new, ModBlocks.CROSSING_CONTROLLER.get()).build(null));

}
