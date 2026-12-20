package com.donutsp.client.hud;

import com.donutsp.DonutSP;
import com.donutsp.common.Colors;
import com.donutsp.common.DonutFormat;
import com.donutsp.common.DurationFormat;
import com.donutsp.common.Profile;
import com.donutsp.common.Text;
import com.donutsp.config.ConfigManager;
import com.donutsp.config.DonutConfig;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Draws the DonutSMP sidebar with the exact geometry of the vanilla sidebar
 * ({@code Gui#displayScoreboardSidebar}): right edge 1 px from the screen border, vertically centred,
 * 9 px lines, darker title row, same background opacities - but no score numbers.
 * <p>
 * <b>New layout</b> (default) is the real DonutSMP sidebar: your username as the title, then one
 * line per stat made of a coloured icon, a space and the value in white - no labels:
 * <pre>
 * DonutFan
 * $ 24.4M
 * ★ 277
 * 🗡 59
 * ☠ 144
 * ⌚ 7d 3h
 * </pre>
 * <b>Old layout</b>: "DONUT SMP" gradient title, labels, coloured values, Keyall and Team lines.
 */
public final class SidebarHud {
	private static final int LINE_HEIGHT = 9;
	private static final Random RANDOM = new Random();
	private static int jitter;
	private static long nextJitterAt;

	private SidebarHud() {
	}

	/** Icon textures are 8x8; {@code width} is the visible pixel width, used like a font glyph's advance. */
	private enum Icon {
		MONEY("money", "$", 5),
		SHARDS("shards", "★", 7),
		KILLS("kills", "\uD83D\uDDE1", 8),
		DEATHS("deaths", "☠", 7),
		KEYALL("keyall", "⌛", 8),
		PLAYTIME("playtime", "⌚", 7),
		TEAM("team", "⚑", 7);

		final Identifier texture;
		final String glyph;
		final int width;

		Icon(String file, String glyph, int width) {
			this.texture = DonutSP.id("textures/gui/" + file + ".png");
			this.glyph = glyph;
			this.width = width;
		}
	}

	/** A sidebar row: blank, a stat line (label may be null in the new layout) or the footer. */
	private record Line(Icon icon, String label, String value, int iconColor, int valueColor, boolean footer) {
		static Line blank() {
			return new Line(null, null, null, 0, 0, false);
		}

		boolean isBlank() {
			return icon == null && !footer;
		}
	}

	public static boolean shouldRender() {
		Minecraft mc = Minecraft.getInstance();
		return ConfigManager.get().hud.enabled && mc.player != null && mc.hasSingleplayerServer();
	}

	public static void render(GuiGraphics g, DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		Font font = mc.font;
		DonutConfig cfg = ConfigManager.get();
		DonutConfig.Hud hud = cfg.hud;
		boolean textures = hud.textureIcons;
		boolean newLayout = !hud.oldLayout;

		List<Line> lines = new ArrayList<>();
		Component title;
		if (newLayout) {
			title = Text.c(Profile.username(mc.getUser().getName()), Colors.NEW_TITLE);
			int v = Colors.NEW_VALUE;
			if (hud.showMoney) lines.add(new Line(Icon.MONEY, null, DonutFormat.compact(cfg.money), Colors.MONEY, v, false));
			if (hud.showShards) lines.add(new Line(Icon.SHARDS, null, DonutFormat.compact(cfg.shards), Colors.SHARDS, v, false));
			if (hud.showKills) lines.add(new Line(Icon.KILLS, null, DonutFormat.compact(cfg.kills), Colors.KILLS, v, false));
			if (hud.showDeaths) lines.add(new Line(Icon.DEATHS, null, DonutFormat.compact(cfg.deaths), Colors.DEATHS, v, false));
			if (hud.showPlaytime) lines.add(new Line(Icon.PLAYTIME, null, DurationFormat.playtime(cfg.displayedPlaytimeSeconds()), Colors.PLAYTIME, v, false));
		} else {
			title = Text.title();
			lines.add(Line.blank());
			if (hud.showMoney) lines.add(new Line(Icon.MONEY, "Money", DonutFormat.compact(cfg.money), Colors.MONEY, Colors.MONEY, false));
			if (hud.showShards) lines.add(new Line(Icon.SHARDS, "Shards", DonutFormat.compact(cfg.shards), Colors.SHARDS, Colors.SHARDS, false));
			if (hud.showKills) lines.add(new Line(Icon.KILLS, "Kills", DonutFormat.compact(cfg.kills), Colors.KILLS, Colors.KILLS, false));
			if (hud.showDeaths) lines.add(new Line(Icon.DEATHS, "Deaths", DonutFormat.compact(cfg.deaths), Colors.DEATHS, Colors.DEATHS, false));
			if (hud.showKeyall) {
				lines.add(new Line(Icon.KEYALL, "Keyall", DurationFormat.countdown((cfg.keyallRemainingTicks + 19) / 20), Colors.KEYALL, Colors.KEYALL, false));
			}
			if (hud.showPlaytime) lines.add(new Line(Icon.PLAYTIME, "Playtime", DurationFormat.playtime(cfg.displayedPlaytimeSeconds()), Colors.PLAYTIME, Colors.PLAYTIME, false));
			if (hud.showTeam) lines.add(new Line(Icon.TEAM, "Team", cfg.team, Colors.TEAM, Colors.TEAM, false));
		}
		if (hud.showFooter) {
			lines.add(Line.blank());
			lines.add(new Line(null, null, cfg.regionEnum().displayName() + " (" + ping(cfg) + "ms)", 0, Colors.FOOTER, true));
		} else if (!newLayout) {
			lines.add(Line.blank());
		}

		// ---- measure ----
		int space = font.width(" ");
		int titleWidth = font.width(title);
		int labelColumn = 0;
		for (Line l : lines) {
			if (l.label() != null) {
				labelColumn = Math.max(labelColumn, iconAdvance(font, l.icon(), textures) + space + font.width(l.label()));
			}
		}
		int maxWidth = titleWidth;
		for (Line l : lines) {
			if (l.footer()) {
				maxWidth = Math.max(maxWidth, font.width(l.value()));
			} else if (!l.isBlank()) {
				maxWidth = Math.max(maxWidth, valueOffset(font, l, labelColumn, hud.alignValues, textures, space) + font.width(l.value()));
			}
		}

		// ---- vanilla sidebar geometry ----
		int count = lines.size();
		int bottom = g.guiHeight() / 2 + count * LINE_HEIGHT / 3;
		int left = g.guiWidth() - maxWidth - 3;
		int right = g.guiWidth() - 3 + 2;
		int bodyColor = mc.options.getBackgroundColor(0.3F);
		int titleColor = mc.options.getBackgroundColor(0.4F);
		int top = bottom - count * LINE_HEIGHT;
		g.fill(left - 2, top - LINE_HEIGHT - 1, right, top - 1, titleColor);
		g.fill(left - 2, top - 1, right, bottom, bodyColor);
		g.drawString(font, title, left + maxWidth / 2 - titleWidth / 2, top - LINE_HEIGHT, -1, false);

		for (int i = 0; i < count; i++) {
			Line l = lines.get(i);
			int y = bottom - (count - i) * LINE_HEIGHT;
			if (l.isBlank()) {
				continue;
			}
			if (l.footer()) {
				int w = font.width(l.value());
				g.drawString(font, l.value(), left + maxWidth / 2 - w / 2, y, argb(l.valueColor()), false);
				continue;
			}
			if (textures) {
				g.blit(RenderPipelines.GUI_TEXTURED, l.icon().texture, left, y, 0f, 0f, 8, 8, 8, 8, argb(l.iconColor()));
			} else {
				g.drawString(font, l.icon().glyph, left, y, argb(l.iconColor()), false);
			}
			if (l.label() != null) {
				g.drawString(font, l.label(), left + iconAdvance(font, l.icon(), textures) + space, y, argb(Colors.LABEL), false);
			}
			int valueX = left + valueOffset(font, l, labelColumn, hud.alignValues, textures, space);
			g.drawString(font, l.value(), valueX, y, argb(l.valueColor()), false);
		}
	}

	/** Where the value starts, relative to the left edge. New layout: "icon + space", exactly like text. */
	private static int valueOffset(Font font, Line l, int labelColumn, boolean align, boolean textures, int space) {
		int afterIcon = iconAdvance(font, l.icon(), textures) + space;
		if (l.label() == null) {
			return afterIcon;
		}
		return (align ? labelColumn : afterIcon + font.width(l.label())) + space;
	}

	/** Width of the icon plus the 1 px gap a font glyph would have. */
	private static int iconAdvance(Font font, Icon icon, boolean textures) {
		return textures ? icon.width + 1 : font.width(icon.glyph);
	}

	private static int ping(DonutConfig cfg) {
		if (!cfg.pingJitter) {
			return cfg.fakePing;
		}
		long now = System.currentTimeMillis();
		if (now >= nextJitterAt) {
			jitter = RANDOM.nextInt(5) - 2;
			nextJitterAt = now + 2000 + RANDOM.nextInt(3000);
		}
		return Math.max(1, cfg.fakePing + jitter);
	}

	/** Since 1.21.6 text colours are ARGB; alpha 0 would be invisible. */
	private static int argb(int rgb) {
		return 0xFF000000 | rgb;
	}
}
