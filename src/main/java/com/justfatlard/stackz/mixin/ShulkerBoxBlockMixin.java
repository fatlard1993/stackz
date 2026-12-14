package com.justfatlard.stackz.mixin;

import com.justfatlard.stackz.ClickRepair;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Sheds what a box filled before the 99 cap holds past it, on both ways a box becomes an item:
 * the creative break builds it in playerWillDestroy, everything else (survival, explosions,
 * pistons) through the loot table in getDrops.
 */
@Mixin(ShulkerBoxBlock.class)
public abstract class ShulkerBoxBlockMixin {
	@Inject(method = "playerWillDestroy", at = @At("HEAD"))
	private void stackz$shedBeforeBreak(Level level, BlockPos pos, BlockState state, Player player,
			CallbackInfoReturnable<BlockState> cir) {
		if (level.getBlockEntity(pos) instanceof ShulkerBoxBlockEntity box) ClickRepair.beforeBreak(box);
	}

	@Inject(method = "getDrops", at = @At("HEAD"))
	private void stackz$shedBeforeDrops(BlockState state, LootParams.Builder params,
			CallbackInfoReturnable<List<ItemStack>> cir) {
		if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof ShulkerBoxBlockEntity box) {
			ClickRepair.beforeBreak(box);
		}
	}
}
