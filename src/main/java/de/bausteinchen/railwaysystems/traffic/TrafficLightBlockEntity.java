package de.bausteinchen.railwaysystems.traffic;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import de.bausteinchen.railwaysystems.registry.ModBlockEntities;
import de.bausteinchen.railwaysystems.signal.SignalHolds;

import net.createmod.catnip.nbt.NBTHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Data of a traffic light: bound Create signal, responsible controller and, for masts, the
 * configuration of the arm.
 * <p>
 * If the traffic light shows red, red-yellow or yellow, it keeps the bound Create signal closed via
 * {@link SignalHolds}; trains then stop in front of it.
 */
public class TrafficLightBlockEntity extends SmartBlockEntity {

	@Nullable
	private BlockPos targetOffset;
	@Nullable
	private BlockPos controllerOffset;
	private MastConfig config = MastConfig.DEFAULT;

	public TrafficLightBlockEntity(BlockPos pos, BlockState state) {
		this(ModBlockEntities.TRAFFIC_LIGHT.get(), pos, state);
	}

	protected TrafficLightBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		if (state.getBlock() instanceof AbstractMastBlock mast)
			config = mast.defaultConfig();
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

	@Override
	public void tick() {
		super.tick();
		if (level == null || level.isClientSide)
			return;
		// every tick: Create resets the entry as soon as real redstone at the signal changes
		updateHold();
	}

	private TrafficAspect getAspect() {
		BlockState state = getBlockState();
		return state.getBlock() instanceof TrafficLight light ? light.getAspect(state) : TrafficAspect.OFF;
	}

	private void updateHold() {
		BlockPos target = getTargetPosition();
		if (target != null)
			SignalHolds.set(level, target, worldPosition, getAspect().holdsTraffic());
	}

	private void release() {
		// remove() and onChunkUnloaded() also run on the client; Create signals belong to the server
		if (level == null || level.isClientSide)
			return;
		BlockPos target = getTargetPosition();
		if (target != null)
			SignalHolds.release(level, target, worldPosition);
	}

	@Override
	public void remove() {
		super.remove();
		release();
	}

	@Override
	public void onChunkUnloaded() {
		super.onChunkUnloaded();
		// otherwise the Create signal would stay red as long as nobody loads the traffic light
		release();
	}

	@Nullable
	public BlockPos getTargetPosition() {
		return targetOffset == null ? null : worldPosition.offset(targetOffset);
	}

	@Nullable
	public BlockPos getControllerPosition() {
		return controllerOffset == null ? null : worldPosition.offset(controllerOffset);
	}

	public void setControllerPosition(@Nullable BlockPos controller) {
		controllerOffset = controller == null ? null : controller.subtract(worldPosition);
		setChanged();
	}

	public MastConfig getConfig() {
		return config;
	}

	public void setConfig(MastConfig config) {
		this.config = config.clamped();
		invalidateRenderBoundingBox();
		notifyUpdate();
	}

	@Override
	protected AABB createRenderBoundingBox() {
		if (!(getBlockState().getBlock() instanceof AbstractMastBlock))
			return super.createRenderBoundingBox();
		// the arm reaches in every direction up to the reach; bend and traffic light stick out beyond the mast
		int reach = config.reach() + 1;
		return new AABB(worldPosition).inflate(reach, 0, reach)
			.expandTowards(0, config.height() + AbstractMastBlock.BEND_RADIUS + 1, 0);
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		if (targetOffset != null)
			tag.put("TargetOffset", NbtUtils.writeBlockPos(targetOffset));
		if (controllerOffset != null)
			tag.put("ControllerOffset", NbtUtils.writeBlockPos(controllerOffset));
		tag.put("Mast", config.write());
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		targetOffset = tag.contains("TargetOffset") ? NBTHelper.readBlockPos(tag, "TargetOffset") : null;
		controllerOffset = tag.contains("ControllerOffset") ? NBTHelper.readBlockPos(tag, "ControllerOffset") : null;
		MastConfig fallback = getBlockState().getBlock() instanceof AbstractMastBlock mast ? mast.defaultConfig()
			: MastConfig.DEFAULT;
		MastConfig newConfig = MastConfig.read(tag.getCompound("Mast"), fallback);
		if (!newConfig.equals(config)) {
			config = newConfig;
			if (clientPacket)
				invalidateRenderBoundingBox();
		}
	}

}
