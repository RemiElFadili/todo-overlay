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
	/** Duree pendant laquelle on garde la derniere valeur connue si la ligne disparait de la tablist. */
	private static final long KEEP_MS = 120_000L;

	// Sur l'ile privee : "Century Cakes: 47h (20/20)" dans la section Active Effects de la tablist.
	private static final Pattern CAKES = Pattern.compile("Century Cakes:\\s*(?:(\\d+)d)?\\s*(?:(\\d+)h)?\\s*(?:(\\d+)m)?(?:\\s*\\((\\d+)/(\\d+)\\))?");

	private static int ticks = 0;
	private static String lastCookiePattern = null;
	private static String lastGodPattern = null;
	private static String lastHeaderPattern = null;
	private static Pattern cookiePattern, godPattern, headerPattern;

	private static BuffState.Status keptCookie = null;
	private static String keptCookieText = "";
	private static long keptCookieAt = 0;
	private static BuffState.Status keptGod = null;
	private static String keptGodText = "";
	private static long keptGodAt = 0;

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

		TodoConfig.TaskConfig cakes = TodoConfig.INSTANCE.tasks.get("century_cakes");
		if (cakes != null && cakes.enabled) {
			for (String line : lines) {
				Matcher cm = CAKES.matcher(line);
				if (cm.find() && (cm.group(1) != null || cm.group(2) != null || cm.group(3) != null)) {
					long secs = (cm.group(1) == null ? 0 : Long.parseLong(cm.group(1))) * 86400L
							+ (cm.group(2) == null ? 0 : Long.parseLong(cm.group(2))) * 3600L
							+ (cm.group(3) == null ? 0 : Long.parseLong(cm.group(3))) * 60L;
					if (secs > 0) {
						if (cm.group(4) != null) TodoState.setProgressCooldown("century_cakes", cakes, Integer.parseInt(cm.group(4)), secs);
						else TodoState.setClockCooldown("century_cakes", cakes, secs);
					}
					break;
				}
			}
		}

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

		// La tablist Hypixel change selon la page : si la ligne a disparu, on garde la derniere valeur connue un moment.
		long now = System.currentTimeMillis();
		if (cookie != BuffState.Status.UNKNOWN) {
			keptCookie = cookie;
			keptCookieText = cookieText;
			keptCookieAt = now;
		} else if (keptCookie != null && now - keptCookieAt < KEEP_MS) {
			cookie = keptCookie;
			cookieText = keptCookieText;
		}
		if (god != BuffState.Status.UNKNOWN) {
			keptGod = god;
			keptGodText = godText;
			keptGodAt = now;
		} else if (keptGod != null && now - keptGodAt < KEEP_MS) {
			god = keptGod;
			godText = keptGodText;
		}

		BuffState.cookie = cookie;
		BuffState.cookieText = cookieText;
		BuffState.godPot = god;
		BuffState.godPotText = godText;
	}
}
