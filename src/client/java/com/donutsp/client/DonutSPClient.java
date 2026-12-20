package com.donutsp.client;

import com.donutsp.DonutSP;
import com.donutsp.client.gui.SettingsScreen;
import com.donutsp.client.hud.SidebarHud;
import com.donutsp.common.Colors;
import com.donutsp.common.DonutFormat;
import com.donutsp.common.FakeOnline;
import com.donutsp.common.SmallCaps;
import com.donutsp.common.Text;
import com.donutsp.config.ConfigManager;
import com.donutsp.config.DonutConfig;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * Client entrypoint: the sidebar HUD, the Right-Shift settings keybind and the tab list
 * header/footer.
 */
public class DonutSPClient implements ClientModInitializer {
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(DonutSP.id("main"));
	public static KeyMapping openSettings;
	private static int tabTicker;
	private static boolean tabWasSet;

	@Override
	public void onInitializeClient() {
		openSettings = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.donutsp.open_settings",
				InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, CATEGORY));

		// Replace the vanilla sidebar slot: our sidebar when enabled, vanilla scoreboard otherwise.
		HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, vanilla -> (graphics, deltaTracker) -> {
			if (SidebarHud.shouldRender()) {
				SidebarHud.render(graphics, deltaTracker);
			} else {
				vanilla.render(graphics, deltaTracker);
			}
		});

		ClientTickEvents.END_CLIENT_TICK.register(DonutSPClient::onTick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> tabWasSet = false);
	}

	private static void onTick(Minecraft mc) {
		while (openSettings.consumeClick()) {
			// Key mappings only fire in-game with no screen open, but stay defensive.
			if (mc.screen == null && mc.player != null && mc.level != null) {
				mc.setScreen(new SettingsScreen(null));
			}
		}
		if (mc.player == null || mc.level == null) {
			return;
		}
		if (++tabTicker % 20 == 0) {
			updateTabList(mc);
		}
	}

	private static void updateTabList(Minecraft mc) {
		DonutConfig cfg = ConfigManager.get();
		if (!cfg.polish.tabList || !mc.hasSingleplayerServer()) {
			if (tabWasSet) {
				mc.gui.getTabList().setHeader(null);
				mc.gui.getTabList().setFooter(null);
				tabWasSet = false;
			}
			return;
		}
		Component header = Text.empty()
				.append("\n").append(Text.title()).append("\n")
				.append(Text.c(SmallCaps.of("Online players: "), Colors.MUTED))
				.append(Text.c(DonutFormat.grouped(FakeOnline.current()), Colors.SUCCESS))
				.append("\n");
		Component footer = Text.empty()
				.append("\n")
				.append(Text.c(SmallCaps.of("Region: "), Colors.MUTED))
				.append(Text.c(cfg.regionEnum().displayName(), Colors.SECONDARY))
				.append(Text.c("  •  ", Colors.MUTED))
				.append(Text.c(SmallCaps.of("Ping: "), Colors.MUTED))
				.append(Text.c(cfg.fakePing + "ms", Colors.SECONDARY))
				.append("\n")
				.append(Text.c(SmallCaps.of("Balance: "), Colors.MUTED))
				.append(Text.c(DonutFormat.money(cfg.money), Colors.MONEY))
				.append("\n");
		mc.gui.getTabList().setHeader(header);
		mc.gui.getTabList().setFooter(footer);
		tabWasSet = true;
	}
}
