package com.donutsp.gui;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * A chest menu that behaves like a server-plugin GUI: every click is intercepted on the server and
 * nothing ever moves. Because {@link #clicked} never calls super, items can't be picked up,
 * shift-clicked, dragged, dropped (Q), hotbar/offhand-swapped or double-click collected. The vanilla
 * packet handler notices the client's prediction differs from the server and re-syncs the slots.
 */
public class LockedChestMenu extends ChestMenu {
	@FunctionalInterface
	public interface ClickHandler {
		void onClick(ServerPlayer player, int slot, int button, ClickType type);
	}

	private final ClickHandler handler;
	private final int containerSize;

	public LockedChestMenu(int containerId, Inventory playerInventory, int rows, ItemStack[] items, ClickHandler handler) {
		super(menuType(rows), containerId, playerInventory, fill(rows, items), rows);
		this.handler = handler;
		this.containerSize = rows * 9;
	}

	private static MenuType<?> menuType(int rows) {
		return switch (rows) {
			case 1 -> MenuType.GENERIC_9x1;
			case 2 -> MenuType.GENERIC_9x2;
			case 3 -> MenuType.GENERIC_9x3;
			case 4 -> MenuType.GENERIC_9x4;
			case 5 -> MenuType.GENERIC_9x5;
			default -> MenuType.GENERIC_9x6;
		};
	}

	private static Container fill(int rows, ItemStack[] items) {
		SimpleContainer container = new SimpleContainer(rows * 9);
		for (int i = 0; i < Math.min(items.length, rows * 9); i++) {
			if (items[i] != null) {
				container.setItem(i, items[i]);
			}
		}
		return container;
	}

	@Override
	public void clicked(int slotId, int button, ClickType clickType, Player player) {
		// Never call super: nothing may move. Only plain left/right clicks on menu slots do something.
		if (slotId >= 0 && slotId < containerSize && clickType == ClickType.PICKUP
				&& player instanceof ServerPlayer serverPlayer && handler != null) {
			handler.onClick(serverPlayer, slotId, button, clickType);
		}
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
		return false;
	}

	@Override
	public boolean canDragTo(Slot slot) {
		return false;
	}

	@Override
	public boolean stillValid(Player player) {
		return true;
	}
}
