package com.donutsp.common;

/** Converts text to the "small caps" Unicode letters DonutSMP uses in menus ("ʀᴀɴᴅᴏᴍ ᴛᴇʟᴇᴘᴏʀᴛ"). */
public final class SmallCaps {
	private static final String NORMAL = "abcdefghijklmnopqrstuvwxyz";
	private static final String SMALL = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ";

	private SmallCaps() {
	}

	public static String of(String text) {
		StringBuilder sb = new StringBuilder(text.length());
		for (char c : text.toCharArray()) {
			int i = NORMAL.indexOf(Character.toLowerCase(c));
			sb.append(i >= 0 ? SMALL.charAt(i) : c);
		}
		return sb.toString();
	}
}
