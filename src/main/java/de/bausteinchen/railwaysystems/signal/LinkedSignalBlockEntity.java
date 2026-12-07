package de.bausteinchen.railwaysystems.signal;

import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.Create;
import com.simibubi.create.content.trains.graph.EdgePointType;
import com.simibubi.create.content.trains.graph.TrackGraph;
import com.simibubi.create.content.trains.signal.SignalBlockEntity;
import com.simibubi.create.content.trains.signal.SignalBlockEntity.SignalState;
import com.simibubi.create.content.trains.signal.SignalBoundary;
import com.simibubi.create.content.trains.signal.SignalPropagator;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.INamedIconOptions;

import de.bausteinchen.railwaysystems.RailwaySystems;
import de.bausteinchen.railwaysystems.registry.ModBlockEntities;
import de.bausteinchen.railwaysystems.signal.SignalOptions.Operation;
import de.bausteinchen.railwaysystems.signal.SignalOptions.OppositeTrack;
import de.bausteinchen.railwaysystems.signal.SignalOptions.Supplement;
import de.bausteinchen.railwaysystems.signal.SignalInput.NextSignal;
import de.bausteinchen.railwaysystems.signal.hv.SemaphoreSignalBlock;

import net.createmod.catnip.animation.LerpedFloat;
import net.createmod.catnip.animation.LerpedFloat.Chaser;
import net.createmod.catnip.nbt.NBTHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Binding to a Create signal. Queries its state regularly and lets the signal block
 * ({@link LinkedSignal}) determine its aspect from it.
 */
public class LinkedSignalBlockEntity extends SmartBlockEntity {

	/**
	 * What main signals set at their Create signal. Distant signals look up here whether they have to
	 * announce a speed restriction or a direction.
	 */
	private static final Map<GlobalPos, Announcement> ANNOUNCEMENTS = new ConcurrentHashMap<>();

	/**
	 * @param speedLimit speed in 10 km/h, 0 = no restriction
	 * @param direction  lit letter of the Zs2 (1–26 = A–Z), 0 = none
	 */
	private record Announcement(int speedLimit, int direction) {
		static final Announcement NONE = new Announcement(0, 0);
	}

	private static final int CHAIN_REFRESH_INTERVAL = 20;

	private static final BehaviourType<SignalOptionBehaviour<?>> SUPPLEMENT_TYPE = new BehaviourType<>("supplement");
	private static final BehaviourType<SignalOptionBehaviour<?>> OPPOSITE_TRACK_TYPE = new BehaviourType<>("opposite_track");
	private static final BehaviourType<SignalOptionBehaviour<?>> OPERATION_TYPE = new BehaviourType<>("operation");
	private static final BehaviourType<SignalLetterBehaviour> ROUTE_TYPE = new BehaviourType<>("route");

	@Nullable
	private BlockPos targetOffset;
	private boolean slowMode;
	/** configured speed of the Zs3 in 10 km/h, 0 = no Zs3 */
	private int zs3;
	/** displayed speed of the Zs3v in 10 km/h, 0 = dark */
	private int zs3v;
	/** displayed letter of the Zs2v (1–26 = A–Z), 0 = dark */
	private int zs2v;
	/** Zs1/Zs7/Zs8 is lit */
	private boolean supplementLit;
	/** Zs2 is lit */
	private boolean zs2Lit;
	private boolean displayChanged;

	// set in addBehaviours() from the constructor of the base class, hence without initializer
	@Nullable
	private SignalOptionBehaviour<Supplement> supplement;
	@Nullable
	private SignalOptionBehaviour<OppositeTrack> oppositeTrack;
	@Nullable
	private SignalOptionBehaviour<Operation> operation;
	@Nullable
	private SignalLetterBehaviour route;

	@Nullable
	private Map<UUID, Boolean> chainedSignals;
	/** Client only: position of the semaphore signal arms. */
	@Nullable
	private LerpedFloat[] arms;
	private int chainRefreshTimer;

