package com.donutsp.common;

import com.donutsp.config.ConfigManager;
import com.donutsp.leaderboard.FakePlayerGenerator;
import net.minecraft.server.level.ServerPlayer;

/** Resolves the "server username" shown everywhere instead of the real account name. */
public final class Profile {
	private Profile() {
	}

	public static String username(String accountName) {
		String configured = ConfigManager.get().username;
		return FakePlayerGenerator.isValidUsername(configured) ? configured : accountName;
	}

	public static String username(ServerPlayer player) {
		return username(player.getGameProfile().name());
	}
}
