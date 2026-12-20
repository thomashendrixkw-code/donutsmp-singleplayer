package com.donutsp.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DonutFormatTest {
	@Test
	void belowThousandIsShownAsIs() {
		assertEquals("$0", DonutFormat.money(0));
		assertEquals("$7", DonutFormat.money(7));
		assertEquals("$999", DonutFormat.money(999));
		assertEquals("$12.5", DonutFormat.money(12.5));
	}

	@Test
	void suffixesWithOneDecimalTruncated() {
		assertEquals("$1K", DonutFormat.money(1000));
		assertEquals("$1.2K", DonutFormat.money(1250));
		assertEquals("$1.9K", DonutFormat.money(1999));
		assertEquals("$999.9K", DonutFormat.money(999_999));
		assertEquals("$1M", DonutFormat.money(1_000_000));
		assertEquals("$2.3M", DonutFormat.money(2_300_000));
		assertEquals("$15.3M", DonutFormat.money(15_300_000));
		assertEquals("$2B", DonutFormat.money(2_000_000_000));
		assertEquals("$12.5B", DonutFormat.money(12_500_000_000d));
		assertEquals("$3.2T", DonutFormat.money(3.2e12));
	}

	@Test
	void negativeValues() {
		assertEquals("-$45.6K", DonutFormat.money(-45_600));
	}

	@Test
	void parsesShorthand() {
		assertEquals(1500, DonutFormat.parse("1500"));
		assertEquals(1500, DonutFormat.parse("1,500"));
		assertEquals(1500, DonutFormat.parse("1.5K"));
		assertEquals(20_000_000, DonutFormat.parse("20M"));
		assertEquals(3_200_000_000d, DonutFormat.parse("3.2B"));
		assertEquals(1e12, DonutFormat.parse("1T"));
		assertEquals(12_500_000_000d, DonutFormat.parse("$12.5b"));
		assertNull(DonutFormat.parse("abc"));
		assertNull(DonutFormat.parse("1.2.3K"));
		assertNull(DonutFormat.parse(""));
	}

	@Test
	void durations() {
		assertEquals("2d 4h", DurationFormat.playtime(2 * 86400 + 4 * 3600 + 59));
		assertEquals("3h 20m", DurationFormat.playtime(3 * 3600 + 20 * 60));
		assertEquals("47m 13s", DurationFormat.countdown(47 * 60 + 13));
		assertEquals(3600, DurationFormat.parse("1h"));
		assertEquals(90 * 60, DurationFormat.parse("90"));
		assertEquals(2 * 86400 + 4 * 3600 + 30 * 60, DurationFormat.parse("2d 4h 30m"));
		assertEquals(-1, DurationFormat.parse("soon"));
		assertEquals("1h 2m 5s", DurationFormat.toInput(3725));
	}

	@Test
	void smallCaps() {
		assertEquals("ʀᴀɴᴅᴏᴍ ᴛᴇʟᴇᴘᴏʀᴛ", SmallCaps.of("Random Teleport"));
	}
}
