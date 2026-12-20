package com.donutsp.rtp;

import com.donutsp.common.Colors;
import com.donutsp.common.Messages;
import com.donutsp.common.Region;
import com.donutsp.common.Sounds;
import com.donutsp.common.Text;
import com.donutsp.config.ConfigManager;
import com.donutsp.config.DonutConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Warmup countdown, cancellation, safe-spot search and the actual teleport. Server thread only. */
public final class RtpManager {
	private static final Map<UUID, Pending> PENDING = new HashMap<>();
	private static final Map<UUID, Long> LAST_USE = new HashMap<>();
	private static final Map<UUID, Long> FALL_PROTECTION_UNTIL = new HashMap<>();

	private RtpManager() {
	}

	private static final class Pending {
		final RtpDimension dimension;
		final Region region;
		final SafeSpotFinder finder;
		final Vec3 startPos;
		final ServerLevel startLevel;
		int ticksLeft;
		int searchTicks;
		int preloadTicks;

		Pending(RtpDimension dimension, Region region, SafeSpotFinder finder, Vec3 startPos, ServerLevel startLevel, int ticksLeft) {
			this.dimension = dimension;
			this.region = region;
			this.finder = finder;
			this.startPos = startPos;
			this.startLevel = startLevel;
			this.ticksLeft = ticksLeft;
		}
	}

	public static void start(ServerPlayer player, RtpDimension dimension, Region region) {
		DonutConfig cfg = ConfigManager.get();
		MinecraftServer server = player.level().getServer();
		long now = System.currentTimeMillis();
		Long last = LAST_USE.get(player.getUUID());
		if (cfg.rtp.cooldownSeconds > 0 && last != null && now - last < cfg.rtp.cooldownSeconds * 1000L) {
			long left = (cfg.rtp.cooldownSeconds * 1000L - (now - last) + 999) / 1000;
			player.sendSystemMessage(Messages.error("You must wait " + left + "s before using /rtp again."));
			return;
		}
		ServerLevel target = server.getLevel(dimension.levelKey());
		if (target == null) {
			player.sendSystemMessage(Messages.error("The " + dimension.displayName() + " is not available in this world."));
			return;
		}
		cancel(player, null);
		if (dimension == RtpDimension.OVERWORLD && region != null && region != cfg.regionEnum()) {
			cfg.region = region.name();
			cfg.fakePing = region.typicalPing();
			ConfigManager.save();
		}
		SafeSpotFinder finder = new SafeSpotFinder(target, dimension, dimension == RtpDimension.OVERWORLD ? region : null,
				dimension.minRadius(cfg.rtp), dimension.maxRadius(cfg.rtp), cfg.rtp.maxAttempts);
		Pending pending = new Pending(dimension, region, finder, player.position(), player.level(), cfg.rtp.warmupSeconds * 20);
		PENDING.put(player.getUUID(), pending);
		LAST_USE.put(player.getUUID(), now);
		if (pending.ticksLeft > 0) {
			player.sendSystemMessage(Messages.info("Teleporting to the ", dimension.displayName(), " in ",
					cfg.rtp.warmupSeconds + " seconds", ". Don't move!"));
		}
	}

	/** Cancels a pending teleport; {@code reason} null = silent. */
	public static void cancel(ServerPlayer player, String reason) {
		Pending p = PENDING.remove(player.getUUID());
		if (p != null) {
			p.finder.releaseAll();
			LAST_USE.remove(player.getUUID());
			if (reason != null) {
				player.sendSystemMessage(Messages.error(reason));
				player.displayClientMessage(Text.c("Teleport cancelled", Colors.ERROR), true);
				Sounds.play(player, SoundEvents.VILLAGER_NO, 0.8f, 1f);
			}
		}
	}

	public static boolean isPending(ServerPlayer player) {
		return PENDING.containsKey(player.getUUID());
	}

