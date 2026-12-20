package com.donutsp.common;

/**
 * Every colour used by the mod, in one place. Values are 0xRRGGBB (no alpha).
 * Tweak these to match your screenshots.
 */
public final class Colors {
	private Colors() {
	}

	// ---- Sidebar title gradient "DONUT SMP" (per letter, start -> end) ----
	public static final int TITLE_GRADIENT_START = 0x0044FC;
	public static final int TITLE_GRADIENT_END = 0x00C8FC;

	// ---- Sidebar, new layout (matches the real DonutSMP sidebar) ----
	public static final int NEW_TITLE = 0xFCFCFC;    // your username on top
	public static final int NEW_VALUE = 0xFCFCFC;    // "24.4M", "277", "7d 3h"

	// ---- Sidebar lines (icon colours are shared by both layouts) ----
	public static final int LABEL = 0xFFFFFF;        // "Money", "Shards", ... labels
	public static final int MONEY = 0x00FC00;        // $ icon (sampled from the real sidebar)
	public static final int SHARDS = 0xA303F9;       // star icon
	public static final int KILLS = 0xFC0000;        // sword icon
	public static final int DEATHS = 0xF97603;       // skull icon
	public static final int KEYALL = 0x00A4FC;       // ⌛ + value
	public static final int PLAYTIME = 0xFCE300;     // clock icon
	public static final int TEAM = 0x00C8FC;         // ⚑ + value
	public static final int FOOTER = 0xAAAAAA;       // "EU Central (24ms)"

	// ---- Chat / messages ----
	public static final int PRIMARY = 0x00A4FC;      // highlighted words in messages
	public static final int SECONDARY = 0x00C8FC;
	public static final int TEXT = 0xFFFFFF;
	public static final int MUTED = 0xAAAAAA;
	public static final int ERROR = 0xFC3B3B;
	public static final int SUCCESS = 0x00FC88;
	public static final int WARNING = 0xFCD703;
	public static final int CHAT_NAME = 0xFFFFFF;
	public static final int CHAT_SEPARATOR = 0xAAAAAA;
	public static final int CHAT_MESSAGE = 0xFFFFFF;

	// ---- /rtp menu ----
	public static final int RTP_OVERWORLD = 0x00FC88;
	public static final int RTP_NETHER = 0xFC3B3B;
	public static final int RTP_END = 0xE8FC9C;
	public static final int RTP_REGION = 0x00A4FC;
	public static final int RTP_REGION_SELECTED = 0x00FC88;
	public static final int LORE = 0xAAAAAA;
	public static final int LORE_HIGHLIGHT = 0xFFFFFF;
	public static final int CLICK_HINT = 0x00FC88;

	// ---- /baltop menu ----
	public static final int BALTOP_RANK = 0x00A4FC;      // "#1"
	public static final int BALTOP_NAME = 0xFFFFFF;      // "PlayerName"
	public static final int BALTOP_SELF = 0x00FC88;      // your own name
	public static final int BALTOP_BALANCE = 0x00FF00;   // "$12.5B"
	public static final int BALTOP_NAV = 0x00A4FC;       // page arrows

	// ---- Settings screen ----
	public static final int SETTINGS_HEADER = 0x00A4FC;
	public static final int SETTINGS_LABEL = 0xE0E0E0;
	public static final int SETTINGS_INVALID = 0xFC3B3B;
	public static final int SETTINGS_PREVIEW = 0x00FF00;

	/** Linear interpolation between two RGB colours, t in [0,1]. */
	public static int lerp(int from, int to, float t) {
		int r = (int) (((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * t);
		int g = (int) (((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * t);
		int b = (int) ((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
		return (r << 16) | (g << 8) | b;
	}
}
