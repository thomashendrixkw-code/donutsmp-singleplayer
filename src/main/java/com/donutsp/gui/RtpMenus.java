package com.donutsp.gui;

import com.donutsp.common.Colors;
import com.donutsp.common.DonutFormat;
import com.donutsp.common.Region;
import com.donutsp.common.ServerTicker;
import com.donutsp.common.Sounds;
import com.donutsp.common.Text;
import com.donutsp.config.ConfigManager;
import com.donutsp.config.DonutConfig;
import com.donutsp.rtp.RtpDimension;
import com.donutsp.rtp.RtpManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The /rtp main menu (3 rows) and the overworld region sub-menu (3 rows). */
public final class RtpMenus {
	public static final Item FILLER = Items.GRAY_STAINED_GLASS_PANE;
	public static final int SLOT_OVERWORLD = 11;
	public static final int SLOT_NETHER = 13;
	public static final int SLOT_END = 15;
	public static final int[] REGION_SLOTS = {10, 11, 12, 14, 15, 16};
	public static final int SLOT_BACK = 22;

	private RtpMenus() {
	}

	public static void openMain(ServerPlayer player) {
		DonutConfig.Rtp cfg = ConfigManager.get().rtp;
		ItemStack[] items = filled(27);
		items[SLOT_OVERWORLD] = dimensionItem(Items.GRASS_BLOCK, RtpDimension.OVERWORLD, cfg, "ᴄʟɪᴄᴋ ᴛᴏ ᴄʜᴏᴏꜱᴇ ᴀ ʀᴇɢɪᴏɴ",
				"Region: " + ConfigManager.get().regionEnum().displayName());
		items[SLOT_NETHER] = dimensionItem(Items.NETHERRACK, RtpDimension.NETHER, cfg, "ᴄʟɪᴄᴋ ᴛᴏ ᴛᴇʟᴇᴘᴏʀᴛ", null);
		items[SLOT_END] = dimensionItem(Items.END_STONE, RtpDimension.END, cfg, "ᴄʟɪᴄᴋ ᴛᴏ ᴛᴇʟᴇᴘᴏʀᴛ", null);

		Component title = Component.literal("ʀᴀɴᴅᴏᴍ ᴛᴇʟᴇᴘᴏʀᴛ");
		player.openMenu(new SimpleMenuProvider((id, inv, p) -> new LockedChestMenu(id, inv, 3, items, (sp, slot, button, type) -> {
			switch (slot) {
				case SLOT_OVERWORLD -> {
					click(sp);
					ServerTicker.schedule(1, () -> openRegions(sp));
				}
				case SLOT_NETHER -> {
					click(sp);
					ServerTicker.schedule(1, () -> {
						sp.closeContainer();
						RtpManager.start(sp, RtpDimension.NETHER, null);
					});
				}
				case SLOT_END -> {
					click(sp);
					ServerTicker.schedule(1, () -> {
						sp.closeContainer();
						RtpManager.start(sp, RtpDimension.END, null);
					});
				}
				default -> {
				}
			}
		}), title));
	}

	public static void openRegions(ServerPlayer player) {
		ItemStack[] items = filled(27);
		Region current = ConfigManager.get().regionEnum();
		Region[] regions = Region.values();
		Item[] icons = {Items.BLUE_CONCRETE, Items.LIGHT_BLUE_CONCRETE, Items.RED_CONCRETE,
				Items.ORANGE_CONCRETE, Items.YELLOW_CONCRETE, Items.LIME_CONCRETE};
		for (int i = 0; i < regions.length && i < REGION_SLOTS.length; i++) {
			Region r = regions[i];
			boolean selected = r == current;
			List<Component> lore = new ArrayList<>();
			lore.add(Text.empty());
			lore.add(Text.empty().append(Text.c("Ping: ", Colors.LORE)).append(Text.c("~" + r.typicalPing() + "ms", Colors.LORE_HIGHLIGHT)));
			lore.add(Text.empty().append(Text.c("Status: ", Colors.LORE)).append(Text.c("Online", Colors.SUCCESS)));
			lore.add(Text.empty());
			lore.add(selected ? Text.c("ꜱᴇʟᴇᴄᴛᴇᴅ • ᴄʟɪᴄᴋ ᴛᴏ ᴛᴇʟᴇᴘᴏʀᴛ", Colors.RTP_REGION_SELECTED)
					: Text.c("ᴄʟɪᴄᴋ ᴛᴏ ᴛᴇʟᴇᴘᴏʀᴛ", Colors.CLICK_HINT));
			ItemStack stack = MenuItems.named(icons[i], Text.smallCaps(r.displayName(), selected ? Colors.RTP_REGION_SELECTED : Colors.RTP_REGION)
					.withStyle(s -> s.withBold(true)), lore);
			items[REGION_SLOTS[i]] = selected ? MenuItems.glint(stack) : stack;
		}
		items[SLOT_BACK] = MenuItems.named(Items.ARROW, Text.smallCaps("Back", Colors.LORE_HIGHLIGHT).withStyle(s -> s.withBold(true)),
				List.of(Text.c("Return to the main menu", Colors.LORE)));

		Component title = Component.literal("ꜱᴇʟᴇᴄᴛ ᴀ ʀᴇɢɪᴏɴ");
		player.openMenu(new SimpleMenuProvider((id, inv, p) -> new LockedChestMenu(id, inv, 3, items, (sp, slot, button, type) -> {
			if (slot == SLOT_BACK) {
				click(sp);
				ServerTicker.schedule(1, () -> openMain(sp));
				return;
			}
			for (int i = 0; i < REGION_SLOTS.length && i < regions.length; i++) {
				if (REGION_SLOTS[i] == slot) {
					click(sp);
					Region chosen = regions[i];
					ServerTicker.schedule(1, () -> {
						sp.closeContainer();
						RtpManager.start(sp, RtpDimension.OVERWORLD, chosen);
					});
					return;
				}
			}
		}), title));
	}

	private static ItemStack dimensionItem(Item icon, RtpDimension dim, DonutConfig.Rtp cfg, String hint, String extra) {
		List<Component> lore = new ArrayList<>();
		lore.add(Text.empty());
		lore.add(Text.c("Teleport to a random location", Colors.LORE));
		lore.add(Text.c("in the " + dim.displayName().toLowerCase() + ".", Colors.LORE));
		lore.add(Text.empty());
		lore.add(Text.empty().append(Text.c("Radius: ", Colors.LORE))
				.append(Text.c(DonutFormat.compact(dim.minRadius(cfg)) + " - " + DonutFormat.compact(dim.maxRadius(cfg)) + " blocks", Colors.LORE_HIGHLIGHT)));
		if (extra != null) {
			int colon = extra.indexOf(':');
			lore.add(Text.empty().append(Text.c(extra.substring(0, colon + 1) + " ", Colors.LORE))
					.append(Text.c(extra.substring(colon + 1).trim(), Colors.LORE_HIGHLIGHT)));
		}
		lore.add(Text.empty());
		lore.add(Text.c(hint, Colors.CLICK_HINT));
		return MenuItems.named(icon, Text.smallCaps(dim.displayName(), dim.color()).withStyle(s -> s.withBold(true)), lore);
	}

	static ItemStack[] filled(int size) {
		ItemStack[] items = new ItemStack[size];
		Arrays.setAll(items, i -> MenuItems.filler(FILLER));
		return items;
	}

	static void click(ServerPlayer player) {
		Sounds.play(player, SoundEvents.UI_BUTTON_CLICK, 0.6f, 1f);
	}
}
