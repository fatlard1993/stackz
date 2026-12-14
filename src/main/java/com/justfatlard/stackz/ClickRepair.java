package com.justfatlard.stackz;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.BundleContents;

/**
 * Splits bundle entries that a vanilla client cannot hash, before anyone can click them.
 *
 * <p>Every container click makes the client hash the stack it clicked, components included, and
 * the codec for a bundle's contents refuses any entry outside [1;99]. A bundle holding 132 of
 * something does not render oddly or lose the extra: the client throws while hashing and closes,
 * and the bundle is unreachable by the only means of reaching it.
 *
 * <p>Capping insertion stops new ones being made. This handles the ones already out there,
 * wherever they turn up: every slot of every open menu, every tick, so a bundle in a chest is
 * fixed when the chest opens, not only one in its owner's pack when they join.
 *
 * <p>Nothing is destroyed. An oversized entry is split into several of the same item - the
 * contents are a list and may name the same thing more than once - so the bundle holds exactly
 * what it held before, in portions the client can read. Shulker boxes are not split: they stay
 * unlimited, and the client is shown a copy it can read instead (ClientView).
 */
public final class ClickRepair {
	private ClickRepair() {}

	/** The vanilla client's hashing limit, and therefore the largest entry that can be sent. */
	public static final int MAX_PER_ENTRY = ClientView.MAX_PER_ENTRY;

	public static void tick(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			for (Slot slot : player.containerMenu.slots) {
				if (repair(slot.getItem(), player)) slot.setChanged();
			}
		}
	}

	private static boolean repair(ItemStack stack, ServerPlayer player) {
		if (stack.isEmpty()) return false;
		BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
		if (bundle == null) return false;

		List<ItemStackTemplate> split = split(bundle);
		if (split == null) return false;

		stack.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(split));
		Stackz.LOGGER.info("Split an unhashable bundle for {} - entries split to {} or under",
			player.getName().getString(), MAX_PER_ENTRY);
		return true;
	}

	/** The contents re-portioned, or null when every entry was already small enough. */
	private static List<ItemStackTemplate> split(BundleContents contents) {
		boolean oversized = false;
		for (ItemStackTemplate entry : contents.items()) {
			if (entry.count() > MAX_PER_ENTRY) {
				oversized = true;
				break;
			}
		}
		if (!oversized) return null;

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
}
