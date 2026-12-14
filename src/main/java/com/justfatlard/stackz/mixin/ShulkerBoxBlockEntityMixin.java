package com.justfatlard.stackz.mixin;

import com.justfatlard.stackz.ClickRepair;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Shulker boxes hold 99 a slot, not millions.
 *
 * <p>A box is the one container that leaves as an item with its contents painted onto it, and a
 * vanilla client crashes clicking any item whose contents hold more than 99 of one thing (see
 * {@link ClickRepair}). Unlimited while placed would mean a box that crashes whoever carries it.
 * Soft implementation; see ContainerMixin for the mechanism.
 */
@Mixin(ShulkerBoxBlockEntity.class)
public abstract class ShulkerBoxBlockEntityMixin {
	public int getMaxStackSize() {
		return ClickRepair.MAX_PER_ENTRY;
	}
}
