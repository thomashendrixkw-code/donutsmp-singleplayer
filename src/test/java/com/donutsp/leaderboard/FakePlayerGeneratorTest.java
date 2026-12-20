package com.donutsp.leaderboard;

import com.donutsp.config.DonutConfig;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FakePlayerGeneratorTest {
	@Test
	void sameSeedSameList() {
		List<DonutConfig.FakePlayer> a = FakePlayerGenerator.generate(42, 200, 32e9, 3e6);
		List<DonutConfig.FakePlayer> b = FakePlayerGenerator.generate(42, 200, 32e9, 3e6);
		assertEquals(200, a.size());
		for (int i = 0; i < a.size(); i++) {
			assertEquals(a.get(i).name, b.get(i).name);
			assertEquals(a.get(i).balance, b.get(i).balance);
		}
	}

	@Test
	void validNamesAndHeavyTail() {
		List<DonutConfig.FakePlayer> list = FakePlayerGenerator.generate(20_240_601L, 200, 32e9, 3e6);
		for (DonutConfig.FakePlayer p : list) {
			assertTrue(FakePlayerGenerator.isValidUsername(p.name), p.name);
		}
		for (int i = 1; i < list.size(); i++) {
			assertTrue(list.get(i - 1).balance >= list.get(i).balance);
		}
		assertTrue(list.get(0).balance > 10e9, "top should be tens of billions");
		assertTrue(list.get(list.size() - 1).balance < 10e6, "bottom should be a few million");
	}
}
