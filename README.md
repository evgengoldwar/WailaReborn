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
- Every row can be hidden, moved behind the details key or dragged to another place, separately for blocks, mobs and fluids, with a search that finds the rows of all installed mods
- Border with a gradient from the colours of the block or mob, or with your own colours, and four themes
- Several animations to choose from, English and Russian

`Numpad 0` opens the settings, where the tooltip can be dragged into place and every change is visible at once. `Numpad 1` shows or hides the tooltip.
With the original Waila installed these are `Numpad 8` and `Numpad 9`, and its own tooltip is hidden (`hideWaila` in the settings).

Hold either Shift key to expand inventories and see extra rows. To use a different key or mouse button, bind **Details** under **Controls → WailaReborn**. Unbinding it restores Shift. Large inventories wrap to fit, and the panel scales down when it would leave the screen.

The mod works on servers that do not have it. Contents, progress, potion effects and the following magic readings require WailaReborn on the server.

## Optional magic integrations

Each integration works independently. The matching mod unlocks its own rows and bar settings.

| Mod | What to look at | What the tooltip shows |
| --- | --- | --- |
| Thaumcraft 4 | Aura nodes while wearing node-revealing headgear | Node type, modifier and current / base vis for each discovered aspect |
| Thaumcraft 4 | Essentia containers while wearing goggles of revealing or equivalent gear | Discovered aspects and amounts. Undiscovered aspects stay anonymous. |
| Botania | Pools, spreaders, generating and functional flowers | Mana and capacity. Hold the details key for transfer mode or binding where available. |
| Blood Magic | Blood altars | Tier, Life Essence in LP and progress for active recipes with a fixed cost |

## Server settings and permissions

The server settings `sendThaumcraft`, `sendBotania` and `sendBloodMagic` default to true. Switching one off suppresses WailaReborn server data for its supported tiles, including overlapping Waila and fluid readings. These settings only control packets sent by WailaReborn.

Inventory previews respect container access, including both halves of a double chest. ME network data requires AE2 extraction permission. With `sendInventories=false`, the server also skips external data providers, including the Waila bridge, because they may include item contents. Other indicators from built-in providers remain available.

The client refreshes a changing target every 5 ticks and slows down to 20 ticks for unchanged data. It caches up to 12 replies for two seconds and clears them on world changes. New clients use the original request format with older servers. Oversized responses preserve key indicators and show a notice when details were omitted.

Requires [UniMixins](https://github.com/LegacyModdingMC/UniMixins).

## For mod developers

Use `WailaRebornApi.registerTileAccessCheck((tile, player) -> claims.canInspect(player, tile))` to connect a region protection mod. Supply your own read-only permission check. All registered checks must allow inspection. A denial or exception blocks all data providers for that tile.

Register providers through `wailareborn.api.WailaRebornApi` in `init` or `postInit`.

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
