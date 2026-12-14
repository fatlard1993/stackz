package com.justfatlard.stackz;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Stackz implements ModInitializer {
	public static final String MOD_ID = "stackz";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// Every tick, over every open menu: an unhashable bundle or box crashes the client on the
		// first click that touches it, so the repair has to land between the slot arriving and that.
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(ClickRepair::tick);

		LOGGER.info("Stackz loaded — stack sizes rebalanced");
		LOGGER.info("  Unlimited: player inventory, chests, barrels, ender chests, minecart chests");
		LOGGER.info("  Vanilla (64): hoppers, dispensers, droppers, furnaces, brewing stands, crafters");
		LOGGER.info("  Durability items: vanilla stacking (tools, weapons, armor don't stack)");
		LOGGER.info("  Bundles: 9 item types, up to 99 each (the vanilla client hashing limit)");
		LOGGER.info("  Shulker boxes: 99 a slot (the same limit, since a box is carried as an item)");
		LOGGER.info("  Codecs: save/load uncapped for large stacks");
	}
}
