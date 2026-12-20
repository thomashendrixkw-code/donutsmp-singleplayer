package com.donutsp;

import com.donutsp.command.BalanceCommand;
import com.donutsp.command.BaltopCommand;
import com.donutsp.command.RtpCommand;
import com.donutsp.common.ServerFeel;
import com.donutsp.common.ServerTicker;
import com.donutsp.config.ConfigManager;
import com.donutsp.rtp.RtpManager;
import com.donutsp.rtp.SafeSpotFinder;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.DamageTypeTags;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common entrypoint. Everything here runs on the integrated server (singleplayer) - commands,
 * chest GUIs, teleports, Keyall / playtime ticking and chat handling. Everything uses Fabric API
 * hooks except the display name ({@code mixin/PlayerMixin}).
 */
public class DonutSP implements ModInitializer {
	public static final String MOD_ID = "donutsp";
	public static final Logger LOGGER = LoggerFactory.getLogger("DonutSMP Singleplayer");

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ConfigManager.load();

		// Chunk ticket used by the RTP search: loads the chunk, expires 10 s (200 ticks) after loading.
		SafeSpotFinder.RTP_TICKET = Registry.register(BuiltInRegistries.TICKET_TYPE, id("rtp"),
				new TicketType(200L, TicketType.FLAG_LOADING));

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			RtpCommand.register(dispatcher);
			BaltopCommand.register(dispatcher);
			BalanceCommand.register(dispatcher);
		});

		ServerTickEvents.END_SERVER_TICK.register(ServerTicker::tick);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> ServerTicker.reset());
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> ConfigManager.save());

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> ServerFeel.onJoin(handler.player));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			RtpManager.cancel(handler.player, null);
			ConfigManager.save();
		});

		ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, params) -> ServerFeel.onChat(message, sender));

		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (entity instanceof ServerPlayer player && source.is(DamageTypeTags.IS_FALL) && RtpManager.isFallProtected(player)) {
				return false;
			}
			return true;
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
			if (entity instanceof ServerPlayer player && (damageTaken > 0 || blocked)) {
				RtpManager.onDamaged(player);
			}
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer player) {
				RtpManager.cancel(player, null);
				if (ConfigManager.get().autoTrackDeaths) {
					ConfigManager.get().deaths++;
					ConfigManager.save();
				}
			}
		});

		LOGGER.info("DonutSMP Singleplayer loaded");
	}
}
