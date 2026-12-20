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

	public static TodoConfig INSTANCE = new TodoConfig();

	public boolean enabled = true;
	/** Si vrai, l'overlay ne s'affiche que sur un serveur dont l'adresse contient "hypixel". */
	public boolean onlyOnHypixel = true;
	public boolean showBackground = true;
	/** Cache les taches deja faites. */
	public boolean hideDone = false;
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
		/** "DAILY_ET" (minuit a New York), "DAILY_UTC", ou "HOURS:24". */
		public String reset = "DAILY_ET";
		/** Nombre d'actions a faire avant que la tache soit "faite" (ex: 4 pour les commissions). */
		public int needed = 1;
		/** Regex testees sur chaque message recu ; un match compte comme une action faite. */
		public List<String> chatPatterns = new ArrayList<>();

		public TaskConfig() {}

		public TaskConfig(String reset, int needed, String... patterns) {
			this.reset = reset;
			this.needed = needed;
			for (String p : patterns) this.chatPatterns.add(p);
		}
	}

	/** Valeurs par defaut : les motifs de chat sont des SUPPOSITIONS, a ajuster avec /todo debug. */
	private void fillDefaults() {
		tasks.putIfAbsent("fetchur", new TaskConfig("DAILY_ET", 1,
				"(?i)\\[NPC\\] Fetchur:.*(thanks|thank you|tomorrow)"));
		tasks.putIfAbsent("puzzler", new TaskConfig("DAILY_ET", 1,
				"(?i)\\[NPC\\] Puzzler:.*(thanks|nice|good|tomorrow)"));
		tasks.putIfAbsent("commissions", new TaskConfig("DAILY_ET", 4,
				"(?i)commission complete"));
		tasks.putIfAbsent("experiments", new TaskConfig("DAILY_ET", 1,
				"(?i)(chronomatron|ultrasequencer|superpairs).*(complete|finish|claimed)"));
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
		INSTANCE.fillDefaults();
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
