package com.donutsp.test;

import com.donutsp.client.gui.SettingsScreen;
import com.donutsp.config.ConfigManager;
import com.donutsp.config.DonutConfig;
import com.donutsp.gui.LockedChestMenu;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Drives the real client: creates a singleplayer world and checks HUD, settings, /rtp (all three
 * dimensions + movement cancel), /baltop paging and click protection, /bal and Keyall.
 * Run with {@code ./gradlew runClientGameTest}; screenshots land in build/run/clientGameTest/screenshots.
 */
public class DonutClientGameTest implements FabricClientGameTest {
	private final List<String> chat = new CopyOnWriteArrayList<>();

	@Override
	public void runTest(ClientGameTestContext context) {
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (!overlay) chat.add(message.getString());
		});

		DonutConfig cfg = ConfigManager.get();
		cfg.username = "DonutTester";
		cfg.money = 12_500_000_000d;
		cfg.shards = 1250;
		cfg.kills = 42;
		cfg.deaths = 7;
		cfg.team = "Sprinkles";
		cfg.rtp.warmupSeconds = 2;
		cfg.leaderboard.drift = false;

		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getClientWorld().waitForChunksRender();
			context.waitTicks(40);
			context.takeScreenshot("01_hud");
			check(chat.stream().anyMatch(s -> s.contains("Welcome to DONUT SMP")), "welcome message");

			// ---- tab list in singleplayer ----
			context.getInput().holdKey(options -> options.keyPlayerList);
			context.waitTicks(25);
			context.takeScreenshot("02_tablist");
			context.getInput().releaseKey(options -> options.keyPlayerList);

			// ---- /bal ----
			command(context, "bal");
			command(context, "bal " + cfg.leaderboard.fakePlayers.get(0).name);
			context.waitTicks(5);
			check(chat.contains("You have $12.5B"), "/bal format");
			context.runOnClient(mc -> mc.player.connection.sendChat("hello donut"));
			context.waitTicks(10);
			check(chat.contains("DonutTester: hello donut"), "chat uses username");
			context.takeScreenshot("03_bal_chat");

			// ---- settings screen via Right Shift ----
			context.getInput().pressKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
			context.waitForScreen(SettingsScreen.class);
			context.takeScreenshot("04_settings");
			context.setScreen(() -> null);

			// ---- /baltop ----
			command(context, "baltop");
			context.waitForScreen(ContainerScreen.class);
			context.waitTicks(10);
			context.takeScreenshot("05_baltop");
			ItemStack first = serverMenuItem(sp, 0);
			check(first.is(Items.PLAYER_HEAD), "baltop slot 0 is a head");
			check(name(first).startsWith("#1 "), "baltop #1 name: " + name(first));
			int heads = 0;
			for (int i = 0; i < 45; i++) if (serverMenuItem(sp, i).is(Items.PLAYER_HEAD)) heads++;
			check(heads == 45, "45 heads on page 1, got " + heads);
			// Self should be #1 with $12.5B? Fake top is ~32B, so we expect rank 2-3.
			boolean selfOnPage = false;
			for (int i = 0; i < 45; i++) if (name(serverMenuItem(sp, i)).contains("DonutTester")) selfOnPage = true;
			check(selfOnPage, "your entry is on page 1 with $12.5B");

			// Try to steal: pickup, shift-click, throw, hotbar swap, double click.
			click(context, 0, 0, ClickType.PICKUP);
			click(context, 1, 0, ClickType.QUICK_MOVE);
			click(context, 2, 0, ClickType.THROW);
			click(context, 3, 1, ClickType.SWAP);
			click(context, 4, 0, ClickType.PICKUP_ALL);
			click(context, 5, 0, ClickType.CLONE);
			context.waitTicks(5);
			int stolen = sp.getServer().computeOnServer(server -> {
				ServerPlayer p = server.getPlayerList().getPlayers().get(0);
				int n = p.getInventory().countItem(Items.PLAYER_HEAD) + (p.containerMenu.getCarried().isEmpty() ? 0 : 1);
				return n;
			});
			check(stolen == 0, "no item could be taken from /baltop (got " + stolen + ")");
			check(serverMenuItem(sp, 0).is(Items.PLAYER_HEAD), "slot 0 still holds its head");

			click(context, 53, 0, ClickType.PICKUP); // next page
			context.waitTicks(5);
			check(name(serverMenuItem(sp, 0)).startsWith("#46 "), "page 2 starts at #46: " + name(serverMenuItem(sp, 0)));
			context.takeScreenshot("06_baltop_page2");
			context.setScreen(() -> null);

			// Money change moves your rank.
			cfg.money = 1;
			command(context, "baltop");
			context.waitForScreen(ContainerScreen.class);
			context.waitTicks(5);
			check(!name(serverMenuItem(sp, 0)).contains("DonutTester") && !name(serverMenuItem(sp, 1)).contains("DonutTester"),
					"with $1 you are no longer near the top");
			cfg.money = 12_500_000_000d;
			context.setScreen(() -> null);

			// ---- /rtp menu ----
			command(context, "rtp");
			context.waitForScreen(ContainerScreen.class);
			context.waitTicks(5);
			context.takeScreenshot("07_rtp_menu");
			check(serverMenuItem(sp, 11).is(Items.GRASS_BLOCK) && serverMenuItem(sp, 13).is(Items.NETHERRACK)
					&& serverMenuItem(sp, 15).is(Items.END_STONE), "rtp menu items");
			click(context, 13, 0, ClickType.QUICK_MOVE);
			context.waitTicks(3);
			check(sp.getServer().computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getInventory().countItem(Items.NETHERRACK)) == 0,
					"netherrack cannot be shift-clicked out");
			click(context, 11, 0, ClickType.PICKUP);
			context.waitTicks(10);
			context.takeScreenshot("08_rtp_regions");
			check(serverMenuItem(sp, 10).is(Items.BLUE_CONCRETE), "region menu opened");
			click(context, 14, 0, ClickType.PICKUP); // NA West
			context.waitTicks(5);
			check(context.computeOnClient(mc -> mc.screen == null), "menu closes on region click");
			waitForDimension(context, sp, Level.OVERWORLD, 400);
			checkSafe(sp, "overworld");
			check(ConfigManager.get().regionEnum().name().equals("NA_WEST"), "region switched to NA West");
			context.waitTicks(20);
			context.takeScreenshot("09_after_overworld_rtp");

			// ---- cancel by moving ----
			command(context, "rtp nether");
			context.waitTicks(10);
			sp.getServer().runOnServer(server -> {
				ServerPlayer p = server.getPlayerList().getPlayers().get(0);
				p.teleportTo(p.getX() + 3, p.getY(), p.getZ());
			});
			context.waitTicks(80);
			check(sp.getServer().computeOnServer(s -> s.getPlayerList().getPlayers().get(0).level().dimension() == Level.OVERWORLD),
					"moving cancelled the teleport");
			check(chat.stream().anyMatch(s -> s.contains("cancelled because you moved")), "cancel message shown");

			// ---- nether + end (never visited) ----
			command(context, "rtp nether");
			waitForDimension(context, sp, Level.NETHER, 1200);
			checkSafe(sp, "nether");
			context.waitTicks(40);
			context.takeScreenshot("10_nether");
			command(context, "rtp end");
			waitForDimension(context, sp, Level.END, 1600);
			checkSafe(sp, "end");
			context.waitTicks(40);
			context.takeScreenshot("11_end");

			check(chat.stream().noneMatch(s -> s.contains("Player0")), "no message shows the real account name: "
					+ chat.stream().filter(s -> s.contains("Player0")).toList());
			check(chat.stream().anyMatch(s -> s.contains("DonutTester has made the advancement")), "advancement uses username");

			// ---- Keyall loop ----
			cfg.keyallRemainingTicks = 30;
			context.waitTicks(50);
			check(chat.stream().anyMatch(s -> s.contains("KEYALL")), "keyall message at 0");
			check(cfg.keyallRemainingTicks > 3000, "keyall restarted");
			context.takeScreenshot("12_keyall");

			// ---- old layout + unicode glyphs ----
			cfg.hud.oldLayout = true;
			cfg.hud.showFooter = true;
			cfg.hud.textureIcons = false;
			context.waitTicks(5);
			context.takeScreenshot("13_old_layout_glyphs");
			cfg.hud.oldLayout = false;
			cfg.hud.showFooter = false;
			cfg.hud.textureIcons = true;

			// ---- new layout with the values from the real DonutSMP reference screenshot ----
			cfg.username = "DonutFan";
			cfg.money = 24_400_000;
			cfg.shards = 277;
			cfg.kills = 59;
			cfg.deaths = 144;
			cfg.useRealPlaytime = false;
			cfg.manualPlaytimeSeconds = 7 * 86400 + 3 * 3600;
			context.setScreen(() -> null);
			context.runOnClient(mc -> mc.gui.getChat().clearMessages(false));
			context.waitTicks(5);
			context.takeScreenshot("14_new_layout_reference");
		}
		System.out.println("[donutsp-test] ALL CHECKS PASSED");
	}

	private static void check(boolean ok, String what) {
		if (!ok) {
			throw new AssertionError("FAILED: " + what);
		}
		System.out.println("[donutsp-test] OK: " + what);
	}

	private static void command(ClientGameTestContext context, String cmd) {
		context.runOnClient(mc -> mc.player.connection.sendCommand(cmd));
		context.waitTicks(5);
	}

	private static void click(ClientGameTestContext context, int slot, int button, ClickType type) {
		context.runOnClient(mc -> mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, slot, button, type, mc.player));
		context.waitTicks(2);
	}

	private static ItemStack serverMenuItem(TestSingleplayerContext sp, int slot) {
		return sp.getServer().computeOnServer(server -> {
			ServerPlayer p = server.getPlayerList().getPlayers().get(0);
			if (!(p.containerMenu instanceof LockedChestMenu menu)) {
				return ItemStack.EMPTY;
			}
			return menu.getSlot(slot).getItem().copy();
		});
	}

	private static String name(ItemStack stack) {
		var n = stack.get(DataComponents.CUSTOM_NAME);
		return n == null ? "" : n.getString();
	}

	private static void waitForDimension(ClientGameTestContext context, TestSingleplayerContext sp, ResourceKey<Level> dim, int timeout) {
		for (int i = 0; i < timeout; i += 10) {
			context.waitTicks(10);
			boolean there = sp.getServer().computeOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().get(0);
				return p.level().dimension() == dim && Math.abs(p.getX()) > 50;
			});
			if (there) {
				sp.getClientWorld().waitForChunksRender();
				return;
			}
		}
		throw new AssertionError("FAILED: did not arrive in " + dim + " within " + timeout + " ticks");
	}

	private static void checkSafe(TestSingleplayerContext sp, String what) {
		String result = sp.getServer().computeOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().get(0);
			ServerLevel level = p.level();
			BlockPos feet = p.blockPosition();
			BlockState below = level.getBlockState(feet.below());
			boolean ok = below.isFaceSturdy(level, feet.below(), Direction.UP)
					&& level.getBlockState(feet).getFluidState().isEmpty()
					&& level.getBlockState(feet.above()).getFluidState().isEmpty()
					&& !level.getBlockState(feet.above()).isSuffocating(level, feet.above());
			double dist = Math.sqrt(p.getX() * p.getX() + p.getZ() * p.getZ());
			return (ok ? "ok" : "unsafe") + " at " + feet.toShortString() + " on " + below.getBlock().getName().getString()
					+ " dist=" + (int) dist;
		});
		check(result.startsWith("ok"), what + " landing safe: " + result);
	}
}
