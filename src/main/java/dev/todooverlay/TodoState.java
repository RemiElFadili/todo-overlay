package dev.todooverlay;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.Map;

/** Progression des taches quotidiennes, sauvegardee dans config/todooverlay-state.json. */
public class TodoState {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("todooverlay-state.json");
	private static final ZoneId NEW_YORK = ZoneId.of("America/New_York");

	public static class Entry {
		public long lastAt;
		public int progress;
		/** Instant (ms) de la prochaine recharge lue dans un menu, ou 0 si inconnu. */
		public long nextAt;
		/** Time Clock : le menu indique "Status: PROBLEM" (ex: pas sur le Garden, pas de pet). */
		public boolean problem;
	}

	private static Map<String, Entry> entries = new HashMap<>();

	public static void load() {
		try {
			if (Files.exists(FILE)) {
				Map<String, Entry> m = GSON.fromJson(Files.readString(FILE), new TypeToken<Map<String, Entry>>() {}.getType());
				if (m != null) entries = m;
			}
		} catch (Exception e) {
			System.err.println("[todooverlay] Etat illisible, remis a zero : " + e);
			entries = new HashMap<>();
		}
	}

	private static void save() {
		try {
			Files.writeString(FILE, GSON.toJson(entries));
		} catch (IOException e) {
			System.err.println("[todooverlay] Impossible d'ecrire l'etat : " + e);
		}
	}

	/** Instant (ms) du prochain reset apres "from", selon la regle de la tache. "NEVER" = jamais (valeur lue dans un menu). */
	public static long nextReset(String rule, long from) {
		try {
			if (rule.equals("NEVER")) return Long.MAX_VALUE;
			if (rule.equals("YEAR")) {
				// Annee SkyBlock : 446 400 s, depuis le 11 juin 2019 17:55 UTC (1560275700). Le nouvel an SkyBlock coincide avec la fin de l'evenement "New Year Celebration".
				long epoch = 1_560_275_700_000L, period = 446_400_000L;
				return epoch + (Math.floorDiv(from - epoch, period) + 1) * period;
			}
			if (rule.startsWith("HOURS:")) {
				return from + (long) (Double.parseDouble(rule.substring(6)) * 3_600_000L);
			}
			ZoneId zone = rule.equals("DAILY_UTC") ? ZoneOffset.UTC : NEW_YORK;
			ZonedDateTime t = Instant.ofEpochMilli(from).atZone(zone);
			return t.toLocalDate().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli();
		} catch (Exception e) {
			return from + 24 * 3_600_000L;
		}
	}

	/** Avance d'une action ; renvoie vrai si la tache vient d'etre terminee. */
	public static boolean addProgress(String id, TodoConfig.TaskConfig cfg) {
		long now = System.currentTimeMillis();
		Entry e = entries.computeIfAbsent(id, k -> new Entry());
		refresh(e, cfg, now);
		if (e.progress >= cfg.needed) {
			// Tache a cooldown (ex: Puzzler, HOURS:24) : un vrai message de fin relance le compte a rebours.
			if (cfg.reset.startsWith("HOURS:")) {
				e.lastAt = now;
				save();
			}
			return false;
		}
		e.progress++;
		e.lastAt = now;
		// Tache qui se recharge (Rift) : la premiere utilisation lance le compte a rebours de la prochaine recharge.
		if (cfg.rechargeHours > 0 && e.nextAt <= now) e.nextAt = now + (long) (cfg.rechargeHours * 3_600_000L);
		save();
		return e.progress >= cfg.needed;
	}

	/** Fixe la progression a une valeur lue dans un menu (ex: charges utilisees). */
	public static void setProgress(String id, int progress, long nextAt) {
		Entry e = entries.computeIfAbsent(id, k -> new Entry());
		boolean changed = e.progress != progress || Math.abs(e.nextAt - nextAt) > 120_000L;
		e.progress = progress;
		e.nextAt = nextAt;
		e.lastAt = System.currentTimeMillis();
		if (changed) save();
	}

	/** Time Clock pret a l'emploi. */
	public static void setClockReady(String id) {
		Entry e = entries.computeIfAbsent(id, k -> new Entry());
		if (e.progress == 0 && !e.problem && e.lastAt != 0) return;
		e.progress = 0;
		e.problem = false;
		e.lastAt = System.currentTimeMillis();
		save();
	}

	/** Time Clock inutilisable pour le moment (Status: PROBLEM). */
	public static void setClockProblem(String id) {
		Entry e = entries.computeIfAbsent(id, k -> new Entry());
		if (e.problem && e.progress == 0) return;
		e.progress = 0;
		e.problem = true;
		e.lastAt = System.currentTimeMillis();
		save();
	}

