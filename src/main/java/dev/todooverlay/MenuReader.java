package dev.todooverlay;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lit les menus Hypixel ouverts :
 *  - "Experimentation Table" : ligne "Charges: 0/3" et "Next charge in: 02h 47m 44s"
 *  - "Fast Travel"           : ligne "Free infusions: 3/3" (infusions gratuites du Rift)
 * Les valeurs lues remplacent le compteur du mod pour ces deux taches.
 */
public class MenuReader {
	private static final Pattern CHARGES = Pattern.compile("Charges:\\s*(\\d+)\\s*/\\s*(\\d+)");
	private static final Pattern NEXT = Pattern.compile(
			"Next charge in:\\s*(?:(\\d+)d)?\\s*(?:(\\d+)h)?\\s*(?:(\\d+)m)?\\s*(?:(\\d+)s)?");
	private static final Pattern INFUSIONS = Pattern.compile("Free infusions:\\s*(\\d+)\\s*/\\s*(\\d+)");

	private static int ticks = 0;
	private static String lastTitle = "";

	public static void tick(Minecraft mc) {
		if (++ticks < 10) return;
		ticks = 0;

		Screen screen = mc.gui.screen();
		if (!(screen instanceof AbstractContainerScreen<?> container)) {
			lastTitle = "";
			return;
		}
		String title = screen.getTitle().getString();
		// Avec /todo debug, le titre de chaque menu ouvert est affiche, pour savoir ce que le mod voit.
		if (ChatDetector.debug && !title.equals(lastTitle)) {
			lastTitle = title;
			ChatDetector.say(mc, "[Todo] menu : " + title);
		}
		boolean experiments = title.contains("Experimentation");

		for (Slot slot : container.getMenu().slots) {
			ItemStack stack = slot.getItem();
			if (stack.isEmpty()) continue;
			ItemLore lore = stack.get(DataComponents.LORE);
			if (lore == null) continue;

			List<String> lines = new ArrayList<>();
			for (Component c : lore.lines()) lines.add(c.getString());

			if (experiments && readExperiments(lines)) return;
			// "Free infusions: x/3" apparait dans Fast Travel et dans Dimensional Infusion : on lit n'importe quel menu.
			if (readRift(lines)) return;
		}
	}

	private static boolean readExperiments(List<String> lines) {
		TodoConfig.TaskConfig t = TodoConfig.INSTANCE.tasks.get("experiments");
		if (t == null) return false;
		int charges = -1;
		long nextAt = 0;
		for (String line : lines) {
			Matcher m = CHARGES.matcher(line);
			if (m.find()) charges = Integer.parseInt(m.group(1));
			m = NEXT.matcher(line);
			if (m.find()) {
				long secs = part(m.group(1)) * 86400L + part(m.group(2)) * 3600L + part(m.group(3)) * 60L + part(m.group(4));
				if (secs > 0) nextAt = System.currentTimeMillis() + secs * 1000L;
			}
		}
		if (charges < 0) return false;
		charges = Math.min(charges, t.needed);
		TodoState.setProgress("experiments", t.needed - charges, nextAt);
		return true;
	}

	private static boolean readRift(List<String> lines) {
		TodoConfig.TaskConfig t = TodoConfig.INSTANCE.tasks.get("rift");
		if (t == null) return false;
		for (String line : lines) {
			Matcher m = INFUSIONS.matcher(line);
			if (m.find()) {
				int left = Math.min(Integer.parseInt(m.group(1)), t.needed);
				// Le menu ne donne pas l'heure de la prochaine recharge : on garde celle qu'on connait, sinon on estime.
				long now = System.currentTimeMillis();
				long nextAt = 0;
				if (left < t.needed) {
					long known = TodoState.nextAt("rift");
					nextAt = known > now ? known : now + (long) (t.rechargeHours * 3_600_000L);
				}
				TodoState.setProgress("rift", t.needed - left, nextAt);
				return true;
			}
		}
		return false;
	}

	private static long part(String s) {
		return s == null ? 0 : Long.parseLong(s);
	}
}
