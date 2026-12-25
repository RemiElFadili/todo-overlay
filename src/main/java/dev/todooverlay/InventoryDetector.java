package dev.todooverlay;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Coche la tache "heavy_pearl" quand une Heavy Pearl arrive dans la hotbar (hors ouverture d'un menu). */
public class InventoryDetector {
	private static final String ITEM_NAME = "Heavy Pearl";

	private static int ticks = 0;
	private static int lastCount = -1;

	public static void tick(Minecraft mc) {
		if (++ticks < 20) return;
		ticks = 0;
		if (mc.player == null) {
			lastCount = -1;
			return;
		}

		Inventory inv = mc.player.getInventory();
		int count = 0;
		int items = 0;
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack s = inv.getItem(i);
			if (s.isEmpty()) continue;
			items++;
			// Seules les Heavy Pearl de la hotbar (slots 0 a 8) comptent.
			if (i < 9 && s.getHoverName().getString().contains(ITEM_NAME)) count += s.getCount();
		}

		// Inventaire vide (changement de monde, chargement) : on attend, pour eviter une fausse detection.
		if (items == 0) {
			lastCount = -1;
			return;
		}
		// Un menu est ouvert (ex: coffre) : on suit le compteur sans rien cocher.
		if (mc.gui.screen() != null) {
			lastCount = count;
			return;
		}

		if (lastCount >= 0 && count > lastCount) {
			TodoConfig.TaskConfig t = TodoConfig.INSTANCE.tasks.get("heavy_pearl");
			if (t != null && t.enabled) TodoState.markDone("heavy_pearl", t);
		}
		lastCount = count;
	}
}
