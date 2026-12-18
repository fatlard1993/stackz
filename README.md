# Stackz

<a href="https://fatlard1993.github.io/ender-index/mod/github/fatlard1993/stackz"><img src="https://fatlard1993.github.io/ender-index/badge.svg" alt="Get it on ender index"></a>

Storage holds as much as you can throw at it: a chest slot takes millions of one thing. Hoppers, droppers and furnaces still hold 64, so every sorter and comparator clock works as it did.

![A chest whose slots hold 21 million cobblestone, 3.4 million deepslate, 1.2 million redstone and hundreds of thousands of iron, dirt and sand, each count drawn short, above an inventory of ordinary stacks of 64 and less](screenshots/million-stack-chest.jpg)

## Features

- **Unlimited storage stacking**: player inventory, chests, barrels, ender chests, shulker boxes, and minecart chests hold up to roughly 21.4 million of a single non-durability item per slot
- **Carried shulker boxes stay unlimited**: a vanilla client crashes clicking an item whose contents hold more than 99 of one thing, so a box like that is shown to clients as a copy capped at 99 a slot, with the real counts in its tooltip. The server keeps the real box, and one sent back from creative mode is restored whole
- **Vanilla automation containers unchanged**: hoppers, hopper minecarts, dispensers, droppers, furnaces, brewing stands, and crafters are explicitly kept at the vanilla 64-stack cap so item transfer rates, sorting, and comparator logic aren't affected
- **Durability and container items stack normally**: tools, weapons and armor keep vanilla stacking, and so do bundles and shulker boxes, whose contents live on the stack itself. Two in one stack would share one set of contents
- **Bundles rebalanced by type, not weight**: bundles hold up to 9 distinct item types with up to 99 of each type, instead of vanilla's weight-based capacity; the bundle's fullness bar reflects how many of the 9 type slots are used. 99 is the most of one item a vanilla client can read in a bundle entry: more than that crashes it
- **Oversized bundles repaired before they can be clicked**: a bundle holding more than 99 of one item (from before the cap), in an inventory or any open container, is split into entries of 99 or fewer, so it holds exactly what it did in portions a client can read
- **Comparator signal fix**: containers with unlimited stack sizes still report a non-zero redstone comparator signal when they contain any items, instead of the 0 vanilla's formula would otherwise produce; capped containers keep the full 0-15 signal range
- **Compact stack count display**: on clients running [Pandorical](https://github.com/fatlard1993/pandorical), large stack counts render as abbreviated labels (e.g. `12k`, `3.4m`, `1b`) with an exact-count tooltip. Vanilla clients handle oversized counts correctly, they just draw the raw number
- **Eating from a large stack**: the crumb particles from a stack over 64 are sent as a single item, so a vanilla client draws the food rather than the missing-texture square

## For server owners

### Installing

Server-side only, with [Fabric API](https://modrinth.com/mod/fabric-api): players connect with an unmodified client. Pandorical is optional; on a client running it, big counts are drawn short.

### Development

Installing is in [DEVELOPMENT.md](DEVELOPMENT.md).

### License

MIT, see [LICENSE](LICENSE).
