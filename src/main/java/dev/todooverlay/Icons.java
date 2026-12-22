package dev.todooverlay;

import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;

/**
 * Icones des lignes. Par defaut : un objet vanilla proche. Si la config donne un "icon" (ex: "skyblock:heavy_pearl"),
 * il est applique comme item_model, ce qui fait apparaitre la texture de ton resource pack (FurfSky).
 */
public class Icons {
	private static final Map<String, ItemStack> CACHE = new HashMap<>();

	private static Item base(String id) {
		return switch (id) {
			case "cookie" -> Items.COOKIE;
			case "godpot" -> Items.POTION;
			case "puzzler" -> Items.BOOK;
			case "commissions" -> Items.DIAMOND_PICKAXE;
			case "experiments" -> Items.ENCHANTING_TABLE;
			case "mithril_powder" -> Items.PRISMARINE_CRYSTALS;
			case "glacite_powder" -> Items.BLUE_ICE;
			case "gemstone_powder" -> Items.AMETHYST_SHARD;
			case "rift" -> Items.ENDER_EYE;
			case "heavy_pearl" -> Items.ENDER_PEARL;
			default -> Items.PAPER;
		};
	}

	/** Icone d'une tache ou d'un buff. customModel peut etre vide. */
	public static ItemStack forTask(String id, String customModel) {
		String key = id + "|" + (customModel == null ? "" : customModel);
		return CACHE.computeIfAbsent(key, k -> {
			ItemStack stack = new ItemStack(base(id));
			if (customModel != null && !customModel.isBlank()) {
				Identifier model = Identifier.tryParse(customModel);
				if (model != null) stack.set(DataComponents.ITEM_MODEL, model);
			}
			return stack;
		});
	}

	/** Icone d'un objet vanilla precis (ex: l'objet de Fetchur). */
	public static ItemStack forItem(String key, Item item) {
		return CACHE.computeIfAbsent("item|" + key, k -> new ItemStack(item));
	}
}
