package com.donutsp.common;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** DonutSMP-style chat messages: plain white text with key words highlighted. */
public final class Messages {
	private Messages() {
	}

	/** Builds "white text <highlight> white text" by alternating segments: even = text, odd = highlight. */
	public static MutableComponent of(int highlight, String... parts) {
		MutableComponent out = Text.empty();
		for (int i = 0; i < parts.length; i++) {
			out.append(Text.c(parts[i], i % 2 == 0 ? Colors.TEXT : highlight));
		}
		return out;
	}

	public static MutableComponent info(String... parts) {
		return of(Colors.PRIMARY, parts);
	}

	public static MutableComponent error(String text) {
		return Text.c(text, Colors.ERROR);
	}

	public static MutableComponent balance(String who, double money, boolean self) {
		if (self) {
			return Text.empty().append(Text.c("You have ", Colors.TEXT)).append(Text.c(DonutFormat.money(money), Colors.MONEY));
		}
		return Text.empty().append(Text.c(who, Colors.PRIMARY)).append(Text.c(" has ", Colors.TEXT))
				.append(Text.c(DonutFormat.money(money), Colors.MONEY));
	}

	public static MutableComponent keyall(String duration) {
		return Text.empty()
				.append(Text.bold("KEYALL", Colors.KEYALL))
				.append(Text.c(" » ", Colors.MUTED))
				.append(Text.c("Everyone online has received ", Colors.TEXT))
				.append(Text.c("1x Common Key", Colors.SUCCESS))
				.append(Text.c("! Next keyall in ", Colors.TEXT))
				.append(Text.c(duration, Colors.KEYALL));
	}

	public static Component[] welcome(String name, String region, int online) {
		return new Component[]{
				Text.empty(),
				Text.empty().append(Text.c("Welcome to ", Colors.TEXT)).append(Text.title()).append(Text.c(", ", Colors.TEXT))
						.append(Text.c(name, Colors.PRIMARY)).append(Text.c("!", Colors.TEXT)),
				Text.empty().append(Text.c("You are connected to ", Colors.MUTED)).append(Text.c(region, Colors.SECONDARY))
						.append(Text.c(" with ", Colors.MUTED)).append(Text.c(DonutFormat.grouped(online), Colors.SUCCESS))
						.append(Text.c(" players online.", Colors.MUTED)),
				Text.empty().append(Text.c("Use ", Colors.MUTED)).append(Text.c("/rtp", Colors.PRIMARY))
						.append(Text.c(" to explore, ", Colors.MUTED)).append(Text.c("/baltop", Colors.PRIMARY))
						.append(Text.c(" to see the richest players.", Colors.MUTED)),
				Text.empty()
		};
	}
}
