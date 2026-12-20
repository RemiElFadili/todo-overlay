package dev.todooverlay;

import java.util.ArrayList;
import java.util.List;

/** Etat du Cookie Buff et du God Potion, lu dans la tablist. */
public class BuffState {
	public enum Status { UNKNOWN, ACTIVE, INACTIVE }

	public static Status cookie = Status.UNKNOWN;
	public static String cookieText = "";
	public static Status godPot = Status.UNKNOWN;
	public static String godPotText = "";

	/** Dernieres lignes de la tablist, pour /todo tab. */
	public static List<String> lastTabLines = new ArrayList<>();
}
