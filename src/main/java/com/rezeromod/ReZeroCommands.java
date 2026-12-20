package com.rezeromod;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class ReZeroCommands {
	private ReZeroCommands() {}

	public static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
			dispatcher.register(Commands.literal("rezero")
				.then(Commands.literal("status").executes(ctx -> {
					ServerPlayer p = ctx.getSource().getPlayerOrException();
					PlayerData d = ReZeroState.get(p.getUUID());
					ctx.getSource().sendSuccess(() -> Component.translatable("command.rezero.status",
						d.mana, PlayerData.MAX_MANA,
						Component.translatable(d.returnByDeath ? "command.rezero.yes" : "command.rezero.no"),
						d.deaths), false);
					return 1;
				}))
				// Not: gercek seride kayit noktasini oyun belirler. Bu komut test icindir;
				// istemezsen bu blogu silebilirsin.
				.then(Commands.literal("save").executes(ctx -> {
					ServerPlayer p = ctx.getSource().getPlayerOrException();
					PlayerData d = ReZeroState.get(p.getUUID());
					if (!d.returnByDeath) {
						ctx.getSource().sendFailure(Component.translatable("command.rezero.not_awake"));
						return 0;
					}
					boolean ok = ReZeroState.setSavePoint(p);
					if (ok) {
						ctx.getSource().sendSuccess(() -> Component.translatable("message.rezero.save_point"), false);
					} else {
						ctx.getSource().sendFailure(Component.translatable("command.rezero.bad_dimension"));
					}
					return ok ? 1 : 0;
				}))));
	}
}
