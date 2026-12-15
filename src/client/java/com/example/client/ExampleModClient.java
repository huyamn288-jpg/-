package com.example.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public class ExampleModClient implements ClientModInitializer {

	private static final KeyMapping.Category CATEGORY =
			KeyMapping.Category.register(Identifier.fromNamespaceAndPath("fly-effects", "keys"));

	// F toggles flying
	private static final KeyMapping FLY = KeyBindingHelper.registerKeyBinding(
			new KeyMapping("key.fly-effects.fly", InputConstants.Type.KEYSYM, InputConstants.KEY_F, CATEGORY)
	);

	// G changes the effect color
	private static final KeyMapping COLOR = KeyBindingHelper.registerKeyBinding(
			new KeyMapping("key.fly-effects.color", InputConstants.Type.KEYSYM, InputConstants.KEY_G, CATEGORY)
	);

	@Override
	public void onInitializeClient() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (FLY.consumeClick()) {
				sendCommand(client, "flytoggle");
			}
			while (COLOR.consumeClick()) {
				sendCommand(client, "flycolor");
			}
		});
	}

	private static void sendCommand(Minecraft client, String command) {
		if (client.player != null && client.player.connection != null) {
			client.player.connection.sendCommand(command);
		}
	}
}
