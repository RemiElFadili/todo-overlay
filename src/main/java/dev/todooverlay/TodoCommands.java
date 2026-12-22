package dev.todooverlay;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

/** Commandes /todo. */
public class TodoCommands {
	private static void say(CommandContext<FabricClientCommandSource> ctx, String text) {
		ctx.getSource().sendFeedback(Component.literal("[Todo] " + text));
	}

	/** Cache (visible = false) ou remet (visible = true) une ligne : cookie, godpot ou une tache. */
	private static int setVisible(CommandContext<FabricClientCommandSource> ctx, boolean visible) {
		String id = StringArgumentType.getString(ctx, "tache");
		TodoConfig cfg = TodoConfig.INSTANCE;
		if (id.equals("cookie")) {
			cfg.showCookie = visible;
		} else if (id.equals("godpot")) {
			cfg.showGodpot = visible;
		} else {
			TodoConfig.TaskConfig t = cfg.tasks.get(id);
			if (t == null) {
				say(ctx, "Tache inconnue : " + id + " (taches : cookie, godpot, " + String.join(", ", cfg.tasks.keySet()) + ")");
				return 0;
			}
			t.enabled = visible;
		}
		TodoConfig.save();
		say(ctx, TodoHud.label(id) + (visible ? " affiche." : " retire de la liste. /todo show " + id + " pour la remettre."));
		return 1;
	}

	public static void register(CommandDispatcher<FabricClientCommandSource> d) {
		d.register(ClientCommands.literal("todo")
				.executes(ctx -> {
					say(ctx, "Commandes : /todo toggle, /todo done <tache>, /todo reset <tache|all>, /todo hide <tache>, /todo show <tache>, /todo icons, /todo pos <x> <y>, /todo hidedone, /todo debug, /todo tab, /todo reload");
					say(ctx, "Taches : cookie, godpot, " + String.join(", ", TodoConfig.INSTANCE.tasks.keySet()));
					return 1;
				})
				.then(ClientCommands.literal("toggle").executes(ctx -> {
					TodoConfig.INSTANCE.enabled = !TodoConfig.INSTANCE.enabled;
					TodoConfig.save();
					say(ctx, "Overlay " + (TodoConfig.INSTANCE.enabled ? "active" : "desactive"));
					return 1;
				}))
				.then(ClientCommands.literal("hidedone").executes(ctx -> {
					TodoConfig.INSTANCE.hideDone = !TodoConfig.INSTANCE.hideDone;
					TodoConfig.save();
					say(ctx, "Cacher les taches faites : " + TodoConfig.INSTANCE.hideDone);
					return 1;
				}))
				.then(ClientCommands.literal("icons").executes(ctx -> {
					TodoConfig.INSTANCE.showIcons = !TodoConfig.INSTANCE.showIcons;
					TodoConfig.save();
					say(ctx, "Icones : " + TodoConfig.INSTANCE.showIcons);
					return 1;
				}))
				.then(ClientCommands.literal("hide")
						.then(ClientCommands.argument("tache", StringArgumentType.word()).executes(ctx -> setVisible(ctx, false))))
				.then(ClientCommands.literal("show")
						.then(ClientCommands.argument("tache", StringArgumentType.word()).executes(ctx -> setVisible(ctx, true))))
				.then(ClientCommands.literal("done")
						.then(ClientCommands.argument("tache", StringArgumentType.word()).executes(ctx -> {
							String id = StringArgumentType.getString(ctx, "tache");
							TodoConfig.TaskConfig t = TodoConfig.INSTANCE.tasks.get(id);
							if (t == null) {
								say(ctx, "Tache inconnue : " + id);
								return 0;
							}
							TodoState.markDone(id, t);
							say(ctx, TodoHud.label(id) + " marque comme fait.");
							return 1;
						})))
				.then(ClientCommands.literal("reset")
						.then(ClientCommands.argument("tache", StringArgumentType.word()).executes(ctx -> {
							String id = StringArgumentType.getString(ctx, "tache");
							if (id.equals("all")) {
								TodoState.resetAll();
								say(ctx, "Toutes les taches remises a zero.");
							} else {
								TodoState.reset(id);
								say(ctx, TodoHud.label(id) + " remis a zero.");
							}
							return 1;
						})))
				.then(ClientCommands.literal("pos")
						.then(ClientCommands.argument("x", IntegerArgumentType.integer(0))
								.then(ClientCommands.argument("y", IntegerArgumentType.integer(0)).executes(ctx -> {
									TodoConfig.INSTANCE.x = IntegerArgumentType.getInteger(ctx, "x");
									TodoConfig.INSTANCE.y = IntegerArgumentType.getInteger(ctx, "y");
									TodoConfig.save();
									say(ctx, "Position : " + TodoConfig.INSTANCE.x + ", " + TodoConfig.INSTANCE.y);
									return 1;
								}))))
				.then(ClientCommands.literal("debug").executes(ctx -> {
					ChatDetector.debug = !ChatDetector.debug;
					say(ctx, "Debug des messages : " + ChatDetector.debug
							+ " (affiche les messages contenant fetchur, puzzler, commission, experiment, cookie, potion)");
					return 1;
				}))
				.then(ClientCommands.literal("tab").executes(ctx -> {
					int shown = 0;
					for (String line : BuffState.lastTabLines) {
						if (line.matches("(?i).*(cookie|potion|effects|buff|account).*")) {
							say(ctx, "tab> " + line);
							shown++;
						}
					}
					say(ctx, shown + " ligne(s) utile(s) sur " + BuffState.lastTabLines.size() + " dans la tablist.");
					return 1;
				}))
				.then(ClientCommands.literal("reload").executes(ctx -> {
					TodoConfig.load();
					say(ctx, "Config rechargee.");
					return 1;
				})));
	}
}
