package de.bausteinchen.railwaysystems.registry;

import de.bausteinchen.railwaysystems.RailwaySystems;
import de.bausteinchen.railwaysystems.crossing.CrossingBarrierBlock;
import de.bausteinchen.railwaysystems.crossing.CrossingBarrierCollisionBlock;
import de.bausteinchen.railwaysystems.crossing.CrossingControllerBlock;
import de.bausteinchen.railwaysystems.crossing.CrossingLightBlock;
import de.bausteinchen.railwaysystems.crossing.StAndrewsCrossBlock;
import de.bausteinchen.railwaysystems.signal.SignalMastBlock;
import de.bausteinchen.railwaysystems.signal.hv.HvMainSignalBlock;
import de.bausteinchen.railwaysystems.signal.hv.SemaphoreSignalBlock;
import de.bausteinchen.railwaysystems.signal.hv.HvCombinedSignalBlock;
import de.bausteinchen.railwaysystems.signal.hv.HvDistantSignalBlock;
import de.bausteinchen.railwaysystems.signal.hv.ShShuntingSignalBlock;
import de.bausteinchen.railwaysystems.signal.ks.KsMainSignalBlock;
import de.bausteinchen.railwaysystems.signal.ks.KsMultiSectionSignalBlock;
import de.bausteinchen.railwaysystems.signal.ks.KsDistantSignalBlock;
import de.bausteinchen.railwaysystems.traffic.CrosswalkMastBlock;
import de.bausteinchen.railwaysystems.traffic.PedestrianLightBlock;
import de.bausteinchen.railwaysystems.traffic.TrafficControllerBlock;
import de.bausteinchen.railwaysystems.traffic.TrafficMastBlock;
import de.bausteinchen.railwaysystems.traffic.TrafficMastPoleBlock;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlocks {

	public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(RailwaySystems.MOD_ID);

	public static final DeferredBlock<HvMainSignalBlock> HV_MAIN_SIGNAL =
		BLOCKS.register("hv_main_signal", () -> new HvMainSignalBlock(signalProperties()));

	public static final DeferredBlock<HvDistantSignalBlock> HV_DISTANT_SIGNAL =
		BLOCKS.register("hv_distant_signal", () -> new HvDistantSignalBlock(signalProperties()));

	public static final DeferredBlock<HvCombinedSignalBlock> HV_COMBINED_SIGNAL =
		BLOCKS.register("hv_combined_signal", () -> new HvCombinedSignalBlock(signalProperties()));

	public static final DeferredBlock<ShShuntingSignalBlock> SH_SHUNTING_SIGNAL =
		BLOCKS.register("sh_shunting_signal", () -> new ShShuntingSignalBlock(signalProperties()));

	public static final DeferredBlock<KsMainSignalBlock> KS_MAIN_SIGNAL =
		BLOCKS.register("ks_main_signal", () -> new KsMainSignalBlock(signalProperties()));

	public static final DeferredBlock<KsDistantSignalBlock> KS_DISTANT_SIGNAL =
		BLOCKS.register("ks_distant_signal", () -> new KsDistantSignalBlock(signalProperties()));

	public static final DeferredBlock<KsMultiSectionSignalBlock> KS_MULTI_SECTION_SIGNAL =
		BLOCKS.register("ks_multi_section_signal", () -> new KsMultiSectionSignalBlock(signalProperties()));

	public static final DeferredBlock<SemaphoreSignalBlock> SEMAPHORE_SIGNAL_1 =
		BLOCKS.register("semaphore_signal_1", () -> new SemaphoreSignalBlock(1, signalProperties()));

	public static final DeferredBlock<SemaphoreSignalBlock> SEMAPHORE_SIGNAL_2 =
		BLOCKS.register("semaphore_signal_2", () -> new SemaphoreSignalBlock(2, signalProperties()));

	public static final DeferredBlock<SignalMastBlock> SIGNAL_MAST =
		BLOCKS.register("signal_mast", () -> new SignalMastBlock(SignalMastBlock.Type.STANDARD, signalProperties()));

	public static final DeferredBlock<SignalMastBlock> SIGNAL_MAST_LIGHT =
		BLOCKS.register("signal_mast_light", () -> new SignalMastBlock(SignalMastBlock.Type.LIGHT, signalProperties()));

	public static final DeferredBlock<SignalMastBlock> SIGNAL_MAST_LATTICE =
		BLOCKS.register("signal_mast_lattice",
			() -> new SignalMastBlock(SignalMastBlock.Type.LATTICE, signalProperties()));

	// --- Traffic lights ---

	public static final DeferredBlock<TrafficMastBlock> TRAFFIC_MAST =
		BLOCKS.register("traffic_mast", () -> new TrafficMastBlock(signalProperties()));

	/** Mast pole above the base block; has no item and no loot (it returns an attached pedestrian light itself) */
	public static final DeferredBlock<TrafficMastPoleBlock> TRAFFIC_MAST_POLE =
		BLOCKS.register("traffic_mast_pole", () -> new TrafficMastPoleBlock(signalProperties().noLootTable()));

	public static final DeferredBlock<CrosswalkMastBlock> CROSSWALK_MAST =
		BLOCKS.register("crosswalk_mast", () -> new CrosswalkMastBlock(signalProperties()));

	public static final DeferredBlock<PedestrianLightBlock> PEDESTRIAN_LIGHT =
		BLOCKS.register("pedestrian_light", () -> new PedestrianLightBlock(signalProperties()));

	public static final DeferredBlock<TrafficControllerBlock> TRAFFIC_CONTROLLER =
		BLOCKS.register("traffic_controller", () -> new TrafficControllerBlock(signalProperties()));

	// --- Level crossing ---

	public static final DeferredBlock<StAndrewsCrossBlock> ST_ANDREWS_CROSS =
		BLOCKS.register("st_andrews_cross", () -> new StAndrewsCrossBlock(signalProperties()));

	public static final DeferredBlock<CrossingLightBlock> CROSSING_LIGHT =
		BLOCKS.register("crossing_light", () -> new CrossingLightBlock(signalProperties()));

	public static final DeferredBlock<CrossingLightBlock> CROSSING_FLASHER =
		BLOCKS.register("crossing_flasher", () -> new CrossingLightBlock.Blinker(signalProperties()));

	public static final DeferredBlock<CrossingBarrierBlock> CROSSING_BARRIER =
		BLOCKS.register("crossing_barrier", () -> new CrossingBarrierBlock(signalProperties()));

	/** Invisible collision under the closed barrier boom; no item, no loot, unbreakable */
	public static final DeferredBlock<CrossingBarrierCollisionBlock> CROSSING_BOOM_COLLISION =
		BLOCKS.register("crossing_boom_collision", () -> new CrossingBarrierCollisionBlock(BlockBehaviour.Properties.of()
			.strength(-1, 3600000)
			.noLootTable()
			.noOcclusion()
			.isSuffocating((state, level, pos) -> false)
			.isViewBlocking((state, level, pos) -> false)
			.isValidSpawn((state, level, pos, type) -> false)
			.pushReaction(PushReaction.BLOCK)));

	public static final DeferredBlock<CrossingControllerBlock> CROSSING_CONTROLLER =
		BLOCKS.register("crossing_controller", () -> new CrossingControllerBlock(signalProperties()));

	private static BlockBehaviour.Properties signalProperties() {
		return BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_GRAY)
			.strength(2.0f, 6.0f)
			.sound(SoundType.NETHERITE_BLOCK)
			.requiresCorrectToolForDrops()
			.noOcclusion();
	}

}
