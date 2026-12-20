package com.donutsp.client.gui;

import com.donutsp.common.Colors;
import com.donutsp.common.DonutFormat;
import com.donutsp.common.DurationFormat;
import com.donutsp.common.Region;
import com.donutsp.common.Text;
import com.donutsp.config.ConfigManager;
import com.donutsp.config.DonutConfig;
import com.donutsp.leaderboard.FakePlayerGenerator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Right-Shift settings screen. Edits a draft copy of the config; "Save" validates, applies it to the
 * HUD and /baltop instantly and writes config/donutsp.json. "Cancel" / Esc discards the draft.
 * Built from vanilla widgets only, with a simple scrolling list.
 */
public class SettingsScreen extends Screen {
	private static final int LABEL_WIDTH = 150;
	private static final int WIDGET_WIDTH = 170;
	private static final int PANEL_WIDTH = LABEL_WIDTH + WIDGET_WIDTH;
	private static final int ROW_HEIGHT = 24;
	private static final int HEADER_HEIGHT = 22;
	private static final int TOP = 32;
	private static final int BOTTOM_MARGIN = 36;

	private final @Nullable Screen parent;
	private final DonutConfig draft;
	private final String accountName;
	/** Raw text of every text field, kept across re-inits (window resize). */
	private final Map<String, String> raw = new HashMap<>();
	private final Map<String, Predicate<String>> validators = new LinkedHashMap<>();
	private final List<Row> rows = new ArrayList<>();
	private double scroll;
	private int contentHeight;
	private Button saveButton;
	private boolean resetKeyall;
	private boolean resetPlaytime;
	private boolean regenerate;
	private Component status = Component.empty();

	private static final class Row {
		final Component label;
		final AbstractWidget widget;
		final boolean header;
		final Supplier<Component> extra;
		int y;

		Row(Component label, AbstractWidget widget, boolean header, Supplier<Component> extra) {
			this.label = label;
			this.widget = widget;
			this.header = header;
			this.extra = extra;
		}

		int height() {
			return header ? HEADER_HEIGHT : ROW_HEIGHT;
		}
	}

	public SettingsScreen(@Nullable Screen parent) {
		super(Component.translatable("screen.donutsp.settings"));
		this.parent = parent;
		this.draft = ConfigManager.copy(ConfigManager.get());
		Minecraft mc = Minecraft.getInstance();
		this.accountName = mc.getUser() != null ? mc.getUser().getName() : "Player";
	}

	// ------------------------------------------------------------------ layout

