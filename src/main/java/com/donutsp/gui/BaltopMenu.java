package com.donutsp.gui;

import com.donutsp.common.Colors;
import com.donutsp.common.DonutFormat;
import com.donutsp.common.Profile;
import com.donutsp.common.Text;
import com.donutsp.config.ConfigManager;
import com.donutsp.leaderboard.Leaderboard;
import com.mojang.authlib.GameProfile;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;

import java.util.ArrayList;
import java.util.List;

/**
 * /baltop: 6-row chest, slots 0-44 = 45 heads ranked by balance (#1 top-left), bottom row =
 * previous page / page info / next page. Pages update in place (no flicker, cursor stays).
 */
public final class BaltopMenu {
	public static final Item FILLER = Items.BLACK_STAINED_GLASS_PANE;
	public static final int SLOT_PREV = 45;
	public static final int SLOT_INFO = 49;
	public static final int SLOT_NEXT = 53;

	private BaltopMenu() {
	}

	public static void open(ServerPlayer player, int requestedPage) {
		int[] page = {requestedPage};
		ItemStack[] items = buildPage(player, page);
		Component title = Component.literal("ʙᴀʟᴀɴᴄᴇ ᴛᴏᴘ");
		player.openMenu(new SimpleMenuProvider((id, inv, p) -> {
			LockedChestMenu[] self = new LockedChestMenu[1];
			self[0] = new LockedChestMenu(id, inv, 6, items, (sp, slot, button, type) -> {
				int before = page[0];
				if (slot == SLOT_PREV) {
					page[0]--;
				} else if (slot == SLOT_NEXT) {
					page[0]++;
				} else {
					return;
				}
				ItemStack[] next = buildPage(sp, page);
				if (page[0] != before) {
					RtpMenus.click(sp);
					Container c = self[0].getContainer();
					for (int i = 0; i < next.length; i++) {
						c.setItem(i, next[i]);
					}
					self[0].broadcastChanges();
				}
			});
			return self[0];
		}, title));
	}

	/** Builds the 54 items of a page; clamps {@code page[0]} into range. */
	private static ItemStack[] buildPage(ServerPlayer viewer, int[] page) {
		String selfName = Profile.username(viewer);
		List<Leaderboard.Entry> ranked = Leaderboard.ranked(selfName);
		int pages = Leaderboard.pageCount(ranked.size());
		page[0] = Math.max(0, Math.min(pages - 1, page[0]));
		int selfRank = 0;
		for (Leaderboard.Entry e : ranked) {
			if (e.self()) {
				selfRank = e.rank();
				break;
			}
		}

		ItemStack[] items = new ItemStack[54];
		for (int i = 0; i < 54; i++) {
			items[i] = i < 45 ? ItemStack.EMPTY : MenuItems.filler(FILLER);
		}
		boolean lookups = ConfigManager.get().leaderboard.fetchFakeSkins;
		int start = page[0] * Leaderboard.PAGE_SIZE;
		for (int i = 0; i < Leaderboard.PAGE_SIZE && start + i < ranked.size(); i++) {
			Leaderboard.Entry e = ranked.get(start + i);
			Component name = Text.empty()
					.append(Text.c("#" + e.rank() + " ", Colors.BALTOP_RANK))
					.append(Text.c(e.name(), e.self() ? Colors.BALTOP_SELF : Colors.BALTOP_NAME));
			List<Component> lore = new ArrayList<>();
			lore.add(Text.c(DonutFormat.money(e.balance()), Colors.BALTOP_BALANCE));
			if (e.self()) {
				lore.add(Text.c("(You)", Colors.BALTOP_SELF));
			}
			ResolvableProfile profile;
			if (e.self()) {
				profile = ownProfile(viewer);
			} else if (lookups) {
				profile = ResolvableProfile.createUnresolved(e.name());
			} else {
				profile = null; // plain player head = default Steve skin, no network
			}
			items[i] = MenuItems.head(name, lore, profile);
		}

		if (page[0] > 0) {
			items[SLOT_PREV] = MenuItems.named(Items.ARROW, Text.smallCaps("Previous page", Colors.BALTOP_NAV).withStyle(s -> s.withBold(true)),
					List.of(Text.c("Go to page " + page[0], Colors.LORE)));
		}
		if (page[0] < pages - 1) {
			items[SLOT_NEXT] = MenuItems.named(Items.ARROW, Text.smallCaps("Next page", Colors.BALTOP_NAV).withStyle(s -> s.withBold(true)),
					List.of(Text.c("Go to page " + (page[0] + 2), Colors.LORE)));
		}
		items[SLOT_INFO] = MenuItems.named(Items.BOOK,
				Text.smallCaps("Page " + (page[0] + 1) + "/" + pages, Colors.BALTOP_NAV).withStyle(s -> s.withBold(true)),
				List.of(Text.empty(),
						Text.empty().append(Text.c("Your rank: ", Colors.LORE)).append(Text.c("#" + selfRank, Colors.BALTOP_RANK)),
						Text.empty().append(Text.c("Your balance: ", Colors.LORE))
								.append(Text.c(DonutFormat.money(ConfigManager.get().money), Colors.BALTOP_BALANCE)),
						Text.empty().append(Text.c("Players: ", Colors.LORE)).append(Text.c(DonutFormat.grouped(ranked.size()), Colors.LORE_HIGHLIGHT))));
		return items;
	}

	/** Your own skin: use the server's copy of your profile if it carries textures, else let the client resolve it by UUID. */
	private static ResolvableProfile ownProfile(ServerPlayer player) {
		GameProfile gp = player.getGameProfile();
		if (gp.properties() != null && gp.properties().containsKey("textures")) {
			return ResolvableProfile.createResolved(gp);
		}
		return ResolvableProfile.createUnresolved(gp.id());
	}
}
