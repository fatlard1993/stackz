# Stackz

A Fabric mod that rebalances stack sizes throughout the game. Player inventories, chests, barrels, ender chests, and minecart chests hold effectively unlimited quantities of a single item, while automation-sensitive containers like hoppers, hopper minecarts, dispensers, droppers, furnaces, brewing stands, and crafters keep vanilla's stack size of 64 so redstone contraptions, sorters, and comparator-based systems keep working exactly as they did before.

## Features

- **Unlimited storage stacking**: player inventory, chests, barrels, ender chests, and minecart chests hold up to roughly 21.4 million of a single non-durability item per slot
- **Shulker boxes hold 99 a slot**: a box leaves as an item with its contents on it, and a vanilla client crashes clicking an item whose contents hold more than 99 of one thing, so a box stops there rather than becoming one nobody can carry
- **Vanilla automation containers unchanged**: hoppers, hopper minecarts, dispensers, droppers, furnaces, brewing stands, and crafters are explicitly kept at the vanilla 64-stack cap so item transfer rates, sorting, and comparator logic aren't affected
- **Durability and container items stack normally**: tools, weapons and armor (anything with a max-damage component) keep vanilla stacking, and so do bundles and shulker boxes, whose contents live on the stack itself. Two in one stack would share one set of contents
- **Bundles rebalanced by type, not weight**: bundles hold up to 9 distinct item types with up to 99 of each type, instead of vanilla's weight-based capacity; the bundle's fullness bar reflects how many of the 9 type slots are used. 99 is the most of one item a vanilla client can read in a bundle entry: more than that crashes it
- **Oversized bundles and boxes repaired before they can be clicked**: a bundle or shulker box holding more than 99 of one item (from before the caps), in an inventory or any open container, is split into portions of 99 or fewer, so it holds exactly what it did in a form a client can read. What a full box cannot hold goes to the player, and a placed box sheds its excess beside it when broken
- **Comparator signal fix**: containers with unlimited stack sizes still report a non-zero redstone comparator signal when they contain any items, instead of the 0 vanilla's formula would otherwise produce; capped containers keep the full 0-15 signal range
- **Compact stack count display**: on clients running [Pandorical](https://github.com/fatlard1993/pandorical), large stack counts render as abbreviated labels (e.g. `12k`, `3.4m`, `1b`) with an exact-count tooltip; the presentation is Pandorical's, so stackz itself ships no client code. Vanilla clients handle oversized counts correctly, they just draw the raw number
- **Uncapped save/load**: item stack codecs are patched so large stacks serialize and deserialize correctly instead of being clamped
- **Eating from a large stack**: the crumb particles from a stack over 64 are sent as a single item, so a vanilla client draws the food rather than the missing-texture square

## Installing

Server-side only: players connect with an unmodified client. Pandorical is optional; on a client running it, big counts are drawn short.

## Development

Installing is in [DEVELOPMENT.md](DEVELOPMENT.md).

## License

MIT, see [LICENSE](LICENSE).