	public static void onDamaged(ServerPlayer player) {
		if (isPending(player)) {
			cancel(player, "Teleport cancelled because you took damage.");
		}
	}

	public static boolean isFallProtected(ServerPlayer player) {
		Long until = FALL_PROTECTION_UNTIL.get(player.getUUID());
		if (until == null) {
			return false;
		}
		if (System.currentTimeMillis() > until) {
			FALL_PROTECTION_UNTIL.remove(player.getUUID());
			return false;
		}
		return true;
	}

	public static void tick(MinecraftServer server) {
		if (PENDING.isEmpty()) {
			return;
		}
		DonutConfig cfg = ConfigManager.get();
		Iterator<Map.Entry<UUID, Pending>> it = PENDING.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, Pending> e = it.next();
			Pending p = e.getValue();
			ServerPlayer player = server.getPlayerList().getPlayer(e.getKey());
			if (player == null || player.isRemoved() || !player.isAlive()) {
				p.finder.releaseAll();
				it.remove();
				continue;
			}
			if (player.level() != p.startLevel || player.position().distanceTo(p.startPos) > cfg.rtp.cancelDistance) {
				p.finder.releaseAll();
				it.remove();
				LAST_USE.remove(player.getUUID());
				player.sendSystemMessage(Messages.error("Teleport cancelled because you moved."));
				player.displayClientMessage(Text.c("Teleport cancelled", Colors.ERROR), true);
				Sounds.play(player, SoundEvents.VILLAGER_NO, 0.8f, 1f);
				continue;
			}

			p.finder.tick();

			if (p.ticksLeft > 0) {
				if (p.ticksLeft % 20 == 0) {
					int seconds = p.ticksLeft / 20;
					player.displayClientMessage(Text.empty().append(Text.c("Teleporting in ", Colors.TEXT))
							.append(Text.c(seconds + "…", Colors.PRIMARY)), true);
					Sounds.play(player, SoundEvents.NOTE_BLOCK_HAT, 1f, 1.2f + (5 - Math.min(5, seconds)) * 0.1f);
				}
				p.ticksLeft--;
				continue;
			}

			// Wait (max 5 s, non-blocking) for the area around the destination to finish loading.
			if (p.finder.result() != null && (p.finder.destinationReady() || ++p.preloadTicks > 100)) {
				it.remove();
				teleport(player, p, p.finder.result());
			} else if (p.finder.failed()) {
				it.remove();
				LAST_USE.remove(player.getUUID());
				player.sendSystemMessage(Messages.error("Could not find a safe location. Please try again."));
				player.displayClientMessage(Text.c("No safe location found", Colors.ERROR), true);
			} else if (p.finder.result() == null && p.searchTicks++ % 20 == 0) {
				player.displayClientMessage(Text.c("Searching for a safe location…", Colors.MUTED), true);
			}
		}
	}

	private static void teleport(ServerPlayer player, Pending p, BlockPos feet) {
		ServerLevel level = p.finder.level();
		Vec3 pos = new Vec3(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
		FALL_PROTECTION_UNTIL.put(player.getUUID(),
				System.currentTimeMillis() + ConfigManager.get().rtp.fallProtectionSeconds * 1000L);
		player.closeContainer();
		player.stopRiding();
		player.teleport(new TeleportTransition(level, pos, Vec3.ZERO, player.getYRot(), player.getXRot(), TeleportTransition.DO_NOTHING));
		player.resetFallDistance();
		Sounds.play(player, SoundEvents.ENDERMAN_TELEPORT, 1f, 1f);
		String where = p.dimension == RtpDimension.OVERWORLD && p.region != null
				? p.dimension.displayName() + " (" + p.region.displayName() + ")"
				: p.dimension.displayName();
		player.sendSystemMessage(Messages.info("You have been teleported to ",
				feet.getX() + ", " + feet.getY() + ", " + feet.getZ(), " in the ", where, "."));
		player.displayClientMessage(Text.c("Teleported!", Colors.SUCCESS), true);
	}
}
