package com.donutsp.common;

/**
 * Cosmetic regions. In singleplayer every region is a 60° sector of the same world
 * (around 0,0, inside the configured RTP radius), so each region lands you in a different zone.
 */
public enum Region {
	EU_CENTRAL("EU Central", 24),
	EU_WEST("EU West", 31),
	NA_EAST("NA East", 87),
	NA_WEST("NA West", 142),
	ASIA("Asia", 228),
	OCEANIA("Oceania", 296);

	private final String displayName;
	private final int typicalPing;

	Region(String displayName, int typicalPing) {
		this.displayName = displayName;
		this.typicalPing = typicalPing;
	}

	public String displayName() {
		return displayName;
	}

	public int typicalPing() {
		return typicalPing;
	}

	/** Start angle (degrees) of this region's sector. */
	public double sectorStartDegrees() {
		return ordinal() * (360.0 / values().length);
	}

	public double sectorSizeDegrees() {
		return 360.0 / values().length;
	}

	public Region next() {
		return values()[(ordinal() + 1) % values().length];
	}

	public static Region byName(String name) {
		if (name != null) {
			for (Region r : values()) {
				if (r.name().equalsIgnoreCase(name) || r.displayName.equalsIgnoreCase(name)) {
					return r;
				}
			}
		}
		return EU_CENTRAL;
	}
}
