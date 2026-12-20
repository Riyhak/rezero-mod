package com.rezeromod;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Sag tik ile kullanilan buyu kitabi. Shift basili = "Ul" (guclendirilmis) hali. */
public class SpellItem extends Item {
	@FunctionalInterface
	public interface Caster {
		boolean cast(ServerLevel level, ServerPlayer player, boolean ul);
	}

	private final Caster caster;
	private final String spellKey;
	private final int cost;
	private final int ulCost;
	private final int cooldownTicks;

	public SpellItem(Properties props, String spellKey, Caster caster, int cost, int ulCost, int cooldownTicks) {
		super(props);
		this.spellKey = spellKey;
		this.caster = caster;
		this.cost = cost;
		this.ulCost = ulCost;
		this.cooldownTicks = cooldownTicks;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer sp)) {
			return InteractionResult.SUCCESS; // istemci tarafi: sadece kol sallama
		}

		boolean ul = sp.isShiftKeyDown();
		int price = ul ? ulCost : cost;
		PlayerData d = ReZeroState.get(sp.getUUID());

		if (!sp.isCreative() && d.mana < price) {
			sp.displayClientMessage(Component.translatable("message.rezero.no_mana", price, d.mana), true);
			return InteractionResult.FAIL;
		}
		if (!caster.cast(serverLevel, sp, ul)) {
			sp.displayClientMessage(Component.translatable("message.rezero.no_target"), true);
			return InteractionResult.FAIL;
		}

		ReZeroState.spendMana(sp, price);
		sp.getCooldowns().addCooldown(sp.getItemInHand(hand), ul ? cooldownTicks * 2 : cooldownTicks);

		String key = ul ? "spell.rezero.ul_" + spellKey : "spell.rezero." + spellKey;
		sp.displayClientMessage(Component.translatable("message.rezero.cast",
			Component.translatable(key), d.mana, PlayerData.MAX_MANA), true);
		return InteractionResult.SUCCESS;
	}
}
