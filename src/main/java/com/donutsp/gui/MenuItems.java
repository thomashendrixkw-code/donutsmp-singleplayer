package com.donutsp.gui;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.component.TooltipDisplay;
import it.unimi.dsi.fastutil.objects.ReferenceLinkedOpenHashSet;

import java.util.List;

/** Builds display-only item stacks (custom name + lore) for the server-side menus. */
public final class MenuItems {
	private MenuItems() {
	}

	public static ItemStack named(Item item, Component name, List<Component> lore) {
		ItemStack stack = new ItemStack(item);
		stack.set(DataComponents.CUSTOM_NAME, name);
		if (!lore.isEmpty()) {
			stack.set(DataComponents.LORE, new ItemLore(lore));
		}
		return stack;
	}

	/** Stained glass pane with an empty name and no tooltip at all. */
	public static ItemStack filler(Item pane) {
		ItemStack stack = new ItemStack(pane);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal(" "));
		stack.set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, new ReferenceLinkedOpenHashSet<>()));
		return stack;
	}

	public static ItemStack head(Component name, List<Component> lore, ResolvableProfile profile) {
		ItemStack stack = named(Items.PLAYER_HEAD, name, lore);
		if (profile != null) {
			stack.set(DataComponents.PROFILE, profile);
		}
		return stack;
	}

	public static ItemStack glint(ItemStack stack) {
		stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		return stack;
	}
}
