package dev.todooverlay;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.world.item.ItemStack;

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
	private static final int WHITE = 0xFFFFFFFF;
	private static final int ORANGE = 0xFFFF7F00;
	private static final int ICON_SIZE = 16;
	private static final int ICON_GAP = 2;

	/** count > 1 : le nombre est dessine sur l'icone, comme la quantite d'une pile. */
	private record Line(String label, String value, int color, ItemStack icon, int count) {}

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
			case "ubik" -> "Ubik's Cube";
			case "ubik_average" -> "Ubik Average";
			case "century_cakes" -> "Century Cakes";
			case "fossil_muncher" -> "Fossil Muncher";
			case "clock_chocolate" -> "Clock Chocolate";
			case "clock_minions" -> "Clock Minions";
			case "clock_pet_training" -> "Clock Pet Training";
			case "clock_pet_sitter" -> "Clock Pet Sitter";
			case "clock_aging" -> "Clock Aging Items";
			case "clock_forge" -> "Clock Forge";
			case "clock_greenhouse" -> "Clock Greenhouse";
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
		if (cfg.showCookie) {
			ItemStack icon = Icons.forTask("cookie", cfg.cookieIcon);
			switch (BuffState.cookie) {
				case INACTIVE -> lines.add(new Line("Cookie Buff: ", "Inactive!", RED, icon, 1));
				case ACTIVE -> { if (!cfg.hideDone) lines.add(new Line("Cookie Buff: ", BuffState.cookieText, GREEN, icon, 1)); }
				case UNKNOWN -> { if (!cfg.hideDone) lines.add(new Line("Cookie Buff: ", "?", GRAY, icon, 1)); }
			}
		}
		// God Potion
		if (cfg.showGodpot) {
			ItemStack icon = Icons.forTask("godpot", cfg.godPotIcon);
			switch (BuffState.godPot) {
				case INACTIVE -> lines.add(new Line("Godpot: ", "Inactive!", RED, icon, 1));
				case ACTIVE -> { if (!cfg.hideDone) lines.add(new Line("Godpot: ", BuffState.godPotText.isEmpty() ? "Active" : BuffState.godPotText, GREEN, icon, 1)); }
				case UNKNOWN -> { if (!cfg.hideDone) lines.add(new Line("Godpot: ", "?", GRAY, icon, 1)); }
			}
		}
		// Taches (toutes celles de la config, dans l'ordre)
		for (Map.Entry<String, TodoConfig.TaskConfig> en : cfg.tasks.entrySet()) {
			String id = en.getKey();
			TodoConfig.TaskConfig t = en.getValue();
			if (t == null || !t.enabled) continue;
			int p = TodoState.progress(id, t);

			// Fetchur : icone de l'objet du jour, avec la quantite dessinee dessus
			ItemStack icon = Icons.forTask(id, t.icon);
			int count = 1;
			if (id.equals("fetchur")) {
				Fetchur.Request r = Fetchur.today();
				icon = Icons.forFetchur(Fetchur.index(), r.item(), r.model());
				count = r.qty();
			} else if (id.equals("fossil_muncher")) {
				FossilMuncher.Request fr = FossilMuncher.today();
				icon = Icons.forFossil(FossilMuncher.index(), fr.model());
			}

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
					lines.add(new Line(label(id) + ": ", value, GRAY, icon, count));
				} else {
					lines.add(new Line(label(id) + ": ", value, left == t.needed ? GREEN : YELLOW, icon, count));
				}
				continue;
			}

			// Time Clock du Rift : inconnu tant que le menu n'a pas ete ouvert, orange quand pret
			if (id.startsWith("clock_")) {
				if (!TodoState.known(id)) {
					if (cfg.hideDone) continue;
					lines.add(new Line(label(id) + ": ", "?", GRAY, icon, count));
					continue;
				}
				if (TodoState.isProblem(id) && p == 0) {
					if (cfg.hideDone) continue;
					lines.add(new Line(label(id) + ": ", "Problem", GRAY, icon, count));
					continue;
				}
				if (p == 0) {
					lines.add(new Line(label(id) + ": ", "Ready!", GREEN, icon, count));
					continue;
				}
			}

			// Ubik's Cube pret : prevenir s'il ne reste plus de TP Rift gratuit pour y aller
			if (id.equals("ubik") && p == 0) {
				TodoConfig.TaskConfig rt = cfg.tasks.get("rift");
				boolean noTp = rt != null && TodoState.progress("rift", rt) >= rt.needed;
				lines.add(noTp ? new Line(label(id) + ": ", "Ready!", ORANGE, icon, count)
						: new Line(label(id) + ": ", "Ready!", GREEN, icon, count));
				continue;
			}

			if (p >= t.needed) {
				if (cfg.hideDone) continue;
				long ms = TodoState.msUntilReset(id, t);
				lines.add(new Line(label(id) + ": ", "Done" + (ms >= 0 ? " (" + fmt(ms) + ")" : ""), GRAY, icon, count));
			} else if (p > 0) {
				long pms = TodoState.msUntilReset(id, t);
				String partial = p + "/" + t.needed + (t.reset.startsWith("HOURS:") && pms >= 0 ? " (" + fmt(pms) + ")" : "");
				lines.add(new Line(label(id) + ": ", partial, YELLOW, icon, count));
			} else {
				lines.add(new Line(label(id) + ": ", "Ready!", GREEN, icon, count));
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
		boolean icons = cfg.showIcons;
		int lineH = icons ? ICON_SIZE + 1 : font.lineHeight + 1;
		int textOffsetX = icons ? ICON_SIZE + ICON_GAP : 0;
		int textOffsetY = (lineH - font.lineHeight) / 2;

		int width = 0;
		for (Line l : lines) width = Math.max(width, textOffsetX + font.width(l.label() + l.value()));

		int x = cfg.x, y = cfg.y;
		if (cfg.showBackground) {
			graphics.fill(x - 2, y - 2, x + width + 2, y + lines.size() * lineH + 1, 0x90000000);
		}
		int cy = y;
		for (Line l : lines) {
			if (icons && l.icon() != null) {
				graphics.item(l.icon(), x, cy);
				if (l.count() > 1) {
					String c = String.valueOf(l.count());
					graphics.text(font, c, x + ICON_SIZE - font.width(c), cy + ICON_SIZE - font.lineHeight + 1, WHITE, true);
				}
			}
			graphics.text(font, l.label(), x + textOffsetX, cy + textOffsetY, LABEL, true);
			graphics.text(font, l.value(), x + textOffsetX + font.width(l.label()), cy + textOffsetY, l.color(), true);
			cy += lineH;
		}
	}
}
