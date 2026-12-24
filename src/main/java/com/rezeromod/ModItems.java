package com.rezeromod;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;

import java.util.function.Function;

public final class ModItems {
	private ModItems() {}

	// ------------------------------------------------------------ ozel esyalar

	/** Cadi Faktoru: sag tikla -> Return by Death uyanir. */
	public static class WitchFactorItem extends Item {
		public WitchFactorItem(Properties props) {
			super(props);
		}

		@Override
		public InteractionResult use(Level level, Player player, InteractionHand hand) {
			if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
				return InteractionResult.SUCCESS;
			}
			PlayerData d = ReZeroState.get(sp.getUUID());
			if (d.returnByDeath) {
				Msg.send(sp, Component.translatable("message.rezero.already_awake"), true);
				return InteractionResult.FAIL;
			}
			d.returnByDeath = true;
			ReZeroState.setSavePoint(sp);

			sp.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 160, 0));
			sp.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0));
			sl.sendParticles(ParticleTypes.SQUID_INK, sp.getX(), sp.getY() + 1, sp.getZ(), 60, 0.5, 0.8, 0.5, 0.05);
			sl.playSound((Player) null, sp.getX(), sp.getY(), sp.getZ(),
				SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 1.0f, 0.5f);
			Msg.send(sp, Component.translatable("message.rezero.awakened"), false);

			sp.getItemInHand(hand).consume(1, sp);
			return InteractionResult.SUCCESS;
		}
	}

	/** Od Kristali: sag tikla 50 mana yeniler. */
	public static class ManaCrystalItem extends Item {
		public ManaCrystalItem(Properties props) {
			super(props);
		}

		@Override
		public InteractionResult use(Level level, Player player, InteractionHand hand) {
			if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
				return InteractionResult.SUCCESS;
			}
			PlayerData d = ReZeroState.get(sp.getUUID());
			if (d.mana >= PlayerData.MAX_MANA) {
				Msg.send(sp, Component.translatable("message.rezero.mana_full"), true);
				return InteractionResult.FAIL;
			}
			ReZeroState.addMana(sp, 50);
			sl.sendParticles(ParticleTypes.ENCHANT, sp.getX(), sp.getY() + 1, sp.getZ(), 30, 0.4, 0.6, 0.4, 0.5);
			sl.playSound((Player) null, sp.getX(), sp.getY(), sp.getZ(),
				SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.0f);
			Msg.send(sp, Component.translatable("hud.rezero.mana", d.mana, PlayerData.MAX_MANA), true);
			sp.getItemInHand(hand).consume(1, sp);
			return InteractionResult.SUCCESS;
		}
	}

	/** Cadi Tarikati Muhru: sag tikla Petelgeuse'yi cagirir. */
	public static class BetelgeuseSigilItem extends Item {
		public BetelgeuseSigilItem(Properties props) {
			super(props);
		}

		@Override
		public InteractionResult use(Level level, Player player, InteractionHand hand) {
			if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
				return InteractionResult.SUCCESS;
			}
			if (BetelgeuseBoss.spawn(sl, sp) == null) return InteractionResult.FAIL;
			sp.getItemInHand(hand).consume(1, sp);
			return InteractionResult.SUCCESS;
		}
	}

	// --------------------------------------------------------------- kayit

	private static <T extends Item> T register(String name, Function<Item.Properties, T> factory, Item.Properties props) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ReZeroMod.id(name));
		T item = factory.apply(props.setId(key));
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}

	private static SpellItem spell(String name, String spellKey, SpellItem.Caster caster,
								   int cost, int ulCost, int cooldown, Rarity rarity) {
		return register(name,
			p -> new SpellItem(p, spellKey, caster, cost, ulCost, cooldown),
			new Item.Properties().stacksTo(1).rarity(rarity));
	}

	public static final SpellItem SHAMAK_TOME = spell("shamak_tome", "shamak", Spells::shamak, 20, 40, 60, Rarity.RARE);
	public static final SpellItem MINYA_TOME  = spell("minya_tome",  "minya",  Spells::minya,  15, 40, 30, Rarity.RARE);
	public static final SpellItem FULA_TOME   = spell("fula_tome",   "fula",   Spells::fula,   10, 30, 20, Rarity.UNCOMMON);
	public static final SpellItem GOA_TOME    = spell("goa_tome",    "goa",    Spells::goa,    15, 40, 30, Rarity.UNCOMMON);

	public static final SpellItem UNSEEN_HAND_TOME = spell("unseen_hand_tome", "unseen_hand", Spells::unseenHand, 20, 45, 40, Rarity.EPIC);
	public static final SpellItem HOOM_TOME   = spell("hoom_tome",   "hoom",   Spells::hoom,   25, 50, 60, Rarity.RARE);

	public static final Item WITCH_FACTOR = register("witch_factor",
		WitchFactorItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
	public static final Item BETELGEUSE_SIGIL = register("betelgeuse_sigil",
		BetelgeuseSigilItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
	public static final Item MANA_CRYSTAL = register("mana_crystal",
		ManaCrystalItem::new, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));

	public static void init() {
		CreativeModeTab tab = FabricCreativeModeTab.builder()
			.title(Component.translatable("itemGroup.rezero"))
			.icon(() -> new ItemStack(WITCH_FACTOR))
			.displayItems((params, out) -> {
				out.accept(WITCH_FACTOR);
				out.accept(MANA_CRYSTAL);
				out.accept(SHAMAK_TOME);
				out.accept(MINYA_TOME);
				out.accept(FULA_TOME);
				out.accept(GOA_TOME);
				out.accept(UNSEEN_HAND_TOME);
				out.accept(HOOM_TOME);
				out.accept(BETELGEUSE_SIGIL);
			})
			.build();
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, ReZeroMod.id("main"), tab);
	}
}
