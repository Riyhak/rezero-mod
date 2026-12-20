package com.rezeromod;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerPlayer;

/** Oyuncuya mesaj gonderme yardimcisi (action bar veya sohbet). */
public final class Msg {
	private Msg() {}

	public static void send(ServerPlayer p, Component text, boolean actionBar) {
		if (actionBar) {
			p.connection.send(new ClientboundSetActionBarTextPacket(text));
		} else {
			p.sendSystemMessage(text);
		}
	}
}
