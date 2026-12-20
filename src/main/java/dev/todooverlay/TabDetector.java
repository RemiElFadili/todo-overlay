package dev.todooverlay;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Lit la tablist toutes les secondes pour trouver le Cookie Buff et le God Potion. */
public class TabDetector {
	private static int ticks = 0;
	private static String lastCookiePattern = null;
	private static String lastGodPattern = null;
	private static String lastHeaderPattern = null;
	private static Pattern cookiePattern, godPattern, headerPattern;

	public static void tick(Minecraft mc) {
		if (++ticks < 20) return;
		ticks = 0;
		if (mc.getConnection() == null || mc.player == null) return;

		TodoConfig cfg = TodoConfig.INSTANCE;
		try {
			if (!cfg.cookieTabPattern.equals(lastCookiePattern)) {
				cookiePattern = Pattern.compile(cfg.cookieTabPattern);
				lastCookiePattern = cfg.cookieTabPattern;
			}
			if (!cfg.godPotTabPattern.equals(lastGodPattern)) {
				godPattern = Pattern.compile(cfg.godPotTabPattern);
				lastGodPattern = cfg.godPotTabPattern;
			}
			if (!cfg.activeEffectsHeaderPattern.equals(lastHeaderPattern)) {
				headerPattern = Pattern.compile(cfg.activeEffectsHeaderPattern);
				lastHeaderPattern = cfg.activeEffectsHeaderPattern;
			}
		} catch (Exception e) {
			return; // regex invalide dans la config
		}

		List<String> lines = new ArrayList<>();
		for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
			Component name = info.getTabListDisplayName();
			if (name == null) continue;
			String s = name.getString().trim();
			if (!s.isEmpty()) lines.add(s);
		}
		BuffState.lastTabLines = lines;

		BuffState.Status cookie = BuffState.Status.UNKNOWN;
		String cookieText = "";
		BuffState.Status god = BuffState.Status.UNKNOWN;
		String godText = "";
		boolean headerSeen = false;

		for (String line : lines) {
			Matcher m = cookiePattern.matcher(line);
			if (m.find()) {
				String v = m.groupCount() >= 1 && m.group(1) != null ? m.group(1).trim() : "";
				if (v.matches("(?i).*(not active|inactive|none).*")) {
					cookie = BuffState.Status.INACTIVE;
				} else if (!v.isEmpty()) {
					cookie = BuffState.Status.ACTIVE;
					cookieText = v;
				}
			}
			m = godPattern.matcher(line);
			if (m.find()) {
				String v = m.groupCount() >= 1 && m.group(1) != null ? m.group(1).trim() : "";
				if (v.matches("(?i).*(not active|inactive|none).*")) {
					god = BuffState.Status.INACTIVE;
				} else {
					god = BuffState.Status.ACTIVE;
					godText = v;
				}
			}
			if (headerPattern.matcher(line).find()) headerSeen = true;
		}

		// Pas de ligne God Potion mais le widget "Active Effects" est visible : il est inactif.
		if (god == BuffState.Status.UNKNOWN && headerSeen) god = BuffState.Status.INACTIVE;

		BuffState.cookie = cookie;
		BuffState.cookieText = cookieText;
		BuffState.godPot = god;
		BuffState.godPotText = godText;
	}
}