	public LinkedSignalBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.LINKED_SIGNAL.get(), pos, state);
		setLazyTickRate(5);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		if (!(getBlockState().getBlock() instanceof LinkedSignal signal))
			return;
		// value boxes on the back, seen from behind: top Zs1/Zs7/Zs8 and Zs2, bottom Zs6 and operation
		var features = signal.getFeatures();
		if (features.contains(SignalFeature.SUPPLEMENT)) {
			supplement = option(Supplement.class, "supplement", new SignalValueBox(5.5f, 11.5f), SUPPLEMENT_TYPE, 1);
			behaviours.add(supplement);
		}
		if (features.contains(SignalFeature.ZS6)) {
			oppositeTrack = option(OppositeTrack.class, "opposite_track", new SignalValueBox(5.5f, 4.5f), OPPOSITE_TRACK_TYPE, 2);
			behaviours.add(oppositeTrack);
		}
		if (features.contains(SignalFeature.IDENT_LIGHT)) {
			operation = option(Operation.class, "operation", new SignalValueBox(10.5f, 4.5f), OPERATION_TYPE, 3);
			behaviours.add(operation);
		}
		if (features.contains(SignalFeature.ZS2)) {
			route = new SignalLetterBehaviour(label("route"), this, new SignalValueBox(10.5f, 11.5f),
				ROUTE_TYPE, 4, "OptionRoute");
			route.withCallback(value -> updateAspect());
			behaviours.add(route);
		}
	}

	private <E extends Enum<E> & INamedIconOptions> SignalOptionBehaviour<E> option(
		Class<E> options, String name, SignalValueBox slot, BehaviourType<SignalOptionBehaviour<?>> type, int netId) {
		SignalOptionBehaviour<E> behaviour = new SignalOptionBehaviour<>(options, label(name), this, slot, type, netId,
			"Option" + name);
		behaviour.withCallback(value -> updateAspect());
		return behaviour;
	}

	private static Component label(String name) {
		return Component.translatable(RailwaySystems.MOD_ID + ".signal.option." + name);
	}

	public Supplement getSupplement() {
		return supplement == null ? Supplement.NONE : supplement.get();
	}

	public boolean hasZs6() {
		return oppositeTrack != null && oppositeTrack.get() == OppositeTrack.ZS6;
	}

	/**
	 * Switched-off signals show only the identification light instead of their aspect.
	 */
	public boolean isSwitchedOff() {
		return operation != null && operation.get() == Operation.OFF;
	}

	public boolean isSupplementLit() {
		return supplementLit;
	}

	/**
	 * Configured letter of the Zs2 (1–26 = A–Z), 0 = no route indicator.
	 */
	public int getZs2() {
		return route == null ? 0 : route.getValue();
	}

	public boolean isZs2Lit() {
		return zs2Lit;
	}

	public int getZs2v() {
		return zs2v;
	}

	public int getZs3() {
		return zs3;
	}

	public int cycleZs3() {
		zs3 = (zs3 + 1) % 10;
		displayChanged = true;
		setChanged();
		updateAspect();
		return zs3;
	}

	public int getZs3v() {
		return zs3v;
	}

	/**
	 * Shows on Zs3v and Zs2v what the announced signal sets; dark when it shows stop.
	 */
	public void announce(NextSignal next) {
		int speed = next.clear() ? next.speedLimit() : 0;
		int direction = next.clear() ? next.direction() : 0;
		if (zs3v == speed && zs2v == direction)
			return;
		zs3v = speed;
		zs2v = direction;
		displayChanged = true;
	}

	private boolean isPowered() {
		if (level == null)
			return false;
		if (isPowered(worldPosition))
			return true;
		// on tall signals, redstone at the parts above and the wireless link in the topmost part count too
		for (int part = 1; part < MountedSignalBlock.partCount(getBlockState()); part++) {
			BlockPos above = worldPosition.above(part);
			if (isPowered(above) || level.getBlockEntity(above) instanceof SignalLinkBlockEntity link && link.isPowered())
				return true;
		}
		return false;
	}

	private boolean isPowered(BlockPos pos) {
		if (level.hasNeighborSignal(pos))
			return true;
		// redstone dust only powers blocks it connects to; dust lying next to the signal still counts
		for (Direction direction : Direction.values()) {
			BlockState neighbour = level.getBlockState(pos.relative(direction));
			if (neighbour.is(Blocks.REDSTONE_WIRE) && neighbour.getValue(RedStoneWireBlock.POWER) > 0)
				return true;
		}
		return false;
	}

	@Override
	protected AABB createRenderBoundingBox() {
		// supplementary indicators and semaphore arms reach into the parts above and sideways beyond the block
		return new AABB(worldPosition).expandTowards(0, MountedSignalBlock.partCount(getBlockState()) - 1, 0)
			.inflate(2, 0, 2);
	}

	public static void clearAnnouncements() {
		ANNOUNCEMENTS.clear();
	}

	private static Announcement getAnnouncement(ResourceKey<Level> dimension, @Nullable BlockPos createSignalPos) {
		if (createSignalPos == null)
			return Announcement.NONE;
		return ANNOUNCEMENTS.getOrDefault(GlobalPos.of(dimension, createSignalPos), Announcement.NONE);
	}

	private static boolean isClear(SignalState state) {
		return state == SignalState.GREEN || state == SignalState.YELLOW;
	}

	public boolean isSlowMode() {
		return slowMode;
	}

	public boolean toggleSlowMode() {
		slowMode = !slowMode;
		setChanged();
		updateAspect();
		return slowMode;
	}

	@Nullable
	public BlockPos getTargetPosition() {
		return targetOffset == null ? null : worldPosition.offset(targetOffset);
	}

	@Override
	public void lazyTick() {
		super.lazyTick();
		updateAspect();
	}

	@Override
	public void tick() {
		super.tick();
		if (level != null && level.isClientSide)
			tickArms();
	}

	/**
	 * Swing the semaphore signal arms on the client to the position of the current aspect.
	 */
	private void tickArms() {
		if (!(getBlockState().getBlock() instanceof SemaphoreSignalBlock form))
			return;
		if (arms == null) {
			// jump to the end position when the chunk loads, only later changes are animated
			arms = new LerpedFloat[form.getArms()];
			for (int arm = 0; arm < arms.length; arm++)
				arms[arm] = LerpedFloat.linear()
					.startWithValue(SemaphoreSignalBlock.armAngle(getBlockState(), arm));
		}
		for (int arm = 0; arm < arms.length; arm++) {
			arms[arm].chase(SemaphoreSignalBlock.armAngle(getBlockState(), arm), 0.12, Chaser.EXP);
			arms[arm].tickChaser();
		}
	}

	/**
	 * Current position of a semaphore signal arm in degrees, see {@link SemaphoreSignalBlock#armAngle}.
	 */
	public float getArmAngle(int arm, float partialTicks) {
		if (arms == null || arm >= arms.length)
			return SemaphoreSignalBlock.armAngle(getBlockState(), arm);
		return arms[arm].getValue(partialTicks);
	}

	public void updateAspect() {
		if (level == null || level.isClientSide)
			return;
		BlockState state = getBlockState();
		if (!(state.getBlock() instanceof LinkedSignal signal))
			return;

		BlockPos target = getTargetPosition();
		SignalBlockEntity createSignal = null;
		if (target != null && level.isLoaded(target)
			&& level.getBlockEntity(target) instanceof SignalBlockEntity sbe)
			createSignal = sbe;

		BlockState newState = signal.updateAspect(state, new Input(createSignal, target));

		// Zs1/Zs7/Zs8 apply at stop, Zs2 at proceed; both are triggered by redstone
		boolean powered = isPowered();
		boolean lit = getSupplement() != Supplement.NONE && signal.showsStop(newState) && powered;
		boolean directionLit = getZs2() > 0 && signal.showsProceed(newState) && powered;
		if (lit != supplementLit || directionLit != zs2Lit) {
			supplementLit = lit;
			zs2Lit = directionLit;
			displayChanged = true;
		}

		int speedLimit = signal.getSpeedLimit(newState, this);
		if (speedLimit >= 0 && target != null)
			ANNOUNCEMENTS.put(GlobalPos.of(level.dimension(), target),
				new Announcement(speedLimit, zs2Lit ? getZs2() : 0));

		if (newState != state)
			level.setBlock(worldPosition, newState, 3);
		if (displayChanged) {
			displayChanged = false;
			sendData();
		}
	}

	private class Input implements SignalInput {

		@Nullable
		private final SignalBlockEntity createSignal;
		@Nullable
		private final BlockPos target;
		@Nullable
		private NextSignal next;

		Input(@Nullable SignalBlockEntity createSignal, @Nullable BlockPos target) {
			this.createSignal = createSignal;
			this.target = target;
		}

		@Override
		public boolean isClear() {
			return createSignal != null && LinkedSignalBlockEntity.isClear(createSignal.getState());
		}

		@Override
		public NextSignal getLinkedSignal() {
			if (level == null)
				return NextSignal.STOP;
			Announcement announcement = getAnnouncement(level.dimension(), target);
			return new NextSignal(isClear(), announcement.speedLimit(), announcement.direction());
		}

		@Override
		public NextSignal getNextSignal() {
			if (next == null)
				next = resolveNextSignal(createSignal);
			return next;
		}

		@Override
		public LinkedSignalBlockEntity getBlockEntity() {
			return LinkedSignalBlockEntity.this;
		}

	}

	/**
	 * Evaluates the signals at the end of the block section behind the bound Create signal.
	 * With several reachable next signals (switches), proceed only applies if all of them show
	 * proceed; the lowest speed is announced, and a direction only if all
	 * lit Zs2 show the same letter.
	 */
	private NextSignal resolveNextSignal(@Nullable SignalBlockEntity createSignal) {
		if (createSignal == null)
			return NextSignal.STOP;
		SignalBoundary boundary = createSignal.getSignal();
		if (boundary == null)
			return NextSignal.STOP;
		TrackGraph graph = findGraph(boundary);
		if (graph == null)
			return NextSignal.STOP;

		if (chainedSignals == null || chainRefreshTimer-- <= 0) {
			boolean side = boundary.blockEntities.getFirst()
				.containsKey(createSignal.getBlockPos());
			chainedSignals = SignalPropagator.collectChainedSignals(graph, boundary, side);
			chainRefreshTimer = CHAIN_REFRESH_INTERVAL;
		}

		boolean anyFound = false;
		int speedLimit = 0;
		int direction = 0;
		boolean conflictingDirections = false;
		for (Entry<UUID, Boolean> entry : chainedSignals.entrySet()) {
			SignalBoundary next = graph.getPoint(EdgePointType.SIGNAL, entry.getKey());
			if (next == null) {
				chainedSignals = null;
				return NextSignal.STOP;
			}
			boolean sideOfNext = entry.getValue();
			Map<BlockPos, Boolean> signalBlocks = next.blockEntities.get(sideOfNext);
			if (signalBlocks.isEmpty())
				continue;
			if (!isClear(next.cachedStates.get(sideOfNext)))
				return NextSignal.STOP;

			anyFound = true;
			ResourceKey<Level> dimension = next.edgeLocation.getFirst()
				.getDimension();
			for (BlockPos pos : signalBlocks.keySet()) {
				Announcement announcement = getAnnouncement(dimension, pos);
				int limit = announcement.speedLimit();
				if (limit > 0 && (speedLimit == 0 || limit < speedLimit))
					speedLimit = limit;
				int letter = announcement.direction();
				if (letter > 0 && direction > 0 && letter != direction)
					conflictingDirections = true;
				else if (letter > 0)
					direction = letter;
			}
		}

		if (!anyFound)
			return NextSignal.STOP;
		return new NextSignal(true, speedLimit, conflictingDirections ? 0 : direction);
	}

	@Nullable
	private static TrackGraph findGraph(SignalBoundary boundary) {
		for (TrackGraph graph : Create.RAILWAYS.trackNetworks.values())
			if (graph.getPoint(EdgePointType.SIGNAL, boundary.getId()) != null)
				return graph;
		return null;
	}

	@Override
	public void remove() {
		super.remove();
		BlockPos target = getTargetPosition();
		BlockState state = getBlockState();
		if (level != null && target != null && state.getBlock() instanceof LinkedSignal signal
			&& signal.getSpeedLimit(state, this) >= 0)
			ANNOUNCEMENTS.remove(GlobalPos.of(level.dimension(), target));
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		if (targetOffset != null)
			tag.put("TargetOffset", NbtUtils.writeBlockPos(targetOffset));
		tag.putBoolean("SlowMode", slowMode);
		tag.putInt("Zs3", zs3);
		tag.putInt("Zs3v", zs3v);
		tag.putInt("Zs2v", zs2v);
		tag.putBoolean("SupplementLit", supplementLit);
		tag.putBoolean("Zs2Lit", zs2Lit);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		targetOffset = tag.contains("TargetOffset") ? NBTHelper.readBlockPos(tag, "TargetOffset") : null;
		slowMode = tag.getBoolean("SlowMode");
		zs3 = tag.getInt("Zs3");
		zs3v = tag.getInt("Zs3v");
		zs2v = tag.getInt("Zs2v");
		supplementLit = tag.getBoolean("SupplementLit");
		zs2Lit = tag.getBoolean("Zs2Lit");
	}

}