	@Override
	protected void init() {
		rows.clear();
		validators.clear();

		header("Profile");
		text("username", "Username", draft.username.isEmpty() ? accountName : draft.username, 16,
				FakePlayerGenerator::isValidUsername, v -> FakePlayerGenerator.isValidUsername(v) ? null : hint("3-16: A-Z 0-9 _"));
		money("money", "Money", draft.money);
		money("shards", "Shards", draft.shards);
		money("kills", "Kills", draft.kills);
		money("deaths", "Deaths", draft.deaths);
		text("team", "Team", draft.team, 24, v -> !v.isBlank(), null);
		toggle("Auto-count deaths", () -> draft.autoTrackDeaths, v -> draft.autoTrackDeaths = v);

		header("Playtime");
		toggle("Use real playtime", () -> draft.useRealPlaytime, v -> draft.useRealPlaytime = v);
		duration("playtimeOffset", "Offset (added)", draft.playtimeOffsetSeconds, true);
		duration("playtimeManual", "Manual value", draft.manualPlaytimeSeconds, true);
		button("Tracked: " + DurationFormat.playtime(draft.trackedPlaytimeTicks / 20), "Reset tracked playtime", () -> {
			resetPlaytime = true;
			setStatus("Tracked playtime will reset on Save.");
		});

		header("Region");
		EditBox[] pingBox = new EditBox[1];
		Button regionButton = Button.builder(regionLabel(), b -> {
			Region next = draft.regionEnum().next();
			draft.region = next.name();
			b.setMessage(regionLabel());
			if (pingBox[0] != null) {
				pingBox[0].setValue(String.valueOf(next.typicalPing()));
			}
		}).bounds(0, 0, WIDGET_WIDTH, 20).build();
		row("Region", regionButton, null);
		pingBox[0] = text("ping", "Fake ping (ms)", String.valueOf(draft.fakePing), 4, v -> intIn(v, 0, 9999), null);
		toggle("Ping jitter", () -> draft.pingJitter, v -> draft.pingJitter = v);

		header("Keyall");
		duration("keyall", "Duration", draft.keyallDurationSeconds, false);
		button("Left: " + DurationFormat.countdown(draft.keyallRemainingTicks / 20), "Reset Keyall", () -> {
			resetKeyall = true;
			setStatus("Keyall will restart on Save.");
		});

		header("Scoreboard");
		toggle("HUD", () -> draft.hud.enabled, v -> draft.hud.enabled = v);
		Button layout = Button.builder(layoutLabel(), b -> {
			draft.hud.oldLayout = !draft.hud.oldLayout;
			b.setMessage(layoutLabel());
		}).bounds(0, 0, WIDGET_WIDTH, 20).build();
		row("Layout", layout, null);
		toggle("Money line", () -> draft.hud.showMoney, v -> draft.hud.showMoney = v);
		toggle("Shards line", () -> draft.hud.showShards, v -> draft.hud.showShards = v);
		toggle("Kills line", () -> draft.hud.showKills, v -> draft.hud.showKills = v);
		toggle("Deaths line", () -> draft.hud.showDeaths, v -> draft.hud.showDeaths = v);
		toggle("Keyall line", () -> draft.hud.showKeyall, v -> draft.hud.showKeyall = v);
		toggle("Playtime line", () -> draft.hud.showPlaytime, v -> draft.hud.showPlaytime = v);
		toggle("Team line", () -> draft.hud.showTeam, v -> draft.hud.showTeam = v);
		toggle("Region footer", () -> draft.hud.showFooter, v -> draft.hud.showFooter = v);
		toggle("Texture icons", () -> draft.hud.textureIcons, v -> draft.hud.textureIcons = v);
		toggle("Align values", () -> draft.hud.alignValues, v -> draft.hud.alignValues = v);

		header("Leaderboard");
		text("fakeCount", "Fake players", String.valueOf(draft.leaderboard.fakePlayerCount), 4, v -> intIn(v, 0, 5000), null);
		button(null, "Regenerate", () -> {
			regenerate = true;
			setStatus("A new leaderboard will be generated on Save.");
		});
		toggle("Balance drift", () -> draft.leaderboard.drift, v -> draft.leaderboard.drift = v);
		toggle("Look up real skins", () -> draft.leaderboard.fetchFakeSkins, v -> draft.leaderboard.fetchFakeSkins = v);

		header("Random teleport");
		text("rtpWarmup", "Warmup (seconds)", String.valueOf(draft.rtp.warmupSeconds), 3, v -> intIn(v, 0, 60), null);
		text("rtpCooldown", "Cooldown (seconds)", String.valueOf(draft.rtp.cooldownSeconds), 5, v -> intIn(v, 0, 86400), null);

		header("Server feel");
		toggle("Username in chat/messages", () -> draft.polish.chatUsesUsername, v -> draft.polish.chatUsesUsername = v);
		toggle("Tab list header/footer", () -> draft.polish.tabList, v -> draft.polish.tabList = v);
		toggle("Welcome message", () -> draft.polish.welcomeMessage, v -> draft.polish.welcomeMessage = v);
		text("online", "Fake online count", String.valueOf(draft.polish.fakeOnlineBase), 7, v -> intIn(v, 1, 9_999_999), null);

		for (Row r : rows) {
			if (r.widget != null) {
				addRenderableWidget(r.widget);
			}
		}

		int bottomY = height - 28;
		saveButton = addRenderableWidget(Button.builder(Component.literal("Save"), b -> save())
				.bounds(width / 2 - 154, bottomY, 150, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> onClose())
				.bounds(width / 2 + 4, bottomY, 150, 20).build());

		contentHeight = 8;
		for (Row r : rows) {
			contentHeight += r.height();
		}
		clampScroll();
		layout();
		updateSaveButton();
	}

	private int left() {
		return width / 2 - PANEL_WIDTH / 2;
	}

	private int viewBottom() {
		return height - BOTTOM_MARGIN;
	}

	private void layout() {
		int y = TOP + 4 - (int) scroll;
		for (Row r : rows) {
			r.y = y;
			if (r.widget != null) {
				r.widget.setX(left() + LABEL_WIDTH);
				r.widget.setY(y + 2);
				r.widget.visible = y + 2 >= TOP && y + 22 <= viewBottom();
			}
			y += r.height();
		}
	}

