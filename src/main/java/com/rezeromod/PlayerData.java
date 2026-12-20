package com.rezeromod;

/** Oyuncu basina kalici veri (config/rezero_state.json icine yazilir). */
public final class PlayerData {
	public static final int MAX_MANA = 100;

	public boolean returnByDeath = false;
	public int deaths = 0;
	public int mana = MAX_MANA;
	public SavePoint save = null;

	public static final class SavePoint {
		public String dim = "overworld";
		public double x, y, z;
		public float yaw, pitch;
	}
}