	/** Time Clock en cooldown : "On cooldown: 23 hours" donne le temps restant (arrondi a l'heure). */
	public static void setClockCooldown(String id, TodoConfig.TaskConfig cfg, long secsLeft) {
		long now = System.currentTimeMillis();
		long total = nextReset(cfg.reset, 0);
		// Le menu arrondit : on vise le milieu de l'heure affichee pour ne pas deriver a chaque lecture.
		long target = now + secsLeft * 1000L + (secsLeft >= 7200 ? 1_800_000L : 0);
		long tol = secsLeft >= 3600 ? 3_600_000L : 120_000L;
		Entry e = entries.computeIfAbsent(id, k -> new Entry());
		long curReady = e.lastAt + total;
		if (e.progress >= cfg.needed && !e.problem && Math.abs(curReady - target) <= tol) return;
		e.progress = cfg.needed;
		e.problem = false;
		e.lastAt = target - total;
		save();
	}

	/** Cooldown exact lu dans un message ("You need to wait 38m 2s") : prete dans secsLeft secondes. */
	public static void setCooldownLeft(String id, TodoConfig.TaskConfig cfg, long secsLeft) {
		long now = System.currentTimeMillis();
		long total = nextReset(cfg.reset, 0);
		Entry e = entries.computeIfAbsent(id, k -> new Entry());
		e.progress = cfg.needed;
		e.problem = false;
		e.lastAt = now + secsLeft * 1000L - total;
		save();
	}

	/** Tache a compteur avec cooldown lu dans la tablist (ex: Century Cakes 47h, 20/20). */
	public static void setProgressCooldown(String id, TodoConfig.TaskConfig cfg, int count, long secsLeft) {
		long now = System.currentTimeMillis();
		long total = nextReset(cfg.reset, 0);
		long target = now + secsLeft * 1000L + (secsLeft >= 7200 ? 1_800_000L : 0);
		long tol = secsLeft >= 3600 ? 3_600_000L : 120_000L;
		count = Math.min(count, cfg.needed);
		Entry e = entries.computeIfAbsent(id, k -> new Entry());
		long curReady = e.lastAt + total;
		if (e.progress == count && !e.problem && Math.abs(curReady - target) <= tol) return;
		e.progress = count;
		e.problem = false;
		e.lastAt = target - total;
		save();
	}

	public static boolean known(String id) {
		return entries.containsKey(id);
	}

	public static boolean isProblem(String id) {
		Entry e = entries.get(id);
		return e != null && e.problem;
	}

	public static long nextAt(String id) {
		Entry e = entries.get(id);
		return e == null ? 0 : e.nextAt;
	}

	/** Marque la tache faite seulement si elle ne l'est pas deja (sinon on garde le compte a rebours existant). */
	public static void markDoneIfNotDone(String id, TodoConfig.TaskConfig cfg) {
		Entry e = entries.computeIfAbsent(id, k -> new Entry());
		refresh(e, cfg, System.currentTimeMillis());
		if (e.progress >= cfg.needed) return;
		e.progress = cfg.needed;
		e.lastAt = System.currentTimeMillis();
		save();
	}

	public static void markDone(String id, TodoConfig.TaskConfig cfg) {
		Entry e = entries.computeIfAbsent(id, k -> new Entry());
		e.progress = cfg.needed;
		e.lastAt = System.currentTimeMillis();
		save();
	}

	public static void reset(String id) {
		entries.remove(id);
		save();
	}

	public static void resetAll() {
		entries.clear();
		save();
	}

	private static void refresh(Entry e, TodoConfig.TaskConfig cfg, long now) {
		// Recharge automatique : chaque intervalle ecoule rend une charge (le compteur "utilise" baisse).
		if (cfg.rechargeHours > 0 && e.nextAt > 0 && e.progress > 0 && now >= e.nextAt) {
			long step = (long) (cfg.rechargeHours * 3_600_000L);
			long n = 1 + (now - e.nextAt) / step;
			e.progress = (int) Math.max(0, e.progress - n);
			e.nextAt = e.progress == 0 ? 0 : e.nextAt + n * step;
		}
		if (e.progress > 0 && now >= nextReset(cfg.reset, e.lastAt)) {
			e.progress = 0;
		}
	}

	public static int progress(String id, TodoConfig.TaskConfig cfg) {
		Entry e = entries.get(id);
		if (e == null) return 0;
		refresh(e, cfg, System.currentTimeMillis());
		return e.progress;
	}

	/** Millisecondes avant le reset, ou -1 si rien a reset. */
	public static long msUntilReset(String id, TodoConfig.TaskConfig cfg) {
		Entry e = entries.get(id);
		if (e == null || e.progress <= 0 || cfg.reset.equals("NEVER")) return -1;
		return Math.max(0, nextReset(cfg.reset, e.lastAt) - System.currentTimeMillis());
	}
}
