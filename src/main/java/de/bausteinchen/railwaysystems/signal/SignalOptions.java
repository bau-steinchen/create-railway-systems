package de.bausteinchen.railwaysystems.signal;

import java.util.Locale;

import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.INamedIconOptions;
import com.simibubi.create.foundation.gui.AllIcons;

import de.bausteinchen.railwaysystems.RailwaySystems;

/**
 * Settings of a main signal, chosen via Create value boxes.
 */
public final class SignalOptions {

	private SignalOptions() {}

	private static String key(String group, Enum<?> value) {
		return RailwaySystems.MOD_ID + ".signal.option." + group + "." + value.name()
			.toLowerCase(Locale.ROOT);
	}

	/** Equipment with substitute signal (Zs1), caution signal (Zs7) or opposite track substitute signal (Zs8) */
	public enum Supplement implements INamedIconOptions {
		NONE(AllIcons.I_NONE),
		ZS1(AllIcons.I_CONFIRM),
		ZS7(AllIcons.I_PRIORITY_LOW),
		ZS8(AllIcons.I_TUNNEL_SPLIT);

		private final AllIcons icon;

		Supplement(AllIcons icon) {
			this.icon = icon;
		}

		@Override
		public AllIcons getIcon() {
			return icon;
		}

		@Override
		public String getTranslationKey() {
			return key("supplement", this);
		}
	}

	/** Opposite track indicator Zs6 */
	public enum OppositeTrack implements INamedIconOptions {
		NONE(AllIcons.I_NONE),
		ZS6(AllIcons.I_FLIP);

		private final AllIcons icon;

		OppositeTrack(AllIcons icon) {
			this.icon = icon;
		}

		@Override
		public AllIcons getIcon() {
			return icon;
		}

		@Override
		public String getTranslationKey() {
			return key("opposite_track", this);
		}
	}

	/** Operating state: switched-off signals only show the identification light */
	public enum Operation implements INamedIconOptions {
		ACTIVE(AllIcons.I_PLAY),
		OFF(AllIcons.I_STOP);

		private final AllIcons icon;

		Operation(AllIcons icon) {
			this.icon = icon;
		}

		@Override
		public AllIcons getIcon() {
			return icon;
		}

		@Override
		public String getTranslationKey() {
			return key("operation", this);
		}
	}

}
