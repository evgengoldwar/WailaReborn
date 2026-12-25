# WailaReborn

Tooltip for Minecraft 1.7.10 (Forge) that shows what you are looking at, in the style of the mods for new versions.

- Live 3D models: the real block with its state (whole doors, beds and double chests) and the real, animated mob
- Health, armor, equipment, potion effects, horse stats, villager professions
- Contents of chests, furnace and brewing progress, fluid tanks, crop growth, redstone state
- GregTech: stored energy and recipe progress
- Plants and animals: how long until they are grown, what slows them down, when animals can breed and what they eat
- Applied Energistics: channels, energy, space in cells and what is being crafted
- Tool needed to harvest the block and mining progress
- Everything other mods add to Waila (needs Waila installed)
- Every kind of progress bar has its own look, colours, height and text
- Every row can be hidden, moved behind `Shift` or dragged to another place, separately for blocks, mobs and fluids, with a search that finds the rows of all installed mods
- Border with a gradient from the colours of the block or mob, or with your own colours, and four themes
- Several animations to choose from, English and Russian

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
        tooltip.row("mymod:energy"); // players can hide each named row
        tooltip.bar("energy", energy / 10000f, 0xFF3030, energy + " RF");
    }
});
```
