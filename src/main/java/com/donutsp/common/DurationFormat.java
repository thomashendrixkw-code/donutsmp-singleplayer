package com.donutsp.common;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Formats and parses durations such as "2d 4h", "3h 20m", "47m 13s". */
public final class DurationFormat {
	private static final Pattern PART = Pattern.compile("(\\d+)\\s*([dhms])");

	private DurationFormat() {
	}

	/** Two most significant units: "2d 4h", "3h 20m", "47m 13s", "9s". Used for playtime. */
	public static String playtime(long totalSeconds) {
		long s = Math.max(0, totalSeconds);
		long days = s / 86400;
		long hours = (s % 86400) / 3600;
		long minutes = (s % 3600) / 60;
		long seconds = s % 60;
		if (days > 0) {
			return days + "d " + hours + "h";
		}
		if (hours > 0) {
			return hours + "h " + minutes + "m";
		}
		if (minutes > 0) {
			return minutes + "m " + seconds + "s";
		}
		return seconds + "s";
	}

	/** Countdown style used by Keyall: "1h 0m", "47m 13s", "5s". */
	public static String countdown(long totalSeconds) {
		return playtime(totalSeconds);
	}

	/** Compact input format for the settings screen: 3725 -> "1h 2m 5s", 0 -> "0s". */
	public static String toInput(long totalSeconds) {
		long s = Math.max(0, totalSeconds);
		StringBuilder sb = new StringBuilder();
		long d = s / 86400;
		long h = (s % 86400) / 3600;
		long m = (s % 3600) / 60;
		long sec = s % 60;
		if (d > 0) sb.append(d).append("d ");
		if (h > 0) sb.append(h).append("h ");
		if (m > 0) sb.append(m).append("m ");
		if (sec > 0 || sb.isEmpty()) sb.append(sec).append("s");
		return sb.toString().trim();
	}

	/**
	 * Parses "2d 4h 30m 10s", "90m", "1h" or a plain number (minutes).
	 *
	 * @return seconds, or -1 if invalid
	 */
	public static long parse(String raw) {
		if (raw == null) {
			return -1;
		}
		String s = raw.trim().toLowerCase(Locale.ROOT);
		if (s.isEmpty()) {
			return -1;
		}
		if (s.matches("\\d+")) {
			try {
				return Math.multiplyExact(Long.parseLong(s), 60L);
			} catch (ArithmeticException | NumberFormatException e) {
				return -1;
			}
		}
		Matcher m = PART.matcher(s);
		long total = 0;
		int consumed = 0;
		while (m.find()) {
			if (!s.substring(consumed, m.start()).isBlank()) {
				return -1;
			}
			long n;
			try {
				n = Long.parseLong(m.group(1));
			} catch (NumberFormatException e) {
				return -1;
			}
			long unit = switch (m.group(2)) {
				case "d" -> 86400;
				case "h" -> 3600;
				case "m" -> 60;
				default -> 1;
			};
			total += n * unit;
			consumed = m.end();
		}
		if (consumed == 0 || !s.substring(consumed).isBlank()) {
			return -1;
		}
		return total;
	}
}
