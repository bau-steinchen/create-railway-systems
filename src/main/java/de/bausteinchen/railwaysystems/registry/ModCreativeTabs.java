package de.bausteinchen.railwaysystems.registry;

import java.util.function.Supplier;

import de.bausteinchen.railwaysystems.RailwaySystems;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModCreativeTabs {

	public static final DeferredRegister<CreativeModeTab> TABS =
		DeferredRegister.create(Registries.CREATIVE_MODE_TAB, RailwaySystems.MOD_ID);

	public static final Supplier<CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
		.title(Component.translatable("itemGroup." + RailwaySystems.MOD_ID))
		.icon(() -> ModItems.HV_MAIN_SIGNAL.get().getDefaultInstance())
		.displayItems((params, output) -> {
			output.accept(ModItems.HV_MAIN_SIGNAL.get());
			output.accept(ModItems.HV_DISTANT_SIGNAL.get());
			output.accept(ModItems.HV_COMBINED_SIGNAL.get());
			output.accept(ModItems.SH_SHUNTING_SIGNAL.get());
			output.accept(ModItems.KS_MAIN_SIGNAL.get());
			output.accept(ModItems.KS_DISTANT_SIGNAL.get());
			output.accept(ModItems.KS_MULTI_SECTION_SIGNAL.get());
			output.accept(ModItems.SEMAPHORE_SIGNAL_1.get());
			output.accept(ModItems.SEMAPHORE_SIGNAL_2.get());
			output.accept(ModItems.SIGNAL_MAST.get());
			output.accept(ModItems.SIGNAL_MAST_LIGHT.get());
			output.accept(ModItems.SIGNAL_MAST_LATTICE.get());
			output.accept(ModItems.TRAFFIC_MAST.get());
			output.accept(ModItems.CROSSWALK_MAST.get());
			output.accept(ModItems.PEDESTRIAN_LIGHT.get());
			output.accept(ModItems.TRAFFIC_CONTROLLER.get());
			output.accept(ModItems.TRAFFIC_LINKER.get());
			output.accept(ModItems.ST_ANDREWS_CROSS.get());
			output.accept(ModItems.CROSSING_LIGHT.get());
			output.accept(ModItems.CROSSING_FLASHER.get());
			output.accept(ModItems.CROSSING_BARRIER.get());
			output.accept(ModItems.CROSSING_CONTROLLER.get());
		})
		.build());

}
