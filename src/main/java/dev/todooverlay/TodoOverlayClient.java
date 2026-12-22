package dev.todooverlay;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.Identifier;

public class TodoOverlayClient implements ClientModInitializer {
	public static final String MOD_ID = "todooverlay";

	@Override
	public void onInitializeClient() {
		TodoConfig.load();
		TodoState.load();

		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (!overlay) ChatDetector.onMessage(message.getString());
		});

		ClientTickEvents.END_CLIENT_TICK.register(TabDetector::tick);
		ClientTickEvents.END_CLIENT_TICK.register(MenuReader::tick);
		ClientTickEvents.END_CLIENT_TICK.register(InventoryDetector::tick);

		HudElementRegistry.attachElementAfter(
				VanillaHudElements.CHAT,
				Identifier.fromNamespaceAndPath(MOD_ID, "todo_list"),
				(graphics, tickCounter) -> TodoHud.render(graphics));

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> TodoCommands.register(dispatcher));
	}
}
