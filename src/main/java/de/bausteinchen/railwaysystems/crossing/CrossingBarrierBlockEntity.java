package de.bausteinchen.railwaysystems.crossing;

import java.util.List;

import com.simibubi.create.content.redstone.link.LinkBehaviour;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.CenteredSideValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

import de.bausteinchen.railwaysystems.Config;
import de.bausteinchen.railwaysystems.registry.ModBlockEntities;
import de.bausteinchen.railwaysystems.registry.ModBlocks;
import de.bausteinchen.railwaysystems.registry.ModSounds;
import net.createmod.catnip.animation.LerpedFloat;
import net.createmod.catnip.animation.LerpedFloat.Chaser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Barrier drive: when switched on (redstone at the block or wireless link on the back) it lowers the
 * boom after {@link #LOWER_DELAY_TICKS}, so that the crossing light can show yellow and red first; when
 * switched off it raises it right away. The bell rings until the boom is down. The angle runs on server and client alike, so that the server
 * knows when the barrier is down: then it places the {@link CrossingBarrierCollisionBlock collision}
 * under the boom.
 */
public class CrossingBarrierBlockEntity extends SmartBlockEntity {

	/** Delay from switching on to lowering: 3 s yellow + 2 s red */
	public static final int LOWER_DELAY_TICKS = 100;
	/** Duration of one movement between open and closed: 6 s */
	public static final int MOVE_TICKS = 120;
	/** Interval between bell strokes: 2 per second */
	public static final int BELL_INTERVAL = 10;
	public static final int MIN_LENGTH = 2, MAX_LENGTH = 8, DEFAULT_LENGTH = 4;
	/** Boom angle in degrees: open vertical, closed horizontal */
	public static final float OPEN = 90, CLOSED = 0;

	private int receivedStrength;
	/** Ticks since switching on; -1 = off */
	private int activeTicks = -1;
	/**
	 * After loading, the wireless signal only arrives once the transmitter is loaded too; do not switch off
	 * until then, otherwise a running level crossing would start over after every reload.
	 */
	private int loadGrace = 20;
	private LerpedFloat angle;
	private ScrollValueBehaviour length;

	public CrossingBarrierBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.CROSSING_BARRIER.get(), pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		behaviours.add(LinkBehaviour.receiver(this,
			ValueBoxTransform.Dual.makeSlots(first -> new CrossingLinkSlot(first, 13.25f)),
			strength -> receivedStrength = strength));
		length = new ScrollValueBehaviour(Component.translatable("create_railway_systems.barrier.length"), this,
			new CenteredSideValueBoxTransform((state, side) -> side == Direction.UP));
		length.between(MIN_LENGTH, MAX_LENGTH);
		length.setValue(DEFAULT_LENGTH);
		length.withCallback(value -> {
			invalidateRenderBoundingBox();
			// remove the old collision; the next tick places the one matching the new length
			removeCollision();
		});
		length.requiresWrench();
		behaviours.add(length);
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null)
			return;
		BlockState state = getBlockState();
		if (!state.hasProperty(CrossingBarrierBlock.CLOSED))
			return;

		if (!level.isClientSide) {
			boolean active = receivedStrength > 0 || level.hasNeighborSignal(worldPosition);
			if (loadGrace > 0)
				loadGrace--;
			if (!active && loadGrace > 0 && activeTicks >= 0)
				active = true;
			else if (!active)
				activeTicks = -1;
			else if (activeTicks < LOWER_DELAY_TICKS)
				activeTicks++;
			boolean closed = active && activeTicks >= LOWER_DELAY_TICKS;
			if (closed != state.getValue(CrossingBarrierBlock.CLOSED)) {
				state = state.setValue(CrossingBarrierBlock.CLOSED, closed);
				level.setBlock(worldPosition, state, 3);
				if (!closed)
					removeCollision();
			}
		}

		float target = state.getValue(CrossingBarrierBlock.CLOSED) ? CLOSED : OPEN;
		if (angle == null)
			// jump to the end position on load; only later changes are animated
			angle = LerpedFloat.linear()
				.startWithValue(target);
		angle.chase(target, (OPEN - CLOSED) / MOVE_TICKS, Chaser.LINEAR);
		angle.tickChaser();

		// bell from switching on until the boom is down; game time instead of an own counter, so that all
		// barriers of a crossing strike in sync
		if (!level.isClientSide && activeTicks >= 0 && angle.getValue() > CLOSED + 0.01f
			&& level.getGameTime() % BELL_INTERVAL == 0 && Config.CROSSING_BELL.get())
			level.playSound(null, worldPosition, ModSounds.CROSSING_BELL.get(), SoundSource.BLOCKS, 0.8f, 1);

		if (!level.isClientSide && isFullyClosed())
			placeCollision();
	}

	/** Direction the closed boom points to from the drive */
	private Direction boomDirection() {
		BlockState state = getBlockState();
		Direction facing = state.getValue(CrossingBarrierBlock.FACING);
		// seen from the front, left is clockwise next to the front (see CrossingBarrierRenderer)
		return state.getValue(CrossingBarrierBlock.SIDE) == BarrierSide.LEFT ? facing.getClockWise()
			: facing.getCounterClockWise();
	}

	/** Place the collision in the air blocks under the boom; solid blocks are left alone */
	private void placeCollision() {
		BlockState collision = ModBlocks.CROSSING_BOOM_COLLISION.get()
			.defaultBlockState()
			.setValue(CrossingBarrierCollisionBlock.FACING, getBlockState().getValue(CrossingBarrierBlock.FACING));
		Direction direction = boomDirection();
		for (int i = 1; i <= getLength(); i++) {
			BlockPos pos = worldPosition.relative(direction, i);
			if (level.isLoaded(pos) && level.getBlockState(pos)
				.isAir())
				level.setBlock(pos, collision, 3);
		}
	}

	/** Remove the collision under the boom again (collision blocks only) */
	public void removeCollision() {
		if (level == null || level.isClientSide)
			return;
		Direction direction = boomDirection();
		for (int i = 1; i <= MAX_LENGTH; i++) {
			BlockPos pos = worldPosition.relative(direction, i);
			if (level.isLoaded(pos) && level.getBlockState(pos)
				.is(ModBlocks.CROSSING_BOOM_COLLISION.get()))
				level.removeBlock(pos, false);
		}
	}

	/** The closed boom lies above {@code pos} */
	public boolean holdsCollisionAt(BlockPos pos) {
		if (!isFullyClosed())
			return false;
		Direction direction = boomDirection();
		for (int i = 1; i <= getLength(); i++)
			if (pos.equals(worldPosition.relative(direction, i)))
				return true;
		return false;
	}

	/** Boom angle in degrees (90 = open, 0 = closed) */
	public float getAngle(float partialTicks) {
		if (angle == null)
			return getBlockState().getOptionalValue(CrossingBarrierBlock.CLOSED)
				.orElse(false) ? CLOSED : OPEN;
		return angle.getValue(partialTicks);
	}

	/** Barrier fully closed (boom down) */
	public boolean isFullyClosed() {
		return getBlockState().getOptionalValue(CrossingBarrierBlock.CLOSED)
			.orElse(false) && getAngle(1) <= CLOSED + 0.01f;
	}

	public int getLength() {
		return length == null ? DEFAULT_LENGTH : length.getValue();
	}

	@Override
	protected AABB createRenderBoundingBox() {
		// boom reaches up when open, to the side when closed
		return new AABB(worldPosition).inflate(getLength() + 1);
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		if (!clientPacket)
			tag.putInt("ActiveTicks", activeTicks);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		if (!clientPacket && tag.contains("ActiveTicks"))
			activeTicks = tag.getInt("ActiveTicks");
		if (clientPacket)
			invalidateRenderBoundingBox();
	}

}
