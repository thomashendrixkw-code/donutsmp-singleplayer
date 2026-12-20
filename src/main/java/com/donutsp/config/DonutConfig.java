package com.donutsp.config;

import com.donutsp.common.Region;

import java.util.ArrayList;
import java.util.List;

/**
 * Everything saved in {@code config/donutsp.json}. Plain fields so Gson can (de)serialise it
 * and so you can edit the file by hand while the game is closed.
 */
public class DonutConfig {
	public static final int CURRENT_VERSION = 2;
	public int configVersion = CURRENT_VERSION;

	// ---- Profile ----
	/** Shown on /baltop, /bal, chat and tab list. Empty = use your Minecraft account name. */
	public String username = "";
	public double money = 0;
	public long shards = 0;
	public long kills = 0;
	public long deaths = 0;
	public String team = "None";
	/** Add +1 death automatically when you die. */
	public boolean autoTrackDeaths = true;

	// ---- Playtime ----
	public boolean useRealPlaytime = true;
	/** Added on top of the tracked playtime. */
	public long playtimeOffsetSeconds = 0;
	/** Shown when {@link #useRealPlaytime} is false. */
	public long manualPlaytimeSeconds = 0;
	/** Real tracked playtime (in-world ticks, 20 per second). */
	public long trackedPlaytimeTicks = 0;

	// ---- Region / ping ----
	public String region = Region.EU_CENTRAL.name();
	public int fakePing = 24;
	/** Makes the ping wobble by a couple of ms like a real connection. */
	public boolean pingJitter = true;

	// ---- Keyall ----
	public long keyallDurationSeconds = 3600;
	/** Remaining time in ticks, persisted so the countdown continues after a restart. */
	public long keyallRemainingTicks = 3600 * 20;

	public Hud hud = new Hud();
	public Rtp rtp = new Rtp();
	public Leaderboard leaderboard = new Leaderboard();
	public Polish polish = new Polish();

	public static class Hud {
		public boolean enabled = true;
		/**
		 * false = "New layout" (default, like the real server: your name on top, then icon + value for
		 * money, shards, kills, deaths, playtime); true = "Old layout" (DONUT SMP title, labels, Keyall, Team).
		 */
		public boolean oldLayout = false;
		public boolean showMoney = true;
		public boolean showShards = true;
		public boolean showKills = true;
		public boolean showDeaths = true;
		public boolean showKeyall = true;
		public boolean showPlaytime = true;
		public boolean showTeam = true;
		/** Region + ping line at the bottom (off by default: the real new sidebar has none). */
		public boolean showFooter = false;
		/** Draw the 8x8 icon textures (true) or the Unicode glyphs (false). */
		public boolean textureIcons = true;
		/** Put every value in one column after the longest label. */
		public boolean alignValues = true;
	}

	public static class Rtp {
		public int overworldMinRadius = 1000;
		public int overworldMaxRadius = 10000;
		public int netherMinRadius = 100;
		public int netherMaxRadius = 1250;
		public int endMinRadius = 1200;
		public int endMaxRadius = 5000;
		/** Chunks to try before giving up (several columns are tested per chunk). */
		public int maxAttempts = 40;
		public int warmupSeconds = 5;
		public int cooldownSeconds = 0;
		public double cancelDistance = 1.0;
		/** Seconds after landing during which fall damage is ignored. */
		public int fallProtectionSeconds = 10;
	}

	public static class Leaderboard {
		public int fakePlayerCount = 200;
		public long seed = 20_240_601L;
		/** Slowly changes fake balances so the leaderboard feels alive. */
		public boolean drift = true;
		/** Let the client look up real skins for fake names (network). Off = Steve heads. */
		public boolean fetchFakeSkins = false;
		public double topBalance = 32_000_000_000d;
		public double bottomBalance = 3_000_000d;
		public List<FakePlayer> fakePlayers = new ArrayList<>();
	}

	public static class FakePlayer {
		public String name;
		public double balance;

		public FakePlayer() {
		}

		public FakePlayer(String name, double balance) {
			this.name = name;
			this.balance = balance;
		}
	}

	public static class Polish {
		/** Chat lines, advancement / death / join messages show your username. */
		public boolean chatUsesUsername = true;
		public boolean tabList = true;
		public boolean welcomeMessage = true;
		public int fakeOnlineBase = 24_000;
	}

	public Region regionEnum() {
		return Region.byName(region);
	}

	/** Total playtime in seconds as shown on the scoreboard. */
	public long displayedPlaytimeSeconds() {
		if (!useRealPlaytime) {
			return Math.max(0, manualPlaytimeSeconds);
		}
		return Math.max(0, trackedPlaytimeTicks / 20 + playtimeOffsetSeconds);
	}

	/** Makes sure nested objects exist and values are sane after loading a hand-edited file. */
	public void sanitize() {
		if (configVersion < 2) {
			// v2: the new DonutSMP sidebar became the default.
			if (hud != null) {
				hud.oldLayout = false;
				hud.showFooter = false;
			}
			configVersion = CURRENT_VERSION;
		}
		if (hud == null) hud = new Hud();
		if (rtp == null) rtp = new Rtp();
		if (leaderboard == null) leaderboard = new Leaderboard();
		if (polish == null) polish = new Polish();
		if (leaderboard.fakePlayers == null) leaderboard.fakePlayers = new ArrayList<>();
		leaderboard.fakePlayers.removeIf(p -> p == null || p.name == null || p.name.isBlank());
		if (username == null) username = "";
		if (team == null) team = "None";
		region = Region.byName(region).name();
		if (keyallDurationSeconds < 1) keyallDurationSeconds = 3600;
		if (keyallRemainingTicks < 0 || keyallRemainingTicks > keyallDurationSeconds * 20) {
			keyallRemainingTicks = keyallDurationSeconds * 20;
		}
		fakePing = Math.max(0, Math.min(9999, fakePing));
		rtp.overworldMinRadius = Math.max(0, rtp.overworldMinRadius);
		rtp.overworldMaxRadius = Math.max(rtp.overworldMinRadius + 16, rtp.overworldMaxRadius);
		rtp.netherMinRadius = Math.max(0, rtp.netherMinRadius);
		rtp.netherMaxRadius = Math.max(rtp.netherMinRadius + 16, rtp.netherMaxRadius);
		rtp.endMinRadius = Math.max(0, rtp.endMinRadius);
		rtp.endMaxRadius = Math.max(rtp.endMinRadius + 16, rtp.endMaxRadius);
		rtp.maxAttempts = Math.max(1, rtp.maxAttempts);
		rtp.warmupSeconds = Math.max(0, rtp.warmupSeconds);
		rtp.cooldownSeconds = Math.max(0, rtp.cooldownSeconds);
		leaderboard.fakePlayerCount = Math.max(0, Math.min(5000, leaderboard.fakePlayerCount));
	}
}
