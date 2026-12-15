package com.example;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mojang.brigadier.arguments.StringArgumentType;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.commands.Commands;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ExampleMod implements ModInitializer {
	public static final String MOD_ID = "fly-effects";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static final String[] COLOR_NAMES = {"red", "blue", "green", "purple", "gold", "cyan", "pink", "white"};
	public static final int[] COLOR_VALUES = {0xFF3333, 0x3399FF, 0x33FF66, 0xB266FF, 0xFFCC33, 0x33FFFF, 0xFF66CC, 0xFFFFFF};

	// Each player's chosen color (index into COLOR_VALUES)
	public static final Map<UUID, Integer> COLOR_INDEX = new HashMap<>();

	@Override
	public void onInitialize() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			// /flytoggle turns flying on or off (F key)
			dispatcher.register(Commands.literal("flytoggle").executes(ctx -> {
				ServerPlayer player = ctx.getSource().getPlayerOrException();
				var abilities = player.getAbilities();
				abilities.mayfly = !abilities.mayfly;
				if (!abilities.mayfly) {
					abilities.flying = false;
				}
				player.onUpdateAbilities();
				return 1;
			}));

			// /flycolor cycles to the next color (G key), /flycolor <name> picks one
			dispatcher.register(Commands.literal("flycolor")
					.executes(ctx -> {
						ServerPlayer player = ctx.getSource().getPlayerOrException();
						int next = (colorIndex(player) + 1) % COLOR_NAMES.length;
						COLOR_INDEX.put(player.getUUID(), next);
						return 1;
					})
					.then(Commands.argument("name", StringArgumentType.word()).executes(ctx -> {
						ServerPlayer player = ctx.getSource().getPlayerOrException();
						String name = StringArgumentType.getString(ctx, "name");
						for (int i = 0; i < COLOR_NAMES.length; i++) {
							if (COLOR_NAMES[i].equalsIgnoreCase(name)) {
								COLOR_INDEX.put(player.getUUID(), i);
								return 1;
							}
						}
						return 0;
					})));
		});

		ServerTickEvents.END_SERVER_TICK.register(this::tick);

		LOGGER.info("Fly Effects loaded!");
	}

	private static int colorIndex(ServerPlayer player) {
		return COLOR_INDEX.getOrDefault(player.getUUID(), 0);
	}

	private void tick(MinecraftServer server) {
		long t = server.getTickCount();

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (!player.getAbilities().flying) continue;
			if (!(player.level() instanceof ServerLevel level)) continue;

			DustParticleOptions dust = new DustParticleOptions(COLOR_VALUES[colorIndex(player)], 1.0f);

			// Orbiting ring of particles that bobs up and down
			double bob = Math.sin(t * 0.1) * 0.3;
			double ringY = player.getY() + 0.9 + bob;
			for (int i = 0; i < 12; i++) {
				double angle = t * 0.15 + i * Math.PI * 2.0 / 12.0;
				double x = player.getX() + Math.cos(angle) * 0.9;
				double z = player.getZ() + Math.sin(angle) * 0.9;
				level.sendParticles(dust, x, ringY, z, 1, 0, 0, 0, 0);
			}

			// Trail under the feet
			if (t % 2 == 0) {
				level.sendParticles(dust, player.getX(), player.getY() + 0.1, player.getZ(), 3, 0.3, 0.05, 0.3, 0.0);
			}
		}
	}
}
