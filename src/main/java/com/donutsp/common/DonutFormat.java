package com.donutsp.common;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/**
 * DonutSMP-style number formatting and parsing.
 *
 * <ul>
 *   <li>below 1,000: shown as is ({@code 999}, {@code 12.5})</li>
 *   <li>K / M / B / T suffix, at most one decimal, truncated (never rounded up), trailing ".0" removed:
 *       1,250 → 1.2K · 15,300,000 → 15.3M · 2,000,000,000 → 2B</li>
 * </ul>
 * Run {@link #main(String[])} for a quick demo; JUnit tests live in {@code src/test}.
 */
public final class DonutFormat {
	private static final String[] SUFFIXES = {"", "K", "M", "B", "T"};
	private static final BigDecimal THOUSAND = BigDecimal.valueOf(1000);

	private DonutFormat() {
	}

	/** Formats a value without currency sign, e.g. {@code 15300000 -> "15.3M"}. */
	public static String compact(double value) {
		if (Double.isNaN(value) || Double.isInfinite(value)) {
			return "0";
		}
		boolean negative = value < 0;
		// BigDecimal.valueOf goes through Double.toString, so 2300000.0 stays exactly 2300000.
		BigDecimal v = BigDecimal.valueOf(Math.abs(value));
		int index = 0;
		while (index < SUFFIXES.length - 1 && v.compareTo(THOUSAND) >= 0) {
			v = v.divide(THOUSAND);
			index++;
		}
		// Below 1000 keep up to 2 decimals ("as is"), above use max 1 decimal.
		int scale = index == 0 ? 2 : 1;
		v = v.setScale(scale, RoundingMode.DOWN).stripTrailingZeros();
		String text = v.toPlainString();
		if (text.equals("0") || v.signum() == 0) {
			negative = false;
			text = "0";
		}
		return (negative ? "-" : "") + text + SUFFIXES[index];
	}

	/** Formats money: {@code 12500000000 -> "$12.5B"}. */
	public static String money(double value) {
		String c = compact(value);
		return c.startsWith("-") ? "-$" + c.substring(1) : "$" + c;
	}

	/** Formats an integer count with thousands separators: {@code 24310 -> "24,310"}. */
	public static String grouped(long value) {
		return String.format(Locale.ROOT, "%,d", value);
	}

	/**
	 * Parses plain numbers or shorthand: {@code 1500, 1,500, 1.5K, 20m, $3.2B, 1T}.
	 *
	 * @return the value, or {@code null} if the text is not a valid amount
	 */
	public static Double parse(String raw) {
		if (raw == null) {
			return null;
		}
		String s = raw.trim().replace(",", "").replace("_", "").replace(" ", "");
		if (s.startsWith("$")) {
			s = s.substring(1);
		}
		if (s.isEmpty()) {
			return null;
		}
		double multiplier = 1;
		char last = Character.toUpperCase(s.charAt(s.length() - 1));
		switch (last) {
			case 'K' -> multiplier = 1e3;
			case 'M' -> multiplier = 1e6;
			case 'B' -> multiplier = 1e9;
			case 'T' -> multiplier = 1e12;
			default -> {
			}
		}
		if (multiplier != 1) {
			s = s.substring(0, s.length() - 1);
		}
		if (s.isEmpty() || !s.matches("-?\\d*\\.?\\d+|-?\\d+\\.")) {
			return null;
		}
		try {
			BigDecimal result = new BigDecimal(s).multiply(BigDecimal.valueOf(multiplier));
			double d = result.doubleValue();
			return Double.isFinite(d) ? d : null;
		} catch (NumberFormatException e) {
			return null;
		}
	}

	/** Demo: {@code java com.donutsp.common.DonutFormat}. */
	public static void main(String[] args) {
		double[] samples = {0, 7, 999, 999.99, 1000, 1250, 1999, 15_300, 999_999, 1_000_000, 2_300_000,
				15_300_000, 2_000_000_000, 12_500_000_000d, 3.2e12, -45_600};
		for (double d : samples) {
			System.out.printf(Locale.ROOT, "%,20.2f -> %s%n", d, money(d));
		}
		for (String s : new String[]{"1500", "1,500", "1.5K", "20M", "3.2B", "1T", "$12.5b", "abc", "1.2.3K"}) {
			System.out.printf(Locale.ROOT, "%10s -> %s%n", s, parse(s));
		}
	}
}
