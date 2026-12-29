package dev.todooverlay;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Detecte la fin des taches a partir des messages recus. */
public class ChatDetector {
	public static boolean debug = false;
	private static final Map<String, Pattern> CACHE = new HashMap<>();

	private static Pattern compile(String regex) {
		return CACHE.computeIfAbsent(regex, r -> {
			try {
				return Pattern.compile(r);
			} catch (Exception e) {
				return null;
			}
		});
	}

	/** Affiche un message local dans le chat. Un seul endroit a corriger si l'API change. */
	static void say(Minecraft mc, String text) {
		mc.gui.hud.setOverlayMessage(Component.literal(text), false);
	}

	private static final Pattern UBIK_WAIT = Pattern.compile("You need to wait ((?:\\d+\\s*[dhms]\\s*)+) before you can play again");
	private static final Pattern TIME_TOKEN = Pattern.compile("(\\d+)\\s*([dhms])");

	public static void onMessage(String message) {
		Minecraft mc = Minecraft.getInstance();
		// Ubik's Cube : le message de cooldown donne le temps restant exact.
		Matcher w = UBIK_WAIT.matcher(message);
		TodoConfig.TaskConfig ubik = TodoConfig.INSTANCE.tasks.get("ubik");
		if (ubik != null && ubik.enabled && w.find()) {
			long secs = 0;
			Matcher t = TIME_TOKEN.matcher(w.group(1));
			while (t.find()) {
				long n = Long.parseLong(t.group(1));
				secs += switch (t.group(2)) {
					case "d" -> n * 86400L;
					case "h" -> n * 3600L;
					case "m" -> n * 60L;
					default -> n;
				};
			}
			if (secs > 0) TodoState.setCooldownLeft("ubik", ubik, secs);
		}
		if (debug && mc.player != null && message.matches("(?is).*(fetchur|puzzler|fossil|muncher|ubik|selected number|commission|experiment|chronomatron|ultrasequencer|superpairs|cookie|potion).*")) {
			say(mc, "[Todo debug] " + message);
		}
		for (Map.Entry<String, TodoConfig.TaskConfig> e : TodoConfig.INSTANCE.tasks.entrySet()) {
			TodoConfig.TaskConfig cfg = e.getValue();
			if (!cfg.enabled) continue;
			if (cfg.alreadyDonePatterns != null) {
				for (String regex : cfg.alreadyDonePatterns) {
					Pattern p = compile(regex);
					if (p != null && p.matcher(message).find()) {
						TodoState.markDoneIfNotDone(e.getKey(), cfg);
						break;
					}
				}
			}
			for (String regex : cfg.chatPatterns) {
				Pattern p = compile(regex);
				if (p != null && p.matcher(message).find()) {
					boolean justDone = TodoState.addProgress(e.getKey(), cfg);
					if (justDone && mc.player != null) {
						say(mc, "[Todo] " + TodoHud.label(e.getKey()) + " : fait.");
					}
					break;
				}
			}
		}
	}
}
