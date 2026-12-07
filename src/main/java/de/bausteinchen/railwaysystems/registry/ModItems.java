package de.bausteinchen.railwaysystems.registry;

import com.simibubi.create.content.trains.track.TrackTargetingBlockItem;

import de.bausteinchen.railwaysystems.RailwaySystems;
import de.bausteinchen.railwaysystems.crossing.LevelCrossingPoint;
import de.bausteinchen.railwaysystems.signal.LinkedSignalBlockItem;
import de.bausteinchen.railwaysystems.traffic.CrosswalkMastItem;
import de.bausteinchen.railwaysystems.traffic.TrafficLightBlockItem;
import de.bausteinchen.railwaysystems.traffic.TrafficLinkerItem;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {

	public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RailwaySystems.MOD_ID);

	public static final DeferredItem<LinkedSignalBlockItem> HV_MAIN_SIGNAL = ITEMS.register("hv_main_signal",
		() -> new LinkedSignalBlockItem(ModBlocks.HV_MAIN_SIGNAL.get(), new Item.Properties()));

	public static final DeferredItem<LinkedSignalBlockItem> HV_DISTANT_SIGNAL = ITEMS.register("hv_distant_signal",
		() -> new LinkedSignalBlockItem(ModBlocks.HV_DISTANT_SIGNAL.get(), new Item.Properties()));

	public static final DeferredItem<LinkedSignalBlockItem> HV_COMBINED_SIGNAL = ITEMS.register("hv_combined_signal",
		() -> new LinkedSignalBlockItem(ModBlocks.HV_COMBINED_SIGNAL.get(), new Item.Properties()));

	public static final DeferredItem<LinkedSignalBlockItem> SH_SHUNTING_SIGNAL = ITEMS.register("sh_shunting_signal",
		() -> new LinkedSignalBlockItem(ModBlocks.SH_SHUNTING_SIGNAL.get(), new Item.Properties()));

	public static final DeferredItem<LinkedSignalBlockItem> KS_MAIN_SIGNAL = ITEMS.register("ks_main_signal",
		() -> new LinkedSignalBlockItem(ModBlocks.KS_MAIN_SIGNAL.get(), new Item.Properties()));

	public static final DeferredItem<LinkedSignalBlockItem> KS_DISTANT_SIGNAL = ITEMS.register("ks_distant_signal",
		() -> new LinkedSignalBlockItem(ModBlocks.KS_DISTANT_SIGNAL.get(), new Item.Properties()));

	public static final DeferredItem<LinkedSignalBlockItem> KS_MULTI_SECTION_SIGNAL = ITEMS.register("ks_multi_section_signal",
		() -> new LinkedSignalBlockItem(ModBlocks.KS_MULTI_SECTION_SIGNAL.get(), new Item.Properties()));

	public static final DeferredItem<LinkedSignalBlockItem> SEMAPHORE_SIGNAL_1 = ITEMS.register("semaphore_signal_1",
		() -> new LinkedSignalBlockItem(ModBlocks.SEMAPHORE_SIGNAL_1.get(), new Item.Properties()));

	public static final DeferredItem<LinkedSignalBlockItem> SEMAPHORE_SIGNAL_2 = ITEMS.register("semaphore_signal_2",
		() -> new LinkedSignalBlockItem(ModBlocks.SEMAPHORE_SIGNAL_2.get(), new Item.Properties()));

	public static final DeferredItem<BlockItem> SIGNAL_MAST = ITEMS.registerSimpleBlockItem(ModBlocks.SIGNAL_MAST);
	public static final DeferredItem<BlockItem> SIGNAL_MAST_LIGHT =
		ITEMS.registerSimpleBlockItem(ModBlocks.SIGNAL_MAST_LIGHT);
	public static final DeferredItem<BlockItem> SIGNAL_MAST_LATTICE =
		ITEMS.registerSimpleBlockItem(ModBlocks.SIGNAL_MAST_LATTICE);

	public static final DeferredItem<TrafficLightBlockItem> TRAFFIC_MAST = ITEMS.register("traffic_mast",
		() -> new TrafficLightBlockItem(ModBlocks.TRAFFIC_MAST.get(), new Item.Properties()));

	public static final DeferredItem<CrosswalkMastItem> CROSSWALK_MAST = ITEMS.register("crosswalk_mast",
		() -> new CrosswalkMastItem(ModBlocks.CROSSWALK_MAST.get(), new Item.Properties()));

	public static final DeferredItem<TrafficLightBlockItem> PEDESTRIAN_LIGHT = ITEMS.register("pedestrian_light",
		() -> new TrafficLightBlockItem(ModBlocks.PEDESTRIAN_LIGHT.get(), new Item.Properties()));

	public static final DeferredItem<BlockItem> TRAFFIC_CONTROLLER = ITEMS.registerSimpleBlockItem(ModBlocks.TRAFFIC_CONTROLLER);

	public static final DeferredItem<TrafficLinkerItem> TRAFFIC_LINKER = ITEMS.register("traffic_linker",
		() -> new TrafficLinkerItem(new Item.Properties()));

	public static final DeferredItem<BlockItem> ST_ANDREWS_CROSS = ITEMS.registerSimpleBlockItem(ModBlocks.ST_ANDREWS_CROSS);
	public static final DeferredItem<BlockItem> CROSSING_LIGHT = ITEMS.registerSimpleBlockItem(ModBlocks.CROSSING_LIGHT);
	public static final DeferredItem<BlockItem> CROSSING_FLASHER = ITEMS.registerSimpleBlockItem(ModBlocks.CROSSING_FLASHER);
	public static final DeferredItem<BlockItem> CROSSING_BARRIER = ITEMS.registerSimpleBlockItem(ModBlocks.CROSSING_BARRIER);
	/** like a Create track observer, first clicked onto the track and then placed next to it */
	public static final DeferredItem<TrackTargetingBlockItem> CROSSING_CONTROLLER = ITEMS.register("crossing_controller",
		() -> new TrackTargetingBlockItem(ModBlocks.CROSSING_CONTROLLER.get(), new Item.Properties(), LevelCrossingPoint.TYPE));

}
