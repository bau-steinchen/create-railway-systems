package de.bausteinchen.railwaysystems.traffic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * Configuration of a traffic light mast with an arm.
 *
 * @param height   height of the vertical pole in blocks, including the base block; the bend starts above it
 * @param reach    reach: horizontal distance from the pole center to the traffic light at the end of the arm, in blocks
 * @param right    the arm points to the right instead of the left from the driver's view
 * @param mastHead additional signal head low on the pole (traffic light mast only)
 * @param signHeight bottom edge of the sign on the pole above the ground, in blocks (crosswalk mast only)
 * @param mastHeadHeight bottom edge of the signal head on the pole above the ground, in quarter blocks (traffic light mast only)
 */
public record MastConfig(int height, int reach, boolean right, boolean mastHead, int signHeight, int mastHeadHeight) {

	public static final int MIN_HEIGHT = 3;
	public static final int MAX_HEIGHT = 12;
	public static final int MIN_REACH = 2;
	public static final int MAX_REACH = 16;

	public static final int MIN_SIGN_HEIGHT = 1;
	/** quarter blocks; bottom edge of the signal head on the pole */
	public static final int MIN_MAST_HEAD_HEIGHT = 2;
	public static final int DEFAULT_MAST_HEAD_HEIGHT = 5;

	public static final MastConfig DEFAULT = new MastConfig(6, 5, false, true, 2, DEFAULT_MAST_HEAD_HEIGHT);
	public static final MastConfig DEFAULT_CROSSWALK = new MastConfig(6, 4, false, false, 2, DEFAULT_MAST_HEAD_HEIGHT);

	public static final Codec<MastConfig> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.fieldOf("height").forGetter(MastConfig::height),
			Codec.INT.fieldOf("reach").forGetter(MastConfig::reach),
			Codec.BOOL.fieldOf("right").forGetter(MastConfig::right),
			Codec.BOOL.fieldOf("mast_head").forGetter(MastConfig::mastHead),
			Codec.INT.optionalFieldOf("sign_height", 2).forGetter(MastConfig::signHeight),
			Codec.INT.optionalFieldOf("mast_head_height", DEFAULT_MAST_HEAD_HEIGHT)
				.forGetter(MastConfig::mastHeadHeight))
		.apply(i, MastConfig::new));

	public static final StreamCodec<ByteBuf, MastConfig> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, MastConfig::height,
		ByteBufCodecs.VAR_INT, MastConfig::reach,
		ByteBufCodecs.BOOL, MastConfig::right,
		ByteBufCodecs.BOOL, MastConfig::mastHead,
		ByteBufCodecs.VAR_INT, MastConfig::signHeight,
		ByteBufCodecs.VAR_INT, MastConfig::mastHeadHeight,
		MastConfig::new);

	/**
	 * Clamp values to the allowed ranges; never take data from the client or from old worlds unchecked.
	 */
	public MastConfig clamped() {
		int h = Mth.clamp(height, MIN_HEIGHT, MAX_HEIGHT);
		// the sign stays on the vertical pole, below the bend
		return new MastConfig(h, Mth.clamp(reach, MIN_REACH, MAX_REACH), right, mastHead,
			Mth.clamp(signHeight, MIN_SIGN_HEIGHT, maxSignHeight(h)),
			Mth.clamp(mastHeadHeight, MIN_MAST_HEAD_HEIGHT, maxMastHeadHeight(h)));
	}

	public static int maxSignHeight(int height) {
		return height - 1;
	}

	/**
	 * Highest bottom edge of the signal head on the pole in quarter blocks: together with its bracket (1¼ blocks) it stays
	 * below the top of the pole.
	 */
	public static int maxMastHeadHeight(int height) {
		return height * 4 - 5;
	}

	/** bottom edge of the signal head on the pole in blocks */
	public double mastHeadY() {
		return mastHeadHeight / 4.0;
	}

	public CompoundTag write() {
		CompoundTag tag = new CompoundTag();
		tag.putInt("Height", height);
		tag.putInt("Reach", reach);
		tag.putBoolean("Right", right);
		tag.putBoolean("MastHead", mastHead);
		tag.putInt("SignHeight", signHeight);
		tag.putInt("MastHeadHeight", mastHeadHeight);
		return tag;
	}

	public static MastConfig read(CompoundTag tag, MastConfig fallback) {
		if (!tag.contains("Height"))
			return fallback;
		int signHeight = tag.contains("SignHeight") ? tag.getInt("SignHeight") : fallback.signHeight();
		return new MastConfig(tag.getInt("Height"), tag.getInt("Reach"), tag.getBoolean("Right"),
			tag.getBoolean("MastHead"), signHeight,
			tag.contains("MastHeadHeight") ? tag.getInt("MastHeadHeight") : fallback.mastHeadHeight()).clamped();
	}

}
