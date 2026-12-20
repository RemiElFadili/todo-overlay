package dev.todooverlay;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.HashMap;
import java.util.Map;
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

	public static void onMessage(String message) {
		Minecraft mc = Minecraft.getInstance();
		if (debug && mc.player != null && message.matches("(?is).*(fetchur|puzzler|commission|experiment|chronomatron|ultrasequencer|superpairs|cookie|potion).*")) {
			mc.player.displayClientMessage(Component.literal("[Todo debug] " + message), false);
		}
		for (Map.Entry<String, TodoConfig.TaskConfig> e : TodoConfig.INSTANCE.tasks.entrySet()) {
			TodoConfig.TaskConfig cfg = e.getValue();
			if (!cfg.enabled) continue;
			for (String regex : cfg.chatPatterns) {
				Pattern p = compile(regex);
				if (p != null && p.matcher(message).find()) {
					boolean justDone = TodoState.addProgress(e.getKey(), cfg);
					if (justDone && mc.player != null) {
						mc.player.displayClientMessage(Component.literal("[Todo] " + TodoHud.label(e.getKey()) + " : fait."), false);
					}
					break;
				}
			}
		}
	}
}
