package dev.todooverlay;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Objet demande par Fetchur aujourd'hui.
 * Source : wiki Hypixel SkyBlock (cycle de 12 objets, un par jour, qui redemarre chaque mois avec le Yellow Stained Glass).
 * L'ordre exact par date n'est pas confirme : si l'objet affiche est faux, dis-le et on ajuste le decalage.
 */
public class Fetchur {
	/** model = item_model du resource pack (ex: "skyblock:mithril_ore"), vide pour l'objet vanilla. */
	public record Request(String name, int qty, Item item, String model) {}

	private static final ZoneId NEW_YORK = ZoneId.of("America/New_York");

	/** Decalage a ajuster si le cycle est decale par rapport au jeu (0 = jour 1 du mois -> Yellow Stained Glass). */
	public static final int OFFSET = 0;

	/** Recupere un objet par son id (ex: "red_wool"), pour les blocs colores dont la constante Items.X n'existe pas en 26.2. */
	private static Item lookup(String id) {
		Identifier key = Identifier.tryParse("minecraft:" + id);
		return key == null ? Items.PAPER : BuiltInRegistries.ITEM.getValue(key);
	}

	private static final Request[] CYCLE = {
			new Request("Yellow Stained Glass", 20, lookup("yellow_stained_glass"), ""),
			new Request("Compass", 1, Items.COMPASS, ""),
			new Request("Mithril", 20, Items.PRISMARINE_CRYSTALS, "skyblock:mithril_ore"),
			new Request("Firework Rocket", 1, Items.FIREWORK_ROCKET, ""),
			new Request("Cheap Coffee", 1, Items.POTION, "skyblock:cheap_coffee"),
			new Request("Iron Door", 1, Items.IRON_DOOR, ""),
			new Request("Rabbit's Foot", 3, Items.RABBIT_FOOT, ""),
			new Request("Superboom TNT", 1, Items.TNT, "skyblock:superboom_tnt"),
			new Request("Pumpkin", 1, Items.PUMPKIN, ""),
			new Request("Flint and Steel", 1, Items.FLINT_AND_STEEL, ""),
			new Request("Emerald", 50, Items.EMERALD, ""),
			new Request("Red Wool", 50, lookup("red_wool"), ""),
	};

	public static int index() {
		int day = ZonedDateTime.now(NEW_YORK).getDayOfMonth();
		return Math.floorMod(day - 1 + OFFSET, CYCLE.length);
	}

	public static Request today() {
		return CYCLE[index()];
	}
}
