package com.donutsp.command;

import com.donutsp.config.ConfigManager;
import com.donutsp.gui.RtpMenus;
import com.donutsp.rtp.RtpDimension;
import com.donutsp.rtp.RtpManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

/** /rtp (menu) and /rtp overworld|nether|end (direct). No permission requirement = level 0. */
public final class RtpCommand {
	private RtpCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("rtp").executes(ctx -> {
			ServerPlayer player = ctx.getSource().getPlayerOrException();
			RtpMenus.openMain(player);
			return 1;
		});
		for (RtpDimension dim : RtpDimension.values()) {
			root.then(Commands.literal(dim.name().toLowerCase()).executes(ctx -> {
				ServerPlayer player = ctx.getSource().getPlayerOrException();
				RtpManager.start(player, dim, dim == RtpDimension.OVERWORLD ? ConfigManager.get().regionEnum() : null);
				return 1;
			}));
		}
		dispatcher.register(root);
	}
}