	private void clampScroll() {
		int max = Math.max(0, contentHeight - (viewBottom() - TOP));
		scroll = Math.max(0, Math.min(max, scroll));
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		scroll -= scrollY * 20;
		clampScroll();
		layout();
		return true;
	}

	// ------------------------------------------------------------------ rows

	private void header(String title) {
		rows.add(new Row(Text.bold(title, Colors.SETTINGS_HEADER), null, true, null));
	}

	private void row(String label, AbstractWidget widget, Supplier<Component> extra) {
		rows.add(new Row(Component.literal(label), widget, false, extra));
	}

	private void toggle(String label, BooleanSupplier getter, Consumer<Boolean> setter) {
		Button b = Button.builder(onOff(getter.getAsBoolean()), btn -> {
			setter.accept(!getter.getAsBoolean());
			btn.setMessage(onOff(getter.getAsBoolean()));
		}).bounds(0, 0, WIDGET_WIDTH, 20).build();
		row(label, b, null);
	}

	private void button(String label, String text, Runnable action) {
		Button b = Button.builder(Component.literal(text), btn -> action.run()).bounds(0, 0, WIDGET_WIDTH, 20).build();
		rows.add(new Row(label == null ? Component.empty() : Text.c(label, Colors.MUTED), b, false, null));
	}

	private EditBox text(String key, String label, String initial, int maxLength, Predicate<String> valid,
						 @Nullable Function<String, Component> preview) {
		raw.putIfAbsent(key, initial);
		validators.put(key, valid);
		EditBox box = new EditBox(font, 0, 0, WIDGET_WIDTH, 20, Component.literal(label));
		box.setMaxLength(maxLength);
		box.setValue(raw.get(key));
		box.setResponder(v -> {
			raw.put(key, v);
			box.setTextColor(valid.test(v) ? 0xFFE0E0E0 : 0xFF000000 | Colors.SETTINGS_INVALID);
			updateSaveButton();
		});
		box.setTextColor(valid.test(raw.get(key)) ? 0xFFE0E0E0 : 0xFF000000 | Colors.SETTINGS_INVALID);
		row(label, box, preview == null ? null : () -> preview.apply(raw.getOrDefault(key, "")));
		return box;
	}

	private void money(String key, String label, double value) {
		text(key, label, plain(value), 24, v -> {
			Double d = DonutFormat.parse(v);
			return d != null && d >= 0;
		}, v -> {
			Double d = DonutFormat.parse(v);
			if (d == null || d < 0) {
				return hint("invalid");
			}
			return Text.c(key.equals("money") ? DonutFormat.money(d) : DonutFormat.compact(d), Colors.SETTINGS_PREVIEW);
		});
	}

	private void duration(String key, String label, long seconds, boolean allowZero) {
		text(key, label, DurationFormat.toInput(seconds), 32, v -> {
			long s = DurationFormat.parse(v);
			return allowZero ? s >= 0 : s > 0;
		}, v -> {
			long s = DurationFormat.parse(v);
			return s < 0 ? hint("e.g. 2d 4h 30m") : Text.c(DurationFormat.playtime(s), Colors.SETTINGS_PREVIEW);
		});
	}

	// ------------------------------------------------------------------ render

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		int left = left();
		g.fill(left - 8, TOP, left + PANEL_WIDTH + 8, viewBottom(), 0xB0101010);
		g.drawCenteredString(font, Text.empty().append(Text.title()).append(Text.c("  Singleplayer settings", Colors.TEXT)), width / 2, 12, -1);

		g.enableScissor(left - 8, TOP, left + PANEL_WIDTH + 8, viewBottom());
		for (Row r : rows) {
			if (r.y + r.height() < TOP || r.y > viewBottom()) {
				continue;
			}
			if (r.header) {
				g.drawString(font, r.label, left, r.y + 8, -1, true);
				g.fill(left, r.y + 18, left + PANEL_WIDTH, r.y + 19, 0x60FFFFFF);
			} else {
				g.drawString(font, r.label, left, r.y + 8, 0xFF000000 | Colors.SETTINGS_LABEL, false);
				if (r.extra != null) {
					Component extra = r.extra.get();
					if (extra != null) {
						int x = left + LABEL_WIDTH - 6 - font.width(extra);
						g.drawString(font, extra, Math.max(x, left + font.width(r.label) + 6), r.y + 8, -1, false);
					}
				}
			}
		}
		g.disableScissor();

