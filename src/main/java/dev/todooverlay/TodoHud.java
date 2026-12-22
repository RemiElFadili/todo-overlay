package dev.todooverlay;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ServerData;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Dessine la liste des taches a l'ecran. */
public class TodoHud {
	private static final int LABEL = 0xFFFFAA00;
	private static final int GREEN = 0xFF55FF55;
	private static final int RED = 0xFFFF5555;
	private static final int YELLOW = 0xFFFFFF55;
	private static final int GRAY = 0xFFAAAAAA;

	private record Line(String label, String value, int color) {}

	public static String label(String id) {
		return switch (id) {
			case "cookie" -> "Cookie Buff";
			case "godpot" -> "Godpot";
			case "puzzler" -> "Puzzler";
			case "fetchur" -> "Fetchur";
			case "commissions" -> "Commissions";
			case "experiments" -> "Experiments";
			case "mithril_powder" -> "Mithril Powder";
			case "glacite_powder" -> "Glacite Powder";
			case "gemstone_powder" -> "Gemstone Powder";
			case "rift" -> "Rift TP";
			case "heavy_pearl" -> "Heavy Pearl";
			default -> id;
		};
	}

	static String fmt(long ms) {
		long min = ms / 60_000L;
		long d = min / 1440, h = (min % 1440) / 60, m = min % 60;
		if (d > 0) return d + "d " + h + "h";
		if (h > 0) return h + "h " + m + "m";
		return m + "m";
	}

	private static boolean isHypixel(Minecraft mc) {
		ServerData s = mc.getCurrentServer();
		return s != null && s.ip != null && s.ip.toLowerCase().contains("hypixel");
	}

	private static List<Line> buildLines() {
		TodoConfig cfg = TodoConfig.INSTANCE;
		List<Line> lines = new ArrayList<>();

		// Cookie Buff
		switch (BuffState.cookie) {
			case INACTIVE -> lines.add(new Line("Cookie Buff: ", "Inactive!", RED));
			case ACTIVE -> { if (!cfg.hideDone) lines.add(new Line("Cookie Buff: ", BuffState.cookieText, GREEN)); }
			case UNKNOWN -> { if (!cfg.hideDone) lines.add(new Line("Cookie Buff: ", "?", GRAY)); }
		}
		// God Potion
		switch (BuffState.godPot) {
			case INACTIVE -> lines.add(new Line("Godpot: ", "Inactive!", RED));
			case ACTIVE -> { if (!cfg.hideDone) lines.add(new Line("Godpot: ", BuffState.godPotText.isEmpty() ? "Active" : BuffState.godPotText, GREEN)); }
			case UNKNOWN -> { if (!cfg.hideDone) lines.add(new Line("Godpot: ", "?", GRAY)); }
		}
		// Taches (toutes celles de la config, dans l'ordre)
		for (Map.Entry<String, TodoConfig.TaskConfig> en : cfg.tasks.entrySet()) {
			String id = en.getKey();
			TodoConfig.TaskConfig t = en.getValue();
			if (t == null || !t.enabled) continue;
			int p = TodoState.progress(id, t);

			if (t.showRemaining) {
				// Affiche ce qu'il reste : 3/3, 2/3, ... 0/3, avec le temps avant la prochaine recharge si connu
				int left = Math.max(0, t.needed - p);
				String value = left + "/" + t.needed;
				if (left < t.needed) {
					long now = System.currentTimeMillis();
					long na = TodoState.nextAt(id);
					long ms = TodoState.msUntilReset(id, t);
					if (na > now) value += " (" + fmt(na - now) + ")";
					else if (ms >= 0) value += " (" + fmt(ms) + ")";
				}
				if (left == 0) {
					if (cfg.hideDone) continue;
					lines.add(new Line(label(id) + ": ", value, GRAY));
				} else {
					lines.add(new Line(label(id) + ": ", value, left == t.needed ? GREEN : YELLOW));
				}
				continue;
			}

			if (p >= t.needed) {
				if (cfg.hideDone) continue;
				long ms = TodoState.msUntilReset(id, t);
				lines.add(new Line(label(id) + ": ", "Done" + (ms >= 0 ? " (" + fmt(ms) + ")" : ""), GRAY));
			} else if (p > 0) {
				lines.add(new Line(label(id) + ": ", p + "/" + t.needed, YELLOW));
			} else {
				lines.add(new Line(label(id) + ": ", "Ready!", GREEN));
			}
		}
		return lines;
	}

	public static void render(GuiGraphicsExtractor graphics) {
		TodoConfig cfg = TodoConfig.INSTANCE;
		Minecraft mc = Minecraft.getInstance();
		if (!cfg.enabled || mc.player == null) return;
		if (cfg.onlyOnHypixel && !isHypixel(mc)) return;

		List<Line> lines = buildLines();
		if (lines.isEmpty()) return;

		Font font = mc.font;
		int lineH = font.lineHeight + 1;
		int width = 0;
		for (Line l : lines) width = Math.max(width, font.width(l.label() + l.value()));

		int x = cfg.x, y = cfg.y;
		if (cfg.showBackground) {
			graphics.fill(x - 2, y - 2, x + width + 2, y + lines.size() * lineH + 1, 0x90000000);
		}
		int cy = y;
		for (Line l : lines) {
			graphics.text(font, l.label(), x, cy, LABEL, true);
			graphics.text(font, l.value(), x + font.width(l.label()), cy, l.color(), true);
			cy += lineH;
		}
	}
}
