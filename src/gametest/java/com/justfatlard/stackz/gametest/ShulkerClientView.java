package com.justfatlard.stackz.gametest;

import com.justfatlard.stackz.ClientView;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;

/**
 * Shulker boxes stack without limit, and a client is never sent one it cannot hash.
 *
 * <p>A vanilla client hashes every stack it clicks, and the codec for a box's contents refuses an
 * entry over 99: a carried box holding 132 oak planks closed the game of whoever clicked it.
 */
public final class ShulkerClientView implements FabricClientGameTest {
	private static final int LIMIT = ClientView.MAX_PER_ENTRY;
	private static final int OVER = 132;

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			context.waitTicks(20);

			world.getServer().runOnServer(server -> {
				ShulkerBoxBlockEntity placed = new ShulkerBoxBlockEntity(BlockPos.ZERO, Blocks.SHULKER_BOX.defaultBlockState());
				if (placed.getMaxStackSize() <= LIMIT) {
					throw new AssertionError("a placed box is capped at " + placed.getMaxStackSize() + " a slot");
				}

				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.getInventory().clearContent();
				player.getInventory().setItem(9, fullBoxWithOversizedPlanks());
			});
			context.waitTicks(5);

			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				ItemStack carried = player.getInventory().getItem(9);
				if (planks(carried) != OVER) {
					throw new AssertionError("a carried box was changed on the server: " + planks(carried) + " planks");
				}
				clientIsShownAReadableCopy(server, carried);
				roundTripLosesNothing(server, carried, ItemStack.OPTIONAL_STREAM_CODEC, "trusted");
				roundTripLosesNothing(server, carried, ItemStack.OPTIONAL_UNTRUSTED_STREAM_CODEC, "untrusted (creative)");
			});
		}
		context.waitTicks(10);
	}

	private static ItemStack fullBoxWithOversizedPlanks() {
		NonNullList<ItemStack> slots = NonNullList.withSize(ShulkerBoxBlockEntity.CONTAINER_SIZE, ItemStack.EMPTY);
		slots.set(0, new ItemStack(Items.OAK_PLANKS, OVER));
		for (int i = 1; i < slots.size(); i++) slots.set(i, new ItemStack(Items.STONE));
		ItemStack box = new ItemStack(Items.SHULKER_BOX);
		box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(slots));
		return box;
	}

	private static void clientIsShownAReadableCopy(MinecraftServer server, ItemStack box) {
		RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess());
		ItemStack view = ClientView.forClient(box, buf, ItemStack.OPTIONAL_STREAM_CODEC);
		if (view == null) throw new AssertionError("an oversized box would be sent as it is");

		view.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItems().forEach(entry -> {
			if (entry.count() > LIMIT) throw new AssertionError("the client's copy holds " + entry.count() + " in one slot");
		});
		if (view.getOrDefault(DataComponents.TOOLTIP_DISPLAY, null) == null
			|| view.get(DataComponents.TOOLTIP_DISPLAY).shows(DataComponents.CONTAINER)) {
			throw new AssertionError("the copy's capped contents would show in its tooltip");
		}
		boolean toldTrueCount = view.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines().stream()
			.anyMatch(line -> line.getString().contains(Integer.toString(OVER)));
		if (!toldTrueCount) throw new AssertionError("the copy's tooltip does not say " + OVER);
	}

	private static void roundTripLosesNothing(MinecraftServer server, ItemStack box,
			StreamCodec<RegistryFriendlyByteBuf, ItemStack> codec, String which) {
		RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess());
		codec.encode(buf, box);
		String wire = new String(io.netty.buffer.ByteBufUtil.getBytes(buf), java.nio.charset.StandardCharsets.ISO_8859_1);
		if (!wire.contains("stackz:whole")) {
			throw new AssertionError("the " + which + " codec sent the real box, not the client's copy");
		}
		ItemStack back = codec.decode(buf);
		if (!ItemStack.matches(box, back)) {
			throw new AssertionError("a box sent and sent back over the " + which + " codec came back as " + back
				+ " holding " + planks(back) + " planks");
		}
	}

	private static int planks(ItemStack box) {
		return box.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemCopyStream()
			.filter(s -> s.is(Items.OAK_PLANKS)).mapToInt(ItemStack::getCount).sum();
	}
}
