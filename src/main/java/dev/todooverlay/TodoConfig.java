package dev.todooverlay;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Reglages de l'overlay, sauvegardes dans config/todooverlay.json (modifiable a la main, jeu ferme ou /todo reload). */
public class TodoConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("todooverlay.json");
	/** Monte ce numero quand les motifs par defaut changent : ils sont alors reecrits une fois. */
	private static final int CONFIG_VERSION = 17;

	public static TodoConfig INSTANCE = new TodoConfig();

	public int configVersion = 0;
	public boolean enabled = true;
	/** Si vrai, l'overlay ne s'affiche que sur un serveur dont l'adresse contient "hypixel". */
	public boolean onlyOnHypixel = true;
	public boolean showBackground = true;
	/** Cache les taches deja faites. */
	public boolean hideDone = false;
	/** Affiche une icone devant chaque ligne. */
	public boolean showIcons = true;
	/** Affiche ou cache les lignes Cookie Buff et Godpot (/todo hide cookie, /todo show cookie). */
	public boolean showCookie = true;
	public boolean showGodpot = true;
	/** item_model pour l'icone du cookie / godpot (vide = icone vanilla). */
	public String cookieIcon = "";
	public String godPotIcon = "";
	public int x = 4;
	public int y = 4;

	/** Motifs (regex) lus dans la tablist. Le groupe 1 doit capturer le texte apres le nom. */
	public String cookieTabPattern = "(?i)Cookie Buff:?\\s*(.*)";
	public String godPotTabPattern = "(?i)(?:God Potion:?|You have a God Potion active!?)\\s*(.*)";
	/** Si cette ligne est dans la tablist mais pas le God Potion, on considere qu'il est inactif. */
	public String activeEffectsHeaderPattern = "(?i)Active Effects.*";

	public Map<String, TaskConfig> tasks = new LinkedHashMap<>();

	public static class TaskConfig {
		public boolean enabled = true;
		/** "DAILY_ET" (minuit a New York), "DAILY_UTC", "HOURS:24" (24 h apres la derniere action) ou "NEVER" (valeur lue dans un menu). */
		public String reset = "DAILY_ET";
		/** Nombre d'actions a faire avant que la tache soit "faite" (ex: 4 pour les commissions). */
		public int needed = 1;
		/** Si vrai, l'affichage montre ce qu'il RESTE (3/3, 2/3, 0/3) au lieu de ce qui est fait. */
		public boolean showRemaining = false;
		/** item_model pour l'icone (ex: "skyblock:heavy_pearl"). Vide = icone vanilla par defaut. */
		public String icon = "";
		/** Regex testees sur chaque message recu ; un match compte comme une action faite. */
		public List<String> chatPatterns = new ArrayList<>();
		/** Heures entre deux recharges (0 = pas de recharge). Fait remonter seul le compteur "restant" (Experiments, Rift). */
		public double rechargeHours = 0;
		/** Regex d'un message qui montre que la tache est DEJA faite (ex: "Come back tomorrow") : la marque faite si elle ne l'est pas. */
		public List<String> alreadyDonePatterns = new ArrayList<>();

		public TaskConfig() {}

		public TaskConfig(String reset, int needed, String... patterns) {
			this.reset = reset;
			this.needed = needed;
			for (String p : patterns) this.chatPatterns.add(p);
		}

		public TaskConfig remaining() {
			this.showRemaining = true;
			return this;
		}

		public TaskConfig alreadyDone(String... patterns) {
			for (String p : patterns) this.alreadyDonePatterns.add(p);
			return this;
		}

		public TaskConfig recharge(double hours) {
			this.rechargeHours = hours;
			return this;
		}

		public TaskConfig icon(String model) {
			this.icon = model;
			return this;
		}
	}

	/** Valeurs par defaut. force = true remplace les taches existantes (migration de version). */
	private void fillDefaults(boolean force) {
		put("fetchur", force, new TaskConfig("DAILY_ET", 1,
				"(?i)\\[NPC\\] Fetchur:.*(thanks|thank you|tomorrow)"));
		// Message vu en jeu : "Puzzler gave you 3,500 Mithril Powder for solving the puzzle!"
		put("puzzler", force, new TaskConfig("HOURS:24", 1,
				"(?i)Puzzler gave you .* for solving the puzzle")
				.alreadyDone("(?i)\\[NPC\\] Puzzler:.*come.*back.*tomorrow"));
		// Icone : Royal Pigeon (id lu en jeu : ROYAL_PIGEON)
		put("commissions", force, new TaskConfig("DAILY_ET", 4,
				"(?i)commission complete").icon("skyblock:royal_pigeon"));
		// Charges d'experiences : lues dans le menu "Experimentation Table" (ligne "Charges: x/3").
		put("experiments", force, new TaskConfig("NEVER", 3).remaining().recharge(12).icon("skyblock:colossal_exp_bottle"));
		// Messages vus en jeu. Icones : MITHRIL_ORE, GLACITE, ROUGH_AMETHYST_GEM (ids lus en jeu).
		put("mithril_powder", force, new TaskConfig("DAILY_ET", 1,
				"(?i)You.ve earned .* Mithril Powder from mining your first Mithril Ore of the day").icon("skyblock:mithril_ore"));
		put("glacite_powder", force, new TaskConfig("DAILY_ET", 1,
				"(?i)You.ve earned .* Glacite Powder from mining your first Glacite of the day").icon("skyblock:glacite"));
		put("gemstone_powder", force, new TaskConfig("DAILY_ET", 1,
				"(?i)You.ve earned .* Gemstone Powder from mining your first Gemstone of the day").icon("skyblock:rough_amethyst_gem"));
		// Infusions gratuites du Rift : lues dans le menu "Fast Travel" (ligne "Free infusions: x/3"),
		// Decrementee par le message "INFUSED! Used one of your free Rift charges!" (seulement a une vraie
		// consommation), recalee quand on ouvre un menu avec "Free infusions".
		// Icone : dead_bush vanilla (voir Icons). Recharge : 1 infusion toutes les 4 h.
		put("rift", force, new TaskConfig("NEVER", 3,
				"(?i)INFUSED!.*Used one of your free Rift charges").remaining().recharge(4));
		// Ubik's Cube (Split or Steal, Mountaintop) : une partie toutes les 2 h. Fin de partie :
		// "You earned 45,000 Motes in this match!" ; le message "You need to wait 38m 2s before you can play again" recale le compte.
		put("ubik", force, new TaskConfig("HOURS:2", 1,
				"(?i)You earned .* Motes in this match"));
		// Ubik's Cube, jeu "Averages" : un choix par annee SkyBlock (reset au nouvel an SkyBlock).
		// Message vu en jeu quand tu choisis ton nombre : "You have selected number 100!"
		put("ubik_average", force, new TaskConfig("YEAR", 1,
				"(?i)You have selected number \\d+"));
		// Century Cakes : 20 cakes, chacun donne un buff de 48 h ("You gain +10 Speed for 48 hours!").
		// Un message = un cake. Recale par la tablist ("Century Cakes: 47h (20/20)") quand tu es sur ton ile.
		put("century_cakes", force, new TaskConfig("HOURS:48", 20,
				"(?i)You gain .* for 48 hours!"));
		// Fossil Muncher : un fossile par jour (cycle de 8, voir FossilMuncher). Fait quand il mange, deja fait s'il refuse.
		put("fossil_muncher", force, new TaskConfig("DAILY_ET", 1,
				"(?i)Fossil Muncher:.*(quite tasty|take powder)",
				"(?i)You received .* Fossil Essence")
				.alreadyDone("(?i)\\[NPC\\] Fossil Muncher: (hmmm me no hungry|come back l8r|u feed me more fossil tomorrow)"));
		// Heavy Pearl : cochee par InventoryDetector quand une Heavy Pearl arrive dans l'inventaire.
		put("heavy_pearl", force, new TaskConfig("DAILY_ET", 1).icon("skyblock:heavy_pearl"));
		// Enchanted Time Clock (Rift) : 7 usages, chacun avec 48 h de cooldown. Lus dans le menu "Enchanted Time Clock".
		for (String c : new String[] {"clock_chocolate", "clock_minions", "clock_pet_training", "clock_pet_sitter",
				"clock_aging", "clock_forge", "clock_greenhouse"}) {
			put(c, force, new TaskConfig("HOURS:48", 1));
		}

		// Icones du cookie et du godpot : ids supposes (BOOSTER_COOKIE, GOD_POTION_2), a corriger si damier.
		if (force) {
			cookieIcon = ""; // simple cookie vanilla
			if (godPotIcon == null || godPotIcon.isBlank()) godPotIcon = "skyblock:god_potion_2";
		}
	}

	private void put(String id, boolean force, TaskConfig def) {
		if (force) tasks.put(id, def);
		else tasks.putIfAbsent(id, def);
	}

	public static void load() {
		TodoConfig loaded = null;
		try {
			if (Files.exists(FILE)) {
				loaded = GSON.fromJson(Files.readString(FILE), TodoConfig.class);
			}
		} catch (Exception e) {
			System.err.println("[todooverlay] Config illisible, valeurs par defaut utilisees : " + e);
		}
		INSTANCE = loaded != null ? loaded : new TodoConfig();
		if (INSTANCE.tasks == null) INSTANCE.tasks = new LinkedHashMap<>();
		boolean migrate = INSTANCE.configVersion < CONFIG_VERSION;
		INSTANCE.fillDefaults(migrate);
		INSTANCE.configVersion = CONFIG_VERSION;
		save();
	}

	public static void save() {
		try {
			Files.writeString(FILE, GSON.toJson(INSTANCE));
		} catch (IOException e) {
			System.err.println("[todooverlay] Impossible d'ecrire la config : " + e);
		}
	}
}
