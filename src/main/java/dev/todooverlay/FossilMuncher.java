package dev.todooverlay;

import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Fossil Muncher : un fossile demande par jour, en cycle de 8.
 * Ordre (wiki) : Ugly, Tusk, Helix, Clubbed, Claw, Webbed, Spine, Footprint.
 * Ancrage a VERIFIER en jeu : le 29/12/2026 (heure de New York), le fossile du jour etait Claw (index 4), donc le 25/12 = Ugly (index 0).
 * Si le fossile affiche est faux, change ANCHOR_INDEX (0 a 7).
 */
public class FossilMuncher {
	public record Request(String name, String model) {}

	private static final Request[] CYCLE = {
			new Request("Ugly Fossil", "skyblock:ugly_fossil"),
			new Request("Tusk Fossil", "skyblock:tusk_fossil"),
			new Request("Helix Fossil", "skyblock:helix"),
			new Request("Clubbed Fossil", "skyblock:clubbed_fossil"),
			new Request("Claw Fossil", "skyblock:claw_fossil"),
			new Request("Webbed Fossil", "skyblock:webbed_fossil"),
			new Request("Spine Fossil", "skyblock:spine_fossil"),
			new Request("Footprint Fossil", "skyblock:footprint_fossil"),
	};

	private static final ZoneId NEW_YORK = ZoneId.of("America/New_York");
	private static final long ANCHOR_DAY = LocalDate.of(2026, 12, 25).toEpochDay();
	private static final int ANCHOR_INDEX = 0; // Ugly

	public static int index() {
		long today = LocalDate.now(NEW_YORK).toEpochDay();
		return (int) Math.floorMod(today - ANCHOR_DAY + ANCHOR_INDEX, (long) CYCLE.length);
	}

	public static Request today() {
		return CYCLE[index()];
	}
}
