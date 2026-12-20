package com.donutsp.rtp;

import com.donutsp.common.Colors;
import com.donutsp.config.DonutConfig;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public enum RtpDimension {
	OVERWORLD("Overworld", Level.OVERWORLD, Colors.RTP_OVERWORLD),
	NETHER("Nether", Level.NETHER, Colors.RTP_NETHER),
	END("End", Level.END, Colors.RTP_END);

	private final String displayName;
	private final ResourceKey<Level> levelKey;
	private final int color;

	RtpDimension(String displayName, ResourceKey<Level> levelKey, int color) {
		this.displayName = displayName;
		this.levelKey = levelKey;
		this.color = color;
	}

	public String displayName() {
		return displayName;
	}

	public ResourceKey<Level> levelKey() {
		return levelKey;
	}

	public int color() {
		return color;
	}

	public int minRadius(DonutConfig.Rtp cfg) {
		return switch (this) {
			case OVERWORLD -> cfg.overworldMinRadius;
			case NETHER -> cfg.netherMinRadius;
			case END -> cfg.endMinRadius;
		};
	}

	public int maxRadius(DonutConfig.Rtp cfg) {
		return switch (this) {
			case OVERWORLD -> cfg.overworldMaxRadius;
			case NETHER -> cfg.netherMaxRadius;
			case END -> cfg.endMaxRadius;
		};
	}
}
