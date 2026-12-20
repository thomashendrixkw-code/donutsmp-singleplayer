package com.donutsp.common;

import com.donutsp.config.ConfigManager;
import com.donutsp.config.DonutConfig;
import com.donutsp.leaderboard.Leaderboard;
import com.donutsp.rtp.RtpManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Runs every integrated-server tick: playtime tracking, the Keyall countdown, leaderboard drift,
 * RTP warmups, delayed tasks and periodic saving. Ticks stop while the game is paused, so the
 * countdown and playtime pause too (like the singleplayer world itself).
 */
public final class ServerTicker {
	private static final int SAVE_INTERVAL = 20 * 60;
	private static final int DRIFT_INTERVAL = 20 * 60;
	private static final List<Delayed> DELAYED = new ArrayList<>();
	private static long ticks;

	private ServerTicker() {
	}

	private record Delayed(long runAt, Runnable task) {
	}

	/** Runs a task on the server thread after {@code delayTicks}. */
	public static void schedule(int delayTicks, Runnable task) {
		DELAYED.add(new Delayed(ticks + delayTicks, task));
	}

	public static void tick(MinecraftServer server) {
		ticks++;
		DonutConfig cfg = ConfigManager.get();

		if (!DELAYED.isEmpty()) {
			List<Delayed> due = new ArrayList<>();
			for (Iterator<Delayed> it = DELAYED.iterator(); it.hasNext(); ) {
				Delayed d = it.next();
				if (d.runAt() <= ticks) {
					due.add(d);
					it.remove();
				}
			}
			due.forEach(d -> d.task().run());
		}

		RtpManager.tick(server);

		List<ServerPlayer> players = server.getPlayerList().getPlayers();
		if (players.isEmpty()) {
			return;
		}

		cfg.trackedPlaytimeTicks++;

		cfg.keyallRemainingTicks--;
		if (cfg.keyallRemainingTicks <= 0) {
			cfg.keyallRemainingTicks = Math.max(1, cfg.keyallDurationSeconds) * 20;
			String next = DurationFormat.countdown(cfg.keyallDurationSeconds);
			for (ServerPlayer p : players) {
				p.sendSystemMessage(Text.empty());
				p.sendSystemMessage(Messages.keyall(next));
				p.sendSystemMessage(Text.empty());
				Sounds.play(p, SoundEvents.PLAYER_LEVELUP, 1f, 1f);
			}
		}

		if (cfg.leaderboard.drift && ticks % DRIFT_INTERVAL == 0) {
			Leaderboard.drift();
		}
		if (ticks % SAVE_INTERVAL == 0) {
			ConfigManager.save();
		}
	}

	public static void reset() {
		DELAYED.clear();
	}
}
