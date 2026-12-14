package com.justfatlard.stackz;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * What a client is shown of an item whose contents hold more than it can read.
 *
 * <p>A shulker box holds as much as any chest, and its contents ride on the item when it is carried.
 * A vanilla client hashes every stack it clicks, and the codec for those contents refuses an entry
 * over 99: shown a box holding 132 oak planks, the client throws on the next click and closes.
 *
 * <p>So the box on the wire is a copy that a client can read: every entry capped at 99, the
 * contents tooltip hidden and drawn again as lore with the real counts, and the real box packed
 * whole into its custom data. The server never holds the copy. When a client sends an item back
 * (creative mode is the one way it does), the packed box is unpacked and the copy discarded, so
 * nothing is lost on the round trip.
 *
 * <p>Rejected: capping boxes at 99 a slot, which made the crash impossible by making shulkers the
 * one storage that stopped stacking. The copy costs a resend of that slot after each click on it,
 * since the client's hash of the copy never matches the server's of the real box.
 */
public final class ClientView {
	private ClientView() {}

	public static final int MAX_PER_ENTRY = 99;

	private static final String PACKED = "stackz:whole";
	private static final int LISTED = 5;

	/** Set while the real box is being packed, so packing it does not make another copy. */
	private static final ThreadLocal<Boolean> PACKING = ThreadLocal.withInitial(() -> false);

	/** The copy to send in place of this stack, or null when it can be sent as it is. */
	public static ItemStack forClient(ItemStack stack, RegistryFriendlyByteBuf buf, StreamCodec<RegistryFriendlyByteBuf, ItemStack> codec) {
		if (PACKING.get()) return null;
		ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
		if (contents == null || !oversized(contents)) return null;

		ItemStack view = stack.copy();
		List<ItemStack> capped = contents.itemCopies().map(item -> {
			if (item.getCount() > MAX_PER_ENTRY) item.setCount(MAX_PER_ENTRY);
			return item;
		}).toList();
		view.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(capped));
		view.set(DataComponents.TOOLTIP_DISPLAY,
			view.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT).withHidden(DataComponents.CONTAINER, true));

		ItemLore lore = view.getOrDefault(DataComponents.LORE, ItemLore.EMPTY);
		for (Component line : contentsLines(contents)) lore = lore.withLineAdded(line);
		view.set(DataComponents.LORE, lore);

		byte[] whole = pack(stack, buf, codec);
		CustomData.update(DataComponents.CUSTOM_DATA, view, tag -> tag.putByteArray(PACKED, whole));
		return view;
	}

	/** The real box a client's copy stands for, or null when this is not a copy. */
	public static ItemStack fromClient(ItemStack received, RegistryFriendlyByteBuf buf, StreamCodec<RegistryFriendlyByteBuf, ItemStack> codec) {
		CustomData data = received.get(DataComponents.CUSTOM_DATA);
		if (data == null) return null;
		byte[] whole = data.copyTag().getByteArray(PACKED).orElse(null);
		if (whole == null) return null;

		ByteBuf bytes = Unpooled.wrappedBuffer(whole);
		ItemStack real = codec.decode(new RegistryFriendlyByteBuf(bytes, buf.registries(), buf.ids()));
		real.setCount(received.getCount());
		return real;
	}

	private static byte[] pack(ItemStack stack, RegistryFriendlyByteBuf buf, StreamCodec<RegistryFriendlyByteBuf, ItemStack> codec) {
		ByteBuf bytes = Unpooled.buffer();
		PACKING.set(true);
		try {
			codec.encode(new RegistryFriendlyByteBuf(bytes, buf.registries(), buf.ids()), stack);
			return ByteBufUtil.getBytes(bytes);
		} finally {
			PACKING.set(false);
			bytes.release();
		}
	}

	/** Vanilla's contents tooltip, drawn from the real counts: five entries, then how many more. */
	private static List<Component> contentsLines(ItemContainerContents contents) {
		Style plain = Style.EMPTY.withItalic(false).withColor(ChatFormatting.WHITE);
		java.util.ArrayList<Component> lines = new java.util.ArrayList<>();
		int listed = 0;
		int more = 0;
		for (ItemStackTemplate entry : contents.nonEmptyItems()) {
			if (listed < LISTED) {
				lines.add(Component.translatable("item.container.item_count", entry.count(), entry.create().getHoverName()).withStyle(plain));
				listed++;
			} else {
				more++;
			}
		}
		if (more > 0) {
			lines.add(Component.translatable("item.container.more_items", more).withStyle(plain.withItalic(true)));
		}
		return lines;
	}

	private static boolean oversized(ItemContainerContents contents) {
		for (ItemStackTemplate entry : contents.nonEmptyItems()) {
			if (entry.count() > MAX_PER_ENTRY) return true;
		}
		return false;
	}
}
