package dev.todooverlay;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;

/**
 * Icones des lignes. Par defaut : un objet vanilla proche. Si un item_model est donne (ex: "skyblock:heavy_pearl"),
 * il est applique sur l'objet, ce qui fait apparaitre la texture de ton resource pack (FurfSky).
 * Si une icone s'affiche en damier violet et noir, c'est que le pack n'a pas ce modele : vide le champ "icon" dans la config.
 */
public class Icons {
	private static final Map<String, ItemStack> CACHE = new HashMap<>();

	/** Objet vanilla retrouve par son id (ex: "dead_bush"). */
	private static Item byId(String id) {
		Identifier key = Identifier.tryParse("minecraft:" + id);
		return key == null ? Items.PAPER : BuiltInRegistries.ITEM.getValue(key);
	}

	private static Item base(String id) {
		return switch (id) {
			case "cookie" -> Items.COOKIE;
			case "godpot" -> Items.POTION;
			case "puzzler" -> Items.BOOK;
			case "commissions" -> Items.PLAYER_HEAD;
			case "experiments" -> Items.EXPERIENCE_BOTTLE;
			case "mithril_powder" -> Items.PRISMARINE_CRYSTALS;
			case "glacite_powder" -> Items.PACKED_ICE;
			case "gemstone_powder" -> Items.PAPER;
			case "rift" -> byId("dead_bush");
			case "heavy_pearl" -> Items.ENDER_PEARL;
			case "ubik" -> Items.SHULKER_BOX;
			case "ubik_average" -> Items.ITEM_FRAME;
			case "fossil_muncher" -> Items.PAPER;
			case "century_cakes" -> Items.CAKE;
			case "clock_chocolate" -> Items.COCOA_BEANS;
			case "clock_minions" -> Items.IRON_PICKAXE;
			case "clock_pet_training" -> Items.BONE;
			case "clock_pet_sitter" -> Items.NAME_TAG;
			case "clock_aging" -> Items.CLOCK;
			case "clock_forge" -> Items.ANVIL;
			case "clock_greenhouse" -> Items.OAK_SAPLING;
			default -> Items.PAPER;
		};
	}

	private static void applyModel(ItemStack stack, String model) {
		if (model == null || model.isBlank()) return;
		Identifier id = Identifier.tryParse(model);
		if (id != null) stack.set(DataComponents.ITEM_MODEL, id);
	}

	/** Icone d'une tache ou d'un buff. customModel peut etre vide. */
	public static ItemStack forTask(String id, String customModel) {
		String key = id + "|" + (customModel == null ? "" : customModel);
		return CACHE.computeIfAbsent(key, k -> {
			ItemStack stack = new ItemStack(base(id));
			applyModel(stack, customModel);
			return stack;
		});
	}

	/** Icone du fossile du jour du Fossil Muncher (papier avec le modele du fossile). */
	public static ItemStack forFossil(int index, String model) {
		return CACHE.computeIfAbsent("fossil|" + index, k -> {
			ItemStack stack = new ItemStack(Items.PAPER);
			applyModel(stack, model);
			return stack;
		});
	}

	/** Icone de l'objet de Fetchur du jour. */
	public static ItemStack forFetchur(int index, Item item, String model) {
		return CACHE.computeIfAbsent("fetchur|" + index, k -> {
			ItemStack stack = new ItemStack(item);
			applyModel(stack, model);
			return stack;
		});
	}
}
