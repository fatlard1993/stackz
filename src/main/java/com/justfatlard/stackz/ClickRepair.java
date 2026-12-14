package com.justfatlard.stackz;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;

/**
 * Re-portions items that carry more than a vanilla client can hash, before anyone can click them.
 *
 * <p>Every container click makes the client hash the stack it clicked, components included, and
 * the codecs for a bundle's or a shulker box's contents refuse any entry outside [1;99]. An item
 * holding 132 of something does not render oddly or lose the extra: the client throws while
 * hashing and the game closes, and the item is unreachable by the only means of reaching it.
 *
 * <p>The caps stop new ones being made (bundles in their insert mixin, placed boxes in their
 * container size). This handles the ones already out there, wherever they turn up: every slot of
 * every open menu, every tick, so a box in a chest is fixed when the chest opens and a box picked
 * up off the ground is fixed before the next click can reach the server.
 *
 * <p>Nothing is destroyed. An oversized entry is split: a bundle's into several entries of the
 * same item, a box's into its empty slots, and what a full box cannot hold goes to the player who
 * is looking at it, or at their feet.
 */
public final class ClickRepair {
	private ClickRepair() {}

	/** The vanilla client's hashing limit, and therefore the largest entry that can be sent. */
	public static final int MAX_PER_ENTRY = 99;

	public static void tick(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			for (Slot slot : player.containerMenu.slots) {
				if (repair(slot.getItem(), player)) slot.setChanged();
			}
		}
	}

	/**
	 * Empties a placed box's oversized slots before it is broken into an item.
	 *
	 * <p>Boxes filled before the cap still hold more than 99 a slot, and breaking one paints that
	 * onto the item it drops. What fits goes into the box's empty slots; the rest drops beside it.
	 */
	public static void beforeBreak(ShulkerBoxBlockEntity box) {
		Level level = box.getLevel();
		if (level == null || level.isClientSide()) return;

		NonNullList<ItemStack> slots = NonNullList.withSize(box.getContainerSize(), ItemStack.EMPTY);
		for (int i = 0; i < slots.size(); i++) slots.set(i, box.getItem(i));

		List<ItemStack> overflow = repack(slots);
		if (overflow == null) return;

		for (int i = 0; i < slots.size(); i++) box.setItem(i, slots.get(i));
		var at = net.minecraft.world.phys.Vec3.atCenterOf(box.getBlockPos());
		// One entity per stack: Containers.dropItemStack scatters a stack in handfuls of ten to
		// thirty, which for a slot of a million is a hundred thousand entities.
		for (ItemStack stack : overflow) {
			level.addFreshEntity(new ItemEntity(level, at.x, at.y, at.z, stack));
		}
	}

	private static boolean repair(ItemStack stack, ServerPlayer player) {
		if (stack.isEmpty()) return false;

		BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
		if (bundle != null) {
			List<ItemStackTemplate> split = split(bundle);
			if (split == null) return false;
			stack.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(split));
			log(player, stack);
			return true;
		}

		ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
		if (contents == null || !oversized(contents.nonEmptyItems())) return false;

		// Only a box is known to have room past its last filled slot; anything else carrying a
		// container (a picked chest, a crafter) keeps its slots and sheds the rest to the player.
		int capacity = isShulker(stack) ? ShulkerBoxBlockEntity.CONTAINER_SIZE : contents.size();
		NonNullList<ItemStack> slots = NonNullList.withSize(Math.max(capacity, contents.size()), ItemStack.EMPTY);
		contents.copyInto(slots);

		List<ItemStack> overflow = repack(slots);
		stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(slots));
		for (ItemStack extra : overflow) {
			player.getInventory().placeItemBackInInventory(extra, net.minecraft.util.Prediction.SERVER_ONLY);
		}
		log(player, stack);
		return true;
	}

	/**
	 * Caps every slot at {@link #MAX_PER_ENTRY} in place, pouring the excess into empty slots.
	 * Returns what did not fit, or null when nothing was over the cap.
	 */
	private static List<ItemStack> repack(NonNullList<ItemStack> slots) {
		List<ItemStack> excess = new ArrayList<>();
		for (ItemStack stack : slots) {
			if (stack.getCount() > MAX_PER_ENTRY) excess.add(stack.split(stack.getCount() - MAX_PER_ENTRY));
		}
		if (excess.isEmpty()) return null;

		List<ItemStack> overflow = new ArrayList<>();
		int free = 0;
		for (ItemStack extra : excess) {
			while (!extra.isEmpty()) {
				while (free < slots.size() && !slots.get(free).isEmpty()) free++;
				if (free == slots.size()) {
					overflow.add(extra);
					break;
				}
				slots.set(free, extra.split(MAX_PER_ENTRY));
			}
		}
		return overflow;
	}

	private static boolean oversized(Iterable<ItemStackTemplate> entries) {
		for (ItemStackTemplate entry : entries) {
			if (entry.count() > MAX_PER_ENTRY) return true;
		}
		return false;
	}

	/** The bundle's contents re-portioned, or null when every entry was already small enough. */
	private static List<ItemStackTemplate> split(BundleContents contents) {
		if (!oversized(contents.items())) return null;

		List<ItemStackTemplate> out = new ArrayList<>();
		for (ItemStackTemplate entry : contents.items()) {
			int left = entry.count();
			while (left > MAX_PER_ENTRY) {
				out.add(entry.withCount(MAX_PER_ENTRY));
				left -= MAX_PER_ENTRY;
			}
			if (left > 0) out.add(entry.withCount(left));
		}
		return out;
	}

	private static boolean isShulker(ItemStack stack) {
		return stack.getItem() instanceof BlockItem placed && placed.getBlock() instanceof ShulkerBoxBlock;
	}

	private static void log(ServerPlayer player, ItemStack stack) {
		Stackz.LOGGER.info("Re-portioned an unhashable {} for {} - entries split to {} or under",
			stack.getHoverName().getString(), player.getName().getString(), MAX_PER_ENTRY);
	}
}