		int max = Math.max(0, contentHeight - (viewBottom() - TOP));
		if (max > 0) {
			int track = viewBottom() - TOP;
			int bar = Math.max(20, track * track / contentHeight);
			int barY = TOP + (int) ((track - bar) * (scroll / max));
			g.fill(left + PANEL_WIDTH + 4, barY, left + PANEL_WIDTH + 7, barY + bar, 0xFF808080);
		}

		if (!status.getString().isEmpty()) {
			g.drawCenteredString(font, status, width / 2, viewBottom() + 1, -1);
		}
		super.render(g, mouseX, mouseY, partialTick);
	}

	// ------------------------------------------------------------------ save

	private void updateSaveButton() {
		if (saveButton == null) {
			return;
		}
		boolean ok = true;
		for (Map.Entry<String, Predicate<String>> e : validators.entrySet()) {
			if (!e.getValue().test(raw.getOrDefault(e.getKey(), ""))) {
				ok = false;
				break;
			}
		}
		saveButton.active = ok;
	}

	private void save() {
		for (Map.Entry<String, Predicate<String>> e : validators.entrySet()) {
			if (!e.getValue().test(raw.getOrDefault(e.getKey(), ""))) {
				setStatus("Fix the red fields first.");
				return;
			}
		}
		DonutConfig live = ConfigManager.get();
		String name = raw.get("username").trim();
		draft.username = name.equals(accountName) ? "" : name;
		draft.money = DonutFormat.parse(raw.get("money"));
		draft.shards = (long) (double) DonutFormat.parse(raw.get("shards"));
		draft.kills = (long) (double) DonutFormat.parse(raw.get("kills"));
		draft.deaths = (long) (double) DonutFormat.parse(raw.get("deaths"));
		draft.team = raw.get("team").trim();
		draft.playtimeOffsetSeconds = DurationFormat.parse(raw.get("playtimeOffset"));
		draft.manualPlaytimeSeconds = DurationFormat.parse(raw.get("playtimeManual"));
		draft.fakePing = Integer.parseInt(raw.get("ping").trim());
		long keyallSeconds = DurationFormat.parse(raw.get("keyall"));
		int fakeCount = Integer.parseInt(raw.get("fakeCount").trim());
		draft.rtp.warmupSeconds = Integer.parseInt(raw.get("rtpWarmup").trim());
		draft.rtp.cooldownSeconds = Integer.parseInt(raw.get("rtpCooldown").trim());
		draft.polish.fakeOnlineBase = Integer.parseInt(raw.get("online").trim());

		// Values that kept changing on the server while this screen was open.
		draft.trackedPlaytimeTicks = resetPlaytime ? 0 : live.trackedPlaytimeTicks;
		boolean durationChanged = keyallSeconds != live.keyallDurationSeconds;
		draft.keyallDurationSeconds = keyallSeconds;
		draft.keyallRemainingTicks = resetKeyall || durationChanged ? keyallSeconds * 20
				: Math.min(live.keyallRemainingTicks, keyallSeconds * 20);
		if (regenerate || fakeCount != live.leaderboard.fakePlayerCount) {
			draft.leaderboard.fakePlayerCount = fakeCount;
			long seed = regenerate ? new Random().nextLong() : live.leaderboard.seed;
			FakePlayerGenerator.regenerate(draft, seed);
		} else {
			draft.leaderboard.fakePlayers = live.leaderboard.fakePlayers;
		}

		ConfigManager.replace(draft);
		minecraft.setScreen(parent);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}

	// ------------------------------------------------------------------ helpers

	private void setStatus(String text) {
		status = Text.c(text, Colors.WARNING);
	}

	private Component regionLabel() {
		return Component.literal(draft.regionEnum().displayName());
	}

	private Component layoutLabel() {
		return Component.literal(draft.hud.oldLayout ? "Old layout (labels, all lines)" : "New layout (like the server)");
	}

	private static Component onOff(boolean on) {
		return on ? Text.c("ON", Colors.SUCCESS) : Text.c("OFF", Colors.ERROR);
	}

	private static Component hint(String text) {
		return Text.c(text, Colors.SETTINGS_INVALID);
	}

	private static boolean intIn(String v, int min, int max) {
		try {
			int i = Integer.parseInt(v.trim());
			return i >= min && i <= max;
		} catch (NumberFormatException e) {
			return false;
		}
	}

	private static String plain(double value) {
		return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
	}
}
