package com.donutsp.leaderboard;

import com.donutsp.config.ConfigManager;
import com.donutsp.config.DonutConfig;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** Builds the ranked /baltop list: fake players + you, sorted by balance (descending). */
public final class Leaderboard {
	public static final int PAGE_SIZE = 45;
	private static final Random DRIFT_RANDOM = new Random();

	private Leaderboard() {
	}

	public record Entry(int rank, String name, double balance, boolean self) {
	}

	public static List<Entry> ranked(String selfName) {
		DonutConfig cfg = ConfigManager.get();
		List<Entry> unsorted = new ArrayList<>();
		synchronized (Leaderboard.class) {
			for (DonutConfig.FakePlayer p : cfg.leaderboard.fakePlayers) {
				if (!p.name.equalsIgnoreCase(selfName)) {
					unsorted.add(new Entry(0, p.name, p.balance, false));
				}
			}
		}
		unsorted.add(new Entry(0, selfName, cfg.money, true));
		// Ties: you are listed above fake players with the exact same balance.
		unsorted.sort(Comparator.comparingDouble(Entry::balance).reversed()
				.thenComparing(e -> !e.self()));
		List<Entry> ranked = new ArrayList<>(unsorted.size());
		for (int i = 0; i < unsorted.size(); i++) {
			Entry e = unsorted.get(i);
			ranked.add(new Entry(i + 1, e.name(), e.balance(), e.self()));
		}
		return ranked;
	}

	public static int pageCount(int entries) {
		return Math.max(1, (entries + PAGE_SIZE - 1) / PAGE_SIZE);
	}

	/** Finds a fake player (case-insensitive). */
	public static DonutConfig.FakePlayer find(String name) {
		synchronized (Leaderboard.class) {
			for (DonutConfig.FakePlayer p : ConfigManager.get().leaderboard.fakePlayers) {
				if (p.name.equalsIgnoreCase(name)) {
					return p;
				}
			}
		}
		return null;
	}

	public static List<String> fakeNames() {
		List<String> names = new ArrayList<>();
		synchronized (Leaderboard.class) {
			for (DonutConfig.FakePlayer p : ConfigManager.get().leaderboard.fakePlayers) {
				names.add(p.name);
			}
		}
		return names;
	}

	/**
	 * One drift step: every balance moves by a small random percentage with a slight upward
	 * trend, so ranks occasionally swap like on a live server.
	 */
	public static void drift() {
		DonutConfig cfg = ConfigManager.get();
		synchronized (Leaderboard.class) {
			for (DonutConfig.FakePlayer p : cfg.leaderboard.fakePlayers) {
				double change = DRIFT_RANDOM.nextGaussian() * 0.004 + 0.0004;
				p.balance = Math.max(1000, Math.floor(p.balance * (1 + change)));
			}
			cfg.leaderboard.fakePlayers.sort(Comparator.comparingDouble((DonutConfig.FakePlayer p) -> p.balance).reversed());
		}
	}

	public static String normalize(String name) {
		return name == null ? "" : name.toLowerCase(Locale.ROOT);
	}
}
