package com.rezeromod;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/** Shamak: bir sure kalan karanlik kure. Icindekiler korlesir (buyuyu yapan haric). */
public final class ShamakZones {
	private static final class Zone {
		final ServerLevel level;
		final Vec3 center;
		final double radius;
		final UUID owner;
		int ticksLeft;

		Zone(ServerLevel level, Vec3 center, double radius, UUID owner, int ticks) {
			this.level = level;
			this.center = center;
			this.radius = radius;
			this.owner = owner;
			this.ticksLeft = ticks;
		}
	}

	private static final List<Zone> ZONES = new ArrayList<>();

	private ShamakZones() {}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> tick());
	}

	public static void add(ServerLevel level, Vec3 center, double radius, int ticks, UUID owner) {
		ZONES.add(new Zone(level, center, radius, owner, ticks));
	}

	public static void clear() {
		ZONES.clear();
	}

	private static void tick() {
		Iterator<Zone> it = ZONES.iterator();
		while (it.hasNext()) {
			Zone z = it.next();
			if (z.ticksLeft-- <= 0) {
				it.remove();
				continue;
			}

			// Karanlik kure parcaciklari
			for (int i = 0; i < 14; i++) {
				double dx = (z.level.getRandom().nextDouble() * 2 - 1) * z.radius;
				double dy = (z.level.getRandom().nextDouble() * 2 - 1) * z.radius;
				double dz = (z.level.getRandom().nextDouble() * 2 - 1) * z.radius;
				if (dx * dx + dy * dy + dz * dz > z.radius * z.radius) continue;
				z.level.sendParticles(ParticleTypes.SQUID_INK,
					z.center.x + dx, z.center.y + dy, z.center.z + dz, 1, 0, 0, 0, 0);
			}

			// Her 5 tickte icerideki canlilari koru yap
			if (z.ticksLeft % 5 == 0) {
				AABB box = new AABB(
					z.center.x - z.radius, z.center.y - z.radius, z.center.z - z.radius,
					z.center.x + z.radius, z.center.y + z.radius, z.center.z + z.radius);
				for (LivingEntity e : z.level.getEntitiesOfClass(LivingEntity.class, box)) {
					if (e.getUUID().equals(z.owner)) continue;
					if (e.distanceToSqr(z.center) > z.radius * z.radius) continue;
					e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
					e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 40, 0));
				}
			}
		}
	}
}
