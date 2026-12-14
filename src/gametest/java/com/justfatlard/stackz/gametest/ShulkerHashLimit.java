package com.justfatlard.stackz.gametest;

import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * No shulker box reaches a client holding more than 99 of one thing in a slot.
 *
 * <p>A vanilla client hashes every stack it clicks, and the codec for a box's contents refuses an
 * entry over 99: a carried box holding 132 oak planks closed the game of whoever clicked it.
 */
public final class ShulkerHashLimit implements FabricClientGameTest {
	private static final int LIMIT = 99;
	private static final int OVER = 132;

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			context.waitTicks(20);

			world.getServer().runOnServer(server -> {
				ShulkerBoxBlockEntity probe = new ShulkerBoxBlockEntity(BlockPos.ZERO, Blocks.SHULKER_BOX.defaultBlockState());
				if (probe.getMaxStackSize() != LIMIT) {
					throw new AssertionError("a placed box takes " + probe.getMaxStackSize() + " a slot, not " + LIMIT);
				}

				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.getInventory().clearContent();
				player.getInventory().setItem(9, fullBoxWithOversizedPlanks());

				ServerLevel level = player.level();
				BlockPos pos = player.blockPosition().above(3);
				level.setBlock(pos, Blocks.SHULKER_BOX.defaultBlockState(), 3);
				if (!(level.getBlockEntity(pos) instanceof ShulkerBoxBlockEntity placed)) {
					throw new AssertionError("no box entity where a box was placed");
				}
				// As a box filled before the cap loads: setItem would trim to the cap on the way in.
				ItemStack old = new ItemStack(Items.SHULKER_BOX);
				old.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.OAK_PLANKS, OVER))));
				placed.applyComponentsFromItemStack(old);
				if (placed.getItem(0).getCount() != OVER) {
					throw new AssertionError("the placed box was not loaded oversized: " + placed.getItem(0).getCount());
				}
				level.destroyBlock(pos, true);
			});
			context.waitTicks(5);

			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				carriedBoxWasSplit(player);
				brokenBoxDroppedSplit(player.level(), player.blockPosition().above(3));
			});
		}
		context.waitTicks(10);
	}

	/** Every slot full, so the excess has nowhere in the box to go and must reach the player. */
	private static ItemStack fullBoxWithOversizedPlanks() {
		NonNullList<ItemStack> slots = NonNullList.withSize(ShulkerBoxBlockEntity.CONTAINER_SIZE, ItemStack.EMPTY);
		slots.set(0, new ItemStack(Items.OAK_PLANKS, OVER));
		for (int i = 1; i < slots.size(); i++) slots.set(i, new ItemStack(Items.STONE));
		ItemStack box = new ItemStack(Items.SHULKER_BOX);
		box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(slots));
		return box;
	}

	private static void carriedBoxWasSplit(ServerPlayer player) {
		ItemStack box = player.getInventory().getItem(9);
		assertNoEntryOver(box, "the carried box");

		int planksOutside = 0;
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			ItemStack stack = player.getInventory().getItem(i);
			if (stack.is(Items.OAK_PLANKS)) planksOutside += stack.getCount();
		}
		if (planksOutside != OVER - LIMIT) {
			throw new AssertionError("the full box's excess was " + (OVER - LIMIT) + " planks, the player got " + planksOutside);
		}
	}

	private static void brokenBoxDroppedSplit(ServerLevel level, BlockPos pos) {
		List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3));
		ItemStack box = drops.stream().map(ItemEntity::getItem).filter(s -> s.is(Items.SHULKER_BOX)).findFirst()
			.orElseThrow(() -> new AssertionError("breaking the box dropped no box"));
		assertNoEntryOver(box, "the broken box");

		int planks = box.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemCopyStream()
			.filter(s -> s.is(Items.OAK_PLANKS)).mapToInt(ItemStack::getCount).sum();
		if (planks != OVER) {
			throw new AssertionError("the broken box held " + OVER + " planks and drops holding " + planks);
		}
	}

	private static void assertNoEntryOver(ItemStack box, String what) {
		box.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItems().forEach(entry -> {
			if (entry.count() > LIMIT) {
				throw new AssertionError(what + " still holds " + entry.count() + " in one slot");
			}
		});
	}
}
