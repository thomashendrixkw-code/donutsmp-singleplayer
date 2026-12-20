package com.donutsp.common;

import com.donutsp.config.ConfigManager;
import com.donutsp.config.DonutConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;


/**
 * "Server feel" polish handled on the server: chat lines with your username and the welcome text.
 * Advancement / death / join messages use the username through {@code PlayerMixin}.
 */
public final class ServerFeel {
	private ServerFeel() {
	}

	/** @return false to cancel the vanilla chat message (we broadcast our own). */
	public static boolean onChat(PlayerChatMessage message, ServerPlayer sender) {
		if (!ConfigManager.get().polish.chatUsesUsername) {
			return true;
		}
		MinecraftServer server = sender.level().getServer();
		MutableComponent line = Text.empty()
				.append(Text.c(Profile.username(sender), Colors.CHAT_NAME))
				.append(Text.c(": ", Colors.CHAT_SEPARATOR))
				.append(message.decoratedContent().copy().withStyle(s -> s.withColor(Colors.CHAT_MESSAGE)));
		server.getPlayerList().broadcastSystemMessage(line, false);
		return false;
	}

	public static void onJoin(ServerPlayer player) {
		DonutConfig cfg = ConfigManager.get();
		if (!cfg.polish.welcomeMessage) {
			return;
		}
		ServerTicker.schedule(30, () -> {
			if (player.isRemoved()) {
				return;
			}
			for (Component line : Messages.welcome(Profile.username(player), cfg.regionEnum().displayName(), FakeOnline.current())) {
				player.sendSystemMessage(line);
			}
		});
	}
}
