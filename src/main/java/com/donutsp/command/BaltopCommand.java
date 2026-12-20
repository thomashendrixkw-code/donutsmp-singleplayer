package com.donutsp.command;

import com.donutsp.gui.BaltopMenu;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

/** /baltop [page] opens the leaderboard chest. */
public final class BaltopCommand {
	private BaltopCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("baltop")
				.executes(ctx -> {
					BaltopMenu.open(ctx.getSource().getPlayerOrException(), 0);
					return 1;
				})
				.then(Commands.argument("page", IntegerArgumentType.integer(1)).executes(ctx -> {
					BaltopMenu.open(ctx.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(ctx, "page") - 1);
					return 1;
				})));
	}
}
