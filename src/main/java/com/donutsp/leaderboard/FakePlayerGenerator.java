package com.donutsp.leaderboard;

import com.donutsp.config.DonutConfig;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/**
 * Generates realistic Minecraft-style usernames (3-16 chars, letters/digits/underscore) with a
 * heavy-tailed (power-law) balance distribution: #1 is tens of billions, the last few millions.
 * Uses a fixed seed so the same seed always gives the same list.
 */
public final class FakePlayerGenerator {
	private static final String[] PREFIXES = {
			"Dark", "Shadow", "Ice", "Fire", "Night", "Sky", "Storm", "Frost", "Blaze", "Void", "Ender", "Nether",
			"Crystal", "Ghost", "Silent", "Lucky", "Toxic", "Golden", "Iron", "Diamond", "Emerald", "Ruby", "Pixel",
			"Cyber", "Neon", "Turbo", "Hyper", "Mega", "Ultra", "Super", "Epic", "Mr", "Its", "The", "xX", "Not",
			"Baby", "Big", "Lil", "King", "Queen", "Lord", "Sir", "Captain", "Agent", "Doctor", "Pro", "Noob",
			"Sweaty", "Cozy", "Sleepy", "Angry", "Happy", "Salty", "Spicy", "Crispy", "Fuzzy", "Wild", "Swift",
			"Rapid", "Sneaky", "Mystic", "Cosmic", "Lunar", "Solar", "Arctic", "Donut", "Cookie", "Honey", "Mango"
	};
	private static final String[] NOUNS = {
			"Wolf", "Fox", "Dragon", "Tiger", "Panda", "Creeper", "Zombie", "Slayer", "Hunter", "Knight", "Ninja",
			"Wizard", "Gamer", "Player", "Miner", "Builder", "Warrior", "Sniper", "Reaper", "Phantom", "Viper",
			"Falcon", "Hawk", "Raven", "Bear", "Shark", "Cat", "Kitty", "Bunny", "Duck", "Goat", "Penguin", "Llama",
			"Axolotl", "Blade", "Sword", "Bow", "Pickaxe", "Totem", "Pearl", "Elytra", "Beacon", "Golem", "Witch",
			"Pigman", "Strider", "Wither", "Warden", "Steve", "Alex", "Legend", "Boss", "Chief", "God", "Demon",
			"Angel", "Spirit", "Storm", "Flame", "Frost", "Byte", "Glitch", "Lag", "Clutch", "Combo", "Crit",
			"PvP", "Grinder", "Trader", "Farmer", "Banker", "Tycoon", "Whale", "Sweat", "Toast", "Waffle"
	};
	private static final String[] SYLLABLES = {
			"ka", "ri", "to", "mi", "ze", "lo", "va", "nu", "shi", "ra", "ko", "xi", "ly", "ne", "zu", "ta", "jo",
			"vy", "qu", "el", "an", "or", "is", "ex", "ul", "ar", "en", "os", "ix", "yn", "ry", "de", "bo", "fa"
	};

	private FakePlayerGenerator() {
	}

	/** Replaces {@code config.leaderboard.fakePlayers} with a freshly generated list. */
	public static void regenerate(DonutConfig config, long seed) {
		config.leaderboard.seed = seed;
		config.leaderboard.fakePlayers = generate(seed, config.leaderboard.fakePlayerCount,
				config.leaderboard.topBalance, config.leaderboard.bottomBalance);
	}

	public static List<DonutConfig.FakePlayer> generate(long seed, int count, double top, double bottom) {
		Random random = new Random(seed);
		List<DonutConfig.FakePlayer> list = new ArrayList<>(count);
		Set<String> used = new HashSet<>();
		top = Math.max(top, 1000);
		bottom = Math.max(1, Math.min(bottom, top));
		// balance(rank) = top * rank^-alpha, alpha chosen so the last rank lands on "bottom".
		double alpha = count > 1 ? Math.log(top / bottom) / Math.log(count) : 0;
		for (int i = 0; i < count; i++) {
			String name;
			int guard = 0;
			do {
				name = randomName(random);
			} while (!used.add(name.toLowerCase(Locale.ROOT)) && ++guard < 50);
			double base = top * Math.pow(i + 1, -alpha);
			double noise = 1 + (random.nextDouble() - 0.5) * 0.3; // +-15%
			double balance = Math.floor(base * noise);
			list.add(new DonutConfig.FakePlayer(name, balance));
		}
		list.sort(Comparator.comparingDouble((DonutConfig.FakePlayer p) -> p.balance).reversed());
		return list;
	}

	static String randomName(Random r) {
		String name = switch (r.nextInt(9)) {
			case 0 -> pick(r, PREFIXES) + pick(r, NOUNS);
			case 1 -> pick(r, PREFIXES) + "_" + pick(r, NOUNS);
			case 2 -> pick(r, NOUNS) + r.nextInt(1000);
			case 3 -> pick(r, PREFIXES).toLowerCase(Locale.ROOT) + pick(r, NOUNS).toLowerCase(Locale.ROOT) + (r.nextBoolean() ? "" : String.valueOf(r.nextInt(100)));
			case 4 -> capitalize(syllables(r, 2 + r.nextInt(3))) + (r.nextBoolean() ? "" : String.valueOf(r.nextInt(10_000)));
			case 5 -> "xX" + pick(r, NOUNS) + pick(r, NOUNS) + "Xx";
			case 6 -> syllables(r, 2 + r.nextInt(2)) + "_" + syllables(r, 1 + r.nextInt(2));
			case 7 -> pick(r, NOUNS) + "_" + (2000 + r.nextInt(25));
			default -> capitalize(syllables(r, 3)) + pick(r, NOUNS);
		};
		name = name.replaceAll("[^A-Za-z0-9_]", "");
		if (name.length() > 16) {
			name = name.substring(0, 16);
		}
		while (name.length() < 3) {
			name = name + r.nextInt(10);
		}
		return name;
	}

	private static String syllables(Random r, int n) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < n; i++) {
			sb.append(pick(r, SYLLABLES));
		}
		return sb.toString();
	}

	private static String capitalize(String s) {
		return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
	}

	private static String pick(Random r, String[] values) {
		return values[r.nextInt(values.length)];
	}

	public static boolean isValidUsername(String name) {
		return name != null && name.matches("[A-Za-z0-9_]{3,16}");
	}
}
