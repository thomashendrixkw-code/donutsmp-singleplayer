package com.donutsp.common;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Small helpers to build coloured {@link Component}s without italics. */
public final class Text {
	private Text() {
	}

	public static MutableComponent c(String text, int rgb) {
		return Component.literal(text).withStyle(s -> s.withColor(rgb).withItalic(false));
	}

	public static MutableComponent bold(String text, int rgb) {
		return Component.literal(text).withStyle(s -> s.withColor(rgb).withItalic(false).withBold(true));
	}

	/** Per-letter gradient, e.g. the "DONUT SMP" title. */
	public static MutableComponent gradient(String text, int from, int to, boolean bold) {
		MutableComponent out = Component.empty().withStyle(s -> s.withItalic(false));
		int letters = 0;
		for (char ch : text.toCharArray()) {
			if (ch != ' ') letters++;
		}
		int i = 0;
		for (char ch : text.toCharArray()) {
			float t = letters <= 1 ? 0 : (float) i / (letters - 1);
			int color = Colors.lerp(from, to, t);
			out.append(Component.literal(String.valueOf(ch)).withStyle(s -> s.withColor(color).withBold(bold).withItalic(false)));
			if (ch != ' ') i++;
		}
		return out;
	}

	public static MutableComponent title() {
		return gradient("DONUT SMP", Colors.TITLE_GRADIENT_START, Colors.TITLE_GRADIENT_END, true);
	}

	public static MutableComponent smallCaps(String text, int rgb) {
		return c(SmallCaps.of(text), rgb);
	}

	public static MutableComponent empty() {
		return Component.empty().withStyle(s -> s.withItalic(false));
	}
}
