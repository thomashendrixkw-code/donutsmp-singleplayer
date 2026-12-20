package com.donutsp.command;

import com.donutsp.common.Messages;
import com.donutsp.common.Profile;
import com.donutsp.config.ConfigManager;
import com.donutsp.config.DonutConfig;
import com.donutsp.leaderboard.Leaderboard;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.server.level.ServerPlayer;

/** /bal, /balance, /money [player]. */
public final class BalanceCommand {
	private BalanceCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		for (String alias : new String[]{"bal", "balance", "money"}) {
			dispatcher.register(Commands.literal(alias)
					.executes(ctx -> {
						ctx.getSource().sendSystemMessage(Messages.balance(null, ConfigManager.get().money, true));
						return 1;
					})
					.then(Commands.argument("player", StringArgumentType.word())
							.suggests((ctx, builder) -> {
								java.util.List<String> names = Leaderboard.fakeNames();
								ServerPlayer p = ctx.getSource().getPlayer();
								if (p != null) {
									names.add(Profile.username(p));
								}
								return SharedSuggestionProvider.suggest(names, builder);
							})
							.executes(ctx -> {
								String name = StringArgumentType.getString(ctx, "player");
								ServerPlayer p = ctx.getSource().getPlayer();
								if (p != null && (name.equalsIgnoreCase(Profile.username(p)) || name.equalsIgnoreCase(p.getGameProfile().name()))) {
									ctx.getSource().sendSystemMessage(Messages.balance(null, ConfigManager.get().money, true));
									return 1;
								}
								DonutConfig.FakePlayer fake = Leaderboard.find(name);
								if (fake == null) {
									ctx.getSource().sendSystemMessage(Messages.error("Player " + name + " has never joined."));
									return 0;
								}
								ctx.getSource().sendSystemMessage(Messages.balance(fake.name, fake.balance, false));
								return 1;
							})));
		}
	}
}
