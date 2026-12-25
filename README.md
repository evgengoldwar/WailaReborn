# WailaReborn

Tooltip for Minecraft 1.7.10 (Forge) that shows what you are looking at, in the style of the mods for new versions.

- Live 3D models: the real block with its state (whole doors, beds and double chests) and the real, animated mob
- Health, armor, equipment, potion effects, horse stats, villager professions
- Contents of chests, furnace and brewing progress, fluid tanks, crop growth, redstone state
- GregTech: stored energy and recipe progress
- Tool needed to harvest the block and mining progress
- Everything GregTech multiblocks and hatches add to Waila: mode, parallels, efficiency, outputs (needs Waila installed)
- Four themes (`dark`, `vanilla`, `light`, `neon`), smooth animations, English and Russian

`Numpad 0` opens the settings, where the tooltip can be dragged into place and every change is visible at once. `Numpad 1` shows or hides the tooltip.
With the original Waila installed these are `Numpad 8` and `Numpad 9`, and its own tooltip is hidden (`hideWaila` in the settings).

The mod works on servers that do not have it. Contents, progress and potion effects need it on the server too.

Requires [UniMixins](https://github.com/LegacyModdingMC/UniMixins).

## For mod developers

Register providers through `wailareborn.api.WailaRebornApi` in `init` or `postInit`:

```java
WailaRebornApi.registerTileDataProvider((tile, player, data) -> {
    if (tile instanceof MyMachine) data.setInteger("energy", ((MyMachine) tile).energy); // server
});
WailaRebornApi.registerBlockProvider((context, tooltip) -> { // client only
    if (context.tile instanceof MyMachine) {
        int energy = context.serverData.getInteger("energy");
        tooltip.bar("energy", energy / 10000f, 0xFF3030, energy + " RF");
    }
});
```
