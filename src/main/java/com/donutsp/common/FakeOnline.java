package com.donutsp.common;

import com.donutsp.config.ConfigManager;

/** Fake "players online" number that drifts smoothly over time (shared by tab list and welcome). */
public final class FakeOnline {
	private FakeOnline() {
	}

	public static int current() {
		int base = Math.max(1, ConfigManager.get().polish.fakeOnlineBase);
		double t = System.currentTimeMillis() / 1000.0;
		double wave = Math.sin(t / 600.0) * 0.04 + Math.sin(t / 97.0) * 0.012 + Math.sin(t / 13.0) * 0.003;
		return Math.max(1, (int) Math.round(base * (1 + wave)));
	}
}
